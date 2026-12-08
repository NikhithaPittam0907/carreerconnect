/* Zero-dependency responsive SVG charts for CareerConnect dashboards */

function renderBarChart(containerId, items, emptyMessage = 'No data available yet') {
  const el = document.getElementById(containerId);
  if (!el) return;
  if (!items || items.length === 0 || items.every(i => (i.value || 0) === 0)) {
    el.innerHTML = `<div class="empty-state" style="padding:28px 16px"><p style="margin:0">${esc(emptyMessage)}</p></div>`;
    return;
  }

  const max = Math.max(...items.map(i => i.value || 0), 1);
  const colors = ['#2563eb', '#0284c7', '#7c3aed', '#059669', '#d97706', '#dc2626'];

  el.innerHTML = `
    <div style="display:flex;flex-direction:column;gap:12px">
      ${items.map((item, idx) => {
        const pct = Math.round(((item.value || 0) / max) * 100);
        const color = item.color || colors[idx % colors.length];
        return `
          <div>
            <div style="display:flex;justify-content:space-between;font-size:13px;margin-bottom:4px">
              <span style="font-weight:600;color:var(--ink-2)">${esc(item.label)}</span>
              <span style="font-weight:700;color:var(--ink)">${item.value || 0}</span>
            </div>
            <div style="height:10px;background:#f1f5f9;border-radius:999px;overflow:hidden">
              <div style="height:100%;width:${pct}%;background:${color};border-radius:999px;transition:width .4s ease"></div>
            </div>
          </div>
        `;
      }).join('')}
    </div>
  `;
}

function renderDonutChart(containerId, items, emptyMessage = 'No data available yet') {
  const el = document.getElementById(containerId);
  if (!el) return;
  const total = (items || []).reduce((acc, i) => acc + (i.value || 0), 0);
  if (total === 0) {
    el.innerHTML = `<div class="empty-state" style="padding:28px 16px"><p style="margin:0">${esc(emptyMessage)}</p></div>`;
    return;
  }

  const colors = ['#2563eb', '#d97706', '#7c3aed', '#0284c7', '#059669', '#dc2626'];
  const radius = 56;
  const circumference = 2 * Math.PI * radius;
  let offset = 0;

  const segments = items.filter(i => i.value > 0).map((item, idx) => {
    const frac = item.value / total;
    const dash = frac * circumference;
    const color = item.color || colors[idx % colors.length];
    const seg = `<circle cx="75" cy="75" r="${radius}" fill="transparent" stroke="${color}" stroke-width="20" stroke-dasharray="${dash} ${circumference - dash}" stroke-dashoffset="${-offset}" transform="rotate(-90 75 75)"><title>${esc(item.label)}: ${item.value}</title></circle>`;
    offset += dash;
    return { ...item, color, seg };
  });

  el.innerHTML = `
    <div style="display:flex;align-items:center;gap:24px;flex-wrap:wrap">
      <svg width="150" height="150" viewBox="0 0 150 150" style="flex-shrink:0">
        <circle cx="75" cy="75" r="${radius}" fill="transparent" stroke="#f1f5f9" stroke-width="20"></circle>
        ${segments.map(s => s.seg).join('')}
        <text x="75" y="72" text-anchor="middle" font-size="22" font-weight="800" fill="#0f172a">${total}</text>
        <text x="75" y="90" text-anchor="middle" font-size="11" font-weight="600" fill="#64748b">Total</text>
      </svg>
      <div style="display:grid;gap:8px;flex:1;min-width:160px">
        ${segments.map(s => `
          <div style="display:flex;align-items:center;justify-content:space-between;font-size:13px">
            <span style="display:inline-flex;align-items:center;gap:8px;color:var(--ink-2)">
              <span style="width:10px;height:10px;border-radius:3px;background:${s.color}"></span>
              ${esc(s.label)}
            </span>
            <strong>${s.value}</strong>
          </div>
        `).join('')}
      </div>
    </div>
  `;
}
