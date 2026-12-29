import { SITE_NAME } from '../../brand';
import { formatDate, formatTime, seatNames } from '../../utils/helpers';

const LEAF = [14, 59, 46];

/** Makes the ticket as a PDF on this device. `qr` is a canvas with the code. */
export async function downloadTicket({ booking, payment, paidWith, qr }) {
  const { jsPDF } = await import('jspdf'); // large, so it is only loaded for this
  const pdf = new jsPDF({ format: 'a5', compress: true }); // 148 x 210 mm
  const left = 14;
  const width = 120;

  pdf.setProperties({ title: `Ticket ${booking.bookingReference}`, subject: booking.movieTitle, creator: SITE_NAME });
  pdf.setFillColor(...LEAF).rect(0, 0, 148, 24, 'F');
  pdf.setTextColor(255).setFont('helvetica', 'bold').setFontSize(16).text(SITE_NAME, left, 11);
  pdf.setFont('helvetica', 'normal').setFontSize(10).text('Demo ticket, not valid at any theatre', left, 18);

  pdf.setTextColor(...LEAF).setFont('helvetica', 'bold').setFontSize(20);
  const title = pdf.splitTextToSize(booking.movieTitle, width);
  pdf.text(title, left, 38);
  let y = 38 + title.length * 8;

  const facts = [
    ['Date', formatDate(booking.showStartTime, { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })],
    ['Time', formatTime(booking.showStartTime)],
    ['Theatre', `${booking.theatreName}, ${booking.screenName}`],
    ['Seats', seatNames(booking.seats)],
    ['Booking reference', booking.bookingReference],
    // The PDF's built-in letters have no rupee sign
    ['Paid', `Rs. ${Number(payment.amount).toLocaleString('en-IN')} with ${paidWith} (simulated)`],
    ['Payment reference', payment.transactionReference],
  ];
  facts.forEach(([label, value]) => {
    pdf.setFont('helvetica', 'normal').setFontSize(9).text(label, left, y);
    const lines = pdf.setFontSize(12).splitTextToSize(String(value), width);
    pdf.setFont('helvetica', 'bold').text(lines, left, y + 5);
    y += 8 + lines.length * 5;
  });

  pdf.addImage(qr.toDataURL('image/png'), 'PNG', left, y, 38, 38);
  pdf.save(`ticket-${booking.bookingReference}.pdf`);
}
