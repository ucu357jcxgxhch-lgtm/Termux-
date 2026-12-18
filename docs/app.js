'use strict';
// ---------- फ़ोन के बिना (ब्राउज़र में) जाँचने के लिए नक़ली पुल ----------
function mockBridge() {
  const S = JSON.parse(localStorage.getItem('mock') || '{}');
  const save = () => localStorage.setItem('mock', JSON.stringify(S));
  S.s = S.s || {onboarded:false,volume:80,voiceThreshold:55,faceThreshold:65,onlineVoice:true,voiceLock:true,edgeLight:true,avatar:'orb',termuxDir:'~'};
  S.h = S.h || ['Jarvis: Jarvis online','तुम: यूट्यूब खोलो','Jarvis: हाँ, खोलता हूँ।'];
  return {
    getState:()=>JSON.stringify({version:'4.0',build:4,installed:'3 दिस 2026',webVersion:1,online:true,running:true,mode:'IDLE',
      status:'सुन रहा हूँ',lastError:'',date:'गुरुवार, 3 दिसंबर',time:'2:30 PM',
      perms:{mic:true,camera:false,contacts:false,phone:false,notif:true,notifAccess:false,overlay:false,access:false,termux:false,termuxInstalled:false,battery:false},
      settings:Object.assign({groqSet:false,geminiSet:false,ownerVoice:false,ownerFace:false,memoryCount:2,sceneConsent:false,alwaysOn:true},S.s),
      models:{vosk:true,spk:true,face:false}}),
    getHistory:()=>JSON.stringify(S.h), getMemory:()=>JSON.stringify(['चाबी मेज़ पर है']),
    clearHistory(){S.h=[];save()}, clearMemory(){},
    setBool(k,v){S.s[k]=v;save()}, setInt(k,v){S.s[k]=v;save()}, setStr(k,v){S.s[k]=v;save()}, getStr:()=>'',
    send(t){S.h.push('तुम: '+t);save();return 'ok'}, tapMic(){}, setListening(){}, say(){},
    learnVoice(){}, learnFace(){}, forgetVoice(){}, forgetFace(){}, resetTermuxDir(){}, askPerm(){}, openLink(){},
    pickPhoto(){}, clearPhoto(){}, getPhoto:()=>'', syncWeb(){}, reloadPage(){}, checkApk(){}, installApk(){}
  };
}
const A = window.Android || mockBridge();
const $ = (s, r) => (r || document).querySelector(s);
const st = () => { try { return JSON.parse(A.getState()); } catch (e) { return {perms:{},settings:{},models:{}}; } };
const list = f => { try { return JSON.parse(A[f]()); } catch (e) { return []; } };

function h(tag, props, ...kids) {
  const e = document.createElement(tag);
  for (const k in (props || {})) {
    if (k === 'class') e.className = props[k];
    else if (k.startsWith('on')) e.addEventListener(k.slice(2), props[k]);
    else if (k === 'html') e.innerHTML = props[k];
    else e.setAttribute(k, props[k]);
  }
  for (const c of kids.flat()) if (c != null) e.append(c.nodeType ? c : document.createTextNode(c));
  return e;
}
function toast(t) { const e = $('#toast'); e.textContent = t; e.hidden = false; clearTimeout(toast.t); toast.t = setTimeout(() => e.hidden = true, 2400); }
function modal(box) { const m = $('#modal'); m.innerHTML = ''; m.append(box); m.hidden = false; return () => m.hidden = true; }

// ---------- स्थिति ----------
let tab = 'home', sub = null, mode = 'IDLE', statusText = 'तैयार हो रहा हूँ', overlayLive = false;
const logs = [];

// ---------- फ़ोन से आने वाली ख़बरें ----------
window.Jarvis = {
  onLog(line) { logs.push(line); if (tab === 'chat') drawChat(); if (tab === 'history') drawHistory(); },
  onMode(m) { mode = m; paintMode(); },
  onStatus(t) { statusText = t; const e = $('#status'); if (e) e.textContent = t; },
  onAvatar() { if (tab === 'home' || tab === 'settings') render(); },
  onPerms() { if (tab === 'settings' || tab === 'home') render(); },
  onPhoto() { toast('फ़ोटो लग गई'); render(); },
  onOverlay(v) { overlayLive = v; paintMode(); },
  onInsets(t, b) { document.documentElement.style.setProperty('--top', t + 'px'); document.documentElement.style.setProperty('--bot', b + 'px'); },
  onSynced(changed) { toast(changed ? 'नई स्क्रीन आ गई, फिर से लोड कर रहा हूँ' : 'स्क्रीन पहले से नई है'); if (changed) setTimeout(() => A.reloadPage(), 800); },
  onApkInfo(i) { apkInfo = i; if (sub === 'about') render(); },
  onInstall(msg) { toast(msg); },
  back() { if (sub) { sub = null; render(); return true; } if (tab !== 'home') { go('home'); return true; } return false; }
};
let apkInfo = null;

