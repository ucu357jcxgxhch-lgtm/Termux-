// एजेंट खोलने पर उसका इंटरफ़ेस पूरी स्क्रीन पर: kxOpen(1..5) से खुलता है, kxClose() से बंद।
(function () {
  const NAMES = {1: 'जार्विस', 2: 'ज़ोया', 3: 'लिया', 4: 'स्टोन', 5: 'माया'};
  let box = null;
  function close() { if (box) { box.remove(); box = null; } }
  window.kxClose = close;
  window.kxOpen = function (n) {
    close();
    if (!NAMES[n]) return;
    box = document.createElement('div');
    box.id = 'kx-agent';
    box.style.cssText = 'position:fixed;inset:0;z-index:9999;background:#000;display:flex;flex-direction:column;align-items:center;justify-content:center;padding:16px;box-sizing:border-box';
    const img = document.createElement('img');
    img.src = 'agents/' + n + '.jpg';
    img.alt = NAMES[n];
    img.style.cssText = 'width:100%;max-height:72vh;object-fit:contain';
    const t = document.createElement('div');
    t.textContent = NAMES[n];
    t.style.cssText = 'color:#7fe9ff;font:600 20px system-ui,"Noto Sans Devanagari",sans-serif;margin-top:14px';
    const b = document.createElement('button');
    b.textContent = 'बंद करो';
    b.style.cssText = 'margin-top:18px;padding:10px 22px;border-radius:20px;border:1px solid #3ae;background:#0a1a2c;color:#cfefff;font-size:15px';
    b.onclick = close;
    box.append(img, t, b);
    document.body.appendChild(box);
  };
})();
