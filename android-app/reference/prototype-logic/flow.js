class Component extends DCLogic {
  constructor(props) {
    super(props);
    // pill positions in the Figma frame (left phone)
    this.ROWS = [
      { y: [207, 224], band: [218, 240], nodes: { you: [204, 361], muse: [377, 534], errand: [539, 659] } },
      { y: [409, 426], band: [398, 437], nodes: { c1: [204, 389], c2: [398, 551], c3: [557, 659] } },
      { y: [619, 636], band: [606, 640], nodes: { food: [203, 368], home: [380, 517], fashion: [528, 604], other: [617, 659] } },
      { y: [700, 715], band: [690, 720], nodes: { taco: [204, 247], grab: [262, 294], amazon: [309, 370], ikea: [385, 417], uniqlo: [432, 501], more: [516, 659] } }
    ];
    this.NAME = { you: 'You', muse: 'Muse', errand: 'AI Agent', c1: 'Card 1', c2: 'Card 2', c3: 'Card 3', food: 'Food', home: 'Home', fashion: 'Fashion', other: 'Other', taco: 'Taco', grab: 'Grab', amazon: 'Amazon', ikea: 'IKEA', uniqlo: 'Uniqlo', more: '+46 shops' };
    this.LEFT = '180 193 497 578'; this.RIGHT = '760 104 507 708';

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
    // numbers behind the description box (same data as Home)
    this.FL = [['you','c1','food',1200],['you','c1','other',300],['you','c2','fashion',2000],['you','c2','other',300],['muse','c1','food',1800],['muse','c1','home',1000],['muse','c1','other',300],['muse','c2','home',1300],['muse','c2','other',200],['errand','c3','home',1200],['errand','c3','fashion',600],['errand','c3','other',300]];
    this.SHOP = { taco: ['food', 1200], grab: ['food', 900], amazon: ['home', 1700], ikea: ['home', 900], uniqlo: ['fashion', 1900], more: ['other', 3900] };
    this.SHOPS = { food: [['Taco Bell', 1200], ['GrabFood', 900], ['7-Eleven', 500], ['Starbucks', 400]], home: [['Amazon', 1700], ['IKEA', 900], ['Shopee', 500], ['HomePro', 400]], fashion: [['Uniqlo', 1900], ['H&M', 400], ['Zara', 300]], other: [['Agoda', 520], ['Spotify', 450], ['Netflix', 430]] };
    this.state = { sel: null, theme: th, themeOpen: false };
    this.wrap = null; this.svg = null; this.items = [];
  }
  componentDidMount() { this.load(); }
  componentDidUpdate() { this.apply(); }
  async load() {
    if (!this.wrap || this.svg || this.loading) return;
    this.loading = true;
    try {
      const txt = await (await fetch('flow-neutral.svg')).text();
      this.wrap.innerHTML = txt; this.svg = this.wrap.querySelector('svg');
      this.svg.removeAttribute('width'); this.svg.removeAttribute('height'); this.svg.setAttribute('viewBox', this.LEFT); this.svg.setAttribute('preserveAspectRatio', 'xMidYMid slice');
      this.analyse(); this.makeBands(); this.makeLinks(); this.numbers(); this.apply();
    } catch (e) { this.wrap.textContent = 'Could not load the flow artwork.'; }
  }
  owner(x, row) { const n = this.ROWS[row].nodes; let best = null, bd = 1e9; Object.keys(n).forEach((id) => { const [a, b] = n[id]; const d = x < a ? a - x : x > b ? x - b : 0; if (d < bd) { bd = d; best = id; } }); return bd < 14 ? best : null; }
  analyse() {
    const els = Array.from(this.svg.querySelectorAll('path, rect, image, g[filter]'));
    els.forEach((el) => {
      if (el.closest('[data-fx]')) return;
      let bb; try { bb = el.getBBox(); } catch (e) { return; }
      if (bb.x + bb.width > 690 || bb.x < 175) return;           // left phone only
      if (bb.width > 480 && bb.height > 680) return;              // phone background
      if (el.tagName === 'g' || el.tagName === 'image' || (el.tagName === 'rect' && bb.height > 100)) { el.setAttribute('data-fx', 'glow'); this.items.push({ el, kind: 'glow', ids: [] }); return; }
      if (el.tagName === 'path' && bb.height > 80) {
        const L = el.getTotalLength(), ids = new Set();
        const acc = this.ROWS.map(() => []);
        for (let s = 0; s <= L; s += 2) { const p = el.getPointAtLength(s); this.ROWS.forEach((r, i) => { if (p.y >= r.band[0] && p.y <= r.band[1]) acc[i].push(p.x); }); }
        acc.forEach((xs, i) => { if (xs.length) { const id = this.owner(xs.reduce((a, b) => a + b, 0) / xs.length, i); if (id) ids.add(id); } });
        el.setAttribute('data-fx', 'strand'); this.items.push({ el, kind: 'strand', ids: Array.from(ids) }); return;
      }
      const cx = bb.x + bb.width / 2, cy = bb.y + bb.height / 2;
      let id = null;
      this.ROWS.forEach((r, i) => { if (cy >= r.y[0] - 4 && cy <= r.y[1] + 4) id = this.owner(cx, i) || id; });
      if (!id && cy > 720 && cy < 765) id = this.owner(cx, 3);
      el.setAttribute('data-fx', 'deco'); this.items.push({ el, kind: 'deco', ids: id ? [id] : [] });
    });
  }
  makeBands() {
    const defs = this.svg.querySelector('defs') || this.svg.insertBefore(document.createElementNS('http://www.w3.org/2000/svg', 'defs'), this.svg.firstChild);
    const lg = document.createElementNS('http://www.w3.org/2000/svg', 'linearGradient');
    lg.setAttribute('id', 'fxBand'); lg.setAttribute('x1', '0'); lg.setAttribute('y1', '0'); lg.setAttribute('x2', '0'); lg.setAttribute('y2', '1');
    lg.innerHTML = '<stop offset="0" stop-color="'+window.__A.glow+'" stop-opacity="0.16"/><stop offset="0.5" stop-color="'+window.__A.glow+'" stop-opacity="0.10"/><stop offset="1" stop-color="'+window.__A.glow+'" stop-opacity="0.05"/>';
    defs.appendChild(lg);
    this.items.filter((it) => it.kind === 'strand').forEach((it) => {
      const band = it.el.cloneNode(false); band.removeAttribute('data-fx'); band.removeAttribute('id'); band.removeAttribute('filter'); band.removeAttribute('opacity');
      band.setAttribute('class', 'fx-band'); band.setAttribute('fill', 'none'); band.setAttribute('stroke', 'url(#fxBand)'); band.setAttribute('stroke-width', '16'); band.setAttribute('stroke-linecap', 'butt');
      it.el.parentNode.insertBefore(band, it.el); it.band = band;
    });
    // which deco shapes are pill backgrounds (vs text / amount fills)
    this.items.filter((it) => it.kind === 'deco' && it.ids.length).forEach((it) => {
      const id = it.ids[0], row = this.ROWS.find((r) => r.nodes[id]), [a, b2] = row.nodes[id], bb = it.el.getBBox();
      it.pill = bb.width >= (b2 - a) * 0.85 && bb.height >= 12 && bb.y < row.y[1];
      it.ink = !it.pill && bb.y < row.y[1] + 2 && bb.height < 14 && !it.el.getAttribute('opacity');
    });
  }
  makeLinks() {
    const NS = 'http://www.w3.org/2000/svg', R = this.ROWS, cat = R[2].nodes, shop = R[3].nodes;
    const MAP = { food: ['taco', 'grab', 'more'], home: ['amazon', 'ikea', 'more'], fashion: ['uniqlo', 'more'], other: ['more'] };
    const ref = this.items.find((it) => it.kind === 'strand');
    const stroke = (ref && ref.el.getAttribute('stroke')) || '#6A6A6A';
    const first = this.items.find((it) => it.kind === 'deco' && it.ids.length && R[2].nodes[it.ids[0]]);
    const defs = this.svg.querySelector('defs'), lg = document.createElementNS(NS, 'linearGradient');
    lg.setAttribute('id', 'fxLink'); lg.setAttribute('gradientUnits', 'userSpaceOnUse'); lg.setAttribute('x1', '0'); lg.setAttribute('x2', '0'); lg.setAttribute('y1', '702'); lg.setAttribute('y2', '634');
    lg.innerHTML = '<stop offset="0" stop-color="#202020"/><stop offset="0.25" stop-color="#474747"/><stop offset="0.55" stop-color="#8D8D8D"/><stop offset="0.85" stop-color="#CECECE"/><stop offset="1" stop-color="#F5F5F5"/>';
    defs.appendChild(lg);
    const g = document.createElementNS(NS, 'g'); g.setAttribute('id', 'cat-to-shop');
    (first ? first.el.parentNode : this.svg).insertBefore(g, first ? first.el : null);
    // the strands from Figma now run all the way to the shops, so no extra lines are drawn here
    [].forEach((k) => {
      const [a, b2] = cat[k], list = MAP[k];
      list.forEach((m, i) => {
        const x0 = a + 12 + (b2 - a - 24) * (list.length === 1 ? 0.5 : i / (list.length - 1)), [sa, sb] = shop[m], x1 = (sa + sb) / 2 + (m === 'more' ? (Object.keys(MAP).indexOf(k) - 1.5) * 22 : 0);
        const p = document.createElementNS(NS, 'path');
        p.setAttribute('d', 'M' + x0 + ' 636 C' + x0 + ' 668 ' + x1 + ' 668 ' + x1 + ' 700');
        p.setAttribute('fill', 'none'); p.setAttribute('stroke', 'url(#fxLink)'); p.setAttribute('stroke-width', '3.94'); p.setAttribute('stroke-miterlimit', '10');
        p.setAttribute('data-fx', 'link'); g.appendChild(p); this.items.push({ el: p, kind: 'link', ids: [k, m] });
      });
    });
    // text sitting on an amount fill (lights up when its pill is related)
    const fills = this.items.filter((it) => it.kind === 'deco' && it.ids.length && it.el.getAttribute('opacity'));
    this.items.filter((it) => it.ink).forEach((it) => { const bb = it.el.getBBox(), cx = bb.x + bb.width / 2, cy = bb.y + bb.height / 2;
      it.onFill = fills.some((f) => { const fb = f.el.getBBox(); return cx >= fb.x && cx <= fb.x + fb.width && cy >= fb.y - 2 && cy <= fb.y + fb.height + 2; }); });
  }
  // real amounts on every value box (the artwork only had placeholders)
  numbers() {
    const NS = 'http://www.w3.org/2000/svg', FL = this.FL, sum = (f) => FL.filter(f).reduce((a, x) => a + x[3], 0);
    const AMT = {}; ['you', 'muse', 'errand'].forEach((k) => AMT[k] = sum((x) => x[0] === k)); ['c1', 'c2', 'c3'].forEach((k) => AMT[k] = sum((x) => x[1] === k)); ['food', 'home', 'fashion', 'other'].forEach((k) => AMT[k] = sum((x) => x[2] === k));
    const fmt = (v) => v.toLocaleString('en-US');
    this.items.filter((it) => it.ink && it.onFill).forEach((it) => { it.el.style.display = 'none'; it.ink = false; });
    const fills = this.items.filter((it) => it.kind === 'deco' && it.ids.length && it.el.getAttribute('opacity') && AMT[it.ids[0]] != null);
    const done = new Set();
    const put = (id, x, y, w, anchor, host) => {
      const t = document.createElementNS(NS, 'text'), full = fmt(AMT[id]) + ' THB', fs = 9;
      t.textContent = full.length * fs * 0.6 > w - 4 ? fmt(AMT[id]) : full;
      t.setAttribute('x', x); t.setAttribute('y', y); t.setAttribute('text-anchor', anchor); t.setAttribute('dominant-baseline', 'central');
      t.setAttribute('font-family', "'IBM Plex Mono', monospace"); t.setAttribute('font-weight', '500'); t.setAttribute('font-size', fs); t.setAttribute('fill', '#EDEDED');
      t.setAttribute('data-fx', 'deco'); (host || this.svg).appendChild(t); this.items.push({ el: t, kind: 'deco', ids: [id], ink: true, onFill: true }); done.add(id);
    };
    fills.forEach((f) => { const id = f.ids[0]; if (done.has(id)) return; const b = f.el.getBBox(); put(id, b.x + b.width / 2, b.y + b.height / 2, b.width, 'middle', f.el.parentNode); });
  }
  // the page may redraw and hand us a new box: always keep the artwork in the current one, never in a stray element
  home() { if (!this.svg || !this.wrap) return; if (this.svg.parentNode !== this.wrap) { this.wrap.textContent = ''; this.wrap.appendChild(this.svg); } this.wrap.classList.add('fx-wrap'); }
  apply() {
    if (!this.svg) return;
    this.home();
    const sel = this.state.sel, exact = false;
    const vb = exact ? this.RIGHT : this.LEFT;
    if (this.svg.getAttribute('viewBox') !== vb) { this.svg.setAttribute('viewBox', vb); this.wrap.classList.remove('fx-fade'); void this.wrap.offsetWidth; this.wrap.classList.add('fx-fade'); }
    this.wrap.classList.toggle('fx-sel', !!sel && !exact);
    const isShop = sel && this.ROWS[3].nodes[sel], rel = new Set();
    const anchors = new Set([sel]);
    if (isShop) this.items.forEach((it) => { if (it.kind === 'link' && it.ids[1] === sel) anchors.add(it.ids[0]); });
    if (sel) this.items.forEach((it) => { if (it.kind === 'strand' && it.ids.some((i) => anchors.has(i))) it.ids.forEach((i) => rel.add(i)); });
    anchors.forEach((a) => rel.add(a));
    const linkOn = (it) => it.ids.includes(sel) || (!isShop && rel.has(it.ids[0]));
    if (sel && !isShop) this.items.forEach((it) => { if (it.kind === 'link' && linkOn(it)) rel.add(it.ids[1]); });
    this.items.forEach((it) => {
      const on = !!sel && (it.kind === 'strand' ? it.ids.some((i) => anchors.has(i)) : it.kind === 'link' ? linkOn(it) : it.ids.some((i) => rel.has(i)));
      it.el.classList.toggle('fx-on', on);
      if (it.band) it.band.classList.toggle('fx-on', on);
      const mine = !!sel && it.ids[0] === sel;
      it.el.classList.toggle('fx-pill', mine && !!it.pill); it.el.classList.toggle('fx-ink', !!it.ink && (mine || (on && it.onFill)));
    });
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
  info(sel) {
    const L = ['you', 'muse', 'errand'], K = ['c1', 'c2', 'c3'], fmt = (v) => v.toLocaleString('en-US'), FL = this.FL;
    const sum = (fn) => FL.filter(fn).reduce((a, x) => a + x[3], 0);
    const col = (id) => id === 'muse' || id === 'errand' ? window.__A.a1 : id === 'you' ? '#F4F4F4' : K.includes(id) ? 'transparent' : '#8D8D8D';
    const row = (id, name, v, mx) => ({ name, amt: fmt(v), bar: Math.round(v / mx * 100) + '%', color: col(id), border: K.includes(id) ? '1.5px solid #A8A8A8' : 'none', rad: K.includes(id) ? '2px' : '4px', barColor: id === 'muse' || id === 'errand' ? window.__A.a1 : '#8D8D8D', pick: () => this.setState({ sel: this.NAME[id] ? id : this.state.sel }) });
    const agg = (k, fn) => { const m = {}; FL.filter(fn).forEach((x) => { m[x[k]] = (m[x[k]] || 0) + x[3]; }); return Object.entries(m).sort((a, b) => b[1] - a[1]); };
    const list = (pairs) => { const mx = Math.max(1, ...pairs.map((x) => x[1])); return pairs.map(([id, v]) => row(id, this.NAME[id] || id, v, mx)); };
    if (!sel) return { name: 'All spending', amt: 'THB 10,500', sub: 'Who paid · tap a pill or a row to follow the money', rows: list(agg(0, () => true)) };
    if (L.includes(sel)) return { name: this.NAME[sel], amt: 'THB ' + fmt(sum((x) => x[0] === sel)), sub: (sel === 'you' ? 'You' : 'AI agent') + ' · where it went', rows: list(agg(2, (x) => x[0] === sel)) };
    if (K.includes(sel)) return { name: this.NAME[sel], amt: 'THB ' + fmt(sum((x) => x[1] === sel)), sub: 'Card · who paid with it', rows: list(agg(0, (x) => x[1] === sel)) };
    if (this.SHOPS[sel]) { const sh = this.SHOPS[sel], mx = sh[0][1]; return { name: this.NAME[sel], amt: 'THB ' + fmt(sum((x) => x[2] === sel)), sub: 'Category · shops', rows: sh.map(([n, v]) => row('shop', n, v, mx)) }; }
    const [cat, v] = this.SHOP[sel] || ['other', 0];
    return { name: this.NAME[sel], amt: 'THB ' + fmt(v), sub: 'Shop · in ' + this.NAME[cat], rows: list(agg(0, (x) => x[2] === cat)) };
  }
  renderVals() {
    const __T = (this.themes || []).find((t) => t.id === (this.state && this.state.theme)) || (this.themes || [])[0] || {};
    window.__A = window.__ACC[__T.acc === 'blue' ? 'blue' : 'lime'];
    const __acc = { accClass: __T.acc === 'blue' ? 'acc-blue' : 'acc-lime', acc_a1: window.__A.a1, acc_a1r: window.__A.a1r, acc_a2: window.__A.a2, acc_a3: window.__A.a3, acc_a4: window.__A.a4, acc_f1: window.__A.f1, acc_f2: window.__A.f2, acc_f3: window.__A.f3, acc_f4: window.__A.f4, acc_f5: window.__A.f5, acc_c1: window.__A.c1, acc_c2: window.__A.c2 };
    const sel = this.state.sel, I = this.info(sel);
    return Object.assign({}, __acc, Object.assign(this.themeVals(90, 690), {
      setWrap: (el) => { if (!el) return; this.wrap = el; if (!this.svg) this.load(); else this.home(); },
      tap: (e) => {
        if (!this.svg) return;
                const r = e.currentTarget.getBoundingClientRect(), [vx, vy, vw, vh] = this.LEFT.split(' ').map(Number);
        const x = vx + (e.clientX - r.left) / r.width * vw, y = vy + (e.clientY - r.top) / r.height * vh;
        let hit = null;
        this.ROWS.forEach((row, i) => { const top = row.y[0] - 8, bot = i === 3 ? 760 : row.y[1] + 8; if (y >= top && y <= bot) hit = this.owner(x, i); });
        this.setState({ sel: hit && hit !== sel ? hit : null });
      },
      clear: () => this.setState({ sel: null }),
      hasSel: !!sel,
      infoName: I.name, infoAmt: I.amt, infoType: sel ? I.sub + ' · tap again to reset' : I.sub, rows: I.rows,
      head: sel ? this.NAME[sel] : 'THB 10,500',
      hint: sel ? 'Only the lines through ' + this.NAME[sel] + ' · tap again to reset' : 'Tap any pill to follow its money',
      label: 'Spending flow from who paid, to card, to category, to merchant.' + (sel ? ' Focused on ' + this.NAME[sel] + '.' : '')
    }));
  }
}

DCRun(Component);
