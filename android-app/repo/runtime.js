/* Tiny runtime that plays the prototype's design-component pages as a normal website. */
(function () {
  var P = window.preact, h = P.h, render = P.render, Fragment = P.Fragment;
  var comp, tpl, root, pending = false;

  window.DCLogic = function DCLogic(props) { this.props = props || {}; };
  window.DCLogic.prototype.setState = function (u, cb) {
    var prev = this.state;
    var next = typeof u === 'function' ? u(this.state, this.props) : u;
    this.state = Object.assign({}, this.state, next);
    schedule(prev);
    if (cb) Promise.resolve().then(cb);
  };
  window.DCLogic.prototype.forceUpdate = function () { schedule(this.state); };

  var firstPrev = null;
  function schedule(prev) {
    if (!pending) firstPrev = prev;
    if (pending) return;
    pending = true;
    Promise.resolve().then(function () {
      pending = false;
      draw();
      if (comp.componentDidUpdate) comp.componentDidUpdate(comp.props, firstPrev);
    });
  }

  var HOLE = /\{\{\s*([^}]+?)\s*\}\}/g;
  var WHOLE = /^\s*\{\{\s*([^}]+?)\s*\}\}\s*$/;

  function look(path, sc) {
    if (path === 'true') return true;
    if (path === 'false') return false;
    if (path === 'null') return null;
    if (/^-?\d+(\.\d+)?$/.test(path)) return Number(path);
    var m = path.match(/^(['"])(.*)\1$/); if (m) return m[2];
    var parts = path.split('.'), v = sc[parts[0]];
    for (var i = 1; i < parts.length; i++) { if (v == null) return undefined; v = v[parts[i]]; }
    return v;
  }
  function interp(s, sc) {
    return s.replace(HOLE, function (_, p) { var v = look(p, sc); return v == null ? '' : String(v); });
  }
  function raw(s, sc) { var m = s.match(WHOLE); return m ? look(m[1], sc) : interp(s, sc); }
  function child(sc, extra) { var o = Object.create(sc); for (var k in extra) o[k] = extra[k]; return o; }

  function kids(node, sc) {
    var out = [];
    for (var c = node.firstChild; c; c = c.nextSibling) {
      var v = conv(c, sc);
      if (Array.isArray(v)) out.push.apply(out, v); else if (v != null) out.push(v);
    }
    return out;
  }

  function conv(n, sc) {
    if (n.nodeType === 3) return interp(n.nodeValue, sc);
    if (n.nodeType !== 1) return null;
    var tag = n.localName;
    if (tag === 'sc-if') return raw(n.getAttribute('value') || '', sc) ? kids(n, sc) : null;
    if (tag === 'sc-for') {
      var list = raw(n.getAttribute('list') || '', sc) || [], as = n.getAttribute('as') || 'item';
      var res = [];
      for (var i = 0; i < list.length; i++) {
        var x = {}; x[as] = list[i]; x.$index = i;
        res.push(h(Fragment, { key: i }, kids(n, child(sc, x))));
      }
      return res;
    }
    var props = {};
    for (var a = 0; a < n.attributes.length; a++) {
      var at = n.attributes[a], name = at.name;
      if (name.indexOf('hint-') === 0) continue;
      var v = raw(at.value, sc);
      if (name.slice(0, 2) === 'on') { if (typeof v === 'function') props[name] = v; continue; }
      if (name === 'ref') { if (typeof v === 'function') props.ref = v; continue; }
      if (v === undefined || v === null || v === false) continue;
      props[name] = v;
    }
    var content = tag === 'template' ? n.content : n;
    return h(tag, props, kids(content, sc));
  }

  function draw() {
    var vals = comp.renderVals();
    render(h(Fragment, null, kids(tpl.content, vals)), root);
    if (window.__fitReady) paintBack(document.body.classList.contains('m'));
  }

  function fit() {
    var vw = window.visualViewport ? window.visualViewport.width : window.innerWidth;
    var vh = window.visualViewport ? window.visualViewport.height : window.innerHeight;
    var mobile = vw <= 600;
    document.body.classList.toggle('m', mobile);
    var s = Math.min(vw / 390, vh / 844);
    if (!mobile) s = Math.min(s * 0.94, 1);
    root.style.transform = 'scale(' + s + ')';
    root.style.margin = (-844 * (1 - s) / 2) + 'px ' + (-390 * (1 - s) / 2) + 'px';
    paintBack(mobile);
  }
  function paintBack(mobile) {
    var el = root.firstElementChild, cs;
    while (el) {
      cs = getComputedStyle(el);
      if (cs.backgroundImage !== 'none' || cs.backgroundColor !== 'rgba(0, 0, 0, 0)') break;
      el = el.firstElementChild;
    }
    var st = document.getElementById('stage');
    if (mobile && el) { st.style.backgroundImage = cs.backgroundImage; st.style.backgroundColor = cs.backgroundColor; st.style.backgroundSize = '100% 100%'; }
    else { st.style.backgroundImage = ''; st.style.backgroundColor = ''; }
  }

  window.DCRun = function (Component) {
    tpl = document.getElementById('T');
    root = document.getElementById('root');
    comp = new Component({});
    if (!comp.state) comp.state = {};
    draw();
    if (comp.componentDidMount) comp.componentDidMount();
    window.__fitReady = true; fit();
    window.addEventListener('resize', fit);
    if (window.visualViewport) window.visualViewport.addEventListener('resize', fit);
  };
})();
