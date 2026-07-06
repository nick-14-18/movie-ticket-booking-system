// ---------------------------------------------------------------------
// CineBook frontend — vanilla JS, no build step, no frameworks.
// Talks to the Java backend over a small JSON REST API.
// ---------------------------------------------------------------------

const API = {
  async movies() {
    return fetchJson('/api/movies');
  },
  async showsForMovie(movieId) {
    return fetchJson(`/api/movies/${encodeURIComponent(movieId)}/shows`);
  },
  async show(showId) {
    return fetchJson(`/api/shows/${encodeURIComponent(showId)}`);
  },
  async bookings() {
    return fetchJson('/api/bookings');
  },
  async createBooking(payload) {
    return fetchJson('/api/bookings', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    });
  },
  async cancelBooking(id) {
    return fetchJson(`/api/bookings/${encodeURIComponent(id)}/cancel`, { method: 'POST' });
  },
};

async function fetchJson(url, options) {
  const res = await fetch(url, options);
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    const message = data && data.error ? data.error : `Request failed (${res.status})`;
    throw new Error(message);
  }
  return data;
}

// ---------------------------------------------------------------------
// App state
// ---------------------------------------------------------------------

const state = {
  selectedMovieId: null,
  selectedMovieTitle: null,
  currentShow: null,       // full show object with bookedSeats
  selectedSeats: new Set(),
};

// ---------------------------------------------------------------------
// Navigation
// ---------------------------------------------------------------------

const views = {
  movies: document.getElementById('view-movies'),
  shows: document.getElementById('view-shows'),
  seats: document.getElementById('view-seats'),
  checkout: document.getElementById('view-checkout'),
  bookings: document.getElementById('view-bookings'),
};

function showView(name) {
  Object.entries(views).forEach(([key, el]) => {
    el.classList.toggle('hidden', key !== name);
  });
  window.scrollTo({ top: 0, behavior: 'instant' in window ? 'instant' : 'auto' });
}

document.querySelectorAll('[data-nav]').forEach(el => {
  el.addEventListener('click', () => navigate(el.getAttribute('data-nav')));
});

function navigate(target) {
  if (target === 'movies') loadMovies();
  else if (target === 'shows') loadShowsForMovie(state.selectedMovieId, state.selectedMovieTitle);
  else if (target === 'seats') loadSeatView(state.currentShow.id);
  else if (target === 'bookings') loadBookings();
}

// ---------------------------------------------------------------------
// Movies screen
// ---------------------------------------------------------------------

async function loadMovies() {
  showView('movies');
  const container = document.getElementById('movie-list');
  try {
    const movies = await API.movies();
    if (movies.length === 0) {
      container.innerHTML = `<div class="empty-state">No movies are currently scheduled.</div>`;
      return;
    }
    container.innerHTML = movies.map(movieCardHtml).join('');
    movies.forEach(m => {
      document.getElementById(`view-showtimes-${m.id}`)
        .addEventListener('click', () => loadShowsForMovie(m.id, m.title));
    });
  } catch (err) {
    container.innerHTML = errorHtml(err);
  }
}

function movieCardHtml(m) {
  return `
    <div class="movie-card">
      <div class="movie-poster">${escapeHtml(m.title.charAt(0))}</div>
      <div class="movie-info">
        <h3>${escapeHtml(m.title)}</h3>
        <p class="movie-meta">${escapeHtml(m.genre)} &bull; ${escapeHtml(m.durationFormatted)} &bull; ${escapeHtml(m.language)} &bull; ${escapeHtml(m.rating)}</p>
        <p class="movie-desc">${escapeHtml(m.description)}</p>
      </div>
      <button class="btn btn-primary" id="view-showtimes-${m.id}">View Showtimes</button>
    </div>`;
}

// ---------------------------------------------------------------------
// Showtimes screen
// ---------------------------------------------------------------------

async function loadShowsForMovie(movieId, movieTitle) {
  state.selectedMovieId = movieId;
  state.selectedMovieTitle = movieTitle;
  showView('shows');
  document.getElementById('show-movie-title').textContent = movieTitle || '';
  document.getElementById('show-movie-meta').textContent = '';
  const container = document.getElementById('show-list');
  container.innerHTML = `<div class="skeleton-row"></div>`;
  try {
    const shows = await API.showsForMovie(movieId);
    if (shows.length === 0) {
      container.innerHTML = `<div class="empty-state">No showtimes scheduled for this movie.</div>`;
      return;
    }
    container.innerHTML = shows.map(showRowHtml).join('');
    shows.forEach(s => {
      const btn = document.getElementById(`select-show-${s.id}`);
      if (btn) btn.addEventListener('click', () => loadSeatView(s.id));
    });
  } catch (err) {
    container.innerHTML = errorHtml(err);
  }
}

