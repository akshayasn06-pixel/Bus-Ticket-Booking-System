/* ============================================================
   booking.js — Confirm booking on booking-confirmation.html
   ============================================================ */

async function confirmBookingPage() {
    const params = new URLSearchParams(window.location.search);
    const routeId = params.get('routeId');
    const seatId = params.get('seatId');
    const seatNumber = params.get('seatNumber');
    const passengerName = params.get('passengerName');
    const fare = params.get('fare');

    const loadingDiv = document.getElementById('loadingDiv');
    const confirmCard = document.getElementById('confirmationCard');
    const errorCard = document.getElementById('errorCard');

    if (!routeId || !seatId || !passengerName) {
        loadingDiv.style.display = 'none';
        errorCard.style.display = 'block';
        document.getElementById('errorMsg').textContent = 'Missing booking parameters.';
        return;
    }

    try {
        const form = new FormData();
        form.append('routeId', routeId);
        form.append('seatId', seatId);
        form.append('passengerName', passengerName);

        const res = await fetch(`${API}/bookings`, { method: 'POST', body: form, credentials: 'include' });
        const data = await res.json();

        loadingDiv.style.display = 'none';

        if (res.ok && data.success) {
            confirmCard.style.display = 'block';
            document.getElementById('cfmId').textContent = `#${data.bookingId}`;
            document.getElementById('cfmPassenger').textContent = passengerName;
            document.getElementById('cfmRoute').textContent =
                (data.source && data.destination) ? `${data.source} → ${data.destination}` : '—';
            document.getElementById('cfmBus').textContent = data.busName || '—';
            document.getElementById('cfmSeat').textContent = `Seat ${seatNumber}`;
            document.getElementById('cfmFare').textContent = `₹${fare || data.fare || '—'}`;
            showToast('Booking confirmed! 🎉', 'success');
        } else {
            errorCard.style.display = 'block';
            document.getElementById('errorMsg').textContent =
                data.message || data.error || 'Booking failed.';
        }
    } catch (err) {
        loadingDiv.style.display = 'none';
        errorCard.style.display = 'block';
        document.getElementById('errorMsg').textContent = 'Could not connect to server.';
    }
}

document.addEventListener('DOMContentLoaded', () => {
    // Require login
    setTimeout(() => {
        if (!currentUser) {
            window.location.href = 'login.html';
        } else {
            confirmBookingPage();
        }
    }, 400);   // wait for initAuth to resolve
});
