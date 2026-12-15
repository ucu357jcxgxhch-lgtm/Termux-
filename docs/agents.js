// एजेंट खोलने पर उसका इंटरफ़ेस पूरी स्क्रीन पर: kxOpen(1..5) से खुलता है, kxClose() से बंद।
// तस्वीर पूरी स्क्रीन भरती है (चौड़ी तस्वीर घूमकर खड़ी हो जाती है), साँस लेती है, ऊपर छल्ले और स्कैन की लाइन चलती रहती है।
(function () {
  const NAMES = {1: 'जार्विस', 2: 'ज़ोया', 3: 'लिया', 4: 'स्टोन', 5: 'माया'};
  const HUE = {1: 195, 2: 140, 3: 200, 4: 190, 5: 175};
  const TURN = {1: true, 2: true, 3: true, 4: true, 5: true}; // सब तस्वीरें चौड़ी हैं, घुमाकर खड़ी स्क्रीन पर भरो
  let box = null, raf = 0, onResize = null;

  function close() {
    if (raf) cancelAnimationFrame(raf);
    raf = 0;
    if (onResize) { window.removeEventListener('resize', onResize); onResize = null; }
    if (box) { box.remove(); box = null; }
  }
  window.kxClose = close;

  window.kxOpen = function (n) {
    close();
    if (!NAMES[n]) return;
    const hue = HUE[n];

    if (!document.getElementById('kx-agent-css')) {
      const st = document.createElement('style');
      st.id = 'kx-agent-css';
      st.textContent =
        '@keyframes kxBreath{0%,100%{transform:scale(1.02);filter:brightness(1) saturate(1)}50%{transform:scale(1.07);filter:brightness(1.2) saturate(1.25)}}' +
        '@keyframes kxTitle{0%,100%{text-shadow:0 0 6px #19e0ff}50%{text-shadow:0 0 18px #19e0ff,0 0 30px #19e0ff}}';
      document.head.appendChild(st);
    }

    box = document.createElement('div');
    box.id = 'kx-agent';
    box.style.cssText = 'position:fixed;inset:0;z-index:9999;background:#000;overflow:hidden';

    const stage = document.createElement('div');
    if (TURN[n]) {
      stage.style.cssText = 'position:absolute;left:50%;top:50%;width:100vh;height:100vw;transform:translate(-50%,-50%) rotate(90deg);overflow:hidden';
    } else {
      stage.style.cssText = 'position:absolute;inset:0;overflow:hidden';
    }

    const img = document.createElement('img');
    img.src = 'agent' + n + '.jpg';
    img.alt = NAMES[n];
    img.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;object-fit:cover;animation:kxBreath 3.6s ease-in-out infinite;will-change:transform,filter';

    const fx = document.createElement('canvas');
    fx.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;pointer-events:none;mix-blend-mode:screen';
    stage.append(img, fx);

    // नाम और बंद करने का छोटा बटन, स्क्रीन के ऊपर (घूमी हुई तस्वीर से अलग, सीधे)
    const t = document.createElement('div');
    t.textContent = NAMES[n];
    t.style.cssText = 'position:absolute;left:0;right:0;bottom:calc(22px + env(safe-area-inset-bottom));text-align:center;color:#9ff1ff;font:600 22px system-ui,"Noto Sans Devanagari",sans-serif;animation:kxTitle 2.4s ease-in-out infinite;pointer-events:none';
    const b = document.createElement('button');
    b.textContent = '✕';
    b.setAttribute('aria-label', 'बंद करो');
    b.style.cssText = 'position:absolute;top:calc(14px + env(safe-area-inset-top));right:14px;width:42px;height:42px;border-radius:21px;border:1px solid rgba(80,190,255,.7);background:rgba(5,20,35,.55);color:#cfefff;font-size:18px';
    b.onclick = close;

    box.append(stage, t, b);
    document.body.appendChild(box);

    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const fc = fx.getContext('2d');
    let FW = 0, FH = 0;
    function size() {
      FW = fx.clientWidth; FH = fx.clientHeight;
      fx.width = Math.round(FW * dpr); fx.height = Math.round(FH * dpr);
      fc.setTransform(dpr, 0, 0, dpr, 0, 0);
    }
    size();
    onResize = size;
    window.addEventListener('resize', onResize);

    let last = 0;
    function frame(ts) {
      raf = requestAnimationFrame(frame);
      if (!box) return;
      if (ts - last < 33) return;
      last = ts;
      const tt = ts / 1000;
      if (!FW || fx.width !== Math.round(fx.clientWidth * dpr) || fx.height !== Math.round(fx.clientHeight * dpr)) size();

      fc.clearRect(0, 0, FW, FH);
      const cx = FW / 2, cy = FH / 2, R = Math.min(FW, FH) * 0.34;
      fc.lineCap = 'round';
      for (let k = 0; k < 3; k++) {
        const rr = R * (0.7 + k * 0.32), dir = k % 2 ? -1 : 1;
        fc.strokeStyle = 'hsla(' + (hue + k * 12) + ',100%,65%,' + (0.5 - k * 0.12) + ')';
        fc.lineWidth = 2.4 - k * 0.4;
        for (let a = 0; a < 4; a++) {
          const st = tt * (0.9 + k * 0.5) * dir + a * 1.5708 + k;
          fc.beginPath(); fc.arc(cx, cy, rr, st, st + 0.85); fc.stroke();
        }
      }
      const sy = ((tt * 0.3) % 1) * FH;
      const sg = fc.createLinearGradient(0, sy - 24, 0, sy + 24);
      sg.addColorStop(0, 'rgba(0,0,0,0)');
      sg.addColorStop(0.5, 'hsla(' + hue + ',100%,70%,0.32)');
      sg.addColorStop(1, 'rgba(0,0,0,0)');
      fc.fillStyle = sg; fc.fillRect(0, sy - 24, FW, 48);
    }
    raf = requestAnimationFrame(frame);
  };
})();
