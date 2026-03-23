/* ============================================================
   my-bookings.js — Load and render user's bookings
   Used by my-bookings.html
   ============================================================ */

let allBookings = [];
let pendingCancelId = null;

async function loadMyBookings() {
    if (!currentUser) {
        window.location.href = 'login.html';
        return;
    }

    try {
        const res = await fetch(`${API}/bookings/my`, { credentials: 'include' });
        if (res.status === 401) { window.location.href = 'login.html'; return; }
        allBookings = await res.json();
        renderBookings(allBookings);
    } catch {
        document.getElementById('bookingsList').innerHTML =
            `<div class="empty"><div class="empty-icon">😕</div>
       <h3>Could not load bookings</h3><p>Please try again later.</p></div>`;
    }
}

function renderBookings(bookings) {
    const countEl = document.getElementById('bookingCount');
    const listEl = document.getElementById('bookingsList');

    countEl.textContent = `${bookings.length} booking${bookings.length !== 1 ? 's' : ''}`;

    if (!bookings.length) {
        listEl.innerHTML = `
      <div class="empty">
        <div class="empty-icon">🎫</div>
        <h3>No Bookings Yet</h3>
        <p>Book your first ticket and it will appear here.</p>
        <a href="routes.html" class="btn btn-primary" style="margin-top:16px">Browse Routes</a>
      </div>`;
        return;
    }

    listEl.innerHTML = `
    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th>Booking ID</th>
            <th>Route</th>
            <th>Bus</th>
            <th>Passenger</th>
            <th>Fare</th>
            <th>Date</th>
            <th>Status</th>
            <th>Action</th>
          </tr>
        </thead>
        <tbody>
          ${bookings.map(b => `
          <tr>
            <td><strong>#${b.bookingId}</strong></td>
            <td>${b.source || '—'} → ${b.destination || '—'}</td>
            <td>${b.busName || '—'}</td>
            <td>${b.passengerName}</td>
            <td style="color:var(--clr-primary);font-weight:700">₹${b.fare || '—'}</td>
            <td style="font-size:0.82rem;color:var(--clr-muted)">${formatDate(b.bookingDate)}</td>
            <td><span class="badge ${b.status === 'CONFIRMED' ? 'badge-success' : 'badge-danger'}">${b.status}</span></td>
            <td>
              ${b.status === 'CONFIRMED'
            ? `<button class="btn btn-danger btn-sm" onclick="openCancelModal(${b.bookingId})">Cancel</button>`
            : '<span style="color:var(--clr-muted);font-size:0.8rem">—</span>'}
            </td>
          </tr>`).join('')}
        </tbody>
      </table>
    </div>`;
}

function filterBookings(status, btn) {
    document.querySelectorAll('.filter-btn').forEach(b => b.classList.remove('active'));
    btn.classList.add('active');
    const filtered = status === 'all'
        ? allBookings
        : allBookings.filter(b => b.status === status);
    renderBookings(filtered);
}

function formatDate(dateStr) {
    if (!dateStr) return '—';
    try { return new Date(dateStr).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' }); }
    catch { return dateStr; }
}

// ── Cancel modal ──────────────────────────────────────────────
function openCancelModal(bookingId) {
    pendingCancelId = bookingId;
    document.getElementById('cancelBookingId').textContent = `#${bookingId}`;
    document.getElementById('cancelModal').style.display = 'flex';
}

function closeCancelModal(event) {
    const modal = document.getElementById('cancelModal');
    if (event.target === modal) modal.style.display = 'none';
}

async function confirmCancel() {
    if (!pendingCancelId) return;
    const btn = document.getElementById('confirmCancelBtn');
    btn.disabled = true;
    btn.textContent = 'Cancelling…';

    try {
        const form = new FormData();
        form.append('bookingId', pendingCancelId);
        const res = await fetch(`${API}/bookings/cancel`,
            { method: 'POST', body: form, credentials: 'include' });
        const data = await res.json();

        if (data.success) {
            showToast(`Booking #${pendingCancelId} cancelled`, 'success');
            document.getElementById('cancelModal').style.display = 'none';
            allBookings = allBookings.map(b =>
                b.bookingId === pendingCancelId ? { ...b, status: 'CANCELLED' } : b);
            renderBookings(allBookings);
        } else {
            showToast(data.message || 'Could not cancel', 'error');
        }
    } catch {
        showToast('Server error — try again', 'error');
    }

    btn.disabled = false;
    btn.textContent = 'Yes, Cancel';
    pendingCancelId = null;
}

document.addEventListener('DOMContentLoaded', () => {
    // Wait for auth init
    setTimeout(loadMyBookings, 400);
});
