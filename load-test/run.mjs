// Measures the backend with many users at once: `node load-test/run.mjs http://localhost:3001`
// Needs Node 20+ and nothing else. Use it on a test database only: it creates users and bookings.
// The sign-up limit counts per visitor address, so start the backend with CLIENT_IP_HEADER=X-Load-Test-Client.
import { performance } from 'node:perf_hooks';

const site = (process.argv[2] || 'http://localhost:3001').replace(/\/$/, '');
const USERS = Number(process.env.USERS || 100);
const SECONDS = Number(process.env.SECONDS || 15);
if (!/^https?:\/\/(localhost|127\.0\.0\.1)(:|\/|$)/.test(site)) {
  console.error('This test only runs against your own computer.');
  process.exit(1);
}

const times = {}; // what was measured -> milliseconds of each request
async function call(name, method, path, { token, body, client } = {}) {
  const start = performance.now();
  const response = await fetch(site + path, {
    method,
    headers: {
      ...(body && { 'Content-Type': 'application/json' }),
      ...(token && { Authorization: `Bearer ${token}` }),
      ...(client && { 'X-Load-Test-Client': client }),
    },
    body: body && JSON.stringify(body),
  });
  const text = await response.text();
  (times[name] ??= []).push(performance.now() - start);
  return { status: response.status, data: text && JSON.parse(text) };
}
const must = (answer, status) => {
  if (answer.status !== status) throw new Error(`Expected ${status}, got ${answer.status}: ${JSON.stringify(answer.data)}`);
  return answer.data;
};
const countBy = (answers) => answers.reduce((all, { status }) => ({ ...all, [status]: (all[status] || 0) + 1 }), {});
function show(name, seconds) {
  const sorted = times[name].sort((a, b) => a - b);
  const at = (part) => Math.round(sorted[Math.min(sorted.length - 1, Math.floor(sorted.length * part))]);
  console.log(`${name.padEnd(26)} ${String(sorted.length).padStart(6)} requests ${seconds ? `${Math.round(sorted.length / seconds)}/s`.padStart(8) : ' '.repeat(8)}`
    + `   half under ${at(0.5)} ms, 95% under ${at(0.95)} ms, slowest ${at(1)} ms`);
}

// A show with enough free seats for everyone
const shows = must(await call('setup', 'GET', '/shows'), 200);
let show1, seats;
for (const candidate of shows) {
  const all = must(await call('setup', 'GET', `/screens/${candidate.screenId}/shows/${candidate.id}/seats`), 200);
  const free = all.filter((seat) => seat.status === 'AVAILABLE');
  if (free.length > (seats?.length || 0)) [show1, seats] = [candidate, free];
}
console.log(`${shows.length} shows; using show ${show1.id} with ${seats.length} free seats, ${USERS} users\n`);

const run = Date.now();
const users = await Promise.all(Array.from({ length: USERS }, async (_, i) => must(await call('setup', 'POST', '/auth/register', {
  client: `client-${run}-${i}`,
  body: { name: `Load Test ${i}`, email: `load-${run}-${i}@example.com`, password: 'only-for-load-tests' },
}), 201).token));

// 1. Everyone looks around
const pages = [
  ['list of movies', '/movies'],
  ['shows of a movie', `/shows?movieId=${show1.movieId}`],
  ['seat map', `/screens/${show1.screenId}/shows/${show1.id}/seats`],
];
for (const [name, path] of pages) must(await call('setup', 'GET', path), 200); // warm up
const wrong = [];
const start = performance.now();
await Promise.all(users.map(async (_, i) => {
  for (let n = i; performance.now() - start < SECONDS * 1000; n++) {
    const [name, path] = pages[n % pages.length];
    const { status } = await call(name, 'GET', path);
    if (status !== 200) wrong.push(status);
  }
}));
const seconds = (performance.now() - start) / 1000;
console.log(`1. ${USERS} users browse for ${Math.round(seconds)} seconds, without a pause between pages`);
pages.forEach(([name]) => show(name, seconds));
const browsed = pages.reduce((sum, [name]) => sum + times[name].length, 0);
console.log(`   together ${Math.round(browsed / seconds)} requests per second, ${wrong.length} errors\n`);

// 2. Everyone wants the same seat
const book = (name, token, seat) => call(name, 'POST', '/bookings', { token, body: { showId: show1.id, seatIds: [seat.seatId] } });
const rush = await Promise.all(users.map((token) => book('same seat', token, seats[0])));
const statuses = countBy(rush);
console.log(`2. ${USERS} users book the same seat at once`);
show('same seat');
console.log(`   answers: ${JSON.stringify(statuses)} (201 = got it, 409 = someone else did)\n`);

// 3. Everyone books and pays for a seat of their own
const own = Math.min(USERS, seats.length - 1);
const from = performance.now();
const paid = await Promise.all(users.slice(0, own).map(async (token, i) => {
  const booking = await book('hold a seat', token, seats[i + 1]);
  if (booking.status !== 201) return booking;
  return call('pay', 'POST', '/payments', { token, body: { bookingId: booking.data.id, paymentMethod: 'UPI', upiId: 'load@test' } });
}));
const took = (performance.now() - from) / 1000;
console.log(`3. ${own} users each book and pay for another seat at once`);
show('hold a seat');
show('pay');
console.log(`   answers: ${JSON.stringify(countBy(paid))}, all done in ${took.toFixed(1)} s\n`);

// The seat map must agree: one seat held, and one sold for every payment that worked
const after = must(await call('setup', 'GET', pages[2][1]), 200).filter((seat) => seats.some((s) => s.seatId === seat.seatId));
const sold = after.filter((seat) => seat.status === 'BOOKED').length;
const held = after.filter((seat) => seat.status !== 'BOOKED' && seat.status !== 'AVAILABLE').length;
const worked = paid.filter(({ status }) => status < 300).length;
const right = statuses[201] === 1 && Object.keys(statuses).every((s) => s === '201' || s === '409') && sold === worked && worked === own && held === 1 && !wrong.length;
console.log(`Seat map afterwards: ${sold} sold, ${held} held. ${right ? 'Everything adds up.' : 'SOMETHING IS WRONG.'}`);
process.exit(right ? 0 : 1);
