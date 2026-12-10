class Component extends DCLogic {
  constructor(props) {
    super(props);
    const N = [
      ['you', 'You', 'payer', 3800], ['muse', 'Muse', 'ai', 4600], ['errand', 'AI Agent', 'ai', 2100],
      ['c1', '••4417', 'card', 4600], ['c2', '••0932', 'card', 3800], ['c3', '••7781', 'card', 2100],
      ['food', 'Food', 'cat', 3000], ['home', 'Home', 'cat', 3500], ['fashion', 'Fashion', 'cat', 2600], ['other', 'Other', 'cat', 1400],
      ['taco', 'Taco Bell', 'shop', 1200], ['grab', 'GrabFood', 'shop', 900], ['seven', '7-Eleven', 'shop', 500], ['starbucks', 'Starbucks', 'shop', 400],
      ['amazon', 'Amazon', 'shop', 1700], ['ikea', 'IKEA', 'shop', 900], ['shopee', 'Shopee', 'shop', 500], ['homepro', 'HomePro', 'shop', 400],
      ['uniqlo', 'Uniqlo', 'shop', 1900], ['hm', 'H&M', 'shop', 400], ['zara', 'Zara', 'shop', 300],
      ['netflix', 'Netflix', 'shop', 430], ['agoda', 'Agoda', 'shop', 520], ['spotify', 'Spotify', 'shop', 450]
    ];
    const E = [['you', 'c1', 1500], ['you', 'c2', 2300], ['muse', 'c1', 3100], ['muse', 'c2', 1500], ['errand', 'c3', 2100],
      ['c1', 'food', 3000], ['c1', 'home', 1000], ['c1', 'other', 600], ['c2', 'fashion', 2000], ['c2', 'home', 1300], ['c2', 'other', 500], ['c3', 'home', 1200], ['c3', 'fashion', 600], ['c3', 'other', 300],
      ['food', 'taco', 1200], ['food', 'grab', 900], ['food', 'seven', 500], ['food', 'starbucks', 400],
      ['home', 'amazon', 1700], ['home', 'ikea', 900], ['home', 'shopee', 500], ['home', 'homepro', 400],
      ['fashion', 'uniqlo', 1900], ['fashion', 'hm', 400], ['fashion', 'zara', 300],
      ['other', 'netflix', 430], ['other', 'agoda', 520], ['other', 'spotify', 450]];
    let seed = 3; const rnd = () => { seed = (seed * 16807) % 2147483647; return (seed - 1) / 2147483646; };
    this.rnd = rnd;
    this.nodes = N.map(([id, name, type, amt]) => ({ id, name, type, amt, x: 0, y: 0, z: 0, vx: 0, vy: 0, vz: 0, sx: 182, sy: 235, f: 1, d: 0, r: type === 'shop' ? 3 + Math.sqrt(amt) / 14 : 5 + Math.sqrt(amt) / 9 }));
    this.scatter();
    this.byId = {}; this.nodes.forEach((n) => { this.byId[n.id] = n; });
    this.edges = E.map(([a, b, w]) => ({ a: this.byId[a], b: this.byId[b], w }));
    this.flows = [['you','c1','food',1200],['you','c1','other',300],['you','c2','fashion',2000],['you','c2','other',300],['muse','c1','food',1800],['muse','c1','home',1000],['muse','c1','other',300],['muse','c2','home',1300],['muse','c2','other',200],['errand','c3','home',1200],['errand','c3','fashion',600],['errand','c3','other',300]];
    this.alias = { you: ['you', 'ฉัน', 'เรา', 'ตัวเอง', ' me'], muse: ['muse', 'มิวส์'], errand: ['errand', 'เออเรน'], c1: ['4417'], c2: ['0932'], c3: ['7781'],
      food: ['food', 'อาหาร', 'กิน'], home: ['home', 'บ้าน', 'ของใช้'], fashion: ['fashion', 'เสื้อ', 'แฟชั่น', 'แต่งตัว'], other: ['other', 'อื่น', 'subscription'],
      taco: ['taco', 'ทาโก้'], grab: ['grab', 'แกร็บ'], seven: ['7-eleven', 'seven', '711', 'เซเว่น'], starbucks: ['starbucks', 'สตาร์บัค'], amazon: ['amazon', 'อเมซอน'], ikea: ['ikea', 'อิเกีย'], shopee: ['shopee', 'ช้อปปี้'], homepro: ['homepro', 'โฮมโปร'],
      uniqlo: ['uniqlo', 'ยูนิโคล่'], hm: ['h&m', 'hm '], zara: ['zara', 'ซาร่า'], netflix: ['netflix', 'เน็ตฟลิก'], agoda: ['agoda', 'อโกด้า'], spotify: ['spotify', 'สปอติ'] };
    this.q = ''; this.input = null;
    // shared theme kit (same as Home): gradients only, text flips to white on dark
    this.themes = [
      { acc: 'lime', id: 'mist', name: 'Mist', stops: [['#ABABAB', 29], ['#555555', 86]] },
      { acc: 'lime', id: 'graphite', name: 'Graphite', stops: [['#080808', 21], ['#545454', 80], ['#ABABAB', 100]] },
      { acc: 'lime', id: 'dusk', name: 'Dusk', stops: [['#120E24', 15], ['#3D3470', 60], ['#A79FD6', 100]] },
      { acc: 'lime', id: 'sea', name: 'Deep sea', stops: [['#04161D', 12], ['#1E4B57', 60], ['#86B6C0', 100]] },
      { acc: 'lime', id: 'slate', name: 'Blue grey', stops: [['#27313D', 14], ['#56677C', 60], ['#B3C0CF', 100]] },
      { acc: 'lime', id: 'lime', name: 'Lime haze', stops: [['#E9F3BE', 10], ['#BFD08A', 60], ['#7E8C5A', 100]] },
      { acc: 'lime', id: 'blush', name: 'Blush', stops: [['#F2E4E1', 10], ['#CDB0AC', 60], ['#7B6461', 100]] },
      { acc: 'blue', id: 'cloud', name: 'Cloud', stops: [['#F7F7FA', 10], ['#E6E9F7', 60], ['#C9D0F2', 100]] },
      { acc: 'blue', id: 'peri', name: 'Periwinkle', stops: [['#E9EDFF', 10], ['#B7C2FA', 60], ['#7D8FE8', 100]] },
      { acc: 'blue', id: 'lilac', name: 'Lilac', stops: [['#F4EEFB', 10], ['#D9C8F2', 60], ['#A68CE0', 100]] },
      { acc: 'blue', id: 'indigo', name: 'Indigo', stops: [['#0C1030', 14], ['#283A9C', 60], ['#9AA8EE', 100]] },
      { acc: 'blue', id: 'violet', name: 'Violet', stops: [['#160C38', 14], ['#4B34B8', 60], ['#D7B6F0', 100]] },
      { acc: 'blue', id: 'ocean', name: 'Ocean', stops: [['#06173A', 12], ['#1E4FB8', 60], ['#A9C7F5', 100]] },
      { acc: 'blue', id: 'midnight', name: 'Midnight', stops: [['#05060F', 20], ['#1A1F4D', 75], ['#6A76C9', 100]] }
    ];
    let th = 'mist'; try { th = localStorage.getItem('hx-theme-mix') || 'mist'; } catch (e) {}
    if (!this.themes.some((t) => t.id === th)) th = 'mist';
    this.state = { sel: null, spin: true, ans: null, theme: th, themeOpen: false };
    this.yaw = 0.4; this.pitch = -0.25; this.ptr = null; this.canvas = null; this.raf = 0;
    this.tick = this.tick.bind(this);
  }
  scatter() { const r = this.rnd; this.nodes.forEach((n) => { n.x = (r() - 0.5) * 220; n.y = (r() - 0.5) * 260; n.z = (r() - 0.5) * 220; n.vx = n.vy = n.vz = 0; }); this.alpha = 1; }
  componentDidMount() { this.raf = requestAnimationFrame(this.tick); }
  componentWillUnmount() { cancelAnimationFrame(this.raf); }
  neighbors(id) { const s = new Set([id]); this.edges.forEach((e) => { if (e.a.id === id) s.add(e.b.id); if (e.b.id === id) s.add(e.a.id); }); return s; }
  step() {
    const ns = this.nodes, a = this.alpha;
    for (let i = 0; i < ns.length; i++) for (let j = i + 1; j < ns.length; j++) {
      const p = ns[i], q = ns[j]; let dx = q.x - p.x, dy = q.y - p.y, dz = q.z - p.z; const d2 = dx * dx + dy * dy + dz * dz || 1, d = Math.sqrt(d2), f = 1100 / d2 * a;
      dx /= d; dy /= d; dz /= d; p.vx -= dx * f; p.vy -= dy * f; p.vz -= dz * f; q.vx += dx * f; q.vy += dy * f; q.vz += dz * f;
    }
    this.edges.forEach((e) => { const dx = e.b.x - e.a.x, dy = e.b.y - e.a.y, dz = e.b.z - e.a.z, d = Math.hypot(dx, dy, dz) || 1, L = e.b.type === 'shop' ? 40 : 66, f = (d - L) * 0.03 * a;
      e.a.vx += dx / d * f; e.a.vy += dy / d * f; e.a.vz += dz / d * f; e.b.vx -= dx / d * f; e.b.vy -= dy / d * f; e.b.vz -= dz / d * f; });
    ns.forEach((n) => { n.vx -= n.x * 0.004 * a; n.vy -= n.y * 0.004 * a; n.vz -= n.z * 0.004 * a;
      n.vx *= 0.82; n.vy *= 0.82; n.vz *= 0.82; n.x += n.vx; n.y += n.vy; n.z += n.vz; });
    this.alpha = Math.max(0.02, this.alpha * 0.985);
  }
  project() {
    const cy = Math.cos(this.yaw), sy = Math.sin(this.yaw), cp = Math.cos(this.pitch), sp = Math.sin(this.pitch);
    let m = 1; this.nodes.forEach((n) => { m = Math.max(m, Math.hypot(n.x, n.y, n.z)); });
    const k = Math.min(1, 132 / m);
    this.nodes.forEach((n) => {
      const x1 = (n.x * cy - n.z * sy) * k, z1 = (n.x * sy + n.z * cy) * k, y1 = (n.y * cp - z1 * sp) * k / k, z2 = n.y * k * sp + z1 * cp;
      const yy = n.y * k * cp - z1 * sp, f = 480 / (480 + z2);
      n.sx = 179 + x1 * f; n.sy = 172 + yy * f; n.f = f; n.d = z2;
    });
  }
  tick() {
    this.raf = requestAnimationFrame(this.tick);
    if (this.alpha > 0.021) this.step();
    if (this.state.spin && !this.ptr) this.yaw += 0.004;
    this.project();
    const cv = this.canvas; if (!cv) return;
    const dpr = Math.min(2, window.devicePixelRatio || 1), W = 358, H = 360;
    if (cv.width !== W * dpr) { cv.width = W * dpr; cv.height = H * dpr; }
    const g = cv.getContext('2d'); g.setTransform(dpr, 0, 0, dpr, 0, 0); g.clearRect(0, 0, W, H);
    const A = this.state.ans, sel = A ? null : this.state.sel, near = A ? new Set(Object.keys(A.nodes)) : sel ? this.neighbors(sel) : null;
    const ek = (e) => A ? (A.keys[e.a.id + '>' + e.b.id] || 0) : 0;
    const depth = (n) => Math.max(0.35, Math.min(1, 1.05 - n.d / 380));
    this.edges.forEach((e) => {
      const on = !!near && (A ? ek(e) > 0 : (e.a.id === sel || e.b.id === sel)), dp = (depth(e.a) + depth(e.b)) / 2;
      g.strokeStyle = on ? ('rgba('+window.__A.a1r+',') + (0.8 * dp) + ')' : 'rgba(255,255,255,' + ((near ? 0.06 : 0.18) * dp) + ')';
      g.lineWidth = on ? 1.4 : 0.8; g.beginPath(); g.moveTo(e.a.sx, e.a.sy); g.lineTo(e.b.sx, e.b.sy); g.stroke();
    });
    if (near) this.edges.forEach((e) => { if (A ? !ek(e) : (e.a.id !== sel && e.b.id !== sel)) return;
      const mx = (e.a.sx + e.b.sx) / 2, my = (e.a.sy + e.b.sy) / 2, t = (A ? ek(e) : e.w).toLocaleString('en-US');
      g.font = "500 9px 'IBM Plex Mono', monospace"; const w = g.measureText(t).width + 10;
      g.fillStyle = window.__A.a1; g.beginPath(); if (g.roundRect) g.roundRect(mx - w / 2, my - 7, w, 14, 7); else g.rect(mx - w / 2, my - 7, w, 14); g.fill();
      g.fillStyle = '#000000'; g.textAlign = 'center'; g.fillText(t, mx, my + 3); });
    this.nodes.slice().sort((p, q) => q.d - p.d).forEach((n) => {
      const on = !near || near.has(n.id), isSel = n.id === sel, r = n.r * n.f, dp = depth(n);
      const col = n.type === 'ai' ? window.__A.a1 : n.type === 'payer' ? '#F4F4F4' : n.type === 'cat' ? '#8D8D8D' : n.type === 'card' ? '#111111' : '#5E5E5E';
      g.globalAlpha = (on ? 1 : 0.18) * dp;
      g.beginPath();
      if (n.type === 'card') { g.rect(n.sx - r, n.sy - r * 0.7, r * 2, r * 1.4); g.fillStyle = col; g.fill(); g.strokeStyle = '#A8A8A8'; g.lineWidth = 1.5; g.stroke(); }
      else { g.arc(n.sx, n.sy, r, 0, Math.PI * 2); g.fillStyle = col; g.fill(); }
      if (isSel) { g.beginPath(); g.arc(n.sx, n.sy, r + 5, 0, Math.PI * 2); g.strokeStyle = window.__A.a1; g.lineWidth = 1.2; g.stroke(); }
      if (n.type !== 'shop' || (near && on) || isSel) {
        g.font = (n.type === 'shop' ? '' : '500 ') + (n.type === 'shop' ? 9 : 11) + "px 'IBM Plex Sans', sans-serif";
        g.fillStyle = on ? (n.type === 'shop' ? '#A8A8A8' : '#E8E8E8') : '#555555'; g.textAlign = 'center';
        g.fillText(n.name, n.sx, n.sy + r + 12);
        if (on && (n.type !== 'shop' || isSel || near)) { g.font = "9px 'IBM Plex Mono', monospace"; g.fillStyle = n.type === 'ai' ? window.__A.a1 : '#8D8D8D'; g.fillText(n.amt.toLocaleString('en-US'), n.sx, n.sy + r + 23); }
      }
      g.globalAlpha = 1;
    });
  }
  answer(q) {
    const t = ' ' + q.toLowerCase() + ' ', hit = {};
    Object.keys(this.alias).forEach((id) => { if (this.alias[id].some((a) => t.includes(a))) hit[id] = true; });
    if (!hit.muse && !hit.errand && /(^|[^a-z])ai([^a-z]|$)|เอไอ|agent|เอเจน|บอท/.test(t)) { hit.muse = true; hit.errand = true; }
    const grp = (type) => this.nodes.filter((n) => n.type === type && hit[n.id]).map((n) => n.id);
    const P = grp('payer').concat(grp('ai')), C = grp('card'), K = grp('cat'), S = grp('shop');
    if (!P.length && !C.length && !K.length && !S.length) return { text: 'ยังไม่เจอชื่อที่รู้จัก ลองพิมพ์ชื่อ AI, บัตร (เช่น 4417), หมวด หรือร้าน เช่น "Uniqlo จ่ายจากไหน"', paths: [], keys: {}, nodes: {} };
    const catOf = {}; this.edges.forEach((e) => { if (e.b.type === 'shop') catOf[e.b.id] = e.a.id; });
    const paths = [];
    this.flows.forEach(([p, c, k, w]) => {
      if (P.length && !P.includes(p)) return; if (C.length && !C.includes(c)) return; if (K.length && !K.includes(k)) return;
      if (S.length) S.forEach((sh) => { if (catOf[sh] === k) paths.push({ ids: [p, c, k, sh], w: Math.round(w * this.byId[sh].amt / this.byId[k].amt) }); });
      else paths.push({ ids: [p, c, k], w });
    });
    const keys = {}, nodes = {};
    paths.forEach((pa) => { pa.ids.forEach((id, i) => { nodes[id] = true; if (i) { const kk = pa.ids[i - 1] + '>' + id; keys[kk] = (keys[kk] || 0) + pa.w; } }); });
    paths.sort((a, b) => b.w - a.w);
    const tot = paths.reduce((s, p) => s + p.w, 0);
    const text = paths.length ? 'เจอ ' + paths.length + ' เส้นทาง · รวม THB ' + tot.toLocaleString('en-US') + (paths.length > 1 ? ' · มากสุดคือ ' + paths[0].ids.map((i) => this.byId[i].name).join(' → ') : '') : 'ไม่มีเส้นทางที่ตรงกันเดือนนี้';
    return { text, paths, keys, nodes };
  }
  grad(t) { return 'linear-gradient(180deg,' + t.stops.map(([c, p]) => c + ' ' + p + '%').join(',') + ')'; }
  at(t, f) {
    const hex = (c) => [1, 3, 5].map((i) => parseInt(c.slice(i, i + 2), 16)); const s = t.stops, p = f * 100;
    if (p <= s[0][1]) return hex(s[0][0]); if (p >= s[s.length - 1][1]) return hex(s[s.length - 1][0]);
    for (let i = 0; i < s.length - 1; i++) if (p >= s[i][1] && p <= s[i + 1][1]) { const k = (p - s[i][1]) / (s[i + 1][1] - s[i][1]), a = hex(s[i][0]), b = hex(s[i + 1][0]); return a.map((v, j) => v + (b[j] - v) * k); }
    return hex(s[0][0]);
  }
  dark(t, f) { const lin = (v) => { v /= 255; return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4); }; const [r, g, b] = this.at(t, f).map(lin); return 0.2126 * r + 0.7152 * g + 0.0722 * b < 0.18; }
  themeVals(yTop, yMid) {
    const s = this.state, T = this.themes.find((t) => t.id === s.theme), dTop = this.dark(T, yTop / 844), dMid = this.dark(T, yMid / 844);
    return {
      bg: this.grad(T),
      inkTop: dTop ? '#FFFFFF' : '#1C1C1C', subTop: dTop ? 'rgba(255,255,255,.72)' : 'rgba(28,28,28,.66)',
      inkMid: dMid ? '#FFFFFF' : '#1C1C1C', subMid: dMid ? 'rgba(255,255,255,.75)' : 'rgba(28,28,28,.68)',
      glass: dTop ? 'background:linear-gradient(180deg,rgba(255,255,255,.16),rgba(255,255,255,.05));border:1px solid rgba(255,255,255,.32);box-shadow:0 3px 10px rgba(0,0,0,.35),inset 0 1px 1px rgba(255,255,255,.25)' : 'background:linear-gradient(180deg,rgba(255,255,255,.62),rgba(255,255,255,.22));border:1px solid rgba(255,255,255,.75);box-shadow:0 3px 8px rgba(0,0,0,.12),inset 0 1px 1px rgba(255,255,255,.7)',
      icon: dTop ? '#FFFFFF' : '#1C1C1C',
      panel: dTop ? 'background:rgba(20,20,24,.55);border:1px solid rgba(255,255,255,.18)' : 'background:rgba(255,255,255,.55);border:1px solid rgba(255,255,255,.8);box-shadow:0 10px 30px rgba(0,0,0,.15)',
      panelInk: dTop ? '#FFFFFF' : '#1C1C1C', panelSub: dTop ? 'rgba(255,255,255,.7)' : 'rgba(28,28,28,.65)',
      themeOpen: s.themeOpen,
      themes: this.themes.map((t) => ({ name: t.name, bg: this.grad(t), on: t.id === s.theme ? 'on' : '', pressed: t.id === s.theme ? 'true' : 'false',
        pick: (e) => { e.stopPropagation(); try { localStorage.setItem('hx-theme-mix', t.id); } catch (err) {} this.setState({ theme: t.id }); } })),
      toggleTheme: (e) => { e.stopPropagation(); this.setState({ themeOpen: !s.themeOpen }); },
      closeTheme: (e) => { if (s.themeOpen && !(e.target.closest && e.target.closest('.hx-theme,.hx-gb'))) this.setState({ themeOpen: false }); }
    };
  }
  pick(x, y) { let best = null, bd = 1e9; this.nodes.forEach((n) => { const d = Math.hypot(n.sx - x, n.sy - y); if (d < n.r * n.f + 10 && d - n.d * 0.01 < bd) { bd = d - n.d * 0.01; best = n; } }); return best; }
  renderVals() {
    const __T = (this.themes || []).find((t) => t.id === (this.state && this.state.theme)) || (this.themes || [])[0] || {};
    window.__A = window.__ACC[__T.acc === 'blue' ? 'blue' : 'lime'];
    const __acc = { accClass: __T.acc === 'blue' ? 'acc-blue' : 'acc-lime', acc_a1: window.__A.a1, acc_a1r: window.__A.a1r, acc_a2: window.__A.a2, acc_a3: window.__A.a3, acc_a4: window.__A.a4, acc_f1: window.__A.f1, acc_f2: window.__A.f2, acc_f3: window.__A.f3, acc_f4: window.__A.f4, acc_f5: window.__A.f5, acc_c1: window.__A.c1, acc_c2: window.__A.c2 };
    const s = this.state, n = s.sel ? this.byId[s.sel] : null, fmt = (v) => 'THB ' + v.toLocaleString('en-US');
    const TYPE = { ai: 'AI agent', payer: 'You', card: 'Card', cat: 'Category', shop: 'Shop' };
    const links = n ? this.edges.filter((e) => e.a === n || e.b === n).sort((p, q) => q.w - p.w).map((e) => (e.a === n ? e.b : e.a).name + ' ' + e.w.toLocaleString('en-US')) : [];
    const pos = (e) => { const r = e.currentTarget.getBoundingClientRect(); return [(e.clientX - r.left) * 358 / r.width, (e.clientY - r.top) * 360 / r.height]; };
    return Object.assign({}, __acc, Object.assign(this.themeVals(90, 690), {
      head: s.ans ? 'THB 10,500' : n ? n.name : 'THB 10,500',
      setCanvas: (el) => { this.canvas = el; },
      down: (e) => { const [x, y] = pos(e); this.ptr = { x, y, lx: x, ly: y, hit: this.pick(x, y), moved: false }; if (e.currentTarget.setPointerCapture) e.currentTarget.setPointerCapture(e.pointerId); },
      move: (e) => { const p = this.ptr; if (!p) return; const [x, y] = pos(e); if (Math.hypot(x - p.x, y - p.y) > 5) p.moved = true;
        if (p.moved) { this.yaw += (x - p.lx) * 0.012; this.pitch = Math.max(-1.3, Math.min(1.3, this.pitch + (y - p.ly) * 0.012)); } p.lx = x; p.ly = y; },
      up: () => { const p = this.ptr; if (!p) return; this.ptr = null; if (!p.moved && p.hit) this.setState({ ans: null, sel: s.sel === p.hit.id && !s.ans ? null : p.hit.id }); },
      toggleSpin: () => this.setState({ spin: !s.spin }),
      reset: () => { this.scatter(); this.yaw = 0.4; this.pitch = -0.25; this.setState({ sel: null }); },
      spinOn: s.spin ? 'true' : 'false', spinLabel: s.spin ? 'Spinning' : 'Spin',
      spinBg: s.spin ? window.__A.a1 : '#0F0F0F', spinFg: s.spin ? '#000000' : '#F4F4F4', spinBorder: s.spin ? window.__A.a1 : '#333333',
      setInput: (el) => { this.input = el; },
      typed: (e) => { this.q = e.target.value; },
      key: (e) => { if (e.key === 'Enter') { this.q = e.target.value; this.setState({ ans: this.answer(this.q), spin: false }); } },
      ask: () => { if (this.input) this.q = this.input.value; if (this.q.trim()) this.setState({ ans: this.answer(this.q), spin: false }); },
      clearAsk: () => { this.q = ''; if (this.input) this.input.value = ''; this.setState({ ans: null }); },
      hasAns: !!s.ans, askBorder: s.ans ? window.__A.a1 : 'rgba(255,255,255,.08)',
      rows: s.ans ? s.ans.paths.slice(0, 8).map((pa) => ({ name: pa.ids.map((i) => this.byId[i].name).join(' → '), amt: pa.w.toLocaleString('en-US'),
          bar: Math.round(pa.w / s.ans.paths[0].w * 100) + '%', color: this.byId[pa.ids[0]].type === 'ai' ? window.__A.a1 : '#F4F4F4', border: 'none', rad: '4px',
          barColor: this.byId[pa.ids[0]].type === 'ai' ? window.__A.a1 : '#8D8D8D', pick: () => {} })) : (() => {
        const list = n ? this.edges.filter((e) => e.a === n || e.b === n).map((e) => ({ m: e.a === n ? e.b : e.a, w: e.w }))
          : this.nodes.filter((m) => m.type === 'payer' || m.type === 'ai').map((m) => ({ m, w: m.amt }));
        list.sort((p, q) => q.w - p.w); const mx = Math.max(1, ...list.map((x) => x.w));
        return list.map(({ m, w }) => ({ name: m.name, amt: w.toLocaleString('en-US'), bar: Math.round(w / mx * 100) + '%',
          color: m.type === 'ai' ? window.__A.a1 : m.type === 'payer' ? '#F4F4F4' : m.type === 'cat' ? '#8D8D8D' : m.type === 'card' ? 'transparent' : '#5E5E5E',
          border: m.type === 'card' ? '1.5px solid #A8A8A8' : 'none', rad: m.type === 'card' ? '2px' : '4px',
          barColor: m.type === 'ai' ? window.__A.a1 : '#8D8D8D', pick: () => this.setState({ sel: m.id, ans: null }) }));
      })(),
      infoName: s.ans ? '“' + this.q.trim() + '”' : n ? n.name : 'All spending',
      infoAmt: s.ans ? '' : n ? fmt(n.amt) : 'THB 10,500',
      infoType: s.ans ? s.ans.text : n ? TYPE[n.type] + ' · ' + links.length + ' links · tap a row to jump' : 'Who paid · drag to rotate, tap a dot or a row',
      infoLinks: n ? links.join(' · ') : 'AI agents in lime, you in white. Bigger dot = more money.',
      chartLabel: 'Graph of spending: payers, cards, categories and shops as dots joined by lines.' + (n ? ' Focused on ' + n.name + '.' : '')
    }));
  }
}

DCRun(Component);
