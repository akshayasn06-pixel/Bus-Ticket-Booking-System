/* ============================================================
   dashboard.js — Load analytics data and render charts
   Used by admin-dashboard.html
   ============================================================ */

async function loadDashboard() {
    try {
        const res = await fetch(`${API}/analytics`, { credentials: 'include' });
        if (res.status === 401) { window.location.href = 'login.html'; return; }
        const data = await res.json();

        renderStats(data.stats || {});
        renderRouteChart(data.routes || []);
        renderPeakChart(data.peakDays || []);
        renderOccupancy(data.occupancy || []);

        document.getElementById('dashRefresh').textContent =
            `Last updated: ${new Date().toLocaleTimeString('en-IN')}`;
    } catch (err) {
        console.error('Dashboard error:', err);
        document.getElementById('dashRefresh').textContent = 'Failed to load data.';
    }
}

// ── Stats boxes ───────────────────────────────────────────────
function renderStats(stats) {
    const set = (id, val) => {
        const el = document.getElementById(id);
        if (el) el.textContent = val ?? '—';
    };
    set('statUsers', stats.total_users ?? '—');
    set('statConfirmed', stats.confirmed_bookings ?? '—');
    set('statCancelled', stats.cancelled_bookings ?? '—');
    const rev = stats.total_revenue != null
        ? `₹${Number(stats.total_revenue).toLocaleString('en-IN')}`
        : '—';
    set('statRevenue', rev);
}

// ── Route demand bar chart ────────────────────────────────────
function renderRouteChart(routes) {
    const ctx = document.getElementById('routeChart')?.getContext('2d');
    if (!ctx || !routes.length) return;

    const labels = routes.map(r => `${r.source}→${r.destination}`);
    const data = routes.map(r => r.confirmed_bookings || 0);

    new Chart(ctx, {
        type: 'bar',
        data: {
            labels,
            datasets: [{
                label: 'Confirmed Bookings',
                data,
                backgroundColor: 'rgba(249,115,22,0.7)',
                borderColor: '#f97316',
                borderWidth: 1,
                borderRadius: 6
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: true,
            plugins: {
                legend: { labels: { color: '#8b949e' } }
            },
            scales: {
                x: { ticks: { color: '#8b949e' }, grid: { color: '#30363d' } },
                y: { ticks: { color: '#8b949e', stepSize: 1 }, grid: { color: '#30363d' }, beginAtZero: true }
            }
        }
    });
}

// ── Peak days line chart ──────────────────────────────────────
function renderPeakChart(peakDays) {
    const ctx = document.getElementById('peakChart')?.getContext('2d');
    if (!ctx) return;

    if (!peakDays.length) {
        ctx.canvas.parentElement.innerHTML +=
            `<div class="empty" style="padding:20px">
         <div class="empty-icon" style="font-size:1.8rem">📅</div>
         <p>No booking data yet</p>
       </div>`;
        return;
    }

    const labels = peakDays.map(d => d.booking_day);
    const data = peakDays.map(d => d.total_bookings);

    new Chart(ctx, {
        type: 'line',
        data: {
            labels,
            datasets: [{
                label: 'Daily Bookings',
                data,
                borderColor: '#f97316',
                backgroundColor: 'rgba(249,115,22,0.1)',
                tension: 0.4,
                fill: true,
                pointRadius: 4,
                pointBackgroundColor: '#f97316'
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: true,
            plugins: {
                legend: { labels: { color: '#8b949e' } }
            },
            scales: {
                x: { ticks: { color: '#8b949e', maxTicksLimit: 10 }, grid: { color: '#30363d' } },
                y: { ticks: { color: '#8b949e', stepSize: 1 }, grid: { color: '#30363d' }, beginAtZero: true }
            }
        }
    });
}

// ── Seat occupancy bars ───────────────────────────────────────
function renderOccupancy(occupancy) {
    const container = document.getElementById('occupancyBars');
    if (!container) return;

    if (!occupancy.length) {
        container.innerHTML = `<div class="empty" style="padding:20px">
      <div class="empty-icon" style="font-size:1.8rem">💺</div>
      <p>No occupancy data yet</p></div>`;
        return;
    }

    container.innerHTML = occupancy.map(o => `
    <div class="occupancy-item">
      <div class="occupancy-header">
        <span>${o.source} → ${o.destination} <span style="color:var(--clr-muted);font-size:0.8rem">(${o.bus_name})</span></span>
        <span style="font-weight:700;color:${getOccupancyColor(o.occupancy_pct)}">
          ${o.booked_seats}/${o.total_seats} (${o.occupancy_pct}%)
        </span>
      </div>
      <div class="occupancy-bar-bg">
        <div class="occupancy-bar" style="width:${o.occupancy_pct}%;background:${getOccupancyGradient(o.occupancy_pct)}"></div>
      </div>
    </div>`).join('');
}

function getOccupancyColor(pct) {
    if (pct >= 80) return 'var(--clr-danger)';
    if (pct >= 50) return 'var(--clr-warning)';
    return 'var(--clr-success)';
}

function getOccupancyGradient(pct) {
    if (pct >= 80) return 'linear-gradient(90deg,#ef4444,#dc2626)';
    if (pct >= 50) return 'linear-gradient(90deg,#f59e0b,#d97706)';
    return 'linear-gradient(90deg,#22c55e,#16a34a)';
}

document.addEventListener('DOMContentLoaded', () => {
    setTimeout(loadDashboard, 400);
});
