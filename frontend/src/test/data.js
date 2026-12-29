export const MOVIE = {
  id: 3, title: 'Baahubali 2', language: 'Telugu', genre: 'Action', durationMinutes: 171, rating: 8.2, status: 'NOW_SHOWING', posterUrl: '',
};

export const SHOW = {
  id: 11, movieId: 3, movieTitle: 'Baahubali 2', screenId: 5, screenName: 'Screen 1', theatreId: 2, theatreName: 'Prasads', city: 'Hyderabad',
  showStartTime: '2030-01-05T18:30:00', showEndTime: '2030-01-05T21:40:00', basePrice: 200,
};

export const SEATS = [
  { seatId: 101, seatRow: 'A', seatNumber: 1, seatType: 'RECLINER', status: 'AVAILABLE' },
  { seatId: 102, seatRow: 'A', seatNumber: 2, seatType: 'RECLINER', status: 'BOOKED' },
  { seatId: 103, seatRow: 'B', seatNumber: 1, seatType: 'REGULAR', status: 'AVAILABLE' },
  { seatId: 104, seatRow: 'B', seatNumber: 2, seatType: 'REGULAR', status: 'LOCKED' },
];

export const BOOKING = {
  id: 55, bookingReference: 'BMS-TEST55', showId: 11, movieTitle: 'Baahubali 2', theatreName: 'Prasads', screenName: 'Screen 1',
  showStartTime: '2030-01-05T18:30:00', showEndTime: '2030-01-05T21:40:00', bookingStatus: 'INITIATED', totalAmount: 600, secondsToPay: 600,
  bookedAt: '2030-01-04T10:00:00',
  seats: [{ seatId: 101, seatRow: 'A', seatNumber: 1 }, { seatId: 103, seatRow: 'B', seatNumber: 1 }],
};

export const PAYMENT = {
  id: 9, bookingId: 55, bookingReference: 'BMS-TEST55', paymentMethod: 'UPI', paymentStatus: 'SUCCESS', transactionReference: 'TXN-1', amount: 600,
};