function paintMode() {
  orbMode = mode;
  const e = $('#edge'); e.className = mode + (overlayLive || !st().settings.edgeLight ? ' off' : '');
  const o = $('.orb'); if (o) o.className = 'orb ' + mode;
}

// ---------- नेविगेशन ----------
function go(t) { tab = t; sub = null; render(); }
document.querySelectorAll('#bar [data-tab]').forEach(b => b.addEventListener('click', () => go(b.dataset.tab)));
$('#mic').addEventListener('click', () => A.tapMic());

function render() {
  document.querySelectorAll('#bar [data-tab]').forEach(b => b.classList.toggle('on', b.dataset.tab === tab));
  const v = $('#view'); v.innerHTML = '';
  if (tab === 'home') v.append(pageHome());
  else if (tab === 'chat') v.append(pageChat());
  else if (tab === 'history') v.append(pageHistory());
  else v.append(sub ? pageSub(sub) : pageSettings());
  paintMode();
}

// ---------- होम ----------
function send(text) {
  text = (text || '').trim(); if (!text) return;
  const r = A.send(text);
  if (r === 'off') toast('सुनना चालू हो रहा है, थोड़ी देर बाद फिर कहिए');
}
function askBox(id) {
  const inp = h('input', {id, placeholder: 'कुछ भी पूछो या कहो...', autocomplete: 'off'});
  const go1 = () => { send(inp.value); inp.value = ''; };
  inp.addEventListener('keydown', e => { if (e.key === 'Enter') go1(); });
  return h('div', {class: 'ask'}, h('span', {}, '✨'), inp, h('button', {onclick: go1}, '➤'));
}
// घूमता गोला: बोलते समय लाल और बिखरता, सुनते समय हरा, ख़ाली समय नीला
let orbMode = 'IDLE';
function orbCanvas() {
  const c = h('canvas', {class: 'orbc', width: 520, height: 520});
  const g = c.getContext('2d');
  const N = 520, pts = [];
  for (let i = 0; i < N; i++) {
    const y = 1 - (i / (N - 1)) * 2, r = Math.sqrt(1 - y * y), t = Math.PI * (3 - Math.sqrt(5)) * i;
    pts.push({x: Math.cos(t) * r, y, z: Math.sin(t) * r, s: Math.random() - 0.5, p: Math.random() * 6.28});
  }
  const col = {IDLE: [42, 212, 197], LISTENING: [57, 255, 20], SPEAKING: [255, 59, 48]};
  let rot = 0, spread = 0, wait = 0;
  function frame() {
    if (!c.isConnected) { if (++wait > 300) return; requestAnimationFrame(frame); return; }
    wait = 0;
    const want = orbMode === 'SPEAKING' ? 1 : orbMode === 'LISTENING' ? 0.5 : 0;
    spread += (want - spread) * 0.04;
    rot += 0.008;
    g.clearRect(0, 0, 520, 520);
    const R = 190, cx = 260, cy = 260, cs = Math.cos(rot), sn = Math.sin(rot);
    const tilt = 0.35, ct = Math.cos(tilt), st = Math.sin(tilt);
    const [r0, g0, b0] = col[orbMode] || col.IDLE;
    const now = performance.now() / 1000;
    const arr = pts.map(q => {
      const k = 1 + spread * (q.s * 1.6 + 0.25 * Math.sin(now * 3 + q.p));
      const x = q.x * k * cs + q.z * k * sn, z = -q.x * k * sn + q.z * k * cs, y = q.y * k;
      const y2 = y * ct - z * st, z2 = y * st + z * ct;
      return {x: cx + x * R, y: cy + y2 * R, d: (z2 + 1.5) / 2.5};
    });
    arr.sort((a, b) => a.d - b.d);
    for (const p of arr) {
      g.fillStyle = `rgba(${r0},${g0},${b0},${0.25 + 0.75 * p.d})`;
      g.beginPath(); g.arc(p.x, p.y, 1.2 + 2.2 * p.d, 0, 6.283); g.fill();
    }
    requestAnimationFrame(frame);
  }
  requestAnimationFrame(frame);
  return c;
}

