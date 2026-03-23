/* ============================================================
   auth.js — Session management, login/logout, toast helpers
   Shared across all pages.
   ============================================================ */

const API = window.location.pathname.substring(0, window.location.pathname.indexOf('/', 1)) + '/api';

// ── Session state ────────────────────────────────────────────
let currentUser = null;

/**
 * Check session on every page load.
 * Updates navbar to show user info if logged in.
 */
async function initAuth() {
  try {
    const res = await fetch(`${API}/auth/me`, { credentials: 'include' });
    if (res.ok) {
      currentUser = await res.json();
      updateNavbar(currentUser);
    } else {
      updateNavbar(null);
    }
  } catch {
    updateNavbar(null);
  }
}

function updateNavbar(user) {
  const authArea  = document.getElementById('nav-auth-area');
  const userArea  = document.getElementById('nav-user-area');
  const usernameEl = document.getElementById('nav-username');
  const myBookings = document.getElementById('myBookingsLink');
  const adminLink  = document.getElementById('adminLink');

  if (user) {
    if (authArea) authArea.style.display = 'none';
    if (userArea) userArea.style.display = 'flex';
    if (usernameEl) usernameEl.textContent = `👤 ${user.username}`;
    if (myBookings) myBookings.style.display = '';
    if (adminLink && user.role === 'ADMIN') adminLink.style.display = '';
  } else {
    if (authArea) authArea.style.display = '';
    if (userArea) userArea.style.display = 'none';
    if (myBookings) myBookings.style.display = 'none';
    if (adminLink) adminLink.style.display = 'none';
  }
}

async function logout() {
  try {
    await fetch(`${API}/auth/logout`, { method: 'POST', credentials: 'include' });
  } finally {
    currentUser = null;
    updateNavbar(null);
    window.location.href = 'index.html';
  }
}

function requireLogin(redirectPath = 'login.html') {
  if (!currentUser) {
    showToast('Please login to continue', 'error');
    setTimeout(() => window.location.href = redirectPath, 800);
    return false;
  }
  return true;
}

// ── Toast notifications ──────────────────────────────────────
function showToast(message, type = 'info') {
  const container = document.getElementById('toastContainer');
  if (!container) return;

  const icons = { success: '✅', error: '❌', info: 'ℹ️' };
  const toast = document.createElement('div');
  toast.className = `toast toast-${type}`;
  toast.innerHTML = `<span>${icons[type] || 'ℹ️'}</span>${message}`;
  container.appendChild(toast);

  setTimeout(() => toast.remove(), 4000);
}

// ── Kick off auth on every page ───────────────────────────────
document.addEventListener('DOMContentLoaded', initAuth);
