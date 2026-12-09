// JARVIS ऑफ़िस स्क्रीन
// मालिक (JARVIS) मेज़ के पीछे कुर्सी पर बैठा है। 12 एजेंट अपनी-अपनी मेज़ और कुर्सी पर हैं।
// फ़्लो: मालिक आपसे परमिशन माँगता है (हरा बटन दबाइए) → काम बाँटता है → एजेंट काम करते हैं → रिपोर्ट लौटती है।
// सिर्फ़ 2D कैनवस। फ़ंक्शन का नाम kalmexCanvas वही है, इसलिए app.js में कुछ नहीं बदला।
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
  const CYAN = [60, 225, 255], GOLD = [255, 200, 110], GREEN = [46, 224, 106], DARK = [10, 22, 36];
  const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
  const rgba = (col, a) => 'rgba(' + (col[0] | 0) + ',' + (col[1] | 0) + ',' + (col[2] | 0) + ',' + clamp(a, 0, 1).toFixed(3) + ')';
  const rgbOf = s => { const n = parseInt(s.slice(1), 16); return [(n >> 16) & 255, (n >> 8) & 255, n & 255]; };
  const TXT = {idle: 'सुन रहा हूँ', ask: 'परमिशन चाहिए: काम बाँटूँ?', assign: 'काम बाँट रहा हूँ...', work: 'सब अपना काम कर रहे हैं', report: 'रिपोर्ट आ रही है', done: 'सब काम पूरा ✓'};
  const PH = {idle: 3, assign: 4.6, work: 6, report: 4.6, done: 2.6};
  const AG = [
    {name: 'आवाज़', col: '#3aa8ff', icon: 'wave', task: 'सुन रहा हूँ'},
    {name: 'कोडिंग', col: '#2fd8ff', icon: 'code', task: 'कोड लिख रहा'},
    {name: 'सुरक्षा', col: '#ff4a4a', icon: 'shield', task: 'जाँच कर रहा'},
    {name: 'कैमरा', col: '#a46bff', icon: 'cam', task: 'फ़ोटो देख रहा'},
    {name: 'मीडिया', col: '#ffc83c', icon: 'clap', task: 'मीडिया खोज रहा'},
    {name: 'खोज', col: '#3a8cff', icon: 'lens', task: 'खोज रहा हूँ'},
    {name: 'फ़ोन', col: '#2be06a', icon: 'phone', task: 'संदेश देख रहा'},
    {name: 'ऑटो', col: '#ff8a2b', icon: 'gear', task: 'काम सेट कर रहा'},
    {name: 'सिस्टम', col: '#9b7bff', icon: 'gear2', task: 'सिस्टम जाँच'},
    {name: 'इंटरनेट', col: '#3aa8ff', icon: 'globe', task: 'वेब देख रहा'},
    {name: 'आँकड़े', col: '#2be06a', icon: 'chart', task: 'आँकड़े जोड़ रहा'},
    {name: 'टास्क', col: '#ffc83c', icon: 'clip', task: 'सूची बना रहा'}
  ];

  let W = 0, H = 0, dpr = 1, phase = 'idle', ps = performance.now() / 1000, btn = null;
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
  function setPhase(p, t) { phase = p; ps = t; }
  function homeActive() {
    const b = document.querySelector('#bar [data-tab="home"]');
    return !b || b.classList.contains('on');
  }

  // हाँ बटन: सिर्फ़ परमिशन वाले चरण में
  document.addEventListener('click', e => {
    if (phase !== 'ask' || !btn) return;
    const r = c.getBoundingClientRect();
    const x = e.clientX - r.left, y = e.clientY - r.top;
    if (x >= btn.x && x <= btn.x + btn.w && y >= btn.y && y <= btn.y + btn.h) setPhase('assign', performance.now() / 1000);
  });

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
  // बैठा हुआ रोबोट: x,y = मेज़ की ऊपरी सतह पर
  function bot(x, y, s, col, typing, tt) {
    g.strokeStyle = rgba(col, 0.9); g.lineWidth = 1.5 * s;
    g.beginPath(); g.moveTo(x, y - 57 * s); g.lineTo(x, y - 63 * s); g.stroke();
    g.fillStyle = rgba(col, 1); g.beginPath(); g.arc(x, y - 64 * s, 1.8 * s, 0, TAU); g.fill();
    const bg = g.createLinearGradient(x - 11 * s, 0, x + 11 * s, 0);
    bg.addColorStop(0, '#9aa7b8'); bg.addColorStop(0.5, '#f1f5fa'); bg.addColorStop(1, '#9aa7b8');
    g.fillStyle = bg; rrect(x - 11 * s, y - 32 * s, 22 * s, 26 * s, 6 * s); g.fill();
    g.fillStyle = rgba(col, 0.9); rrect(x - 4 * s, y - 26 * s, 8 * s, 6 * s, 2 * s); g.fill();
    g.fillStyle = bg; rrect(x - 13 * s, y - 57 * s, 26 * s, 24 * s, 9 * s); g.fill();
    g.fillStyle = '#0a1320'; rrect(x - 10 * s, y - 51 * s, 20 * s, 13 * s, 6 * s); g.fill();
    const blink = Math.sin(tt * 1.3 + x) > 0.97 ? 0.15 : 1;
    g.shadowColor = rgba(col, 1); g.shadowBlur = 8 * s;
    g.fillStyle = rgba(col, 1);
    for (const ex of [-5, 5]) { g.beginPath(); g.ellipse(x + ex * s, y - 45 * s, 2.6 * s, 2.6 * s * blink, 0, 0, TAU); g.fill(); }
    g.shadowBlur = 0;
    g.strokeStyle = '#c9d3df'; g.lineWidth = 4 * s; g.lineCap = 'round';
    const b1 = typing ? Math.sin(tt * 14) * 2 * s : 0, b2 = typing ? -b1 : 0;
    g.beginPath(); g.moveTo(x - 10 * s, y - 26 * s); g.lineTo(x - 13 * s, y - 14 * s); g.lineTo(x - 4 * s, y - 1 * s + b1); g.stroke();
    g.beginPath(); g.moveTo(x + 10 * s, y - 26 * s); g.lineTo(x + 13 * s, y - 14 * s); g.lineTo(x + 4 * s, y - 1 * s + b2); g.stroke();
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
  function beam(a, b, p, col, alpha) {
    const x = a[0] + (b[0] - a[0]) * p, y = a[1] + (b[1] - a[1]) * p;
    const gr = g.createLinearGradient(a[0], a[1], x, y);
    gr.addColorStop(0, rgba(col, 0)); gr.addColorStop(1, rgba(col, alpha));
    g.strokeStyle = gr; g.lineWidth = 1.4;
    g.beginPath(); g.moveTo(a[0], a[1]); g.lineTo(x, y); g.stroke();
    g.fillStyle = rgba(col, 1); g.beginPath(); g.arc(x, y, 2.4, 0, TAU); g.fill();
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
    if (phase === 'idle' && el > PH.idle) { setPhase('ask', t); el = 0; }
    else if (phase === 'assign' && el > PH.assign) { setPhase('work', t); el = 0; }
    else if (phase === 'work' && el > PH.work) { setPhase('report', t); el = 0; }
    else if (phase === 'report' && el > PH.report) { setPhase('done', t); el = 0; }
    else if (phase === 'done' && el > PH.done) { setPhase('idle', t); el = 0; }

    g.clearRect(0, 0, W, H);
    g.fillStyle = '#020B18'; g.fillRect(0, 0, W, H);

    // फ़र्श की ग्रिड
    const hz = H * 0.56;
    g.strokeStyle = rgba(CYAN, 0.08); g.lineWidth = 1;
    for (let i = -4; i <= 12; i++) { g.beginPath(); g.moveTo(W / 2, hz); g.lineTo(W * (i / 8), H); g.stroke(); }
    for (let k = 1; k < 8; k++) { const y = hz + (H - hz) * Math.pow(k / 8, 1.6); g.beginPath(); g.moveTo(0, y); g.lineTo(W, y); g.stroke(); }

    text('J.A.R.V.I.S', W / 2, H * 0.022, 14, rgba(CYAN, 0.9), 600, 'center', 6);
    if (dateTxt) text(dateTxt, W / 2, H * 0.022 + 16, 10.5, 'rgba(200,220,235,0.6)', 400, 'center', 0.5);

    const cx = W / 2, my = H * 0.25, ms2 = 1.25;
    const cols = 4, rowsY = [0.50, 0.665, 0.83];
    const pos = AG.map((a, i) => [W * (0.125 + (i % cols) * 0.25), H * rowsY[Math.floor(i / cols)]]);
    const from = [cx, my - 4];

    // बीम: मालिक से एजेंट तक (काम), वापस (रिपोर्ट)
    AG.forEach((a, i) => {
      const to = [pos[i][0], pos[i][1] - 12], rgb = rgbOf(a.col);
      if (phase === 'assign') {
        const p = clamp((el - i * 0.22) / 0.8, 0, 1);
        if (p > 0) beam(from, to, p, rgb, 0.9);
      } else if (phase === 'work' || phase === 'done') {
        beam(from, to, 1, rgb, 0.12);
      } else if (phase === 'report') {
        beam(from, to, 1, rgb, 0.12);
        const p = clamp((el - i * 0.2) / 0.8, 0, 1);
        if (p > 0) beam(to, from, p, GOLD, 0.85);
      }
    });

    // एजेंट और उनकी मेज़ें
    AG.forEach((a, i) => {
      const sx = pos[i][0], sy = pos[i][1], rgb = rgbOf(a.col);
      const prog = phase === 'work' ? clamp((el - 0.4 - i * 0.1) / (PH.work - 1.2), 0, 1)
        : (phase === 'report' || phase === 'done') ? 1 : 0;
      const working = phase === 'work' && prog < 1;
      chair(sx - 4, sy + 4, 0.9);
      bot(sx - 14, sy, 0.9, rgb, working, t);
      desk(sx, sy, 86, 0.9);
      monitor(sx + 14, sy - 28, 34, 24, rgb, prog, t, working);
      icon(a.icon, sx - 14, sy - 78, 1, rgb);
      text(a.name, sx, sy + 28, 11, rgba(CYAN, 0.9), 600, 'center', 0.4);
      if (phase === 'assign' || phase === 'work') text(a.task, sx, sy + 42, 9.5, rgba(rgb, 0.95), 500, 'center', 0);
    });

    // मालिक: कुर्सी, मेज़ और कंप्यूटर
    chair(cx - 6, my + 6, ms2);
    bot(cx - 16, my, ms2, rgbOf('#3aa8ff'), false, t);
    desk(cx, my, Math.min(W * 0.5, 190), 1);
    monitor(cx + 22, my - 36, 46, 34, CYAN, phase === 'work' ? clamp(el / PH.work, 0, 1) : 0, t, phase === 'work');
    text('JARVIS · मालिक', cx, my + 40, 10, rgba(CYAN, 0.8), 600, 'center', 0.6);

    // मालिक का संदेश
    const cnt = AG.filter((_, i) => phase === 'report' && el >= i * 0.2 + 0.8).length;
    const bt = phase === 'report' ? 'रिपोर्ट: ' + cnt + '/' + AG.length : TXT[phase] || TXT.idle;
    g.font = '600 13px system-ui,"Noto Sans Devanagari",Roboto,sans-serif';
    const bw = Math.min(W - 24, g.measureText(bt).width + 28);
    g.fillStyle = 'rgba(8,28,48,0.9)'; rrect(cx - bw / 2, my - 138, bw, 32, 16); g.fill();
    g.strokeStyle = rgba(GOLD, 0.7); g.lineWidth = 1; g.stroke();
    text(bt, cx, my - 122, 13, '#ffffff', 600, 'center', 0);

    // परमिशन का हरा बटन
    btn = null;
    if (phase === 'ask') {
      const bw2 = 200, bh = 42, bx = cx - bw2 / 2, by = H * 0.335;
      const pulse = 0.5 + 0.5 * Math.sin(t * 4);
      g.fillStyle = rgba(GREEN, 0.16 + 0.14 * pulse); rrect(bx, by, bw2, bh, bh / 2); g.fill();
      g.strokeStyle = rgba(GREEN, 0.95); g.lineWidth = 1.5; g.stroke();
      text('हाँ, काम बाँटो', cx, by + bh / 2, 15, '#eafff1', 700, 'center', 0);
      btn = {x: bx, y: by, w: bw2, h: bh};
    }

    text('मालिक आपकी परमिशन के बाद ही काम बाँटता है', W / 2, H * 0.955, 10, 'rgba(200,220,235,0.5)', 400, 'center', 0.3);
  }

  window.addEventListener('resize', fit);
  fit();
  requestAnimationFrame(frame);
  return wrap;
}