function showRowHtml(s) {
  const soldOut = s.availableCount <= 0;
  return `
    <div class="show-row">
      <div class="show-row-info">
        <h4>${escapeHtml(s.date)} &nbsp; ${escapeHtml(s.time)}</h4>
        <p class="show-row-meta">${escapeHtml(s.screenName)} &bull; $${s.price.toFixed(2)} / seat &bull; ${s.availableCount} of ${s.totalSeats} seats available</p>
      </div>
      <button class="btn btn-primary" id="select-show-${s.id}" ${soldOut ? 'disabled' : ''}>
        ${soldOut ? 'Sold Out' : 'Select Seats'}
      </button>
    </div>`;
}

// ---------------------------------------------------------------------
// Seat selection screen
// ---------------------------------------------------------------------

async function loadSeatView(showId) {
  showView('seats');
  state.selectedSeats = new Set();
  const grid = document.getElementById('seat-grid');
  grid.innerHTML = '';
  document.getElementById('seat-movie-title').textContent = '';
  document.getElementById('seat-show-meta').textContent = '';
  try {
    const show = await API.show(showId);
    state.currentShow = show;
    document.getElementById('seat-movie-title').textContent = show.movieTitle || '';
    document.getElementById('seat-show-meta').textContent =
      `${show.date}  ${show.time}   •   ${show.screenName}   •   $${show.price.toFixed(2)} / seat`;

    grid.style.gridTemplateColumns = `repeat(${show.cols}, 40px)`;
    const bookedSet = new Set(show.bookedSeats || []);

    const rowsHtml = [];
    for (let r = 0; r < show.rows; r++) {
      const rowLetter = String.fromCharCode(65 + r);
      for (let c = 1; c <= show.cols; c++) {
        const seatId = `${rowLetter}${c}`;
        const isBooked = bookedSet.has(seatId);
        rowsHtml.push(`<button class="seat" data-seat="${seatId}" ${isBooked ? 'disabled' : ''}>${seatId}</button>`);
      }
    }
    grid.innerHTML = rowsHtml.join('');

    grid.querySelectorAll('.seat:not(:disabled)').forEach(btn => {
      btn.addEventListener('click', () => toggleSeat(btn));
    });

    updateSeatSummary();
  } catch (err) {
    grid.innerHTML = errorHtml(err);
  }
}

function toggleSeat(btn) {
  const seatId = btn.getAttribute('data-seat');
  if (state.selectedSeats.has(seatId)) {
    state.selectedSeats.delete(seatId);
    btn.classList.remove('selected');
  } else {
    state.selectedSeats.add(seatId);
    btn.classList.add('selected');
  }
  updateSeatSummary();
}

function updateSeatSummary() {
  const count = state.selectedSeats.size;
  const price = state.currentShow ? state.currentShow.price : 0;
  const total = count * price;
  const seatList = count > 0 ? ` (${Array.from(state.selectedSeats).sort().join(', ')})` : '';
  document.getElementById('seat-summary').textContent =
    `${count} seat(s) selected${seatList} — Total: $${total.toFixed(2)}`;
  document.getElementById('continue-btn').disabled = count === 0;
}

document.getElementById('continue-btn').addEventListener('click', () => {
  if (state.selectedSeats.size === 0) return;
  loadCheckout();
});

// ---------------------------------------------------------------------
// Checkout screen
// ---------------------------------------------------------------------

function loadCheckout() {
  showView('checkout');
  const show = state.currentShow;
  const seats = Array.from(state.selectedSeats).sort();
  const total = seats.length * show.price;

  document.getElementById('order-summary').innerHTML = `
    <p><b>${escapeHtml(show.movieTitle || '')}</b></p>
    <p>${escapeHtml(show.date)} ${escapeHtml(show.time)} &bull; ${escapeHtml(show.screenName)}</p>
    <p>Seats: ${seats.join(', ')}</p>
  `;
  document.getElementById('order-total').textContent = `Total: $${total.toFixed(2)}`;
  document.getElementById('checkout-error').textContent = '';
  document.getElementById('checkout-form').reset();
}