function pageHome() {
  const s = st(), photo = A.getPhoto();
  const hero = h('div', {class: 'hero'});
  if (s.settings.avatar === 'kalmex' && typeof kalmexCanvas === 'function') {
    // पूरी स्क्रीन का बैकग्राउंड: पेज के पीछे, बाकी बटन ऊपर रहते हैं
    document.body.classList.add('kalmex-on');
    if (!document.getElementById('kalmex-bg')) { const k = kalmexCanvas(); k.id = 'kalmex-bg'; document.body.prepend(k); }
    hero.append(h('div', {class: 'kalmex-space'}));
  } else {
    document.body.classList.remove('kalmex-on');
    const old = document.getElementById('kalmex-bg'); if (old) old.remove();
    if (s.settings.avatar === 'girl') hero.append(h('img', {src: 'girl_full.png'}), orbCanvas());
    else if (photo && s.settings.avatar === 'photo') hero.append(h('img', {src: photo}));
    else hero.append(orbCanvas());
  }
  const quick = [['▶️', 'यूट्यूब', 'यूट्यूब खोलो'], ['📸', 'इंस्टाग्राम', 'इंस्टाग्राम खोलो'], ['🛍️', 'प्ले स्टोर', 'प्ले स्टोर खोलो'],
    ['📷', 'फोटो', 'फोटो खींचो'], ['🕒', 'समय', 'समय बताओ'], ['👤', 'पहचानो', 'मुझे पहचानो']];
  // KALMEX स्क्रीन: सिर्फ़ बादल, बाकी बटन और लिखाई नहीं
  const kal = s.settings.avatar === 'kalmex';
  const el = kal ? h('div', {}, h('h1', {}, ''), hero) : h('div', {}, h('h1', {}, 'Jarvis'), hero,
    h('div', {class: 'status', id: 'status'}, statusText),
    h('div', {class: 'hint'}, 'दबाओ और बोलो'),
    h('button', {class: 'talk', onclick: () => A.tapMic()}, '🎤', h('small', {}, 'बोलो')),
    askBox('ask1'),
    h('div', {class: 'chips'}, quick.map(q => h('button', {class: 'chip', onclick: () => send(q[2])}, h('b', {}, q[0]), q[1]))));
  if (!s.perms.access && !localStorage.getItem('accAsked')) setTimeout(accDialog, 600);
  return el;
}
function accDialog() {
  if (!$('#modal').hidden) return;
  localStorage.setItem('accAsked', '1');
  const close = modal(h('div', {class: 'box'},
    h('h3', {}, 'एक्सेसिबिलिटी चालू करो'),
    h('p', {}, 'दूसरे ऐप में लिखने, बटन दबाने और स्क्रॉल करने के लिए Jarvis को एक्सेसिबिलिटी चाहिए। सूची में Jarvis ढूँढकर उसे चालू कर दीजिए।'),
    h('p', {}, 'स्विच धूसर हो या "Restricted setting" लिखा हो तो: ऐप की जानकारी खोलो → ऊपर तीन बिंदु → "Allow restricted settings" → फिर लौटकर चालू करो।'),
    h('button', {class: 'btn', onclick: () => A.askPerm('appinfo')}, 'ऐप की जानकारी खोलो'),
    h('div', {class: 'btns'}, h('button', {class: 'btn', onclick: () => close()}, 'बाद में'),
      h('button', {class: 'btn main', onclick: () => { close(); A.askPerm('access'); }}, 'चालू करो'))));
}

// ---------- चैट और हिस्ट्री ----------
function bubble(l) {
  if (l.startsWith('तुम: ')) return h('div', {class: 'msg me'}, l.slice(5));
  if (l.startsWith('Jarvis: ')) return h('div', {class: 'msg ai'}, l.slice(8));
  return h('div', {class: 'msg sys'}, l);
}
function pageChat() {
  const box = h('div', {class: 'log', id: 'chatlog'});
  const w = h('div', {}, h('h1', {}, 'चैट'), box, h('div', {class: 'chatask'}, askBox('ask2')));
  setTimeout(drawChat, 0);
  return w;
}
function drawChat() {
  const box = $('#chatlog'); if (!box) return;
  const all = list('getHistory').slice(-40);
  box.innerHTML = '';
  if (!all.length) box.append(h('div', {class: 'empty'}, 'अभी कोई बात नहीं हुई। कुछ बोलकर देखो।'));
  all.forEach(l => box.append(bubble(l)));
  const v = $('#view'); v.scrollTop = v.scrollHeight;
}
function pageHistory() {
  const q = h('input', {class: 'search', placeholder: 'खोजो...'});
  q.addEventListener('input', drawHistory);
  const w = h('div', {}, h('h1', {}, 'हिस्ट्री'), h('p', {class: 'sub'}, 'सारी पुरानी बातें'), q,
    h('div', {id: 'histlog', class: 'log'}),
    h('button', {class: 'btn warn', onclick: () => { A.clearHistory(); drawHistory(); toast('साफ़ हो गई'); }}, 'हिस्ट्री साफ़ करो'));
  setTimeout(drawHistory, 0);
  return w;
}
function drawHistory() {
  const box = $('#histlog'); if (!box) return;
  const q = (($('.search') || {}).value || '').trim();
  const all = list('getHistory').filter(l => !q || l.includes(q)).reverse();
  box.innerHTML = '';
  if (!all.length) box.append(h('div', {class: 'empty'}, 'कुछ नहीं मिला'));
  all.forEach(l => box.append(bubble(l)));
}

