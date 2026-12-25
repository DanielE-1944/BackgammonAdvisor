/* Backgammon Advisor engine for the browser.
   Rules: a port of Rules.java and Board.java. Best move: the wildbg networks (MIT / Apache-2.0), evaluated as in wildbg.
   A board is an array of 26 numbers seen from the player on roll, who moves from 24 to 1:
   positive = own checkers, negative = opponent, 25 = own bar, 0 = opponent's bar. */
(function (root) {
  'use strict';
  var BAR = 25;

  /* ---------- board ---------- */
  function start() {
    var p = new Array(26).fill(0);
    p[24] = 2; p[13] = 5; p[8] = 3; p[6] = 5; p[1] = -2; p[12] = -5; p[17] = -3; p[19] = -5;
    return p;
  }
  function flipped(p) { return p.map(function (_, i) { return -p[25 - i] || 0; }); }
  function myCount(p) { var s = 0; for (var i = 1; i <= 25; i++) if (p[i] > 0) s += p[i]; return s; }
  function oppCount(p) { var s = 0; for (var i = 0; i <= 24; i++) if (p[i] < 0) s -= p[i]; return s; }
  function myPips(p) { var s = 0; for (var i = 1; i <= 25; i++) if (p[i] > 0) s += p[i] * i; return s; }
  function oppPips(p) { return myPips(flipped(p)); }

  /* 0 = not over; 1 / 2 / 3 = white wins a single game / gammon / backgammon; negative = black wins */
  function result(p) {
    var i;
    if (myCount(p) === 0) {
      if (oppCount(p) < 15) return 1;
      for (i = 0; i <= 6; i++) if (p[i] < 0) return 3;
      return 2;
    }
    if (oppCount(p) === 0) {
      if (myCount(p) < 15) return -1;
      for (i = 19; i <= 25; i++) if (p[i] > 0) return -3;
      return -2;
    }
    return 0;
  }

  /* ---------- rules ---------- */
  function applyStep(p, from, to) {
    p[from]--;
    if (to === 0) return;
    if (p[to] === -1) { p[to] = 0; p[0]--; }
    p[to]++;
  }
  function singleSteps(p, die) {
    var res = [], from, t, i, high = 0;
    if (p[BAR] > 0) return p[BAR - die] >= -1 ? [[BAR, BAR - die]] : res;
    for (i = 24; i >= 1; i--) if (p[i] > 0) { high = i; break; }
    for (from = 24; from >= 1; from--) {
      if (p[from] <= 0) continue;
      t = from - die;
      if (t >= 1) { if (p[t] >= -1) res.push([from, t]); }
      else if (high <= 6 && (t === 0 || from === high)) res.push([from, 0]);
    }
    return res;
  }
  function search(p, dice, i, path, out) {
    var steps = i === dice.length ? [] : singleSteps(p, dice[i]);
    if (!steps.length) { out.push(path.slice()); return; }
    steps.forEach(function (s) {
      var next = p.slice();
      applyStep(next, s[0], s[1]);
      path.push([s[0], s[1], dice[i]]);
      search(next, dice, i + 1, path, out);
      path.pop();
    });
  }
  /* All legal full moves, each a list of [from, to, die]. Empty list = the turn passes. */
  function legalMoves(p, d1, d2) {
    var all = [], max = 0;
    if (d1 === d2) search(p, [d1, d1, d1, d1], 0, [], all);
    else { search(p, [d1, d2], 0, [], all); search(p, [d2, d1], 0, [], all); }
    all.forEach(function (m) { max = Math.max(max, m.length); });
    if (!max) return [];
    var best = all.filter(function (m) { return m.length === max; });
    if (max === 1 && d1 !== d2) {
      var big = Math.max(d1, d2), withBig = best.filter(function (m) { return m[0][2] === big; });
      if (withBig.length) best = withBig;
    }
    return best;
  }
  function startsWith(m, prefix) {
    return prefix.length <= m.length && prefix.every(function (s, i) { return m[i][0] === s[0] && m[i][1] === s[1]; });
  }
  /* Points one checker on 'from' can reach this turn, with one die or several in a row */
  function targetsFrom(legal, played, from) {
    var res = [];
    legal.forEach(function (m) {
      if (!startsWith(m, played)) return;
      for (var k = played.length, pos = from; k < m.length && m[k][0] === pos; k++) {
        pos = m[k][1];
        if (res.indexOf(pos) < 0) res.push(pos);
        if (pos === 0) break;
      }
    });
    return res;
  }
  function findPath(legal, played, from, to) {
    var best = null;
    legal.forEach(function (m) {
      if (!startsWith(m, played)) return;
      var path = [];
      for (var k = played.length, pos = from; k < m.length && m[k][0] === pos; k++) {
        path.push([m[k][0], m[k][1]]);
        pos = m[k][1];
        if (pos === to) { if (!best || path.length < best.length) best = path; break; }
        if (pos === 0) break;
      }
    });
    return best;
  }
  function isComplete(legal, played) {
    return !legal.length || legal.some(function (m) { return m.length === played.length && startsWith(m, played); });
  }

  /* ---------- neural networks: inputs -> tanh layer -> 6 probabilities ---------- */
  var nets = {};
  function net(name) {
    if (nets[name]) return nets[name];
    var n = root.BG_NETS[name], s = atob(n.data), b = new Uint8Array(s.length);
    for (var i = 0; i < s.length; i++) b[i] = s.charCodeAt(i);
    var f = new Float32Array(b.buffer), I = n.inputs, H = n.hidden, at = 0;
    function take(k) { at += k; return f.subarray(at - k, at); }
    return (nets[name] = { I: I, H: H, w: take(I * H), b: take(H), ow: take(H * 6), ob: take(6) });
  }
  function td(inp, at, n) {
    if (n === 1) inp[at] = 1;
    else if (n === 2) inp[at + 1] = 1;
    else if (n >= 3) { inp[at + 2] = 1; inp[at + 3] = n - 3; }
  }
  /* Equity of a position that is not over, for the player on roll */
  function equity(p) {
    var i, hiX = 25, loO = 0, h, k, sum;
    while (p[hiX] <= 0) hiX--;
    while (p[loO] >= 0) loO++;
    var contact = hiX > loO, n = net(contact ? 'contact' : 'race'), x = new Float32Array(n.I);
    x[0] = 15 - myCount(p); x[1] = 15 - oppCount(p);
    if (contact) {
      td(x, 2, p[BAR]);
      for (i = 1; i <= 24; i++) td(x, 6 + 4 * (i - 1), p[i]);
      for (i = 0; i <= 24; i++) td(x, 102 + 4 * i, -p[i]);
    } else {
      for (i = 1; i <= 23; i++) td(x, 2 + 4 * (i - 1), p[i]);
      for (i = 2; i <= 24; i++) td(x, 94 + 4 * (i - 2), -p[i]);
    }
    var on = [], out = [0, 1, 2, 3, 4, 5].map(function (k) { return n.ob[k]; });
    for (i = 0; i < n.I; i++) if (x[i]) on.push(i);
    for (h = 0; h < n.H; h++) {
      sum = n.b[h];
      for (i = 0; i < on.length; i++) sum += n.w[h * n.I + on[i]] * x[on[i]];
      sum = Math.tanh(sum);
      for (k = 0; k < 6; k++) out[k] += n.ow[k * n.H + h] * sum;
    }
    var m = Math.max.apply(null, out), e = out.map(function (v) { return Math.exp(v - m); });
    var t = e.reduce(function (a, b) { return a + b; });
    return (e[0] - e[3] + 2 * (e[1] - e[4]) + 3 * (e[2] - e[5])) / t;
  }

  /* ---------- best move ---------- */
  /* Every position reachable with a full legal move, without going through the same position twice */
  function positionsAfter(p, d1, d2) {
    var orders = d1 === d2 ? [[d1, d1, d1, d1]] : [[Math.min(d1, d2), Math.max(d1, d2)], [Math.max(d1, d2), Math.min(d1, d2)]];
    var levels = [];                                  // levels[n] = positions after n dice
    orders.forEach(function (dice, o) {
      var cur = [p];
      for (var i = 0; i < dice.length; i++) {
        var seen = {}, next = [];
        cur.forEach(function (q) {
          singleSteps(q, dice[i]).forEach(function (s) {
            var r = q.slice();
            applyStep(r, s[0], s[1]);
            var key = r.join();
            if (!seen[key]) { seen[key] = 1; next.push(r); }
          });
        });
        if (!next.length) break;
        (levels[i + 1] = levels[i + 1] || [])[o] = next;
        cur = next;
      }
    });
    if (levels.length < 2) return [];
    var last = levels[levels.length - 1];
    if (levels.length === 2 && d1 !== d2) return last[1] || last[0];   // one die only: the larger if possible
    return [].concat(last[0] || [], last[1] || []);
  }
  /* Steps [from, to] of the best move, or [] when there is no legal move */
  function bestMove(p, d1, d2) {
    var list = positionsAfter(p, d1, d2), best = null, low = Infinity;
    if (!list.length) return [];
    for (var i = 0; i < list.length; i++) {
      if (myCount(list[i]) === 0) { best = list[i]; break; }
      var e = equity(flipped(list[i]));               // the opponent is on roll next
      if (e < low) { low = e; best = list[i]; }
    }
    return describe(p, best, d1, d2);
  }
  /* The steps that lead from one position to another, in wildbg's order */
  function tryStep(p, from, die) {
    if (!(p[from] > 0) || !singleSteps(p, die).some(function (s) { return s[0] === from; })) return null;
    var q = p.slice();
    applyStep(q, from, Math.max(0, from - die));
    return q;
  }
  function same(a, b) { return a && b && a.join() === b.join(); }
  function describe(p, q, d1, d2) {
    var steps = [], i, cur;
    if (d1 === d2) {
      for (i = 25, cur = p; i > 0;) {
        if (cur[i] > q[i] && (cur[i] > 0)) { cur = tryStep(cur, i, d1); steps.push([i, Math.max(0, i - d1)]); } else i--;
      }
      return steps;
    }
    var from = [], small = Math.min(d1, d2), big = Math.max(d1, d2);
    for (i = 25; i >= 1 && from.length < 2; i--) {
      var more = p[i] - Math.max(0, q[i]);
      if (more === 2) from = [i, i]; else if (more === 1) from.push(i);
    }
    var orders = [[small, big], [big, small]];
    if (from.length === 1) {
      for (i = 0; i < 2; i++) {                       // one checker, both dice
        var a = orders[i][0], b = orders[i][1], mid = from[0] - a, one = mid > 0 && tryStep(p, from[0], a), two = one && tryStep(one, mid, b);
        if (same(two, q)) return [[from[0], mid], [mid, Math.max(0, mid - b)]];
      }
      for (i = 0; i < 2; i++) if (same(tryStep(p, from[0], orders[i][0]), q)) return [[from[0], Math.max(0, from[0] - orders[i][0])]];
    }
    var combos = [[0, big, 1, small], [0, small, 1, big], [1, big, 0, small], [1, small, 0, big]];
    for (i = 0; i < 4; i++) {                         // two checkers
      var f1 = from[combos[i][0]], da = combos[i][1], f2 = from[combos[i][2]], db = combos[i][3], r = tryStep(p, f1, da);
      r = r && tryStep(r, f2, db);
      if (same(r, q)) return [[f1, Math.max(0, f1 - da)], [f2, Math.max(0, f2 - db)]];
    }
    // Any other order the rules allow
    var m = legalMoves(p, d1, d2).filter(function (m) {
      var r = p.slice(); m.forEach(function (s) { applyStep(r, s[0], s[1]); }); return same(r, q);
    })[0];
    return m.map(function (s) { return [s[0], s[1]]; });
  }

  root.BG = { start: start, flipped: flipped, myCount: myCount, oppCount: oppCount, myPips: myPips, oppPips: oppPips, result: result,
    applyStep: applyStep, legalMoves: legalMoves, targetsFrom: targetsFrom, findPath: findPath, isComplete: isComplete,
    bestMove: bestMove, equity: equity, positionsAfter: positionsAfter };
})(typeof self !== 'undefined' ? self : globalThis);
