// JARVIS HUD: पूरी स्क्रीन पर गोल रिएक्टर, घूमते छल्ले और नीचे चार पैनल (समय, बैटरी, नेटवर्क, मोड)।
// सिर्फ़ 2D कैनवस, हल्का चलता है। फ़ंक्शन का नाम kalmexCanvas वही रखा है ताकि app.js में कुछ न बदलना पड़े।
// इसी फ़ाइल में नीचे की पट्टी छिपाने का काम भी है: होम पर पट्टी छिपी रहती है, दो बार जल्दी छूने पर 6 सेकंड के लिए दिखती है।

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

  const GOLD = [255, 200, 110], CYAN = [60, 225, 255], BLUE = [30, 150, 230], WHITE = [235, 248, 255];
  const rgba = (col, a) => 'rgba(' + (col[0] | 0) + ',' + (col[1] | 0) + ',' + (col[2] | 0) + ',' + a.toFixed(3) + ')';
  const TAU = Math.PI * 2;
  const MODE_TEXT = {IDLE: 'तैयार', LISTENING: 'सुन रहा हूँ', THINKING: 'सोच रहा हूँ', SPEAKING: 'बोल रहा हूँ'};

  const stars = [];
  for (let i = 0; i < 90; i++) stars.push({x: Math.random(), y: Math.random(), s: Math.random() * 1.3 + 0.3, p: Math.random() * TAU});

  // बैटरी: ब्राउज़र/वेबव्यू देता हो तभी
  let batt = null;
  try {
    if (navigator.getBattery) navigator.getBattery().then(b => { batt = b; }).catch(() => {});
  } catch (e) {}

  let W = 0, H = 0, dpr = 1, en = 0.2;
  function fit() {
    dpr = Math.min(window.devicePixelRatio || 1, 2);
    W = wrap.clientWidth || window.innerWidth;
    H = wrap.clientHeight || window.innerHeight;
    c.width = Math.round(W * dpr);
    c.height = Math.round(H * dpr);
    g.setTransform(dpr, 0, 0, dpr, 0, 0);
  }

  function text(str, x, y, size, color, weight, align, spacing) {
    g.font = (weight || 600) + ' ' + size + 'px system-ui,"Noto Sans Devanagari",Roboto,sans-serif';
    g.textAlign = align || 'center';
    g.textBaseline = 'middle';
    g.fillStyle = color;
    try { g.letterSpacing = (spacing || 0) + 'px'; } catch (e) {}
    g.fillText(str, x, y);
    try { g.letterSpacing = '0px'; } catch (e) {}
  }

  function arc(cx, cy, r, a0, a1, color, lw) {
    g.strokeStyle = color; g.lineWidth = lw;
    g.beginPath(); g.arc(cx, cy, r, a0, a1); g.stroke();
  }

  function brackets(x, y, w, hh, len, color) {
    g.strokeStyle = color; g.lineWidth = 1.5;
    g.beginPath();
    g.moveTo(x, y + len); g.lineTo(x, y); g.lineTo(x + len, y);
    g.moveTo(x + w - len, y); g.lineTo(x + w, y); g.lineTo(x + w, y + len);
    g.moveTo(x + w, y + hh - len); g.lineTo(x + w, y + hh); g.lineTo(x + w - len, y + hh);
    g.moveTo(x + len, y + hh); g.lineTo(x, y + hh); g.lineTo(x, y + hh - len);
    g.stroke();
  }

  function reactor(cx, cy, R, t, e, mode) {
    // हल्की चमक
    const gl = g.createRadialGradient(cx, cy, R * 0.1, cx, cy, R * 1.6);
    gl.addColorStop(0, rgba(CYAN, 0.16 + 0.16 * e));
    gl.addColorStop(0.5, rgba(BLUE, 0.06 + 0.05 * e));
    gl.addColorStop(1, rgba(BLUE, 0));
    g.fillStyle = gl; g.beginPath(); g.arc(cx, cy, R * 1.6, 0, TAU); g.fill();

    // बाहरी टिक वाला छल्ला
    g.save(); g.translate(cx, cy); g.rotate(t * 0.12);
    for (let i = 0; i < 72; i++) {
      const a = (i / 72) * TAU, long = i % 6 === 0;
      const r0 = R * 1.0, r1 = R * (long ? 1.1 : 1.05);
      g.strokeStyle = long ? rgba(GOLD, 0.85) : rgba(CYAN, 0.45);
      g.lineWidth = long ? 2 : 1;
      g.beginPath(); g.moveTo(Math.cos(a) * r0, Math.sin(a) * r0); g.lineTo(Math.cos(a) * r1, Math.sin(a) * r1); g.stroke();
    }
    g.restore();
    arc(cx, cy, R * 0.97, 0, TAU, rgba(CYAN, 0.25), 1);

    // सुनहरे तीन चाप
    const aA = t * 0.5;
    for (let i = 0; i < 3; i++) {
      const s0 = aA + (i / 3) * TAU;
      arc(cx, cy, R * 0.88, s0, s0 + 1.15, rgba(GOLD, 0.9), 3.5);
    }
    // सियान पाँच चाप, उल्टी दिशा में
    const aB = -t * 0.8;
    for (let i = 0; i < 5; i++) {
      const s0 = aB + (i / 5) * TAU;
      arc(cx, cy, R * 0.76, s0, s0 + 0.62, rgba(CYAN, 0.9), 2.5);
    }
    // टूटी रेखा वाला छल्ला
    g.save(); g.setLineDash([4, 7]);
    arc(cx, cy, R * 0.64, t * 0.3, t * 0.3 + TAU, rgba(BLUE, 0.7), 1.5);
    g.restore();

    // रिएक्टर के दस खंड
    for (let i = 0; i < 10; i++) {
      const a0 = (i / 10) * TAU + 0.07 + t * 0.15;
      const pulse = 0.55 + 0.35 * e * Math.sin(t * 4 + i);
      arc(cx, cy, R * 0.5, a0, a0 + TAU / 10 - 0.14, rgba(CYAN, pulse), R * 0.09);
    }

    // छल्ले पर घूमते कण
    for (let i = 0; i < 12; i++) {
      const a = aB * 0.7 + (i / 12) * TAU;
      g.fillStyle = rgba(WHITE, 0.7);
      g.beginPath(); g.arc(cx + Math.cos(a) * R * 0.7, cy + Math.sin(a) * R * 0.7, 1.6, 0, TAU); g.fill();
    }

    // सुनते समय फैलती तरंग
    if (mode === 'LISTENING' || mode === 'SPEAKING') {
      for (let k = 0; k < 2; k++) {
        const ph = ((t * 0.7) + k * 0.5) % 1;
        arc(cx, cy, R * (0.3 + ph * 0.7), 0, TAU, rgba(CYAN, 0.45 * (1 - ph)), 2);
      }
    }

    // बीच का चमकता केंद्र
    const cr = R * 0.3 * (1 + 0.05 * Math.sin(t * 3) + 0.14 * e);
    const core = g.createRadialGradient(cx, cy, 0, cx, cy, cr * 1.6);
    core.addColorStop(0, rgba(WHITE, 1));
    core.addColorStop(0.35, rgba(CYAN, 0.9));
    core.addColorStop(1, rgba(CYAN, 0));
    g.fillStyle = core; g.beginPath(); g.arc(cx, cy, cr * 1.6, 0, TAU); g.fill();

    // केंद्र में घूमता त्रिकोण
    g.save(); g.translate(cx, cy); g.rotate(-t * 0.6);
    g.strokeStyle = rgba(GOLD, 0.95); g.lineWidth = 1.8;
    g.beginPath();
    for (let i = 0; i < 3; i++) {
      const a = (i / 3) * TAU - Math.PI / 2;
      g[i ? 'lineTo' : 'moveTo'](Math.cos(a) * R * 0.2, Math.sin(a) * R * 0.2);
    }
    g.closePath(); g.stroke();
    g.restore();
  }

  function panel(x, y, w, hh, label, value, color) {
    g.fillStyle = 'rgba(8,28,48,0.55)';
    g.fillRect(x, y, w, hh);
    g.strokeStyle = rgba(CYAN, 0.25); g.lineWidth = 1;
    g.strokeRect(x + 0.5, y + 0.5, w - 1, hh - 1);
    brackets(x, y, w, hh, 10, rgba(color, 0.9));
    text(label, x + 14, y + hh * 0.3, 12, rgba(CYAN, 0.75), 600, 'left', 1.5);
    text(value, x + 14, y + hh * 0.68, Math.min(24, hh * 0.38), '#ffffff', 600, 'left', 0);
  }

  const AGENTS = [["core", ["agent_manager", "agent_registry", "agent_loader", "agent_executor", "agent_scheduler", "agent_router", "agent_orchestrator", "agent_lifecycle"]], ["master_agent", ["master_controller", "command_manager", "task_manager", "decision_engine", "task_delegator", "response_manager"]], ["personal_agent", ["personal_assistant", "daily_planner", "reminder_agent", "calendar_agent", "notification_agent", "personal_memory"]], ["research_agent", ["web_researcher", "information_finder", "fact_checker", "news_researcher", "document_researcher", "report_generator"]], ["coding_agent", ["python_agent", "android_agent", "web_developer_agent", "code_writer", "code_reviewer", "bug_fixer", "debugger", "tester", "code_optimizer"]], ["computer_agent", ["desktop_controller", "application_controller", "keyboard_controller", "mouse_controller", "window_manager", "screen_reader", "file_controller", "terminal_controller"]], ["vision_agent", ["image_analyzer", "object_detector", "face_detector", "camera_agent", "screen_analyzer", "video_analyzer"]], ["voice_agent", ["speech_recognition", "speech_generation", "voice_command", "wake_word", "speaker_recognition", "conversation_agent"]], ["internet_agent", ["web_browser", "web_search", "website_reader", "download_manager", "upload_manager", "network_monitor"]], ["media_agent", ["video_player", "video_editor", "audio_player", "music_manager", "image_editor", "media_converter"]], ["system_agent", ["cpu_monitor", "ram_monitor", "battery_monitor", "storage_manager", "process_manager", "application_manager", "system_optimizer"]], ["security_agent", ["permission_manager", "threat_detector", "privacy_guard", "access_controller", "activity_monitor", "security_auditor"]], ["automation_agent", ["workflow_agent", "task_automation", "app_automation", "file_automation", "scheduled_automation", "smart_home_agent"]], ["communication_agent", ["email_agent", "message_agent", "notification_agent", "contact_manager"]], ["database_agent", ["data_manager", "memory_manager", "history_manager", "knowledge_manager", "backup_agent"]], ["learning_agent", ["feedback_agent", "skill_learning", "behavior_analyzer", "performance_analyzer", "knowledge_updater"]], ["collaboration", ["agent_communication", "task_sharing", "agent_handoff", "team_manager", "result_merger"]], ["tools", ["browser_tools", "computer_tools", "python_tools", "file_tools", "api_tools", "system_tools"]], ["memory", ["short_term", "long_term", "shared_memory", "agent_memory"]], ["workflows", ["task_workflows", "multi_agent_workflows", "automation_workflows"]]];
  const TOTAL_SUB = AGENTS.reduce((n, a) => n + a[1].length, 0);
  const SHORT = {communication_agent: 'COMMS', collaboration: 'COLLAB', automation_agent: 'AUTOMATE', personal_agent: 'PERSONAL', research_agent: 'RESEARCH', computer_agent: 'COMPUTER', security_agent: 'SECURITY', database_agent: 'DATABASE', learning_agent: 'LEARNING', internet_agent: 'INTERNET', workflows: 'FLOWS'};
  const label = k => SHORT[k] || k.replace(/_agent$/, '').toUpperCase();
  const idxOf = k => Math.max(0, AGENTS.findIndex(a => a[0] === k));

  function strip(x, y, w, hh, items) {
    const gap = 8, n = items.length, pw = (w - gap * (n - 1)) / n;
    items.forEach((it, i) => {
      const px = x + i * (pw + gap);
      g.fillStyle = 'rgba(8,28,48,0.55)'; g.fillRect(px, y, pw, hh);
      g.strokeStyle = rgba(CYAN, 0.25); g.lineWidth = 1; g.strokeRect(px + 0.5, y + 0.5, pw - 1, hh - 1);
      text(it[0], px + 8, y + hh * 0.3, 9.5, rgba(CYAN, 0.75), 600, 'left', 1);
      text(it[1], px + 8, y + hh * 0.72, 13, '#ffffff', 600, 'left', 0);
    });
  }

  function agentGrid(x0, y0, w, hh, t, active) {
    const cols = 4, rows = Math.ceil(AGENTS.length / cols), gap = 6;
    const cw = (w - gap * (cols - 1)) / cols;
    const ch = Math.max(40, Math.min(66, (hh - gap * (rows - 1)) / rows));
    AGENTS.forEach((a, i) => {
      const x = x0 + (i % cols) * (cw + gap), y = y0 + Math.floor(i / cols) * (ch + gap);
      const on = i === active;
      g.fillStyle = on ? rgba(CYAN, 0.2) : 'rgba(8,28,48,0.55)'; g.fillRect(x, y, cw, ch);
      g.strokeStyle = on ? rgba(GOLD, 0.95) : rgba(CYAN, 0.22); g.lineWidth = on ? 1.5 : 1;
      g.strokeRect(x + 0.5, y + 0.5, cw - 1, ch - 1);
      if (on) brackets(x, y, cw, ch, 8, rgba(GOLD, 1));
      // नाम: चौड़ाई के हिसाब से छोटा-बड़ा
      const nm = label(a[0]);
      g.font = '600 10px system-ui,Roboto,sans-serif';
      const fs = Math.max(7.5, Math.min(10.5, 10 * (cw - 14) / Math.max(1, g.measureText(nm).width)));
      text(nm, x + cw / 2, y + ch * 0.34, fs, on ? rgba(GOLD, 1) : rgba(CYAN, 0.85), 600, 'center', 0.4);
      text(String(a[1].length), x + cw / 2, y + ch * 0.7, Math.min(20, ch * 0.34), on ? rgba(GOLD, 1) : '#ffffff', 700, 'center', 0);
      // जीवित बिंदु
      const pu = 0.45 + 0.4 * Math.sin(t * 2.2 + i * 0.9);
      g.fillStyle = rgba(on ? GOLD : CYAN, on ? 1 : pu); g.beginPath(); g.arc(x + cw - 7, y + 7, 2.2, 0, TAU); g.fill();
    });
    return ch * rows + gap * (rows - 1);
  }

  function homeActive() {
    const b = document.querySelector('#bar [data-tab="home"]');
    return !b || b.classList.contains('on');
  }

  function frame(now) {
    if (!wrap.isConnected) { document.body.classList.remove('kx-nobar'); return; }
    requestAnimationFrame(frame);
    const home = homeActive();
    document.body.classList.toggle('kx-nobar', home);
    wrap.style.visibility = home ? 'visible' : 'hidden';
    if (!home || document.hidden) return;
    if (!W || Math.abs(W - (wrap.clientWidth || W)) > 1) fit();

    const t = now / 1000;
    const md = (typeof mode === 'string' && mode) || 'IDLE';
    const target = md === 'SPEAKING' ? 1 : md === 'LISTENING' ? 0.6 : md === 'THINKING' ? 0.4 : 0.15;
    en += (target - en) * 0.05;

    g.clearRect(0, 0, W, H);
    g.fillStyle = '#020B18'; g.fillRect(0, 0, W, H);

    // बहुत हल्की बिंदु-जाली
    g.fillStyle = 'rgba(60,225,255,0.07)';
    for (let x = 14; x < W; x += 28) for (let y = 14; y < H; y += 28) g.fillRect(x, y, 1.2, 1.2);
    // तारे
    for (const s of stars) {
      g.fillStyle = 'rgba(210,235,255,' + (0.25 + 0.35 * Math.sin(t * 1.2 + s.p)).toFixed(2) + ')';
      g.beginPath(); g.arc(s.x * W, s.y * H, s.s, 0, TAU); g.fill();
    }

    const cx = W / 2, cy = H * 0.205, R = Math.min(W * 0.25, H * 0.108);

    // ऊपर की पट्टी
    text('J.A.R.V.I.S', cx, H * 0.04, 15, rgba(CYAN, 0.9), 600, 'center', 6);
    let date = '';
    try { date = (typeof st === 'function' && st().date) || ''; } catch (e) {}
    if (date) text(date, cx, H * 0.04 + 20, 11.5, 'rgba(200,220,235,0.6)', 400, 'center', 0.5);

    reactor(cx, cy, R, t, en, md);

    // नाम और स्थिति
    const ny = cy + R * 1.42;
    text('JARVIS', cx, ny, Math.max(22, Math.min(W * 0.075, 32)), '#ffffff', 700, 'center', 7);
    const status = (typeof statusText === 'string' && statusText) || MODE_TEXT[md] || '';
    text(status, cx, ny + 28, 14, rgba(GOLD, 0.95), 500, 'center', 0);

    // समय, बैटरी, नेटवर्क की एक पट्टी
    const side = 16, wAll = W - side * 2;
    const d = new Date();
    let hr = d.getHours(); const ap = hr >= 12 ? 'PM' : 'AM'; hr = hr % 12 || 12;
    const timeStr = hr + ':' + String(d.getMinutes()).padStart(2, '0') + ' ' + ap;
    const bat = batt ? Math.round(batt.level * 100) + '%' + (batt.charging ? ' ⚡' : '') : '—';
    const con = navigator.connection && navigator.connection.effectiveType ? ' ' + navigator.connection.effectiveType.toUpperCase() : '';
    const net = (navigator.onLine ? 'ऑनलाइन' : 'ऑफ़लाइन') + con;
    const sy = ny + 48;
    strip(side, sy, wAll, 36, [['समय', timeStr], ['बैटरी', bat], ['नेटवर्क', net]]);

    // आधी स्क्रीन के नीचे: एजेंटों का पूरा नक्शा
    const hy = sy + 36 + 24;
    // कौन-सा एजेंट अभी सक्रिय: सुनना/बोलना = voice, सोचना = master, खाली = घूमती रोशनी
    const active = (md === 'LISTENING' || md === 'SPEAKING') ? idxOf('voice_agent')
      : md === 'THINKING' ? idxOf('master_agent')
      : Math.floor(t / 1.6) % AGENTS.length;
    text('AGENTS', side, hy, 11, rgba(CYAN, 0.9), 700, 'left', 2);
    text(AGENTS.length + ' GROUPS · ' + TOTAL_SUB + ' SUB-AGENTS', W - side, hy, 10, 'rgba(200,220,235,0.6)', 500, 'right', 0.5);
    const gy = hy + 14, room = H - 34 - gy;
    const used = agentGrid(side, gy, wAll, room, t, active);

    // सक्रिय एजेंट के अंदर के छोटे एजेंट एक-एक करके
    const ag = AGENTS[active], kids = ag[1];
    const kid = kids[Math.floor(t / 1.2) % kids.length];
    text('▸ ' + ag[0] + ' / ' + kid, cx, Math.min(H - 16, gy + used + 18), 11, rgba(GOLD, 0.9), 500, 'center', 0.3);
  }

  window.addEventListener('resize', fit);
  fit();
  requestAnimationFrame(frame);
  return wrap;
}