// ---------- Settings की मदद करने वाले टुकड़े ----------
function row(icon, title, subt, right, onclick) {
  return h('button', {class: 'row', onclick}, h('div', {class: 'ico'}, icon),
    h('div', {class: 't'}, h('b', {}, title), subt ? h('span', {}, subt) : null), right || h('span', {class: 'arrow'}, '›'));
}
function pill(text, ok) { return h('span', {class: 'pill' + (ok ? ' ok' : '')}, text); }
function toggle(icon, title, subt, key, on) {
  const sw = h('div', {class: 'sw' + (on ? ' on' : '')});
  return row(icon, title, subt, sw, () => { on = !on; A.setBool(key, on); sw.classList.toggle('on', on); });
}
function stepper(title, key, val, min, max, stepBy, unit) {
  const lab = h('b', {}, val + (unit || ''));
  const set = d => { val = Math.max(min, Math.min(max, val + d)); A.setInt(key, val); lab.textContent = val + (unit || ''); };
  return h('div', {class: 'row step'}, h('div', {class: 't'}, h('b', {}, title)),
    h('div', {}, h('button', {onclick: () => set(-stepBy)}, '−'), lab, h('button', {onclick: () => set(stepBy)}, '+')));
}
function permRow(icon, title, subt, name, on) {
  return row(icon, title, subt, on ? pill('चालू ✓', true) : h('span', {class: 'pill'}, 'चालू करो'), () => { if (!on) A.askPerm(name); else toast('पहले से चालू है'); });
}
function keyBlock(title, key, setFlag, helpUrl, helpText) {
  const inp = h('input', {type: 'password', placeholder: 'यहाँ चाबी चिपकाओ', autocomplete: 'off'});
  const msg = h('div', {class: 'note'}, setFlag ? 'सेव है ✓' : 'अभी खाली है');
  return h('div', {class: 'card keybox'}, h('b', {}, title), inp,
    h('div', {class: 'btns'},
      h('button', {class: 'btn', onclick: () => { inp.type = inp.type === 'password' ? 'text' : 'password'; if (!inp.value) inp.value = A.getStr(key); }}, 'दिखाओ'),
      h('button', {class: 'btn main', onclick: () => { A.setStr(key, inp.value); msg.textContent = inp.value.trim() ? 'सेव है ✓' : 'खाली'; toast('सेव हो गया'); }}, 'सेव'),
      h('button', {class: 'btn warn', onclick: () => { A.setStr(key, ''); inp.value = ''; msg.textContent = 'हटा दी'; }}, 'हटाओ')),
    msg, h('button', {class: 'btn', onclick: () => A.openLink(helpUrl)}, helpText));
}

// ---------- Settings की सूची ----------
function pageSettings() {
  const s = st(), p = s.perms, c = s.settings;
  const grp = (name, rows) => [h('h2', {}, name), h('div', {class: 'card'}, rows)];
  const keys = (c.groqSet ? 1 : 0) + (c.geminiSet ? 1 : 0);
  return h('div', {}, h('h1', {}, 'सेटिंग'), h('p', {class: 'sub'}, 'अपने हिसाब से Jarvis बनाओ'),
    row('🧠', 'Jarvis', 'आपका अपना सहायक · v' + (s.version || ''), null, () => { sub = 'about'; render(); }),
    ...grp('AI सेटिंग', [
      row('🔑', 'कनेक्शन', 'Groq और Gemini की चाबी', keys == 2 ? pill('दोनों ✓', true) : h('span', {class: 'pill'}, 'चाबी डालो'), () => { sub = 'keys'; render(); }),
      row('🗣️', 'आवाज़ और भाषा', 'जवाब की आवाज़, मेरी आवाज़', null, () => { sub = 'voice'; render(); }),
      row('💾', 'चैट और याददाश्त', c.memoryCount + ' बातें याद हैं', null, () => { sub = 'memory'; render(); }),
      row('🤖', 'एजेंट', 'पाँच एजेंट, उनके दिमाग और डिज़ाइन', null, () => { sub = 'agents'; render(); })]),
    ...grp('ऐप सेटिंग', [
      row('🎨', 'रूप-रंग', 'फ़ोटो, गोला, किनारे की रोशनी', null, () => { sub = 'look'; render(); }),
      row('⌨️', 'वॉइस कीबोर्ड', 'किसी भी ऐप में बोलकर लिखना', p.access ? pill('चालू ✓', true) : h('span', {class: 'pill'}, 'चालू करो'), () => { sub = 'keyboard'; render(); }),
      row('📞', 'फ़ोन कंट्रोल', 'अनुमतियाँ, कॉल, कैमरा, Termux', null, () => { sub = 'phone'; render(); }),
      row('⭐', 'Pro कमांड', 'YouTube, WhatsApp, मीडिया और ऑटोमेशन', null, () => { sub = 'pro'; render(); }),
      row('🛡️', 'सिर्फ़ मेरी आवाज़ और चेहरा', 'ताला और पहचान', null, () => { sub = 'lock'; render(); })]),
    ...grp('जानकारी', [
      row('ℹ️', 'अपडेट और जानकारी', 'संस्करण, नया आया या नहीं', null, () => { sub = 'about'; render(); })]));
}

