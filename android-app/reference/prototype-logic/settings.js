class Component extends DCLogic {
  constructor(props) {
    super(props);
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
    this.SPENT = { food: 3000, home: 3500, fashion: 2600, other: 1400 };
    this.form = { name: '', last: '' };
    this.state = {
      open: false, card: null,
      ag: {
        muse: { on: true, limit: 6000, spent: 4600, cards: { c1: true, c2: true, c3: false }, cats: { food: true, home: true, fashion: false, other: true }, ask: true },
        errand: { on: true, limit: 3000, spent: 2100, cards: { c1: false, c2: false, c3: true }, cats: { food: false, home: true, fashion: true, other: true }, ask: false }
      },
      add: { open: false, name: '', last: '', line: 30000, type: 'Physical', who: { you: true, muse: false, errand: false }, err: '' }, extra: [], toast: '',
      goals: { food: 3500, home: 3000, fashion: 2000, other: 1500 },
      theme: th, themeOpen: false
    };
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
  upd(id, fn) { const ag = JSON.parse(JSON.stringify(this.state.ag)); fn(ag[id]); this.setState({ ag }); }
  renderVals() {
    const __T = (this.themes || []).find((t) => t.id === (this.state && this.state.theme)) || (this.themes || [])[0] || {};
    window.__A = window.__ACC[__T.acc === 'blue' ? 'blue' : 'lime'];
    const __acc = { accClass: __T.acc === 'blue' ? 'acc-blue' : 'acc-lime', acc_a1: window.__A.a1, acc_a1r: window.__A.a1r, acc_a2: window.__A.a2, acc_a3: window.__A.a3, acc_a4: window.__A.a4, acc_f1: window.__A.f1, acc_f2: window.__A.f2, acc_f3: window.__A.f3, acc_f4: window.__A.f4, acc_f5: window.__A.f5, acc_c1: window.__A.c1, acc_c2: window.__A.c2 };
    const s = this.state, o = s.open, fmt = (v) => 'THB ' + v.toLocaleString('en-US');
    const CARD = { c1: { name: 'Lumen Everyday ••4417', amt: 4600, ai: 3100, who: 'Used by You and Muse' }, c2: { name: 'Lumen Platinum ••0932', amt: 3800, ai: 1500, who: 'Used by You and Muse' }, c3: { name: 'Lumen Agent Card ••7781', amt: 2100, ai: 2100, who: 'Virtual card · only AI Agent can use it' } };
    const pick = (id) => () => o ? this.setState({ card: s.card === id ? null : id }) : this.setState({ open: true });
    const sel = s.card ? CARD[s.card] : null;
    const tf = (open, sel, y, r) => open ? 'translateY(' + y + 'px) rotate(' + r + 'deg)' + (sel ? ' scale(1.03)' : '') : 'none';
    const chip = (on) => ({ border: on ? window.__A.a1 : '#333333', bg: on ? ('rgba('+window.__A.a1r+',0.12)') : 'transparent', fg: on ? window.__A.a1 : '#8D8D8D', onStr: on ? 'true' : 'false' });
    const AG = [['muse', 'Muse', 'M', window.__A.a1], ['errand', 'AI Agent', 'A', window.__A.a2]];
    return Object.assign({}, __acc, Object.assign(this.themeVals(90, 470), {
      toggle: () => this.setState({ open: !o, card: o ? null : s.card }),
      openStr: o ? 'true' : 'false', plusRot: o ? 'rotate(45deg)' : 'none', pe: o ? 'auto' : 'none',
      t1: o ? 'translateY(-140px) rotate(-5deg)' + (s.card === 'c1' ? ' scale(1.04)' : '') : 'none', t2: o ? 'translateY(-93px) rotate(1deg)' + (s.card === 'c2' ? ' scale(1.04)' : '') : 'none', t3: o ? 'translateY(-46px) rotate(6deg)' + (s.card === 'c3' ? ' scale(1.04)' : '') : 'none',
      pocketHint: o ? 'tap to close' : 'tap to open',
      o1: s.card === 'c1' ? window.__A.a1 : 'transparent', o2: s.card === 'c2' ? window.__A.a1 : 'transparent', o3: s.card === 'c3' ? '#F4F4F4' : 'transparent',
      p1: s.card === 'c1' ? 'true' : 'false', p2: s.card === 'c2' ? 'true' : 'false', p3: s.card === 'c3' ? 'true' : 'false',
      pick1: pick('c1'), pick2: pick('c2'), pick3: pick('c3'),
      hasCard: !!sel, noCard: !sel,
      folderHint: o ? 'Tap a card to see who uses it' : 'Tap the folder to see your cards',
      cardName: sel ? sel.name : '', cardAmt: sel ? fmt(sel.amt) : '', cardWho: sel ? sel.who + ' · AI ' + fmt(sel.ai) : '',
      cardAi: sel ? sel.ai : 0, cardYou: sel ? sel.amt - sel.ai : 0,
      addOpen: s.add.open,
      openAdd: (e) => { e.stopPropagation(); this.form = { name: '', last: '' }; this.setState({ add: { open: true, name: '', last: '', line: 30000, type: 'Physical', who: { you: true, muse: false, errand: false }, err: '' } }); },
      closeAdd: () => this.setState({ add: Object.assign({}, s.add, { open: false }) }),
      inName: (e) => { this.form.name = e.target.value; },
      inLast: (e) => { const v = e.target.value.replace(/\D/g, '').slice(0, 4); if (v !== e.target.value) e.target.value = v; this.form.last = v; },
      commit: () => this.setState({ add: Object.assign({}, s.add, { name: this.form.name, last: this.form.last, err: '' }) }),
      fName: s.add.name, fLast: s.add.last, fLine: s.add.line.toLocaleString('en-US'),
      lineMinus: () => this.setState({ add: Object.assign({}, s.add, this.form, { line: Math.max(5000, s.add.line - 5000) }) }),
      linePlus: () => this.setState({ add: Object.assign({}, s.add, this.form, { line: Math.min(500000, s.add.line + 5000) }) }),
      types: ['Physical', 'Virtual'].map((label) => Object.assign({ label, pick: () => this.setState({ add: Object.assign({}, s.add, this.form, { type: label }) }) }, chip(s.add.type === label))),
      whos: [['you', 'You'], ['muse', 'Muse'], ['errand', 'AI Agent']].map(([k, label]) => Object.assign({ label, pick: () => this.setState({ add: Object.assign({}, s.add, this.form, { who: Object.assign({}, s.add.who, { [k]: !s.add.who[k] }) }) }) }, chip(s.add.who[k]))),
      pvBank: s.add.name || 'Your bank', pvLast: s.add.last || '····', pvType: s.add.type.toUpperCase() + ' · THB ' + s.add.line.toLocaleString('en-US') + '/MO',
      pvWho: (['you', 'muse', 'errand'].filter((k) => s.add.who[k]).map((k) => ({ you: 'YOU', muse: 'MUSE', errand: 'AI AGENT' })[k]).join(' + ')) || 'NOBODY YET',
      pvBg: s.add.type === 'Virtual' ? ('linear-gradient(135deg,'+window.__A.a1+','+window.__A.a2+')') : 'linear-gradient(135deg,#2A2A2A,#050505)', pvInk: s.add.type === 'Virtual' ? '#0A0A0A' : '#F4F4F4',
      lastBorder: s.add.err ? window.__A.a4 : '#333333', errText: s.add.err || 'Only the last 4 digits are kept in the app.', errColor: s.add.err ? window.__A.a4 : '#6E6E6E',
      saveAdd: () => {
        const f = Object.assign({}, s.add, this.form);
        if (!/^\d{4}$/.test(f.last)) { this.setState({ add: Object.assign(f, { err: 'Enter the last 4 digits of the card.' }) }); return; }
        const id = 'x' + f.last, ag = JSON.parse(JSON.stringify(s.ag)); ag.muse.cards[id] = !!f.who.muse; ag.errand.cards[id] = !!f.who.errand;
        this.setState({ ag, extra: s.extra.concat([{ id, last: f.last, name: f.name || 'New card', ai: !!(f.who.muse || f.who.errand) }]), add: Object.assign(f, { open: false }), toast: 'Card ••' + f.last + ' added' });
        clearTimeout(this.tt); this.tt = setTimeout(() => this.setState({ toast: '' }), 2600);
      },
      cardCount: (3 + s.extra.length) + ' cards · ' + (2 + s.extra.filter((x) => x.ai).length) + ' used by AI',
      toast: s.toast, hasToast: !!s.toast,
      goalNote: (() => { const n = ['food', 'home', 'fashion', 'other'].filter((k) => this.SPENT[k] > s.goals[k]).length; return n ? n + ' over goal' : 'all on track'; })(),
      goals: [['food', 'Food'], ['home', 'Home'], ['fashion', 'Fashion'], ['other', 'Other']].map(([k, name], i) => {
        const goal = s.goals[k], spent = this.SPENT[k], pct = Math.round(spent / goal * 100), set = (d) => () => this.setState({ goals: Object.assign({}, s.goals, { [k]: Math.min(20000, Math.max(500, goal + d)) }) });
        return { name, spent: fmt(spent), goal: goal.toLocaleString('en-US'), line: i ? '1px solid #1F1F1F' : 'none',
          minus: set(-500), plus: set(500), minusLabel: 'Lower ' + name + ' goal', plusLabel: 'Raise ' + name + ' goal',
          pct: Math.min(100, pct) + '%', barColor: pct > 100 ? window.__A.a4 : pct >= 80 ? window.__A.a3 : window.__A.a1,
          note: pct > 100 ? 'Over goal by ' + fmt(spent - goal) : fmt(goal - spent) + ' left · ' + pct + '% used', noteColor: pct > 100 ? window.__A.a4 : pct >= 80 ? window.__A.a3 : '#8D8D8D' };
      }),
      rulesNote: s.card ? 'Showing agents on ' + s.card.replace('c1', '••4417').replace('c2', '••0932').replace('c3', '••7781') : '2 agents',
      agents: AG.map(([id, name, initial, dot]) => {
        const a = s.ag[id], uses = !s.card || a.cards[s.card], left = a.limit - a.spent, pct = Math.min(100, Math.round(a.spent / a.limit * 100));
        return {
          name, initial, dot: a.on ? dot : '#333333',
          status: a.on ? fmt(a.spent) + ' spent this month' : 'Paused · can’t buy anything',
          border: s.card && uses ? window.__A.a1 : '#1F1F1F', fade: uses ? (a.on ? 1 : 0.55) : 0.3,
          onStr: a.on ? 'true' : 'false', switchLabel: 'Let ' + name + ' spend', swBg: a.on ? window.__A.a1 : '#333333', swX: a.on ? '23px' : '3px',
          togglePause: () => this.upd(id, (x) => { x.on = !x.on; }),
          limit: a.limit.toLocaleString('en-US'),
          minus: () => this.upd(id, (x) => { x.limit = Math.max(1000, x.limit - 500); }),
          plus: () => this.upd(id, (x) => { x.limit = Math.min(20000, x.limit + 500); }),
          pct: pct + '%', barColor: pct >= 90 ? window.__A.a4 : pct >= 80 ? window.__A.a3 : window.__A.a1,
          left: left >= 0 ? fmt(left) + ' left · alert at 80%' : 'Over limit by ' + fmt(-left), leftColor: pct >= 80 ? window.__A.a3 : '#8D8D8D',
          cards: [['c1', '••4417'], ['c2', '••0932'], ['c3', '••7781']].concat(s.extra.map((x) => [x.id, '••' + x.last])).map(([cid, label]) => Object.assign({ label, toggle: () => this.upd(id, (x) => { x.cards[cid] = !x.cards[cid]; }) }, chip(!!a.cards[cid]))),
          cats: [['food', 'Food'], ['home', 'Home'], ['fashion', 'Fashion'], ['other', 'Other']].map(([k, label]) => Object.assign({ label, toggle: () => this.upd(id, (x) => { x.cats[k] = !x.cats[k]; }) }, chip(a.cats[k]))),
          askStr: a.ask ? 'true' : 'false', toggleAsk: () => this.upd(id, (x) => { x.ask = !x.ask; }),
          askBorder: a.ask ? window.__A.a1 : '#555555', askBg: a.ask ? window.__A.a1 : 'transparent', askTick: a.ask ? '✓' : ''
        };
      })
    }));
  }
}

DCRun(Component);
