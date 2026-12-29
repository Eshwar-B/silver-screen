import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import { movieApi } from '../../services/api';

export const fetchMovies = createAsyncThunk('movies/fetchAll', async (_, { rejectWithValue }) => {
  try { return (await movieApi.getAll()).data; }
  catch (err) { return rejectWithValue(err.response?.data?.message || 'Failed to fetch movies'); }
});

export const fetchMovieById = createAsyncThunk('movies/fetchById', async (id, { rejectWithValue }) => {
  try { return (await movieApi.getById(id)).data; }
  catch (err) { return rejectWithValue(err.response?.data?.message || 'Movie not found'); }
});

const movieSlice = createSlice({
  name: 'movies',
  initialState: { list: [], selected: null, loading: false, error: null },
  reducers: { clearSelected: (state) => { state.selected = null; } },
  extraReducers: (builder) => {
    builder
      .addCase(fetchMovies.pending, (state) => { state.loading = true; state.error = null; })
      .addCase(fetchMovies.fulfilled, (state, action) => { state.loading = false; state.list = action.payload; })
      .addCase(fetchMovies.rejected, (state, action) => { state.loading = false; state.error = action.payload; })
      .addCase(fetchMovieById.pending, (state) => { state.loading = true; state.selected = null; })
      .addCase(fetchMovieById.fulfilled, (state, action) => { state.loading = false; state.selected = action.payload; })
      .addCase(fetchMovieById.rejected, (state) => { state.loading = false; });
  },
});

export const { clearSelected } = movieSlice.actions;
export default movieSlice.reducer;