function pageSub(name) {
  const s = st(), p = s.perms, c = s.settings, m = s.models;
  const titles = {keys: 'कनेक्शन', voice: 'आवाज़ और भाषा', memory: 'चैट और याददाश्त', agents: 'एजेंट', look: 'रूप-रंग', keyboard: 'वॉइस कीबोर्ड', phone: 'फ़ोन कंट्रोल', pro: 'Pro कमांड', lock: 'सिर्फ़ मेरी आवाज़ और चेहरा', about: 'अपडेट और जानकारी'};
  const w = h('div', {}, h('div', {class: 'top'}, h('button', {class: 'back', onclick: () => { sub = null; render(); }}, '←'), h('h1', {}, titles[name])));
  const add = (...x) => w.append(...x.filter(Boolean));
  if (name === 'keys') {
    add(h('p', {class: 'sub'}, 'चाबियाँ सिर्फ़ इसी फ़ोन में रहती हैं, कहीं और नहीं जातीं।'),
      keyBlock('Groq चाबी (तेज़ और सही सुनने के लिए)', 'groqKey', c.groqSet, 'https://console.groq.com/keys', 'Groq की चाबी बनाओ'),
      h('div', {style: 'height:12px'}),
      keyBlock('Gemini चाबी (आवाज़ और फ़ोटो के लिए)', 'geminiKey', c.geminiSet, 'https://aistudio.google.com/apikey', 'Gemini की चाबी बनाओ'),
      h('div', {style: 'height:12px'}),
      keyBlock('GitHub टोकन (बोलकर ऐप बनाने के लिए)', 'githubToken', c.githubSet, 'https://github.com/settings/personal-access-tokens/new', 'GitHub टोकन बनाओ'));
  } else if (name === 'voice') {
    add(h('div', {class: 'card'}, toggle('🌐', 'ऑनलाइन आवाज़ (Gemini)', 'अच्छी आवाज़, नेट चाहिए', 'onlineVoice', c.onlineVoice),
      stepper('आवाज़ की ऊँचाई', 'volume', c.volume, 0, 100, 10, '%')),
      h('button', {class: 'btn', onclick: () => A.say('नमस्ते, यह आवाज़ की जाँच है')}, '🔊 आवाज़ जाँचो'),
      h('h2', {}, 'मेरी आवाज़'),
      h('div', {class: 'card'}, row('🎙️', 'मेरी आवाज़ सीखो', c.ownerVoice ? 'आपकी आवाज़ याद है ✓' : 'अभी सिखाई नहीं', null, () => { A.learnVoice(); toast('अब तीन वाक्य बोलिए'); }),
        row('🧽', 'आवाज़ भूल जाओ', null, null, () => { A.forgetVoice(); toast('भूल गया'); render(); })),
      h('div', {class: 'note'}, 'भाषा: हिंदी और अंग्रेज़ी दोनों। सुनने की भाषा Groq Whisper अपने आप पहचानता है।'),
      s.lastError ? h('div', {class: 'mono'}, 'आख़िरी गड़बड़: ' + s.lastError) : null);
  } else if (name === 'memory') {
    const mem = list('getMemory');
    add(h('div', {class: 'card'}, mem.length ? mem.slice(-30).reverse().map(x => h('div', {class: 'row'}, h('div', {class: 't'}, h('b', {}, x)))) : h('div', {class: 'empty'}, 'कुछ याद नहीं। कहिए: "याद रखो ..."')),
      h('button', {class: 'btn warn', onclick: () => { A.clearMemory(); toast('याद साफ़'); render(); }}, 'याद की बातें साफ़ करो'),
      h('button', {class: 'btn warn', onclick: () => { A.clearHistory(); toast('चैट साफ़'); }}, 'चैट साफ़ करो'));
  } else if (name === 'agents') {
    const AGS = [
      ['जार्विस', 'मुख्य सहायक · योजना और काम बाँटना'],
      ['ज़ोया', 'रचनात्मक · शायरी, कहानी, कविता'],
      ['लिया', 'खोज · जानकारी और तुलना'],
      ['स्टोन', 'कोडर · ऐप और वेबसाइट'],
      ['माया', 'साथी · दिनचर्या और हौसला']];
    add(h('p', {class: 'sub'}, 'हर एजेंट का अपना दिमाग और अपनी अलग याददाश्त है। बोलिए "पहला नंबर को ओपन करो", फिर जो बोलेंगे वह उसी से बात होगी। "लिया, यह याद रखो ..." कहने पर बात उसकी डायरी में हमेशा के लिए लिख जाती है। "एजेंट बंद" से बात ख़त्म।'),
      ...AGS.map((a, i) => h('div', {class: 'card'},
        h('img', {src: 'agents/' + (i + 1) + '.jpg', style: 'width:100%;border-radius:10px;display:block'}),
        row('🧠', a[0], a[1] + ' · याद: ' + (A.agentMemoryCount ? A.agentMemoryCount(i + 1) : 0) + ' बातें · डायरी: ' + (A.agentFactCount ? A.agentFactCount(i + 1) : 0), null, () => { if (window.kxOpen) kxOpen(i + 1); }),
        h('button', {class: 'btn warn', onclick: () => { if (A.clearAgentMemory) A.clearAgentMemory(i + 1); toast(a[0] + ' की यादें साफ़'); render(); }}, 'यादें साफ़ करो'))));
  } else if (name === 'look') {
    const ph = !!A.getPhoto();
    add(h('div', {class: 'card'}, row('👧', 'लड़की वाली फ़ोटो', 'होम पर यही दिखेगी', c.avatar === 'girl' ? pill('चुना ✓', true) : h('span', {class: 'pill'}, 'चुनो'), () => { A.setStr('avatar', 'girl'); render(); }),
      row('🔵', 'गोला', 'घूमता गोला दिखाओ', c.avatar === 'orb' ? pill('चुना ✓', true) : h('span', {class: 'pill'}, 'चुनो'), () => { A.setStr('avatar', 'orb'); render(); }),
      row('🌌', 'KALMEX स्क्रीन', 'कणों वाला 3D AI ऑब्जेक्ट', c.avatar === 'kalmex' ? pill('चुना ✓', true) : h('span', {class: 'pill'}, 'चुनो'), () => { A.setStr('avatar', 'kalmex'); render(); }),
      row('🖼️', 'मेरी फ़ोटो', ph ? 'फ़ोटो लगी है' : 'पहले फ़ोटो चुनो', c.avatar !== 'orb' && ph ? pill('चुना ✓', true) : h('span', {class: 'pill'}, 'चुनो'), () => { if (ph) { A.setStr('avatar', 'photo'); render(); } else A.pickPhoto(); })),
      h('button', {class: 'btn main', onclick: () => { A.pickPhoto(); A.setStr('avatar', 'photo'); }}, '📷 गैलरी से फ़ोटो चुनो'),
      ph ? h('button', {class: 'btn warn', onclick: () => { A.clearPhoto(); A.setStr('avatar', 'orb'); render(); }}, 'फ़ोटो हटाओ') : null,
      h('div', {class: 'note'}, 'फ़ोटो सिर्फ़ इसी फ़ोन में रहती है, कहीं भेजी नहीं जाती। खड़ी और गहरी पृष्ठभूमि वाली फ़ोटो अच्छी दिखती है।'),
      h('h2', {}, 'किनारे की रोशनी'),
      h('div', {class: 'card'}, toggle('💡', 'रोशनी', 'बोलते समय लाल, सुनते समय हरी, ख़ाली नीली', 'edgeLight', c.edgeLight),
        permRow('🪟', 'दूसरे ऐप के ऊपर दिखाओ', 'यूट्यूब, इंस्टाग्राम के ऊपर भी', 'overlay', p.overlay)));
  } else if (name === 'keyboard') {
    add(h('p', {class: 'sub'}, 'एक्सेसिबिलिटी चालू होने पर आप कह सकते हैं: "लिखो ...", "मिटाओ", "स्क्रॉल नीचे", "वापस जाओ", "होम जाओ", "बटन दबाओ ...", "अगली रील", "लाइक करो"।'),
      h('div', {class: 'card'}, permRow('♿', 'एक्सेसिबिलिटी', p.access ? 'चालू है' : 'अभी बंद है', 'access', p.access)),
      h('button', {class: 'btn', onclick: () => A.askPerm('access')}, 'एक्सेसिबिलिटी सेटिंग खोलो'),
      h('button', {class: 'btn', onclick: () => A.askPerm('appinfo')}, 'स्विच धूसर है? ऐप की जानकारी खोलो'),
      h('div', {class: 'note'}, 'Restricted setting दिखे तो: ऐप की जानकारी → ऊपर तीन बिंदु → "Allow restricted settings" → लौटकर स्विच चालू करो।'));
  } else if (name === 'pro') {
    add(h('p', {class: 'sub'}, 'ये एडवांस कमांड अलग सूची में हैं। कुछ कामों के लिए Accessibility या Notification Access चालू होना ज़रूरी है। कोई भुगतान या Pro सदस्यता अभी लागू नहीं है।'),
      h('div', {class: 'card'},
        row('▶️', 'YouTube गाना', '“यूट्यूब पर अरिजीत का गाना चलाओ”', null, () => send('यूट्यूब पर अरिजीत का गाना चलाओ')),
        row('⏯️', 'मीडिया कंट्रोल', '“गाना रोक दो” · “अगला गाना” · “वीडियो चलाओ”', null, () => send('गाना रोक दो')),
        row('💬', 'WhatsApp संदेश', '“व्हाट्सएप पर नमस्ते भेजो” — संपर्क चुनकर Send दबाएँ', null, () => send('व्हाट्सएप पर नमस्ते भेजो')),
        row('🔊', 'आने वाले संदेश पढ़ना', 'Notification Access चालू होने पर WhatsApp सूचना बोलेगा', p.notifAccess ? pill('चालू ✓', true) : h('span', {class: 'pill'}, 'अनुमति दो'), () => A.askPerm('notif_access')),
        row('📞', 'कॉल की घोषणा', 'फोन ऐप की आने वाली कॉल सूचना बोलेगा', p.notifAccess ? pill('चालू ✓', true) : h('span', {class: 'pill'}, 'अनुमति दो'), () => A.askPerm('notif_access')),
        row('♿', 'स्क्रीन कंट्रोल', '“लिखो…”, “बटन दबाओ…”, “स्क्रॉल नीचे”', p.access ? pill('चालू ✓', true) : h('span', {class: 'pill'}, 'अनुमति दो'), () => A.askPerm('access'))),
      h('button', {class: 'btn main', onclick: () => A.askPerm('notif_access')}, 'Notification Access सेटिंग खोलो'),
      h('div', {class: 'note'}, 'गोपनीयता: Notification Access देने पर Jarvis नोटिफ़िकेशन का शीर्षक और संदेश पढ़ सकता है। OTP/निजी संदेश भी सूचना में दिख सकते हैं; अनुमति तभी दें जब आप सहज हों। WhatsApp संदेश अपने-आप नहीं भेजेगा।'));
  } else if (name === 'phone') {
    add(h('div', {class: 'card'},
      permRow('🎤', 'माइक', 'सुनने के लिए', 'mic', p.mic), permRow('📷', 'कैमरा', 'फोटो और चेहरा', 'camera', p.camera),
      permRow('👥', 'Contacts', 'नाम से नंबर ढूँढना', 'contacts', p.contacts), permRow('📞', 'फ़ोन कॉल', 'सीधे कॉल लगाना', 'phone', p.phone),
      permRow('🔔', 'नोटिफ़िकेशन', 'सेवा की सूचना', 'notif', p.notif), row('🔊', 'नोटिफ़िकेशन पढ़ने की अनुमति', p.notifAccess ? 'चालू है' : 'बंद है', p.notifAccess ? pill('चालू ✓', true) : h('span', {class: 'pill'}, 'चालू करो'), () => A.askPerm('notif_access')), permRow('🪟', 'दूसरे ऐप के ऊपर', 'किनारे की रोशनी', 'overlay', p.overlay),
      permRow('♿', 'एक्सेसिबिलिटी', 'लिखना, दबाना, स्क्रॉल', 'access', p.access), permRow('🔋', 'बैटरी की रोक हटाओ', '24 घंटे चलाने के लिए', 'battery', p.battery)),
      h('button', {class: 'btn main', onclick: () => A.askPerm('all')}, 'सब अनुमतियाँ एक साथ माँगो'),
      h('div', {class: 'note'}, 'बोलो: "मम्मी को फोन लगाओ" · "व्हाट्सएप खोलो" · "प्ले स्टोर खोलो" · "यूट्यूब पर गाना खोजो"'),
      h('h2', {}, 'Termux'),
      h('div', {class: 'card'}, row('🖥️', 'Termux', (p.termuxInstalled ? 'मिला' : 'नहीं मिला') + ' · फ़ोल्डर: ' + c.termuxDir, p.termux ? pill('तैयार ✓', true) : h('span', {class: 'pill'}, 'अनुमति दो'), () => A.askPerm('termux')),
        row('🏠', 'फ़ोल्डर घर (~) पर लौटाओ', null, null, () => { A.resetTermuxDir(); render(); })),
      h('div', {class: 'mono'}, 'Termux में एक बार:\necho "allow-external-apps=true" >> ~/.termux/termux.properties\ntermux-reload-settings'),
      h('button', {class: 'btn', onclick: () => A.askPerm('appinfo')}, 'इस ऐप की सारी अनुमतियाँ खोलो'));
  } else if (name === 'lock') {
    add(h('div', {class: 'card'}, toggle('🔒', 'आवाज़ का ताला', 'सिर्फ़ मेरी आवाज़ पर चले', 'voiceLock', c.voiceLock),
      stepper('आवाज़ सख़्ती (कम = सख़्त)', 'voiceThreshold', c.voiceThreshold, 20, 95, 5, ''),
      row('🎙️', 'मेरी आवाज़ सीखो', c.ownerVoice ? 'याद है ✓' : 'अभी सिखाई नहीं', null, () => { A.learnVoice(); toast('अब तीन वाक्य बोलिए'); }),
      row('🧽', 'आवाज़ भूल जाओ', null, null, () => { A.forgetVoice(); render(); })),
      h('h2', {}, 'चेहरा'),
      h('div', {class: 'card'}, stepper('चेहरा सख़्ती (ज़्यादा = सख़्त)', 'faceThreshold', c.faceThreshold, 30, 95, 5, ''),
        row('🙂', 'मेरा चेहरा सीखो', c.ownerFace ? 'याद है ✓' : 'अभी सिखाया नहीं', null, () => A.learnFace()),
        row('🧽', 'चेहरा भूल जाओ', null, null, () => { A.forgetFace(); render(); }),
        toggle('🌐', 'फ़ोटो Gemini को भेजने की मंज़ूरी', '"मैं कहाँ बैठा हूँ" के लिए', 'sceneConsent', c.sceneConsent)),
      h('div', {class: 'note'}, 'Jarvis सिर्फ़ आपकी आवाज़ और आपके चेहरे को पहचानता है। फ़ोन की लॉक स्क्रीन वह नहीं खोलता, और कैमरा हमेशा स्क्रीन पर दिखकर खुलता है।'));
  } else if (name === 'about') {
    const i = apkInfo;
    add(h('div', {class: 'card'},
      row('📅', s.date || '', s.time || '', null, () => {}),
      row('📦', 'ऐप संस्करण ' + s.version, 'build ' + s.build + ' · इंस्टॉल: ' + s.installed, null, () => {}),
      row('🖼️', 'स्क्रीन संस्करण ' + s.webVersion, 'स्क्रीनें इंटरनेट से अपने आप आती हैं', null, () => {}),
      row('🌐', 'इंटरनेट', s.online ? 'जुड़ा है' : 'नहीं जुड़ा', s.online ? pill('✓', true) : pill('✗'), () => {}),
      row('🎤', 'सुनना', s.running ? 'चालू है' : 'बंद है', null, () => { A.setListening(!s.running); setTimeout(render, 600); }),
      row('🧩', 'मॉडल', 'हिंदी ' + (m.vosk ? '✓' : '✗') + ' · आवाज़ ' + (m.spk ? '✓' : '✗') + ' · चेहरा ' + (m.face ? '✓' : 'पहली बार बनेगा'), null, () => {})),
      h('button', {class: 'btn main', onclick: () => { toast('नई स्क्रीन देख रहा हूँ...'); A.syncWeb(); }}, '🔄 नई स्क्रीन लाओ'),
      h('button', {class: 'btn', onclick: () => { apkInfo = null; toast('नया ऐप देख रहा हूँ...'); A.checkApk(); }}, '📦 नया ऐप (APK) है या नहीं?'),
      i ? h('div', {class: 'card keybox', style: 'margin-top:10px'},
        i.error ? 'जाँच नहीं हो पाई: ' + i.error : (i.newer ? 'नया ऐप मौजूद है (' + i.when + ')' : 'आपके पास सबसे नया ऐप है ✓'),
        i.newer && i.url ? h('button', {class: 'btn main', onclick: () => A.installApk(i.url)}, 'डाउनलोड करके इंस्टॉल करो') : null) : null,
      s.lastError ? h('div', {class: 'mono'}, 'आख़िरी गड़बड़: ' + s.lastError) : null);
  }
  return w;
}

