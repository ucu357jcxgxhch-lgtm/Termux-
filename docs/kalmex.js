// JARVIS ऑफ़िस: मालिक अपनी मेज़ पर है। बाईं तरफ़ मालिक का केबिन, दाईं तरफ़ "कागज़ कमरा"।
// 12 लोग (इंसान) अपनी-अपनी मेज़ पर। काम: कागज़ कमरे से कागज़ लेना → अपनी मेज़ पर काम → मालिक को रिपोर्ट।
// अपने-आप चलता है, कोई बटन नहीं। सिर्फ़ 2D कैनवस। फ़ंक्शन का नाम kalmexCanvas वही है।
// नीचे की पट्टी होम पर छिपी रहती है; दो बार जल्दी छूने पर 6 सेकंड के लिए दिखती है।

(function () {
  if (document.getElementById('kx-style')) return;
  const s = document.createElement('style');
  s.id = 'kx-style';
  s.textContent = 'body.kx-nobar:not(.kx-peek) #bar{display:none}' +
    'body.kx-nobar:not(.kx-peek) #toast{bottom:24px}';
  document.head.appendChild(s);
  let last = 0, timer = null;
  document.addEventListener('click', () => {
    if (!document.body.classList.contains('kx-nobar')) return;
    const n = Date.now();
    if (n - last < 400) {
      document.body.classList.add('kx-peek');
      clearTimeout(timer);
      timer = setTimeout(() => document.body.classList.remove('kx-peek'), 6000);
    }
    last = n;
  });
})();

