/* Shared API, Auth, Navbar, Modal, and Toast Utilities for CareerConnect */

const API_BASE = '/api';

function getCookie(name) {
  const match = document.cookie.match(new RegExp('(^|;\\s*)' + name + '=([^;]*)'));
  return match ? decodeURIComponent(match[2]) : null;
}

async function ensureCsrfToken() {
  let token = getCookie('XSRF-TOKEN');
  if (!token) {
    await fetch(API_BASE + '/auth/csrf', { credentials: 'same-origin' });
    token = getCookie('XSRF-TOKEN');
  }
  return token;
}

async function apiFetch(path, options = {}) {
  const method = (options.method || 'GET').toUpperCase();
  const headers = { ...(options.headers || {}) };
  const isFormData = options.body instanceof FormData;

  if (!isFormData && !headers['Content-Type'] && method !== 'GET') {
    headers['Content-Type'] = 'application/json';
  }

  if (['POST', 'PUT', 'PATCH', 'DELETE'].includes(method)) {
    const csrf = await ensureCsrfToken();
    if (csrf) {
      headers['X-XSRF-TOKEN'] = csrf;
    }
  }

  const res = await fetch(API_BASE + path, {
    credentials: 'same-origin',
    ...options,
    method,
    headers
  });

  const text = await res.text();
  let data = null;
  if (text) {
    try { data = JSON.parse(text); } catch { data = { message: text }; }
  }

  if (!res.ok) {
    const msg = (data && (data.error || data.message)) || `Request failed (${res.status})`;
    const err = new Error(msg);
    err.status = res.status;
    err.data = data;
    throw err;
  }
  return data;
}

function esc(value) {
  return String(value ?? '').replace(/[&<>"']/g, ch => ({
    '&': '&amp;',
    '<': '&lt;',
    '>': '&gt;',
    '"': '&quot;',
    "'": '&#39;'
  }[ch]));
}

function formatDate(iso) {
  if (!iso) return 'N/A';
  const d = new Date(iso);
  return isNaN(d.getTime()) ? iso : d.toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' });
}

function formatDateTime(iso) {
  if (!iso) return 'N/A';
  const d = new Date(iso);
  return isNaN(d.getTime()) ? iso : d.toLocaleString('en-IN', { day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });
}

function formatBytes(bytes) {
  if (!bytes) return '0 B';
  if (bytes < 1024) return bytes + ' B';
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
  return (bytes / (1024 * 1024)).toFixed(2) + ' MB';
}

function statusPillClass(status) {
  switch (status) {
    case 'OPEN':
    case 'SELECTED':
    case 'COMPLETED':
      return 'pill-green';
    case 'SHORTLISTED':
    case 'INTERVIEW_SCHEDULED':
    case 'SCHEDULED':
      return 'pill-blue';
    case 'UNDER_REVIEW':
    case 'PENDING_APPROVAL':
    case 'RESCHEDULED':
      return 'pill-amber';
    case 'REJECTED':
    case 'CLOSED':
    case 'CANCELLED':
      return 'pill-red';
    default:
      return 'pill-slate';
  }
}

function dashboardUrlForRole(role) {
  if (role === 'STUDENT') return '/student-dashboard.html';
  if (role === 'RECRUITER') return '/recruiter-dashboard.html';
  if (role === 'ADMIN') return '/admin-dashboard.html';
  return '/index.html';
}

function showToast(message, type = 'info') {
  let container = document.getElementById('toastContainer');
  if (!container) {
    container = document.createElement('div');
    container.id = 'toastContainer';
    container.className = 'toast-container';
    document.body.appendChild(container);
  }
  const toast = document.createElement('div');
  toast.className = `toast ${type}`;
  toast.innerHTML = `<span>${esc(message)}</span><button style="background:none;border:none;color:#fff;cursor:pointer;font-size:16px" aria-label="Close">&times;</button>`;
  toast.querySelector('button').onclick = () => toast.remove();
  container.appendChild(toast);
  setTimeout(() => toast.remove(), 4200);
}