// ---------- शुरू की स्क्रीन ----------
function onboarding() {
  let n = 0;
  const slides = [
    ['Jarvis से मिलो', 'अपने फ़ोन से दोस्त की तरह बात करो, हिंदी, अंग्रेज़ी या दोनों में।'],
    ['बस बोलो', 'ऐप खोलो, गाना लगाओ, फोन करो, फोटो खींचो। कोई जगाने वाला शब्द नहीं चाहिए।'],
    ['सिर्फ़ तुम्हारा', 'Jarvis सिर्फ़ तुम्हारी आवाज़ और तुम्हारा चेहरा पहचानता है। चाबियाँ इसी फ़ोन में रहती हैं।'],
    ['Jarvis को मदद करने दो', 'हर अनुमति अपनी मर्ज़ी की है, बाद में Settings में बदल सकते हो।']
  ];
  const root = h('div', {class: 'ob'});
  const done = () => { A.setBool('onboarded', true); root.remove(); A.askPerm('mic'); render(); };
  function draw() {
    root.innerHTML = '';
    root.append(h('div', {class: 'dots'}, slides.map((_, i) => h('i', {class: i <= n ? 'on' : ''}))),
      n < 3 ? h('button', {class: 'skip', onclick: () => { n = 3; draw(); }}, 'छोड़ो') : h('div', {style: 'height:30px'}));
    const mid = h('div', {class: 'mid'}, h('div', {class: 'orb ' + (n === 1 ? 'LISTENING' : '')}), h('h1', {}, slides[n][0]), h('p', {}, slides[n][1]));
    if (n === 3) {
      mid.append(h('div', {class: 'card perm'},
        [['🎤', 'माइक', 'ताकि Jarvis सुन सके', 'mic'], ['👥', 'Contacts', 'नाम से नंबर ढूँढना', 'contacts'], ['📞', 'फ़ोन कॉल', 'सीधे कॉल लगाना', 'phone'], ['🔔', 'नोटिफ़िकेशन', 'सेवा की सूचना', 'notif'], ['📷', 'कैमरा', 'फोटो और चेहरा', 'camera']]
          .map(x => row(x[0], x[1], x[2], h('span', {class: 'pill'}, 'दो'), () => A.askPerm(x[3])))));
    }
    root.append(mid);
    if (n < 3) root.append(h('button', {class: 'btn main', onclick: () => { n++; draw(); }}, 'आगे'));
    else root.append(h('button', {class: 'btn main', onclick: () => { A.askPerm('all'); setTimeout(done, 400); }}, 'सब दो'),
      h('button', {class: 'btn', onclick: done}, 'अभी नहीं'));
  }
  draw();
  document.body.append(root);
}

// ---------- शुरू ----------
const s0 = st();
if (!s0.settings || !s0.settings.onboarded) onboarding();
statusText = s0.status || statusText;
mode = s0.mode || 'IDLE';
render();
setInterval(() => { if (tab === 'home' && !sub) { const e = $('#status'); if (e) e.textContent = st().status || statusText; } }, 3000);