function kalmexCanvas() {
  const wrap = h('div', {class: 'kalmex'});
  const c = h('canvas', {class: 'kalmexc'});
  wrap.append(c);
  const g = c.getContext('2d');
  const TAU = Math.PI * 2;
  const CYAN = [60, 225, 255], GOLD = [255, 200, 110], DARK = [10, 22, 36];
  const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
  const lerp = (a, b, k) => a + (b - a) * k;
  const rgba = (col, a) => 'rgba(' + (col[0] | 0) + ',' + (col[1] | 0) + ',' + (col[2] | 0) + ',' + clamp(a, 0, 1).toFixed(3) + ')';
  const rgbOf = s => { const n = parseInt(s.slice(1), 16); return [(n >> 16) & 255, (n >> 8) & 255, n & 255]; };
  const TXT = {
    assign: 'मालिक काम बाँट रहा है',
    work: 'सब अपनी मेज़ पर काम कर रहे हैं',
    report: 'सब मालिक को रिपोर्ट दे रहे हैं',
    done: 'सब काम पूरा ✓'
  };
  const NEXT = {assign: 'work', work: 'report', report: 'done', done: 'assign'};
  const PH = {assign: 6.4, work: 6, report: 6.4, done: 2};
  const WALK = 1.1, HOLD = 0.35;
  const SKIN = ['#f1c7a0', '#d9a57a', '#b97a52', '#8d5a3b', '#f5d6b8'];
  const HAIR = ['#1a1410', '#2b1d12', '#3a2a1c', '#111111', '#4a3426'];
  const AG = [
    {name: 'आवाज़', col: '#3aa8ff', task: 'आवाज़ सुन रहा'},
    {name: 'कोडिंग', col: '#2fd8ff', task: 'कोड लिख रहा'},
    {name: 'सुरक्षा', col: '#ff4a4a', task: 'जाँच कर रहा'},
    {name: 'कैमरा', col: '#a46bff', task: 'फ़ोटो देख रहा'},
    {name: 'मीडिया', col: '#ffc83c', task: 'मीडिया खोज रहा'},
    {name: 'खोज', col: '#3a8cff', task: 'खोज रहा हूँ'},
    {name: 'फ़ोन', col: '#2be06a', task: 'संदेश देख रहा'},
    {name: 'ऑटो', col: '#ff8a2b', task: 'काम सेट कर रहा'},
    {name: 'सिस्टम', col: '#9b7bff', task: 'सिस्टम जाँच'},
    {name: 'इंटरनेट', col: '#3aa8ff', task: 'वेब देख रहा'},
    {name: 'आँकड़े', col: '#2be06a', task: 'आँकड़े जोड़ रहा'},
    {name: 'टास्क', col: '#ffc83c', task: 'सूची बना रहा'}
  ];

  let W = 0, H = 0, dpr = 1, phase = 'assign', ps = performance.now() / 1000;
  let dateTxt = '';
  try { dateTxt = new Date().toLocaleDateString('hi-IN', {weekday: 'long', day: 'numeric', month: 'long', year: 'numeric'}); } catch (e) {}

  function fit() {
    dpr = Math.min(window.devicePixelRatio || 1, 2);
    W = wrap.clientWidth || window.innerWidth;
    H = wrap.clientHeight || window.innerHeight;
    c.width = Math.round(W * dpr);
    c.height = Math.round(H * dpr);
    g.setTransform(dpr, 0, 0, dpr, 0, 0);
  }
  function homeActive() {
    const b = document.querySelector('#bar [data-tab="home"]');
    return !b || b.classList.contains('on');
  }
  function text(str, x, y, size, color, weight, align, sp) {
    g.font = (weight || 600) + ' ' + size + 'px system-ui,"Noto Sans Devanagari",Roboto,sans-serif';
    g.textAlign = align || 'center';
    g.textBaseline = 'middle';
    g.fillStyle = color;
    try { g.letterSpacing = (sp || 0) + 'px'; } catch (e) {}
    g.fillText(str, x, y);
    try { g.letterSpacing = '0px'; } catch (e) {}
  }
  function rrect(x, y, w, hh, r) {
    g.beginPath();
    g.moveTo(x + r, y); g.arcTo(x + w, y, x + w, y + hh, r); g.arcTo(x + w, y + hh, x, y + hh, r);
    g.arcTo(x, y + hh, x, y, r); g.arcTo(x, y, x + w, y, r); g.closePath();
  }

  function chair(x, y, s) {
    g.fillStyle = '#243041';
    rrect(x - 18 * s, y - 2 * s, 36 * s, 12 * s, 5 * s); g.fill();
    rrect(x - 15 * s, y - 52 * s, 30 * s, 50 * s, 9 * s); g.fill();
    g.strokeStyle = rgba(CYAN, 0.2); g.lineWidth = 1; g.stroke();
  }
  function desk(x, y, w, s) {
    g.fillStyle = '#0c1826';
    g.fillRect(x - w * 0.36, y + 9 * s, 4 * s, 22 * s); g.fillRect(x + w * 0.36 - 4 * s, y + 9 * s, 4 * s, 22 * s);
    g.fillStyle = '#16283b';
    rrect(x - w / 2, y, w, 9 * s, 3 * s); g.fill();
    g.strokeStyle = rgba(CYAN, 0.55); g.lineWidth = 1; g.stroke();
  }
  function monitor(x, y, w, hh, col, prog, tt, active) {
    g.fillStyle = '#0b1420'; rrect(x - 2, y - 2, w + 4, hh + 4, 4); g.fill();
    const gr = g.createLinearGradient(0, y, 0, y + hh);
    gr.addColorStop(0, rgba(col, 0.42)); gr.addColorStop(1, rgba(DARK, 1));
    g.fillStyle = gr; g.fillRect(x, y, w, hh);
    for (let i = 0; i < 4; i++) {
      const k = active ? 0.35 + 0.55 * (0.5 + 0.5 * Math.sin(tt * (1.6 + i * 0.5) + i * 1.3)) : 0.5;
      g.fillStyle = rgba(col, active ? 0.6 : 0.25);
      g.fillRect(x + 4, y + 4 + i * 5, (w - 8) * k, 2);
    }
    g.fillStyle = rgba(col, 0.2); g.fillRect(x + 4, y + hh - 6, w - 8, 2);
    g.fillStyle = rgba(col, 1); g.fillRect(x + 4, y + hh - 6, (w - 8) * clamp(prog, 0, 1), 2);
  }
  function paperStack(x, y, n) {
    for (let i = 0; i < n; i++) { g.fillStyle = i % 2 ? '#e9eef5' : '#f7f9fc'; g.fillRect(x, y - i * 2, 12, 2); }
  }
  function plant(x, y, s) {
    g.fillStyle = '#5a3a24'; rrect(x - 5 * s, y - 6 * s, 10 * s, 8 * s, 2 * s); g.fill();
    g.fillStyle = '#2fbf6a';
    for (const a of [-0.6, 0, 0.6]) { g.beginPath(); g.ellipse(x + Math.sin(a) * 6 * s, y - 14 * s - Math.abs(a) * 4 * s, 4 * s, 8 * s, a, 0, TAU); g.fill(); }
  }

  // इंसान: x,y = पैर (खड़ा) या मेज़ की सतह (बैठा)
  // o: {sit, typing, walk, step, carry, tt}
  function human(x, y, s, shirt, idx, o) {
    const skin = SKIN[idx % SKIN.length], hair = HAIR[idx % HAIR.length], tt = o.tt || 0;
    const st = o.walk ? Math.sin(o.step) : 0;
    const yy = y - (o.walk ? Math.abs(st) * 1.5 * s : 0);
    g.lineCap = 'round';
    g.strokeStyle = '#2b3a52'; g.lineWidth = 4.5 * s;
    if (o.sit) {
      g.beginPath(); g.moveTo(x - 2 * s, yy - 14 * s); g.lineTo(x + 12 * s, yy - 14 * s); g.lineTo(x + 12 * s, yy - 2 * s); g.stroke();
    } else {
      g.beginPath(); g.moveTo(x - 3 * s, yy - 16 * s); g.lineTo(x - 3 * s + st * 5 * s, yy); g.stroke();
      g.beginPath(); g.moveTo(x + 3 * s, yy - 16 * s); g.lineTo(x + 3 * s - st * 5 * s, yy); g.stroke();
    }
    g.fillStyle = shirt; rrect(x - 8 * s, yy - 38 * s, 16 * s, 22 * s, 4 * s); g.fill();
    g.strokeStyle = shirt; g.lineWidth = 3.5 * s;
    if (o.carry) {
      g.beginPath(); g.moveTo(x - 7 * s, yy - 34 * s); g.lineTo(x - 2 * s, yy - 24 * s); g.lineTo(x + 6 * s, yy - 26 * s); g.stroke();
      g.fillStyle = '#f4f7fb'; g.fillRect(x + 2 * s, yy - 34 * s, 11 * s, 9 * s);
      g.strokeStyle = rgba(CYAN, 0.5); g.lineWidth = 1;
      g.beginPath(); g.moveTo(x + 4 * s, yy - 31 * s); g.lineTo(x + 11 * s, yy - 31 * s); g.stroke();
    } else if (o.sit && o.typing) {
      const b = Math.sin(tt * 14) * 2 * s;
      g.beginPath(); g.moveTo(x - 8 * s, yy - 34 * s); g.lineTo(x - 2 * s, yy - 22 * s); g.lineTo(x + 6 * s, yy - 8 * s + b); g.stroke();
      g.beginPath(); g.moveTo(x + 8 * s, yy - 34 * s); g.lineTo(x + 3 * s, yy - 22 * s); g.lineTo(x + 8 * s, yy - 8 * s - b); g.stroke();
    } else {
      const sw = o.walk ? st * 4 * s : 0;
      g.beginPath(); g.moveTo(x - 8 * s, yy - 34 * s); g.lineTo(x - 9 * s - sw, yy - 20 * s); g.stroke();
      g.beginPath(); g.moveTo(x + 8 * s, yy - 34 * s); g.lineTo(x + 9 * s + sw, yy - 20 * s); g.stroke();
    }
    // सिर, बाल, आँखें
    g.fillStyle = skin; g.beginPath(); g.arc(x, yy - 46 * s, 7 * s, 0, TAU); g.fill();
    g.fillStyle = hair; g.beginPath(); g.arc(x, yy - 46 * s, 7.4 * s, Math.PI * 0.95, Math.PI * 2.05); g.fill();
    g.fillStyle = '#1a1a1a';
    g.beginPath(); g.arc(x - 2.5 * s, yy - 45 * s, 0.9 * s, 0, TAU); g.fill();
    g.beginPath(); g.arc(x + 2.5 * s, yy - 45 * s, 0.9 * s, 0, TAU); g.fill();
  }
  function icon(type, x, y, s, col) {
    g.save(); g.translate(x, y); g.scale(s, s);
    g.strokeStyle = rgba(col, 1); g.fillStyle = rgba(col, 1); g.lineWidth = 1.6; g.lineCap = 'round';
    g.beginPath();
    if (type === 'wave') { for (let i = -4; i <= 4; i++) { const hh = (4 - Math.abs(i)) * 2.2 + 1; g.moveTo(i * 2.2, -hh); g.lineTo(i * 2.2, hh); } g.stroke(); }
    else if (type === 'code') { g.moveTo(-5, -4); g.lineTo(-9, 0); g.lineTo(-5, 4); g.moveTo(5, -4); g.lineTo(9, 0); g.lineTo(5, 4); g.moveTo(2, -6); g.lineTo(-2, 6); g.stroke(); }
    else if (type === 'shield') { g.moveTo(0, -8); g.lineTo(7, -5); g.lineTo(6, 1); g.quadraticCurveTo(4, 6, 0, 8); g.quadraticCurveTo(-4, 6, -6, 1); g.lineTo(-7, -5); g.closePath(); g.stroke(); }
    else if (type === 'cam') { g.rect(-8, -5, 16, 11); g.moveTo(3.5, 0.5); g.arc(0, 0.5, 3.5, 0, TAU); g.stroke(); }
    else if (type === 'clap') { g.rect(-8, -2, 16, 10); g.moveTo(-8, -2); g.lineTo(8, -6); g.stroke(); }
    else if (type === 'lens') { g.arc(-1.5, -1.5, 5.5, 0, TAU); g.moveTo(2.5, 2.5); g.lineTo(8, 8); g.stroke(); }
    else if (type === 'phone') { g.rect(-5, -8, 10, 16); g.stroke(); }
    else if (type === 'gear' || type === 'gear2') { g.arc(0, 0, 4, 0, TAU); for (let k = 0; k < 6; k++) { const a = k * TAU / 6; g.moveTo(Math.cos(a) * 4.5, Math.sin(a) * 4.5); g.lineTo(Math.cos(a) * 7.5, Math.sin(a) * 7.5); } g.stroke(); }
    else if (type === 'globe') { g.arc(0, 0, 7, 0, TAU); g.moveTo(-7, 0); g.lineTo(7, 0); g.ellipse(0, 0, 3.2, 7, 0, 0, TAU); g.stroke(); }
    else if (type === 'chart') { g.stroke(); for (let i = 0; i < 3; i++) g.fillRect(-7 + i * 5, 8 - (i + 1) * 5, 3.5, (i + 1) * 5); }
    else if (type === 'clip') { g.rect(-6, -7, 12, 14); g.moveTo(-3, 0); g.lineTo(-1, 2); g.lineTo(3, -2); g.stroke(); }
    g.restore();
  }
  const ICONS = ['wave', 'code', 'shield', 'cam', 'clap', 'lens', 'phone', 'gear', 'gear2', 'globe', 'chart', 'clip'];
  function beam(a, b, p, col, alpha) {
    const x = lerp(a[0], b[0], p), y = lerp(a[1], b[1], p);
    const gr = g.createLinearGradient(a[0], a[1], x, y);
    gr.addColorStop(0, rgba(col, 0)); gr.addColorStop(1, rgba(col, alpha));
    g.strokeStyle = gr; g.lineWidth = 1.4;
    g.beginPath(); g.moveTo(a[0], a[1]); g.lineTo(x, y); g.stroke();
    g.fillStyle = rgba(col, 1); g.beginPath(); g.arc(x, y, 2.4, 0, TAU); g.fill();
  }
  // कागज़ कमरा: अलमारियाँ और कागज़ के ढेर
  function paperRoom(x, y, t, active) {
    g.fillStyle = '#0d1a2a'; rrect(x - 39, y - 44, 78, 62, 3); g.fill();
    g.strokeStyle = rgba(CYAN, 0.6); g.lineWidth = 1; g.stroke();
    for (let r = 0; r < 3; r++) {
      const ry = y - 34 + r * 16;
      g.fillStyle = '#16283b'; g.fillRect(x - 33, ry + 11, 66, 2);
      paperStack(x - 30 + r * 2, ry + 10, 3 + r);
      paperStack(x + 6 - r * 3, ry + 10, 2 + r);
    }
    const glow = active ? 0.6 + 0.4 * Math.sin(t * 5) : 0.3;
    g.fillStyle = rgba(CYAN, glow * 0.25); rrect(x - 9, y + 8, 18, 10, 2); g.fill();
    g.strokeStyle = rgba(CYAN, glow); g.stroke();
    text('कागज़ कमरा', x, y + 26, 9.5, rgba(CYAN, 0.95), 700, 'center', 0.4);
  }
  // मालिक का केबिन: मेज़ के पीछे कुर्सी, सूट और टाई
  function bossDesk(mx, my, t, el) {
    chair(mx - 6, my + 6, 1.25);
    g.fillStyle = '#1d2a44'; rrect(mx - 22, my - 62, 30, 40, 6); g.fill();
    human(mx - 16, my, 1.25, '#1d2a44', 0, {sit: true, tt: t});
    g.fillStyle = '#ffc83c'; g.beginPath(); g.moveTo(mx - 16, my - 26); g.lineTo(mx - 13, my - 16); g.lineTo(mx - 16, my - 12); g.lineTo(mx - 19, my - 16); g.closePath(); g.fill();
    desk(mx, my, 150, 1);
    monitor(mx + 22, my - 36, 46, 34, CYAN, phase === 'work' ? clamp(el / PH.work, 0, 1) : 0, t, phase === 'work');
    paperStack(mx - 62, my - 4, 4);
    text('JARVIS · मालिक', mx, my + 40, 10, rgba(CYAN, 0.8), 600, 'center', 0.6);
  }

  // हर इंसान की जगह और स्थिति
  function humanState(i, el, ph, desk, room, boss) {
    const dx = desk[0], dy = desk[1];
    const at = (p, q, k, carry) => ({x: lerp(p[0], q[0], k), y: lerp(p[1], q[1], k), walk: true, step: (el - (el - 0)) * 0, carry: carry, away: true});
    if (ph === 'assign') {
      const e = el - i * 0.15;
      if (e < 0) return {x: dx, y: dy, sit: true, away: false};
      if (e < WALK) return {x: lerp(dx, room[0], e / WALK), y: lerp(dy, room[1], e / WALK), walk: true, step: e * 9, carry: false, away: true};
      if (e < WALK + HOLD) return {x: room[0], y: room[1], walk: false, carry: false, away: true};
      if (e < 2 * WALK + HOLD) { const k = (e - WALK - HOLD) / WALK; return {x: lerp(room[0], dx, k), y: lerp(room[1], dy, k), walk: true, step: e * 9, carry: true, away: true}; }
      return {x: dx, y: dy, sit: true, away: false};
    }
    if (ph === 'report') {
      const e = el - i * 0.12;
      if (e < 0) return {x: dx, y: dy, sit: true, away: false};
      if (e < WALK) return {x: lerp(dx, boss[0], e / WALK), y: lerp(dy, boss[1], e / WALK), walk: true, step: e * 9, carry: true, away: true};
      if (e < WALK + HOLD) return {x: boss[0], y: boss[1], walk: false, carry: false, away: true};
      if (e < 2 * WALK + HOLD) { const k = (e - WALK - HOLD) / WALK; return {x: lerp(boss[0], dx, k), y: lerp(boss[1], dy, k), walk: true, step: e * 9, carry: false, away: true}; }
      return {x: dx, y: dy, sit: true, away: false};
    }
    return {x: dx, y: dy, sit: true, away: false};
  }

  function frame(ms) {
    if (!wrap.isConnected) { document.body.classList.remove('kx-nobar'); return; }
    requestAnimationFrame(frame);
    const home = homeActive();
    document.body.classList.toggle('kx-nobar', home);
    wrap.style.visibility = home ? 'visible' : 'hidden';
    if (!home || document.hidden) return;
    if (!W || Math.abs(W - (wrap.clientWidth || W)) > 1) fit();

    const t = ms / 1000;
    let el = t - ps;
    if (el > PH[phase]) { phase = NEXT[phase]; ps = t; el = 0; }

    g.clearRect(0, 0, W, H);
    g.fillStyle = '#020B18'; g.fillRect(0, 0, W, H);

    // दीवार और फ़र्श
    const hz = H * 0.56;
    const wall = g.createLinearGradient(0, 0, 0, hz);
    wall.addColorStop(0, '#06121f'); wall.addColorStop(1, '#0a1a2c');
    g.fillStyle = wall; g.fillRect(0, 0, W, hz);
    g.strokeStyle = rgba(CYAN, 0.25); g.lineWidth = 1; g.beginPath(); g.moveTo(0, hz); g.lineTo(W, hz); g.stroke();
    for (let k = 0; k < 3; k++) {
      const wx = W * (0.04 + k * 0.32);
      g.fillStyle = rgba(CYAN, 0.10 + 0.05 * Math.sin(t * 1.3 + k)); g.fillRect(wx, H * 0.085, W * 0.22, H * 0.035);
      g.strokeStyle = rgba(CYAN, 0.35); g.strokeRect(wx, H * 0.085, W * 0.22, H * 0.035);
    }
    g.strokeStyle = rgba(CYAN, 0.08); g.lineWidth = 1;
    for (let i = -4; i <= 12; i++) { g.beginPath(); g.moveTo(W / 2, hz); g.lineTo(W * (i / 8), H); g.stroke(); }
    for (let k = 1; k < 8; k++) { const y = hz + (H - hz) * Math.pow(k / 8, 1.6); g.beginPath(); g.moveTo(0, y); g.lineTo(W, y); g.stroke(); }

    text('J.A.R.V.I.S', W / 2, H * 0.022, 14, rgba(CYAN, 0.9), 600, 'center', 6);
    if (dateTxt) text(dateTxt, W / 2, H * 0.022 + 16, 10.5, 'rgba(200,220,235,0.6)', 400, 'center', 0.5);

    const my = H * 0.25, mx = W * 0.25;
    const hx = W * 0.78, hy = my + 6;
    const room = [hx - 56, hy + 22];      // कागज़ कमरे के सामने खड़े होने की जगह
    const boss = [mx + 100, my + 24];     // मालिक की मेज़ के बगल में रिपोर्ट देने की जगह

    // मालिक से कमरे तक संदेश (काम बाँटना)
    if (phase === 'assign') beam([mx + 10, my - 6], [hx - 4, hy - 6], clamp(el / 1.2, 0, 1), CYAN, 0.9);
    if (phase === 'report') beam([mx + 10, my - 6], [hx - 4, hy - 6], 1, CYAN, 0.12);

    paperRoom(hx, hy, t, phase === 'assign');
    bossDesk(mx, my, t, el);
    plant(W * 0.02 + 10, H * 0.46, 1.2);
    plant(W - 12, H * 0.46, 1.2);

    const cols = 4, rowsY = [0.50, 0.665, 0.83];
    const pos = AG.map((a, i) => [W * (0.125 + (i % cols) * 0.25), H * rowsY[Math.floor(i / cols)]]);

    // मेज़ें और मेज़ पर बैठे इंसान (जो अभी मेज़ पर हैं)
    AG.forEach((a, i) => {
      const sx = pos[i][0], sy = pos[i][1], rgb = rgbOf(a.col);
      const st = humanState(i, el, phase, [sx - 14, sy], room, boss);
      const prog = phase === 'work' ? clamp((el - 0.4 - i * 0.1) / (PH.work - 1.2), 0, 1)
        : (phase === 'report' || phase === 'done') ? 1 : 0;
      const working = phase === 'work' && prog < 1;
      chair(sx - 4, sy + 4, 0.9);
      if (!st.away) human(sx - 14, sy, 0.9, a.col, i, {sit: true, typing: working, tt: t});
      desk(sx, sy, 86, 0.9);
      monitor(sx + 14, sy - 28, 34, 24, rgb, prog, t, working);
      paperStack(sx + 30, sy - 2, 2 + (i % 3));
      plant(sx - 44, sy - 6, 0.6);
      icon(ICONS[i], sx - 14, sy - 78, 1, rgb);
      text(a.name, sx, sy + 28, 11, rgba(CYAN, 0.9), 600, 'center', 0.4);
      if (phase === 'assign' || phase === 'work') text(a.task, sx, sy + 42, 9.5, rgba(rgb, 0.95), 500, 'center', 0);
    });

    // चलते हुए इंसान (मेज़ ↔ कमरा, मेज़ ↔ मालिक)
    AG.forEach((a, i) => {
      const sx = pos[i][0], sy = pos[i][1];
      const st = humanState(i, el, phase, [sx - 14, sy], room, boss);
      if (!st.away) return;
      human(st.x, st.y, 0.9, a.col, i, {sit: false, walk: !!st.walk, step: st.step || 0, carry: !!st.carry, tt: t});
    });

    // ऊपर का संदेश
    const cnt = AG.filter((_, i) => phase === 'report' && el - i * 0.12 >= WALK).length;
    const bt = phase === 'report' ? 'रिपोर्ट मालिक तक: ' + cnt + '/' + AG.length : TXT[phase];
    g.font = '600 13px system-ui,"Noto Sans Devanagari",Roboto,sans-serif';
    const bw = Math.min(W - 24, g.measureText(bt).width + 28);
    const cx = W / 2;
    g.fillStyle = 'rgba(8,28,48,0.9)'; rrect(cx - bw / 2, H * 0.12, bw, 32, 16); g.fill();
    g.strokeStyle = rgba(GOLD, 0.7); g.lineWidth = 1; g.stroke();
    text(bt, cx, H * 0.12 + 16, 13, '#ffffff', 600, 'center', 0);

    text('मालिक · कागज़ कमरा · 12 लोग · अपने-आप चलता है', W / 2, H * 0.955, 10, 'rgba(200,220,235,0.5)', 400, 'center', 0.3);
  }

  window.addEventListener('resize', fit);
  fit();
  requestAnimationFrame(frame);
  return wrap;
}