document.getElementById('checkout-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const errorEl = document.getElementById('checkout-error');
  errorEl.textContent = '';

  const name = document.getElementById('field-name').value.trim();
  const email = document.getElementById('field-email').value.trim();
  const phone = document.getElementById('field-phone').value.trim();

  if (!name || !email || !phone) {
    errorEl.textContent = 'Please fill in all fields.';
    return;
  }

  const seats = Array.from(state.selectedSeats).sort();
  const submitBtn = e.target.querySelector('button[type="submit"]');
  submitBtn.disabled = true;
  submitBtn.textContent = 'Booking...';

  try {
    const booking = await API.createBooking({
      showId: state.currentShow.id,
      name, email, phone, seats,
    });
    showConfirmationModal(booking);
  } catch (err) {
    errorEl.textContent = err.message;
  } finally {
    submitBtn.disabled = false;
    submitBtn.textContent = 'Confirm Booking';
  }
});

function showConfirmationModal(booking) {
  document.getElementById('modal-body').innerHTML = `
    <p>Booking ID: <b>${escapeHtml(booking.id)}</b></p>
    <p>Seats: <b>${escapeHtml(booking.seatIds)}</b></p>
    <p>Total paid: <b>$${booking.totalPrice.toFixed(2)}</b></p>
    <p>A confirmation would normally be emailed to ${escapeHtml(booking.customerEmail)}.</p>
  `;
  document.getElementById('modal-backdrop').classList.remove('hidden');
}

document.getElementById('modal-close').addEventListener('click', () => {
  document.getElementById('modal-backdrop').classList.add('hidden');
  loadBookings();
});

// ---------------------------------------------------------------------
// My Bookings screen
// ---------------------------------------------------------------------

async function loadBookings() {
  showView('bookings');
  const container = document.getElementById('bookings-list');
  container.innerHTML = `<div class="skeleton-row"></div>`;
  try {
    const bookings = await API.bookings();
    if (bookings.length === 0) {
      container.innerHTML = `<div class="empty-state">No bookings yet. Go book a movie!</div>`;
      return;
    }
    container.innerHTML = bookings.map(bookingRowHtml).join('');
    bookings.forEach(b => {
      const btn = document.getElementById(`cancel-${b.id}`);
      if (btn) btn.addEventListener('click', () => cancelBooking(b.id));
    });
  } catch (err) {
    container.innerHTML = errorHtml(err);
  }
}

function bookingRowHtml(b) {
  const statusClass = b.status === 'CONFIRMED' ? 'status-confirmed' : 'status-cancelled';
  return `
    <div class="booking-row">
      <div class="booking-info">
        <h4>${escapeHtml(b.movieTitle)} &mdash; ${escapeHtml(b.id)}
          <span class="status-tag ${statusClass}">${escapeHtml(b.status)}</span>
        </h4>
        <p class="booking-meta">${escapeHtml(b.showDate)} ${escapeHtml(b.showTime)} &bull; ${escapeHtml(b.screenName)} &bull; Seats: ${escapeHtml(b.seatIds)} &bull; $${b.totalPrice.toFixed(2)}</p>
        <p class="booking-meta">${escapeHtml(b.customerName)} &bull; ${escapeHtml(b.customerEmail)} &bull; booked ${escapeHtml(b.timestamp)}</p>
      </div>
      ${b.status === 'CONFIRMED' ? `<button class="btn btn-secondary" id="cancel-${b.id}">Cancel</button>` : ''}
    </div>`;
}

async function cancelBooking(id) {
  if (!confirm(`Cancel booking ${id}?`)) return;
  try {
    await API.cancelBooking(id);
    loadBookings();
  } catch (err) {
    alert(err.message);
  }
}

// ---------------------------------------------------------------------
// Utilities
// ---------------------------------------------------------------------

function escapeHtml(str) {
  if (str === null || str === undefined) return '';
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function errorHtml(err) {
  return `<div class="empty-state">Something went wrong: ${escapeHtml(err.message)}</div>`;
}

// ---------------------------------------------------------------------
// Boot
// ---------------------------------------------------------------------

loadMovies();
