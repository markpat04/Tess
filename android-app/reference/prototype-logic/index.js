class Component extends DCLogic {
  constructor(props) {
    super(props);
    // every wheel state is an exact Figma export with a see-through background
    this.C = { x: 196.1, y: 322.1 };
    this.items = [
      ['home','cat',-2.576,-0.482],['fashion','cat',-0.482,1.074],['food','cat',1.074,2.869],['other','cat',2.869,3.707],
      ['c1','card',-2.376,0.377],['c2','card',0.377,2.65],['c3','card',2.65,3.907],
      ['you','pay',-2.226,0.048],['muse','pay',0.048,2.8],['errand','pay',2.8,4.057]
    ].map(([id,ring,a0,a1]) => ({ id, ring, a0, a1 }));
    this.flows = [['you','c1','food',1200],['you','c1','other',300],['you','c2','fashion',2000],['you','c2','other',300],['muse','c1','food',1800],['muse','c1','home',1000],['muse','c1','other',300],['muse','c2','home',1300],['muse','c2','other',200],['errand','c3','home',1200],['errand','c3','fashion',600],['errand','c3','other',300]];
    // rule: backgrounds are always gradients (top to bottom)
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
    this.state = { sel: null, ai: false, x: 0, y: 0, n: 0, page: 0, pill: 0, theme: th, themeOpen: false };
    this.strip = null; this.win = null;
  }
  grad(t) { return 'linear-gradient(180deg,' + t.stops.map(([c, p]) => c + ' ' + p + '%').join(',') + ')'; }
  // colour of the gradient at a height (0..1), used to pick black or white text
  at(t, f) {
    const hex = (c) => [1, 3, 5].map((i) => parseInt(c.slice(i, i + 2), 16)); const s = t.stops, p = f * 100;
    if (p <= s[0][1]) return hex(s[0][0]); if (p >= s[s.length - 1][1]) return hex(s[s.length - 1][0]);
    for (let i = 0; i < s.length - 1; i++) if (p >= s[i][1] && p <= s[i + 1][1]) { const k = (p - s[i][1]) / (s[i + 1][1] - s[i][1]), a = hex(s[i][0]), b = hex(s[i + 1][0]); return a.map((v, j) => v + (b[j] - v) * k); }
    return hex(s[0][0]);
  }
  dark(t, f) { const lin = (v) => { v /= 255; return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4); }; const [r, g, b] = this.at(t, f).map(lin); return 0.2126 * r + 0.7152 * g + 0.0722 * b < 0.18; }
  rel(s, id) { return !s || s === id || this.flows.some((f) => f.includes(s) && f.includes(id)); }
  syncWin() { const s = this.state, cur = s.sel || (s.ai ? 'default' : 'total'); const im = this.strip && this.strip.parentNode.querySelector('img[data-s="' + cur + '"]'); if (im && this.win && this.win.src !== im.src) this.win.src = im.src; }
  componentDidMount() { this.syncWin(); }
  componentWillUnmount() { clearInterval(this.pt); }
  componentDidUpdate() { this.syncWin(); }
  go(i) { if (this.strip) this.strip.scrollTo({ left: i * 364, behavior: 'smooth' }); }
  renderVals() {
    const __T = (this.themes || []).find((t) => t.id === (this.state && this.state.theme)) || (this.themes || [])[0] || {};
    window.__A = window.__ACC[__T.acc === 'blue' ? 'blue' : 'lime'];
    const __acc = { accClass: __T.acc === 'blue' ? 'acc-blue' : 'acc-lime', acc_a1: window.__A.a1, acc_a1r: window.__A.a1r, acc_a2: window.__A.a2, acc_a3: window.__A.a3, acc_a4: window.__A.a4, acc_f1: window.__A.f1, acc_f2: window.__A.f2, acc_f3: window.__A.f3, acc_f4: window.__A.f4, acc_f5: window.__A.f5, acc_c1: window.__A.c1, acc_c2: window.__A.c2, im0: (__T.acc === 'blue' ? '@@IMG:dcdbbf22e2.webp@@' : '@@IMG:4eaa9fa5b9.webp@@'), im1: (__T.acc === 'blue' ? '@@IMG:2bac4654ea.webp@@' : '@@IMG:54e81e4028.webp@@'), im2: (__T.acc === 'blue' ? '@@IMG:566949dbb5.webp@@' : '@@IMG:5232528922.webp@@'), im3: (__T.acc === 'blue' ? '@@IMG:6f6cd25393.webp@@' : '@@IMG:578245349a.webp@@'), im4: (__T.acc === 'blue' ? '@@IMG:735672093e.webp@@' : '@@IMG:c1c86d2618.webp@@'), im5: (__T.acc === 'blue' ? '@@IMG:178b6dfceb.webp@@' : '@@IMG:d2a61784af.webp@@'), im6: (__T.acc === 'blue' ? '@@IMG:ac2c944c22.webp@@' : '@@IMG:73d2def28b.webp@@'), im7: (__T.acc === 'blue' ? '@@IMG:4ff5187911.webp@@' : '@@IMG:a1cbe73b47.webp@@'), im8: (__T.acc === 'blue' ? '@@IMG:b47c4e9715.webp@@' : '@@IMG:ad19623d3e.webp@@'), im9: (__T.acc === 'blue' ? '@@IMG:e833c62c3b.webp@@' : '@@IMG:84d00db4ac.webp@@'), im10: (__T.acc === 'blue' ? '@@IMG:fd115b0a69.webp@@' : '@@IMG:1d67a9732e.webp@@'), im11: (__T.acc === 'blue' ? '@@IMG:713c77dd7e.webp@@' : '@@IMG:26a56576f3.webp@@'), im20: (__T.acc === 'blue' ? '@@IMG:366740e90f.webp@@' : '@@IMG:2059715fc7.webp@@'), im21: (__T.acc === 'blue' ? '@@IMG:0fc755d896.webp@@' : '@@IMG:844b0e69f7.webp@@') };
    const s = this.state, out = {}, T = this.themes.find((t) => t.id === s.theme);
    ["total", "default", "home", "fashion", "food", "other", "c1", "c2", "c3", "you", "muse", "errand"].forEach((n) => { out['op_' + n] = (s.sel || (s.ai ? 'default' : 'total')) === n ? 1 : 0; });
    const dTop = this.dark(T, 85 / 844), dMid = this.dark(T, 322 / 844), dBot = this.dark(T, 716 / 844);
    ['you', 'c1', 'c2', 'c3'].forEach((k) => { out['lw_' + k] = dMid ? (this.rel(s.sel, k) ? 1 : 0.07) : 0; });
    // same rule for icons: sample the background behind each icon
    [['home', 242], ['fashion', 418], ['food', 379], ['other', 277]].forEach(([k, y]) => { out['iw_' + k] = this.dark(T, y / 844) ? (this.rel(s.sel, k) ? 1 : 0.07) : 0; });
    const lightGlass = 'background:linear-gradient(180deg,rgba(255,255,255,.62),rgba(255,255,255,.22));border:1px solid rgba(255,255,255,.75);box-shadow:0 3px 8px rgba(0,0,0,.12),inset 0 1px 1px rgba(255,255,255,.7)';
    const darkGlass = 'background:linear-gradient(180deg,rgba(255,255,255,.16),rgba(255,255,255,.05));border:1px solid rgba(255,255,255,.32);box-shadow:0 3px 10px rgba(0,0,0,.35),inset 0 1px 1px rgba(255,255,255,.25)';
    const showAi = !!s.sel || s.ai;
    return Object.assign({}, __acc, Object.assign(out, {
      bg: this.grad(T),
      inkTop: dTop ? '#FFFFFF' : '#1C1C1C', inkMid: dMid ? '#FFFFFF' : '#1C1C1C', inkSub: dMid ? 'rgba(255,255,255,.82)' : 'rgba(28,28,28,.72)',
      glass: dTop ? darkGlass : lightGlass, icon: dTop ? '#FFFFFF' : '#1C1C1C',
      panel: dTop ? 'background:rgba(20,20,24,.55);border:1px solid rgba(255,255,255,.18)' : 'background:rgba(255,255,255,.55);border:1px solid rgba(255,255,255,.8);box-shadow:0 10px 30px rgba(0,0,0,.15)',
      panelInk: dTop ? '#FFFFFF' : '#1C1C1C', panelSub: dTop ? 'rgba(255,255,255,.7)' : 'rgba(28,28,28,.65)',
      cTotal: showAi ? 0 : 1, cAi: showAi ? 1 : 0, srCentre: showAi ? 'AI paid 6,700, 64% of 10,500' : 'Total 10,500, AI paid 64%',
      themeOpen: s.themeOpen,
      themes: this.themes.map((t) => ({ name: t.name, bg: this.grad(t), on: t.id === s.theme ? 'on' : '', pressed: t.id === s.theme ? 'true' : 'false',
        pick: (e) => { e.stopPropagation(); try { localStorage.setItem('hx-theme-mix', t.id); } catch (err) {} this.setState({ theme: t.id }); } })),
      toggleTheme: (e) => { e.stopPropagation(); this.setState({ themeOpen: !s.themeOpen }); },
      setStrip: (el) => { this.strip = el; }, setWin: (el) => { this.win = el; this.syncWin(); },
      onStrip: (e) => { const p = Math.round(e.currentTarget.scrollLeft / 364); if (p !== s.page) this.setState({ page: p }); },
      p0: s.pill === 0 ? 1 : 0, p1: s.pill === 1 ? 1 : 0, p2: s.pill === 2 ? 1 : 0,
      pillLabel: ['Alert: card 0932 is 300 over your cap', 'Alert: Fashion is 600 over budget', 'Alert: Home is 500 over budget'][s.pill] + '. Tap to see details',
      tapPill: (e) => { e.stopPropagation(); this.go(1); },
      toAlerts: (e) => { e.stopPropagation(); this.go(1); },
      s0: s.page === 0 ? 'on' : s.page > 0 ? 'l' : 'r', s1: s.page === 1 ? 'on' : s.page > 1 ? 'l' : 'r', s2: s.page === 2 ? 'on' : 'r',
      d0: s.page === 0 ? 'on' : '', d1: s.page === 1 ? 'on' : '', d2: s.page === 2 ? 'on' : '',
      dc0: s.page === 0 ? (dBot ? '#FFFFFF' : '#141414') : (dBot ? 'rgba(255,255,255,.35)' : 'rgba(20,20,20,.25)'),
      dc1: s.page === 1 ? (dBot ? '#FFFFFF' : '#141414') : (dBot ? 'rgba(255,255,255,.35)' : 'rgba(20,20,20,.25)'),
      dc2: s.page === 2 ? (dBot ? '#FFFFFF' : '#141414') : (dBot ? 'rgba(255,255,255,.35)' : 'rgba(20,20,20,.25)'),
      tap: (e) => {
        if (e.target.closest && e.target.closest('a,button,.hx-strip,.hx-theme')) return;
        if (s.themeOpen) { this.setState({ themeOpen: false }); return; }
        const r = e.currentTarget.getBoundingClientRect(), x = (e.clientX - r.left) * 390 / r.width, y = (e.clientY - r.top) * 844 / r.height;
        const d = Math.hypot(x - this.C.x, y - this.C.y), a = Math.atan2(y - this.C.y, x - this.C.x);
        const inA = (o) => { let b = a; while (b < o.a0) b += Math.PI * 2; return b <= o.a1; };
        const ring = d < 48 ? 'centre' : d < 72 ? 'pay' : d < 94.5 ? 'card' : d < 165 ? 'cat' : null;
        let sel = s.sel, ai = s.ai;
        // centre: clear a selection, or flip total <-> AI paid
        if (ring === 'centre') { if (sel) sel = null; else ai = !ai; } else if (ring) { const hit = this.items.find((o) => o.ring === ring && inA(o)); if (hit) sel = hit.id === s.sel ? null : hit.id; }
        if (ring) this.go(0); this.setState({ sel, ai, x, y, n: s.n + 1 }); clearTimeout(this.tm); this.tm = setTimeout(() => this.setState({ n: 0 }), 520);
      },
      showDot: s.n > 0, dotX: s.x + 'px', dotY: s.y + 'px'
    }));
  }
}

DCRun(Component);
