/* ============================================================
   seat-map.js — Seat grid rendering, locking, 10s auto-refresh
   Used by seat-selection.html
   ============================================================ */

const REFRESH_INTERVAL = 10000;   // 10 seconds
const LOCK_DURATION = 5 * 60;  // 5 minutes in seconds

let routeId = null;
let routeData = null;
let selectedSeat = null;   // { seatId, seatNumber }
let refreshTimer = null;
let lockTimers = {};     // seatId → remaining seconds

// ── Init ──────────────────────────────────────────────────────
async function init() {
    const params = new URLSearchParams(window.location.search);
    routeId = params.get('routeId');

    if (!routeId) {
        window.location.href = 'routes.html';
        return;
    }

    await loadRoute();
    await renderSeatMap();
    refreshTimer = setInterval(renderSeatMap, REFRESH_INTERVAL);
}

// ── Load route info ───────────────────────────────────────────
async function loadRoute() {
    try {
        const res = await fetch(`${API}/routes`, { credentials: 'include' });
        const all = await res.json();
        routeData = all.find(r => r.routeId == routeId);

        const strip = document.getElementById('routeStrip');
        if (routeData) {
            strip.innerHTML = `
        <span class="chip">🚌 ${routeData.busName}</span>
        <span class="sep">|</span>
        <strong>${routeData.source}</strong>
        <span style="color:var(--clr-primary)">→</span>
        <strong>${routeData.destination}</strong>
        <span class="sep">|</span>
        <span>${routeData.distanceKm} km</span>
        <span class="sep">|</span>
        <span style="color:var(--clr-primary);font-weight:700">₹${routeData.fare} / seat</span>`;

            document.getElementById('panelRoute').textContent =
                `${routeData.source} → ${routeData.destination}`;
            document.getElementById('panelBus').textContent = routeData.busName;
            document.getElementById('panelFare').textContent = `₹${routeData.fare}`;
        }
    } catch { }
}

// ── Render seat grid ──────────────────────────────────────────
async function renderSeatMap() {
    try {
        const res = await fetch(`${API}/seats?routeId=${routeId}`, { credentials: 'include' });
        const seats = await res.json();

        const available = seats.filter(s => s.status === 'AVAILABLE').length;
        document.getElementById('availCount').textContent = `${available} Available`;

        buildGrid(seats);
    } catch (err) {
        console.error('Seat map load error:', err);
    }
}

// ── Build the 5-column grid (2 + aisle + 2) ──────────────────
function buildGrid(seats) {
    const grid = document.getElementById('seatGrid');
    grid.innerHTML = '';

    // Column headers: A B | C D
    ['A', 'B', '', 'C', 'D'].forEach((lbl, i) => {
        const el = document.createElement('div');
        if (i === 2) {
            el.className = 'aisle';
            el.textContent = 'AISLE';
        } else {
            el.style.cssText = 'text-align:center;font-size:0.7rem;color:var(--clr-muted);font-weight:700;padding:4px 0';
            el.textContent = lbl;
        }
        grid.appendChild(el);
    });

    // Seats: 40 seats → 10 rows × 4 seats
    for (let row = 0; row < 10; row++) {
        const rowSeats = seats.slice(row * 4, row * 4 + 4);
        rowSeats.forEach((seat, col) => {
            // Insert aisle spacer after col 1 (index 1)
            if (col === 2) {
                const aisle = document.createElement('div');
                aisle.className = 'aisle';
                grid.appendChild(aisle);
            }
            grid.appendChild(createSeatEl(seat));
        });
        // If less than 4 seats in last row, fill with spacers
        if (rowSeats.length < 4) {
            const needed = 4 - rowSeats.length;
            for (let i = 0; i < needed; i++) {
                grid.appendChild(document.createElement('div'));
            }
        }
    }
}

function createSeatEl(seat) {
    const el = document.createElement('div');
    el.className = 'seat';
    el.id = `seat-${seat.seatId}`;
    el.dataset.seatId = seat.seatId;
    el.dataset.seatNumber = seat.seatNumber;
    el.dataset.status = seat.status;

    // Status-based class
    if (selectedSeat && selectedSeat.seatId === seat.seatId) {
        el.classList.add('selected');
    } else {
        el.classList.add(seat.status.toLowerCase());
    }

    // Label text
    el.innerHTML = `
    <span class="seat-num">${seat.seatNumber}</span>
    <span class="seat-label">${seat.status === 'BOOKED' ? '✗' : seat.status === 'LOCKED' ? '🔒' : '✓'}</span>`;

    // Click handler
    if (seat.status === 'AVAILABLE' || (selectedSeat && selectedSeat.seatId === seat.seatId)) {
        el.onclick = () => toggleSeat(seat);
    }

    return el;
}

