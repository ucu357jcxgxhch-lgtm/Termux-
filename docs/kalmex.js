// KALMEX: गहरे नीले अंतरिक्ष में कणों से बना 3D AI ऑब्जेक्ट, गोल्डन रिंग और छोटे दृश्य।
// सिर्फ़ कैनवस 2D से बना है (हर फ़ोन पर हल्का चले)। इसे होम पर "KALMEX स्क्रीन" चुनने पर दिखाता है।
const KALMEX_HANDLE = '@your_username';   // यहाँ अपना Instagram username लिखिए

function kalmexCanvas() {
  const wrap = h('div', {class: 'kalmex'});
  const c = h('canvas', {class: 'kalmexc'});
  wrap.append(c);
  const g = c.getContext('2d');
  const N = 700, pts = [], stars = [];
  for (let i = 0; i < N; i++) {
    const y = 1 - (i / (N - 1)) * 2, r = Math.sqrt(1 - y * y), t = Math.PI * (3 - Math.sqrt(5)) * i;
    pts.push({x: Math.cos(t) * r, y, z: Math.sin(t) * r, gold: i % 3 === 0, j: Math.random() * 6.28,
      vx: 0, vy: 0, vz: 0});
  }
  for (let i = 0; i < 120; i++) stars.push({x: Math.random(), y: Math.random(), s: Math.random() * 1.6 + 0.3, p: Math.random() * 6.28});
  const ring = [];
  for (let i = 0; i < 160; i++) ring.push({a: Math.random() * 6.28, d: 0.9 + Math.random() * 0.08, s: Math.random() * 1.5 + 0.5});

  // कदम: 0 इकट्ठा होना, 1 घूमना, 2 धुआँ बनकर फैलना, 3 दोबारा इकट्ठा होना
  const SCENES = [
    {t: 'Coming soon', k: 'big'},
    {t: 'I am here, Ruben.', k: 'big'},
    {t: 'Follow to get the free version', k: 'small', sub: KALMEX_HANDLE},
    {t: 'insta', k: 'icon', sub: KALMEX_HANDLE}
  ];
  const SCENE_MS = 6000;
  const start = performance.now();
  let W = 0, H = 0, DPR = 1, wait = 0;

  function fit() {
    const r = wrap.getBoundingClientRect();
    W = Math.max(200, r.width || 360);
    H = Math.max(300, r.height || Math.round(W * 1.4));
    DPR = Math.min(2, window.devicePixelRatio || 1);
    c.width = Math.round(W * DPR); c.height = Math.round(H * DPR);
    c.style.width = W + 'px'; c.style.height = H + 'px';
    g.setTransform(DPR, 0, 0, DPR, 0, 0);
  }

  function instaIcon(cx, cy, s) {
    const grd = g.createLinearGradient(cx - s, cy + s, cx + s, cy - s);
    grd.addColorStop(0, '#feda75'); grd.addColorStop(0.5, '#d62976'); grd.addColorStop(1, '#4f5bd5');
    g.fillStyle = grd;
    g.beginPath(); g.roundRect(cx - s, cy - s, s * 2, s * 2, s * 0.55); g.fill();
    g.strokeStyle = '#fff'; g.lineWidth = s * 0.12;
    g.beginPath(); g.roundRect(cx - s * 0.55, cy - s * 0.55, s * 1.1, s * 1.1, s * 0.32); g.stroke();
    g.beginPath(); g.arc(cx, cy, s * 0.26, 0, 6.283); g.stroke();
    g.fillStyle = '#fff'; g.beginPath(); g.arc(cx + s * 0.55, cy - s * 0.55, s * 0.09, 0, 6.283); g.fill();
  }

  function text(t, x, y, px, bold, color) {
    g.font = (bold ? '700 ' : '400 ') + px + 'px system-ui, sans-serif';
    g.fillStyle = color;
    g.textAlign = 'center';
    g.fillText(t, x, y);
  }

  function frame(now) {
    if (!c.isConnected) { if (++wait > 300) return; requestAnimationFrame(frame); return; }
    wait = 0;
    if (c.width === 0 || W !== c.clientWidth) fit();
    const tt = (now - start) / 1000;
    const si = Math.floor((now - start) / SCENE_MS) % SCENES.length;
    const scene = SCENES[si];
    const ph = ((now - start) % SCENE_MS) / SCENE_MS;               // 0..1 इस दृश्य में
    // धुएँ वाला चरण: दृश्य के बीच में कण फैलते हैं, किनारे पर वापस आते हैं
    const spread = Math.max(0, Math.sin(ph * Math.PI)) * (ph > 0.25 && ph < 0.75 ? 1 : 0.35);
    const cx = W / 2, cy = H * 0.42, R = Math.min(W, H) * 0.27;
    const rot = tt * 0.45;

    // पृष्ठभूमि: गहरा नेवी और सितारे
    g.fillStyle = '#020B18'; g.fillRect(0, 0, W, H);
    for (const s of stars) {
      const a = 0.35 + 0.35 * Math.sin(tt * 1.3 + s.p);
      g.fillStyle = 'rgba(180,215,255,' + a.toFixed(2) + ')';
      g.beginPath(); g.arc(s.x * W, s.y * H, s.s, 0, 6.283); g.fill();
    }

    if (scene.k === 'icon') {
      // आख़िरी दृश्य: स्क्रीन धीरे काली, बीच में इंस्टा आइकन
      const fade = Math.min(1, ph * 3);
      g.globalAlpha = 0.2 * (1 - fade);
    }

    if (scene.k !== 'icon' || Math.floor(now / 1000) % 1 === 0) {
      // AI ऑब्जेक्ट: कण
      const cosR = Math.cos(rot), sinR = Math.sin(rot), tilt = 0.35, cosT = Math.cos(tilt), sinT = Math.sin(tilt);
      const pulse = 1 + 0.06 * Math.sin(tt * 1.7);
      for (const p of pts) {
        const wob = 1 + 0.12 * Math.sin(tt * 1.1 + p.j) * (1 - spread * 0.5) + spread * (Math.sin(p.j * 3 + tt) * 0.8);
        let x = p.x * wob, y = p.y * wob, z = p.z * wob;
        // धुआँ: बाहर की ओर बिखरना
        const off = spread * 0.55 * (0.5 + 0.5 * Math.sin(p.j * 7));
        x += p.x * off; y += p.y * off + 0.05 * spread * Math.sin(p.j * 5 + tt); z += p.z * off;
        const x1 = x * cosR + z * sinR, z1 = -x * sinR + z * cosR;
        const y2 = y * cosT - z1 * sinT, z2 = y * sinT + z1 * cosT;
        const f = 1 / (1 + z2 * 0.25);
        const sx = cx + x1 * R * pulse * f, sy = cy + y2 * R * pulse * f;
        const bright = 0.55 + 0.45 * (z2 + 1) / 2;
        const col = p.gold ? '255,200,110' : '60,200,255';
        g.fillStyle = 'rgba(' + col + ',' + (bright * 0.9).toFixed(2) + ')';
        g.beginPath(); g.arc(sx, sy, (p.gold ? 1.5 : 1.2) * f, 0, 6.283); g.fill();
      }
      // सुनहरी और नीली चमक, दोनों तरफ़
      const glowG = g.createRadialGradient(cx - R * 0.5, cy, R * 0.1, cx, cy, R * 1.4);
      glowG.addColorStop(0, 'rgba(255,190,90,0.14)'); glowG.addColorStop(1, 'rgba(255,190,90,0)');
      g.fillStyle = glowG; g.fillRect(0, 0, W, H);
      const glowB = g.createRadialGradient(cx + R * 0.5, cy, R * 0.1, cx, cy, R * 1.4);
      glowB.addColorStop(0, 'rgba(40,180,255,0.16)'); glowB.addColorStop(1, 'rgba(40,180,255,0)');
      g.fillStyle = glowB; g.fillRect(0, 0, W, H);

      // गोल्डन रिंग और उसके कण
      g.strokeStyle = 'rgba(255,205,120,0.55)'; g.lineWidth = 1;
      g.beginPath(); g.ellipse(cx, cy, R * 1.6, R * 1.6 * 0.32, tt * 0.1, 0, 6.283); g.stroke();
      for (const r of ring) {
        const a = r.a + tt * 0.25;
        const rx = cx + Math.cos(a) * R * 1.6 * r.d, ry = cy + Math.sin(a) * R * 1.6 * r.d * 0.32;
        g.fillStyle = 'rgba(255,220,150,' + (0.4 + 0.4 * Math.sin(tt * 2 + r.a)).toFixed(2) + ')';
        g.beginPath(); g.arc(rx, ry, r.s, 0, 6.283); g.fill();
      }
    }
    g.globalAlpha = 1;

    // नीचे का लिखा हुआ
    const ty = H * 0.82;
    if (scene.k === 'big') {
      text(scene.t, cx, ty, Math.max(22, W * 0.075), true, '#ffffff');
    } else if (scene.k === 'small') {
      text(scene.t, cx, ty - 10, Math.max(16, W * 0.05), true, '#ffffff');
      text(scene.sub, cx, ty + 22, Math.max(14, W * 0.045), false, '#ffd77a');
    } else {
      // आख़िरी दृश्य: आइकन बीच में
      const ia = Math.min(1, ph * 2.5);
      g.globalAlpha = ia;
      instaIcon(cx, H * 0.42, R * 0.7);
      text(scene.sub, cx, H * 0.42 + R * 0.7 + 34, Math.max(14, W * 0.045), false, '#ffffff');
      g.globalAlpha = 1;
    }
    requestAnimationFrame(frame);
  }

  window.addEventListener('resize', () => fit());
  requestAnimationFrame((t) => { fit(); frame(t); });
  return wrap;
}
