/* ============================================================
   routes.js — Load and render route list, search filtering
   Used by routes.html
   ============================================================ */

let allRoutes = [];

async function loadRoutes() {
    const params = new URLSearchParams(window.location.search);
    const src = params.get('source') || '';
    const dst = params.get('destination') || '';

    // Pre-fill search inputs
    if (src) document.getElementById('src').value = src;
    if (dst) document.getElementById('dst').value = dst;

    try {
        let url = `${API}/routes`;
        if (src || dst) {
            url = `${API}/routes/search?` + new URLSearchParams({ source: src, destination: dst });
        }
        const res = await fetch(url, { credentials: 'include' });
        allRoutes = await res.json();
        renderRoutes(allRoutes, src, dst);
    } catch (err) {
        document.getElementById('routesList').innerHTML =
            `<div class="empty"><div class="empty-icon">😕</div>
       <h3>Could not load routes</h3>
       <p>Ensure the server is running.</p></div>`;
        document.getElementById('resultsCount').textContent = '';
    }
}

function renderRoutes(routes, src = '', dst = '') {
    const container = document.getElementById('routesList');
    const title = document.getElementById('resultsTitle');
    const count = document.getElementById('resultsCount');

    if (src || dst) {
        title.textContent = `${src || 'Any'} → ${dst || 'Any'}`;
    } else {
        title.textContent = 'All Bus Routes';
    }

    if (!routes.length) {
        count.textContent = 'No routes found.';
        container.innerHTML = `
      <div class="empty">
        <div class="empty-icon">🔍</div>
        <h3>No Routes Found</h3>
        <p>Try a different source or destination.</p>
        <button class="btn btn-outline" onclick="clearSearch()" style="margin-top:16px">Clear Search</button>
      </div>`;
        return;
    }

    count.textContent = `${routes.length} route${routes.length !== 1 ? 's' : ''} found`;
    container.innerHTML = routes.map(r => `
    <div class="card" style="margin-bottom:16px">
      <div style="display:grid;grid-template-columns:1fr 1fr 1fr auto;gap:16px;align-items:center;flex-wrap:wrap">
        <!-- Route -->
        <div>
          <div style="font-size:0.75rem;color:var(--clr-muted);text-transform:uppercase;letter-spacing:0.05em">Route</div>
          <div style="font-size:1.1rem;font-weight:700;margin-top:2px">
            ${r.source} <span style="color:var(--clr-primary)">→</span> ${r.destination}
          </div>
          <div style="font-size:0.82rem;color:var(--clr-muted);margin-top:4px">🚌 ${r.busName}</div>
        </div>
        <!-- Distance -->
        <div>
          <div style="font-size:0.75rem;color:var(--clr-muted);text-transform:uppercase;letter-spacing:0.05em">Distance</div>
          <div style="font-weight:600;margin-top:2px">${r.distanceKm} km</div>
        </div>
        <!-- Fare -->
        <div>
          <div style="font-size:0.75rem;color:var(--clr-muted);text-transform:uppercase;letter-spacing:0.05em">Fare</div>
          <div style="font-size:1.25rem;font-weight:800;color:var(--clr-primary);margin-top:2px">₹${r.fare}</div>
        </div>
        <!-- Action -->
        <div>
          <a href="seat-selection.html?routeId=${r.routeId}"
             class="btn btn-primary">
            Select Seat →
          </a>
        </div>
      </div>
    </div>`).join('');
}

function search(event) {
    event.preventDefault();
    const src = document.getElementById('src').value.trim();
    const dst = document.getElementById('dst').value.trim();
    const p = new URLSearchParams();
    if (src) p.set('source', src);
    if (dst) p.set('destination', dst);
    window.history.replaceState({}, '', `?${p.toString()}`);
    loadRoutes();
}

function clearSearch() {
    document.getElementById('src').value = '';
    document.getElementById('dst').value = '';
    window.history.replaceState({}, '', window.location.pathname);
    loadRoutes();
}

document.addEventListener('DOMContentLoaded', loadRoutes);
