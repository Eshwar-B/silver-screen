import React, { useEffect, useState } from 'react';
import ErrorMessage from '../common/ErrorMessage';
import Field from '../common/Field';
import { reportApi } from '../../services/api';
import { count, formatDate, formatMoney, formatTime } from '../../utils/helpers';

/** Today at the theatres, as "2026-12-30". */
const today = () => new Date().toLocaleDateString('en-CA', { timeZone: 'Asia/Kolkata' });
const daysBefore = (day, days) => new Date(new Date(`${day}T00:00:00Z`).getTime() - days * 86400000).toISOString().slice(0, 10);
const shortDay = (day) => formatDate(`${day}T00:00:00`, { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' });

export default function SalesTab() {
  const [range, setRange] = useState(() => ({ from: daysBefore(today(), 29), to: today() }));
  const [report, setReport] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!range.from || !range.to) return undefined;
    let outdated = false;
    setError('');
    reportApi.sales(range).then(
      r => { if (!outdated) setReport(r.data); },
      err => { if (!outdated) { setReport(null); setError(err.response?.data?.message || 'The report could not be loaded.'); } },
    );
    return () => { outdated = true; };
  }, [range]);

  const full = report?.seatsInShows ? `${Math.round((report.seatsSoldForShows / report.seatsInShows) * 1000) / 10}%` : 'None';

  return (
    <div>
      <h2 className="section-title">Sales</h2>
      <div className="form-row report-days">
        <Field label="From" type="date" value={range.from} max={range.to} onChange={from => setRange(r => ({ ...r, from }))} required />
        <Field label="Until" type="date" value={range.to} min={range.from} onChange={to => setRange(r => ({ ...r, to }))} required />
      </div>

      {error ? <ErrorMessage>{error}</ErrorMessage> : !report ? <p role="status">Adding up the sales…</p> : (
        <>
          <dl className="totals">
            <div><dt>Earned</dt><dd>{formatMoney(report.revenue)}</dd></div>
            <div><dt>Bookings</dt><dd>{report.bookings}</dd></div>
            <div><dt>Seats sold</dt><dd>{report.seats}</dd></div>
            <div><dt>Refunded</dt><dd>{formatMoney(report.refunded)}</dd></div>
            <div><dt>Full seats</dt><dd>{full}</dd></div>
          </dl>
          <p className="soft">
            Money counts on the day it was paid. {report.shows === 0 ? 'No shows ran in these days, so there were no seats to fill.'
              : `In the ${count(report.shows, 'show')} of these days, ${report.seatsSoldForShows} of ${report.seatsInShows.toLocaleString('en-IN')} seats were sold.`}
          </p>

          <Table title="Movies" empty="Nothing was sold in these days." head={['Movie', 'Bookings', 'Seats', 'Earned']}
                 rows={report.movies.map(m => [m.movieId, m.title, m.bookings, m.seats, formatMoney(m.revenue)])} />
          <Table title="Days" head={['Day', 'Bookings', 'Earned']}
                 rows={report.days.map(d => [d.day, shortDay(d.day), d.bookings, formatMoney(d.revenue)])} />
          <Table title="Fullest shows" head={['Show', 'Sold', 'Full']}
                 rows={report.fullestShows.map(s => [s.showId,
                   `${s.movie}, ${formatDate(s.start, { day: 'numeric', month: 'short' })} at ${formatTime(s.start)}, ${s.theatre}, ${s.screen}`,
                   `${s.sold} of ${s.seats}`, `${Math.round((s.sold / s.seats) * 100)}%`])} />
        </>
      )}
    </div>
  );
}

/** Each row starts with its key. The first column is text, the others are numbers. */
function Table({ title, head, rows, empty }) {
  if (rows.length === 0) return empty ? <p style={{ marginTop: 28 }}>{empty}</p> : null;
  return (
    <div className="table-scroller">
      <table className="report">
        <caption className="title">{title}</caption>
        <thead><tr>{head.map(h => <th key={h} scope="col">{h}</th>)}</tr></thead>
        <tbody>
          {rows.map(([key, first, ...numbers]) => (
            <tr key={key}><th scope="row">{first}</th>{numbers.map((n, i) => <td key={head[i + 1]}>{n}</td>)}</tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
