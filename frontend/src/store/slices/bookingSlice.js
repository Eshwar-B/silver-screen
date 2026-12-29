import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import { bookingApi, paymentApi } from '../../services/api';

export const initiateBooking = createAsyncThunk('booking/initiate', async (data, { rejectWithValue }) => {
  try { return (await bookingApi.initiate(data)).data; }
  catch (err) { return rejectWithValue(err.response?.data?.message || 'Booking failed'); }
});

export const fetchMyBookings = createAsyncThunk('booking/fetchMine', async (_, { rejectWithValue }) => {
  try { return (await bookingApi.getMyBookings()).data; }
  catch (err) { return rejectWithValue(err.response?.data?.message || 'Failed to fetch bookings'); }
});

export const processPayment = createAsyncThunk('booking/payment', async (data, { rejectWithValue }) => {
  try { return (await paymentApi.process(data)).data; }
  catch (err) { return rejectWithValue(err.response?.data?.message || 'Payment failed'); }
});

export const cancelBooking = createAsyncThunk('booking/cancel', async (id, { rejectWithValue }) => {
  try { return (await bookingApi.cancel(id)).data; }
  catch (err) { return rejectWithValue(err.response?.data?.message || 'Cancel failed'); }
});

const bookingSlice = createSlice({
  name: 'booking',
  initialState: {
    current: null, list: [], payment: null,
    selectedSeats: [], loading: false, error: null,
  },
  reducers: {
    toggleSeat: (state, action) => {
      const id = action.payload;
      const idx = state.selectedSeats.indexOf(id);
      if (idx >= 0) state.selectedSeats.splice(idx, 1);
      else state.selectedSeats.push(id);
    },
    clearSelectedSeats: (state) => { state.selectedSeats = []; },
    clearCurrent: (state) => { state.current = null; state.payment = null; state.error = null; },
  },
  extraReducers: (builder) => {
    builder
      .addCase(initiateBooking.pending, (state) => { state.loading = true; state.error = null; })
      .addCase(initiateBooking.fulfilled, (state, action) => { state.loading = false; state.current = action.payload; })
      .addCase(initiateBooking.rejected, (state, action) => { state.loading = false; state.error = action.payload; })
      .addCase(fetchMyBookings.fulfilled, (state, action) => { state.list = action.payload; })
      .addCase(processPayment.pending, (state) => { state.loading = true; state.error = null; })
      .addCase(processPayment.fulfilled, (state, action) => { state.loading = false; state.payment = action.payload; })
      .addCase(processPayment.rejected, (state, action) => { state.loading = false; state.error = action.payload; })
      .addCase(cancelBooking.fulfilled, (state, action) => {
        state.list = state.list.map(b => b.id === action.payload.id ? action.payload : b);
      });
  },
});

export const { toggleSeat, clearSelectedSeats, clearCurrent } = bookingSlice.actions;
export default bookingSlice.reducer;
