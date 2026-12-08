// KALMEX: पूरी स्क्रीन पर गहरे नीले अंतरिक्ष में कणों का अनियमित 3D बादल, पतला सुनहरा घेरा और छोटे दृश्य।
// सिर्फ़ 2D कैनवस, इसलिए हल्का चलता है। होम पर "KALMEX स्क्रीन" चुनने पर पूरी स्क्रीन पर दिखता है।
const KALMEX_HANDLE = '@REZNIKOV_ENGINEERING';   // अपना Instagram username यहाँ रखिए

function kalmexCanvas() {
  const wrap = h('div', {class: 'kalmex'});
  const c = h('canvas', {class: 'kalmexc'});
  wrap.append(c);
  const g = c.getContext('2d');

  // कण: बादल के अंदर बिखरे हुए, अनियमित घनत्व
  const N = 2600, pts = [];
  // रंग: ऊपर-बाएँ सुनहरा, नीचे-दाएँ सियान, बीच में मिला हुआ
  const GOLD = [255, 200, 110], CHAMP = [246, 226, 178], CYAN = [60, 225, 255], BLUE = [30, 150, 230], SILVER = [225, 232, 240];
  const mix = (a, b, u) => [a[0] + (b[0] - a[0]) * u, a[1] + (b[1] - a[1]) * u, a[2] + (b[2] - a[2]) * u];
  for (let i = 0; i < N; i++) {
    const y = 1 - (i / (N - 1)) * 2, r = Math.sqrt(1 - y * y), t = Math.PI * (3 - Math.sqrt(5)) * i;
    pts.push({
      x: Math.cos(t) * r, y, z: Math.sin(t) * r,
      j: Math.random() * 6.28, dens: 0.35 + 0.65 * Math.random(),
      sparkle: Math.random() < 0.08
    });
  }
  const stars = [];
  for (let i = 0; i < 140; i++) stars.push({x: Math.random(), y: Math.random(), s: Math.random() * 1.4 + 0.25, p: Math.random() * 6.28});
  const ring = [];
  for (let i = 0; i < 180; i++) ring.push({a: Math.random() * 6.28, d: 1.0 + Math.random() * 0.12, s: Math.random() * 1.4 + 0.4});

  // दृश्य: 0 Coming soon, 1 I am here Ruben, 2 Coming soon, 3 Follow..., 4 इंस्टा आइकन
  const SCENES = [
    {k: 'cloud', t: ['Coming soon']},
    {k: 'cloud', t: ['I am here, Ruben.']},
    {k: 'cloud', t: ['Coming soon']},
    {k: 'cloud', t: ['Follow to get the', 'free version'], sub: KALMEX_HANDLE},
    {k: 'icon', sub: KALMEX_HANDLE}
  ];
  const SCENE_MS = 6000;
  const start = performance.now();
  let W = 0, H = 0, wait = 0;

  function fit() {
    W = window.innerWidth || 360;
    H = window.innerHeight || 700;
    const DPR = Math.min(2, window.devicePixelRatio || 1);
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
    const el = Math.max(0, now - start);
    const tt = el / 1000;
    const si = Math.floor(el / SCENE_MS) % SCENES.length;
    const scene = SCENES[si];
    const ph = (el % SCENE_MS) / SCENE_MS;
    // बादल का फैलना और सिमटना (धुआँ)
    const spread = 0.5 + 0.5 * Math.sin(tt * 0.7);
    const cx = W / 2, cy = H * 0.40, R = Math.min(W, H) * 0.30;
    const rot = tt * 0.35;

    // पृष्ठभूमि: गहरा नेवी-काला और सितारे
    g.fillStyle = '#020B18'; g.fillRect(0, 0, W, H);
    for (const s of stars) {
      const a = 0.3 + 0.4 * Math.sin(tt * 1.3 + s.p);
      g.fillStyle = 'rgba(190,220,255,' + a.toFixed(2) + ')';
      g.beginPath(); g.arc(s.x * W, s.y * H, s.s, 0, 6.283); g.fill();
    }

    if (scene.k === 'cloud') {
      const cosR = Math.cos(rot), sinR = Math.sin(rot), tilt = 0.3, cosT = Math.cos(tilt), sinT = Math.sin(tilt);
      // बादल के बीच की नरम चमक (सुनहरी और नीली, दोनों)
      const gl = g.createRadialGradient(cx, cy, R * 0.05, cx, cy, R * 1.5);
      gl.addColorStop(0, 'rgba(120,150,170,0.18)'); gl.addColorStop(0.6, 'rgba(60,120,160,0.08)'); gl.addColorStop(1, 'rgba(0,0,0,0)');
      g.fillStyle = gl; g.fillRect(0, 0, W, H);
      for (const p of pts) {
        // अनियमित आकार: हर कण अपने ढंग से हिलता है
        const wob = 1 + 0.18 * Math.sin(tt * 0.9 + p.j) + 0.1 * Math.sin(tt * 1.7 + p.j * 3);
        const off = spread * 0.45 * (0.5 + 0.5 * Math.sin(p.j * 5 + tt * 0.5));
        const k = wob + off;
        let x = p.x * k, y = p.y * k + 0.06 * Math.sin(p.j + tt * 0.6), z = p.z * k;
        const x1 = x * cosR + z * sinR, z1 = -x * sinR + z * cosR;
        const y2 = y * cosT - z1 * sinT, z2 = y * sinT + z1 * cosT;
        const f = 1 / (1 + z2 * 0.3);
        const sx = cx + x1 * R * f, sy = cy + y2 * R * f * 0.92;
        const bright = (0.35 + 0.65 * (z2 + 1) / 2) * p.dens;
        const sz = (0.9 + 0.6 * p.dens) * f;
        const u = Math.max(0, Math.min(1, 0.5 + (x1 + y2) * 0.45));
        let col = u < 0.5 ? mix(GOLD, CHAMP, u * 2) : mix(CYAN, BLUE, (u - 0.5) * 2);
        if (p.sparkle) col = SILVER;
        g.fillStyle = 'rgba(' + col[0].toFixed(0) + ',' + col[1].toFixed(0) + ',' + col[2].toFixed(0) + ',' + bright.toFixed(2) + ')';
        g.beginPath(); g.arc(sx, sy, sz, 0, 6.283); g.fill();
      }
      // पतला सुनहरा-धूसर घेरा
      g.strokeStyle = 'rgba(214,190,140,0.35)'; g.lineWidth = 1;
      g.beginPath(); g.ellipse(cx, cy, R * 1.55, R * 1.55 * 0.5, tt * 0.05, 0, 6.283); g.stroke();
      for (const r of ring) {
        const a = r.a + tt * 0.15;
        const rx = cx + Math.cos(a) * R * 1.55 * r.d, ry = cy + Math.sin(a) * R * 1.55 * r.d * 0.5;
        g.fillStyle = 'rgba(255,220,150,' + (0.25 + 0.3 * Math.sin(tt * 1.5 + r.a)).toFixed(2) + ')';
        g.beginPath(); g.arc(rx, ry, r.s, 0, 6.283); g.fill();
      }

      // लिखा हुआ टेक्स्ट: नीचे के हिस्से में
      const lines = scene.t;
      const base = H * 0.70;
      const fs = Math.max(22, Math.min(W * 0.075, 40));
      const fade = Math.min(1, ph * 4) * Math.min(1, (1 - ph) * 4);
      g.globalAlpha = Math.max(0.15, fade);
      lines.forEach((ln, i) => text(ln, cx, base + i * (fs * 1.25), fs, true, '#ffffff'));
      if (scene.sub) text(scene.sub, cx, base + lines.length * fs * 1.25 + 8, Math.max(14, fs * 0.6), false, '#ffd77a');
      g.globalAlpha = 1;
    } else {
      // आख़िरी दृश्य: गहरा, हल्का बादल, बीच में इंस्टा आइकन और username
      const fadeIn = Math.min(1, ph * 2.5);
      g.globalAlpha = 0.25;
      for (let i = 0; i < pts.length; i += 3) {
        const p = pts[i];
        g.fillStyle = 'rgba(180,200,220,0.25)';
        g.beginPath(); g.arc(cx + p.x * R * 1.1, cy + p.y * R * 1.1, 1, 0, 6.283); g.fill();
      }
      g.globalAlpha = fadeIn;
      instaIcon(cx, cy, R * 0.32);
      text(scene.sub, cx, cy + R * 0.32 + 42, Math.max(16, W * 0.05), false, '#ffffff');
      g.globalAlpha = 1;
    }
    requestAnimationFrame(frame);
  }

  window.addEventListener('resize', fit);
  fit();
  requestAnimationFrame(frame);
  return wrap;
}