function confirmAction(title, message, confirmLabel = 'Confirm', danger = false) {
  return new Promise(resolve => {
    const backdrop = document.createElement('div');
    backdrop.className = 'modal-backdrop';
    backdrop.innerHTML = `
      <div class="modal-box" style="max-width:440px">
        <div class="modal-header">
          <h3>${esc(title)}</h3>
          <button class="btn btn-ghost btn-sm" id="dlgClose">&times;</button>
        </div>
        <p style="color:var(--ink-2);margin:0 0 22px">${esc(message)}</p>
        <div style="display:flex;justify-content:flex-end;gap:10px">
          <button class="btn btn-secondary" id="dlgCancel">Cancel</button>
          <button class="btn ${danger ? 'btn-danger' : 'btn-primary'}" id="dlgOk">${esc(confirmLabel)}</button>
        </div>
      </div>
    `;
    document.body.appendChild(backdrop);
    const done = val => { backdrop.remove(); resolve(val); };
    backdrop.querySelector('#dlgClose').onclick = () => done(false);
    backdrop.querySelector('#dlgCancel').onclick = () => done(false);
    backdrop.querySelector('#dlgOk').onclick = () => done(true);
  });
}

async function getCurrentUser() {
  try {
    return await apiFetch('/auth/me');
  } catch {
    return null;
  }
}

async function requireRole(allowedRoles) {
  const user = await getCurrentUser();
  if (!user) {
    window.location.href = '/login.html';
    return null;
  }
  if (allowedRoles && !allowedRoles.includes(user.role)) {
    showToast('Redirecting to your role workspace...', 'info');
    window.location.href = dashboardUrlForRole(user.role);
    return null;
  }
  return user;
}

async function renderLayout(activeNav = '') {
  const user = await getCurrentUser();
  let unreadCount = 0;
  if (user) {
    try {
      const res = await apiFetch('/notifications/unread-count');
      unreadCount = res.unreadCount || 0;
    } catch {}
  }

  const navHost = document.getElementById('navbar');
  if (navHost) {
    const dashHref = user ? dashboardUrlForRole(user.role) : '/login.html';
    let links = `<a class="nav-link ${activeNav === 'jobs' ? 'active' : ''}" href="/jobs.html">Explore Jobs</a>`;
    if (user) {
      links += `<a class="nav-link ${activeNav === 'dashboard' ? 'active' : ''}" href="${dashHref}">Dashboard</a>`;
      if (user.role === 'STUDENT') {
        links += `<a class="nav-link ${activeNav === 'applications' ? 'active' : ''}" href="/my-applications.html">Applications</a>`;
        links += `<a class="nav-link ${activeNav === 'interviews' ? 'active' : ''}" href="/interviews.html">Interviews</a>`;
        links += `<a class="nav-link ${activeNav === 'profile' ? 'active' : ''}" href="/profile.html">Profile</a>`;
      } else if (user.role === 'RECRUITER') {
        links += `<a class="nav-link ${activeNav === 'interviews' ? 'active' : ''}" href="/interviews.html">Interviews</a>`;
        links += `<a class="nav-link ${activeNav === 'profile' ? 'active' : ''}" href="/profile.html">Company Profile</a>`;
      }
      links += `<a class="nav-link ${activeNav === 'notifications' ? 'active' : ''}" href="/notifications.html">Notifications ${unreadCount > 0 ? `<span class="badge-count">${unreadCount}</span>` : ''}</a>`;
    }

    const actions = user
      ? `<span class="pill pill-blue">${esc(user.name)} · ${esc(user.role)}</span>
         <button class="btn btn-secondary btn-sm" id="navLogoutBtn">Logout</button>`
      : `<a class="btn btn-ghost btn-sm" href="/login.html">Login</a>
         <a class="btn btn-primary btn-sm" href="/register.html">Get Started</a>`;

    navHost.className = 'navbar';
    navHost.innerHTML = `
      <div class="nav-inner">
        <a class="brand" href="/index.html">
          <div class="brand-mark">CC</div>
          Career<span>Connect</span>
        </a>
        <div class="nav-links" id="navLinks">${links}</div>
        <div class="nav-actions">
          ${actions}
          <button class="nav-toggle" id="navToggle" aria-label="Menu">&#9776;</button>
        </div>
      </div>
    `;

    const toggle = document.getElementById('navToggle');
    if (toggle) {
      toggle.onclick = () => document.getElementById('navLinks').classList.toggle('open');
    }
    const logoutBtn = document.getElementById('navLogoutBtn');
    if (logoutBtn) {
      logoutBtn.onclick = async () => {
        try {
          await apiFetch('/auth/logout', { method: 'POST' });
          window.location.href = '/login.html';
        } catch (err) {
          showToast(err.message, 'error');
        }
      };
    }
  }

  const footerHost = document.getElementById('footer');
  if (footerHost) {
    footerHost.className = 'footer';
    footerHost.innerHTML = `CareerConnect &copy; ${new Date().getFullYear()} &middot; Java 21, Spring Boot &amp; MySQL Campus Recruitment Platform`;
  }

  return user;
}