// ── Toggle seat selection (lock/unlock) ───────────────────────
async function toggleSeat(seat) {
    if (!currentUser) {
        showToast('Please login to select a seat', 'error');
        setTimeout(() => window.location.href = `login.html?next=seat-selection.html?routeId=${routeId}`, 900);
        return;
    }

    if (selectedSeat && selectedSeat.seatId === seat.seatId) {
        // Deselect — unlock
        await unlockSeat(seat.seatId);
        selectedSeat = null;
        updatePanel();
        await renderSeatMap();
        return;
    }

    if (selectedSeat) {
        // Unlock previously selected seat first
        await unlockSeat(selectedSeat.seatId);
    }

    // Lock the new seat
    try {
        const form = new FormData();
        form.append('seatId', seat.seatId);
        const res = await fetch(`${API}/seats/lock`, { method: 'POST', body: form, credentials: 'include' });
        const data = await res.json();

        if (data.success) {
            selectedSeat = { seatId: seat.seatId, seatNumber: seat.seatNumber };
            showToast(`Seat ${seat.seatNumber} locked for 5 minutes`, 'success');
            startLockCountdown(seat.seatId);
        } else {
            showToast(data.message || 'Could not lock seat', 'error');
            selectedSeat = null;
        }
    } catch {
        showToast('Server error — try again', 'error');
        selectedSeat = null;
    }

    updatePanel();
    await renderSeatMap();
}

async function unlockSeat(seatId) {
    try {
        const res = await fetch(`${API}/seats/lock?seatId=${seatId}`,
            { method: 'DELETE', credentials: 'include' });
        await res.json();
    } catch { }
}

// ── Lock countdown ────────────────────────────────────────────
function startLockCountdown(seatId) {
    if (lockTimers[seatId]) clearInterval(lockTimers[seatId]);
    let seconds = LOCK_DURATION;

    lockTimers[seatId] = setInterval(() => {
        seconds--;
        const el = document.getElementById(`seat-${seatId}`);
        // Timer badge in panel
        const timerEl = document.getElementById('lockTimer');
        if (timerEl) {
            const m = Math.floor(seconds / 60);
            const s = String(seconds % 60).padStart(2, '0');
            timerEl.textContent = `⏳ Lock expires in ${m}:${s}`;
        }
        if (seconds <= 0) {
            clearInterval(lockTimers[seatId]);
            selectedSeat = null;
            updatePanel();
            renderSeatMap();
            showToast('Seat lock expired — please re-select', 'error');
        }
    }, 1000);
}

// ── Panel update ──────────────────────────────────────────────
function updatePanel() {
    const listEl = document.getElementById('selectedSeatsList');
    const bookBtn = document.getElementById('bookBtn');
    const totalEl = document.getElementById('totalFare');

    if (!selectedSeat) {
        listEl.innerHTML = '<div class="no-seat-msg">Click a seat to select it</div>';
        if (bookBtn) bookBtn.disabled = true;
        if (totalEl) totalEl.textContent = '₹0';
        return;
    }

    const fare = routeData ? routeData.fare : 0;
    listEl.innerHTML = `
    <div id="lockTimer" class="lock-timer">⏳ Lock expires in 5:00</div>
    <div class="selected-seat-tag">
      Seat ${selectedSeat.seatNumber}
      <button class="remove-seat" onclick="removeSeat()">✕</button>
    </div>`;

    if (totalEl) totalEl.textContent = `₹${fare}`;
    if (bookBtn) bookBtn.disabled = !currentUser;
}

function removeSeat() {
    if (selectedSeat) unlockSeat(selectedSeat.seatId);
    if (lockTimers[selectedSeat?.seatId]) clearInterval(lockTimers[selectedSeat.seatId]);
    selectedSeat = null;
    updatePanel();
    renderSeatMap();
}

// ── Proceed to booking ────────────────────────────────────────
let isProceedingToBook = false;

function proceedToBook() {
    if (!currentUser) { showToast('Login required', 'error'); return; }
    if (!selectedSeat) { showToast('Please select a seat first', 'error'); return; }

    const name = document.getElementById('passengerName').value.trim();
    if (!name) { showToast('Please enter passenger name', 'error'); return; }

    isProceedingToBook = true;

    const params = new URLSearchParams({
        routeId: routeId,
        seatId: selectedSeat.seatId,
        seatNumber: selectedSeat.seatNumber,
        passengerName: name,
        fare: routeData?.fare || 0
    });
    window.location.href = `booking-confirmation.html?${params.toString()}`;
}

document.addEventListener('DOMContentLoaded', init);
window.addEventListener('beforeunload', () => {
    if (selectedSeat && !isProceedingToBook) unlockSeat(selectedSeat.seatId);
    clearInterval(refreshTimer);
});
