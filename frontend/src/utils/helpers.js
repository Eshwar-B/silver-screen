/** 200 → "3h 20m" */
export function formatDuration(minutes) {
  const hours = Math.floor(minutes / 60);
  const rest = minutes % 60;
  return [hours && `${hours}h`, rest && `${rest}m`].filter(Boolean).join(' ');
}

/** 1050 → "₹1,050" */
export const formatMoney = (amount) => `₹${Number(amount || 0).toLocaleString('en-IN')}`;

/** "30 Dec 2026". Other parts of a date can be asked for with `options`. */
export const formatDate = (dateTime, options = { day: 'numeric', month: 'short', year: 'numeric' }) =>
  new Date(dateTime).toLocaleDateString('en-IN', options);

/** "10:00 am" */
export const formatTime = (dateTime) =>
  new Date(dateTime).toLocaleTimeString('en-IN', { hour: 'numeric', minute: '2-digit', hour12: true });

/** "F1, F2" */
export const seatNames = (seats) => (seats || []).map(s => `${s.seatRow}${s.seatNumber}`).join(', ');

const PAYMENT_METHODS = { UPI: 'UPI', CARD: 'card', WALLET: 'wallet', NET_BANKING: 'net banking' };
export const methodName = (key) => PAYMENT_METHODS[key] || key;

/** (2, 'seat') → "2 seats" */
export const count = (number, word) => `${number} ${word}${number === 1 ? '' : 's'}`;
