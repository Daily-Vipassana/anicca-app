/*
 * dc-render.js — turns a Claude Design ".dc.html" artboard into plain, static HTML.
 *
 * Runs inside a browser page (export.mjs drives it with Playwright). It understands the
 * small template language those files use and nothing else:
 *   {{ path }} holes in text and attributes, <sc-if value>, <sc-for list as>,
 *   <dc-import name ...props> (child artboards), <helmet> head content, and the
 *   `class Component extends DCLogic { renderVals() {...} }` logic block.
 * Event handlers (onClick="{{fn}}") are dropped: the output is a static picture with links.
 *
 * window.dcRender(file, props, opts) -> { html, head: [string] }
 *   opts.hrefMap: { "X.dc.html": "flow.html#X" } rewrites links between artboards.
 */
(function () {
  const HOLE = /\{\{\s*([^}]+?)\s*\}\}/g;
  const WHOLE = /^\s*\{\{\s*([^}]+?)\s*\}\}\s*$/;
  const cache = new Map();

  class DCLogic {
    constructor(props) {
      this.props = props || {};
      this.state = {};
    }
    setState(s) {
      Object.assign(this.state, typeof s === 'function' ? s(this.state, this.props) : s);
    }
    forceUpdate() {}
  }

  function literal(expr) {
    if (expr === 'true') return { ok: true, v: true };
    if (expr === 'false') return { ok: true, v: false };
    if (expr === 'null') return { ok: true, v: null };
    if (expr === 'undefined') return { ok: true, v: undefined };
    if (/^-?\d+(\.\d+)?$/.test(expr)) return { ok: true, v: Number(expr) };
    const q = expr.match(/^(['"])(.*)\1$/);
    if (q) return { ok: true, v: q[2] };
    return { ok: false };
  }

  function lookup(scope, expr) {
    const lit = literal(expr);
    if (lit.ok) return lit.v;
    let cur = scope;
    for (const part of expr.split('.')) {
      if (cur == null) return undefined;
      cur = cur[part];
    }
    return cur;
  }

  function str(v) {
    if (v == null || typeof v === 'function') return '';
    return String(v);
  }

  function interp(text, scope) {
    return text.replace(HOLE, (_, e) => str(lookup(scope, e)));
  }

  function raw(text, scope) {
    const m = text.match(WHOLE);
    return m ? lookup(scope, m[1]) : interp(text, scope);
  }

  async function load(file) {
    if (cache.has(file)) return cache.get(file);
    const res = await fetch(file);
    if (!res.ok) throw new Error('Cannot load ' + file + ' (' + res.status + ')');
    const doc = new DOMParser().parseFromString(await res.text(), 'text/html');
    const xdc = doc.querySelector('x-dc');
    if (!xdc) throw new Error(file + ' has no <x-dc> root');
    const script = doc.querySelector('script[data-dc-script]');
    let Component = class extends DCLogic {
      renderVals() {
        return {};
      }
    };
    if (script) {
      // The logic block is plain classic JS that defines `class Component extends DCLogic`.
      Component = new Function('DCLogic', script.textContent + '\nreturn Component;')(DCLogic);
    }
    const helmet = xdc.querySelector(':scope > helmet');
    const head = helmet ? [...helmet.children].map((n) => n.outerHTML) : [];
    const body = [...xdc.childNodes].filter((n) => n !== helmet);
    const entry = { Component, head, body };
    cache.set(file, entry);
    return entry;
  }

  const camel = (s) => s.replace(/-([a-z])/g, (_, c) => c.toUpperCase());

  async function expand(node, scope, ctx, out) {
    if (node.nodeType === Node.TEXT_NODE) {
      out.appendChild(document.createTextNode(interp(node.textContent, scope)));
      return;
    }
    if (node.nodeType !== Node.ELEMENT_NODE) return;
    const tag = node.localName;

    if (tag === 'sc-if') {
      if (raw(node.getAttribute('value') || '', scope)) {
        for (const c of node.childNodes) await expand(c, scope, ctx, out);
      }
      return;
    }
    if (tag === 'sc-for') {
      const list = raw(node.getAttribute('list') || '', scope) || [];
      const as = node.getAttribute('as') || 'item';
      for (let i = 0; i < list.length; i++) {
        const inner = Object.assign(Object.create(null), scope, { [as]: list[i], $index: i });
        for (const c of node.childNodes) await expand(c, inner, ctx, out);
      }
      return;
    }
    if (tag === 'dc-import') {
      const props = {};
      for (const a of node.attributes) {
        if (a.name === 'name' || a.name.startsWith('hint-')) continue;
        props[camel(a.name)] = raw(a.value, scope);
      }
      const wrap = document.createElement('div');
      wrap.setAttribute('data-dc', node.getAttribute('name'));
      wrap.style.display = 'contents';
      await renderInto(node.getAttribute('name') + '.dc.html', props, ctx, wrap);
      out.appendChild(wrap);
      return;
    }

    const el = node.namespaceURI === 'http://www.w3.org/1999/xhtml'
      ? document.createElement(tag)
      : document.createElementNS(node.namespaceURI, node.tagName);
    for (const a of node.attributes) {
      if (/^on[A-Z]/.test(a.name) || /^on[a-z]+$/.test(a.name) || a.name.startsWith('hint-')) continue;
      let v = interp(a.value, scope);
      if (a.name === 'href' && ctx.hrefMap) {
        const m = v.match(/^\/?([^#?]+\.dc\.html)$/);
        if (m) v = ctx.hrefMap[m[1].split('/').pop()] || '#';
      }
      el.setAttribute(a.name, v);
    }
    // <template>-like holes are rare; children are expanded in order.
    for (const c of node.childNodes) await expand(c, scope, ctx, el);
    out.appendChild(el);
  }

  async function renderInto(file, props, ctx, out) {
    const { Component, head, body } = await load(file);
    head.forEach((h) => ctx.head.add(h));
    const inst = new Component(props || {});
    if (typeof inst.componentDidMount === 'function') {
      try {
        inst.componentDidMount();
      } catch (e) {
        /* static export: ignore */
      }
    }
    const vals = Object.assign(Object.create(null), inst.renderVals() || {});
    for (const n of body) await expand(n, vals, ctx, out);
  }

  window.dcRender = async function (file, props, opts) {
    const ctx = { head: new Set(), hrefMap: (opts && opts.hrefMap) || null };
    const root = document.createElement('div');
    await renderInto(file, props || {}, ctx, root);
    return { html: root.innerHTML.trim(), head: [...ctx.head] };
  };
})();
