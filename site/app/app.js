(function () {
  'use strict';
  /* The screen works like MainActivity.java. Board indexes: 1..24 points, 25 = white's bar, 0 = black's bar, 26 = borne off. */
  var B = window.BG, OFF = 26;
  var $ = function (id) { return document.getElementById(id); };
  var store = {
    get: function (k) { try { return localStorage.getItem('ba.' + k); } catch (e) { return null; } },
    set: function (k, v) { try { localStorage.setItem('ba.' + k, v); } catch (e) { /* private mode */ } }
  };
  var want = new URLSearchParams(location.search).get('lang') || store.get('lang') || (/^(he|iw)/.test(navigator.language) ? 'he' : 'en');
  var lang = window.STR[want] ? want : 'en';
  store.set('lang', lang);
  if (location.search) history.replaceState(null, '', location.pathname);   // a reload keeps the chosen language

  var board = B.start(), moveOn = false, white = true, selected = -1;
  var advice = null;                 // { steps, black }: the engine's suggestion for this board
  var turn = null;                   // hand-played turn: { start, legal, played, d1, d2 }
  var message = null;                // function returning the text under the buttons, so it follows the language
  try {
    var s = JSON.parse(store.get('game'));
    if (s && s.board.length === 26) { board = s.board; white = s.white; }
  } catch (e) { /* new game */ }

  function t(k) { return window.STR[lang][k]; }
  function fmt(k) {
    var a = Array.prototype.slice.call(arguments, 1), i = 0;
    return t(k).replace(/%d-%d/g, '\u2066%d-%d\u2069').replace(/%[sd]/g, function () { return a[i++]; });
  }
  function colorName(w) { return t(w ? 'white' : 'black'); }
  function die(id) { return +$(id).value; }
  function toast(msg) {
    $('toast').textContent = msg; $('toast').hidden = false;
    clearTimeout(toast.timer);
    toast.timer = setTimeout(function () { $('toast').hidden = true; }, 3000);
  }

  /* ---------- numbering: the side to move always counts from 24 down to 1 ---------- */
  function toMover(i) { return i === OFF ? 0 : white ? i : i === 0 ? 25 : 25 - i; }
  function fromMover(p, w) { return p === 0 ? OFF : w ? p : p === 25 ? 0 : 25 - p; }
  function moverBoard(w) { return w ? board.slice() : B.flipped(board); }
  function chosen(i) { return i <= 25 && (white ? board[i] > 0 : board[i] < 0); }

  /* ---------- drawing ---------- */
  var R = 0.46, TOP = 0.5, BOTTOM = 11.1, MID = 5.8;
  function colOf(p) { return p <= 6 ? 13 - p : p <= 12 ? 12 - p : p <= 18 ? p - 13 : p - 12; }
  function pos(i, k) {
    k = Math.min(k, 4);
    if (i === 25) return [6.5, MID - R * 1.2 - k * 2 * R];
    if (i === 0) return [6.5, MID + R * 1.2 + k * 2 * R];
    return [colOf(i) + 0.5, i >= 13 ? TOP + R + k * 2 * R : BOTTOM - R - k * 2 * R];
  }
  function offPos(w) { return [13.5, w ? BOTTOM - R * 1.5 : TOP + R * 1.5]; }
  function circle(p, r, attrs) { return '<circle cx="' + p[0].toFixed(3) + '" cy="' + p[1].toFixed(3) + '" r="' + r + '" ' + attrs + '/>'; }
  function checker(p, w) { return circle(p, R, 'fill="' + (w ? '#F7F3E8' : '#1E1E1E') + '" stroke="#777" stroke-width=".04"'); }
  function text(x, y, str, size, fill, bold) {
    return '<text x="' + x + '" y="' + y + '" font-size="' + size + '" fill="' + fill + '" text-anchor="middle"' + (bold ? ' font-weight="700"' : '') + '>' + str + '</text>';
  }
  function count(p, n, w) { return text(p[0], p[1] + 0.16, n, 0.46, w ? '#000' : '#fff', true); }
  function arrow(a, b) {
    var ang = Math.atan2(b[1] - a[1], b[0] - a[0]), h = 0.45;
    function at(d, x) { return (b[0] - h * Math.cos(ang + d) * x).toFixed(3) + ',' + (b[1] - h * Math.sin(ang + d) * x).toFixed(3); }
    var e = at(0, 0.6).split(',');
    return '<line x1="' + a[0] + '" y1="' + a[1] + '" x2="' + e[0] + '" y2="' + e[1] + '" stroke="#FFC107" stroke-opacity=".92" stroke-width=".16" stroke-linecap="round"/>' +
      '<polygon points="' + b.join() + ' ' + at(-0.45, 1) + ' ' + at(0.45, 1) + '" fill="#FFC107"/>' + circle(a, 0.12, 'fill="#FFC107"');
  }
  var base = '<rect width="14" height="11.6" fill="#5D3A1A"/><rect y="0.5" width="13" height="10.6" fill="#2E6B3F"/>' +
    '<rect x="6" y="0.5" width="1" height="10.6" fill="#4A2E14"/><rect x="13" y="0.5" width="1" height="10.6" fill="#4A2E14"/>';
  for (var p = 1; p <= 24; p++) {
    var x = colOf(p), up = p >= 13, y = up ? TOP : BOTTOM;
    base += '<polygon points="' + x + ',' + y + ' ' + (x + 1) + ',' + y + ' ' + (x + 0.5) + ',' + (up ? TOP + 4.452 : BOTTOM - 4.452) + '" fill="' + (p % 2 ? '#A0412D' : '#E8D5A9') + '"/>' +
      text(x + 0.5, up ? 0.37 : 11.47, p, 0.36, '#F3E6C8');
  }
  base += text(6.5, 0.37, 'BAR', 0.33, '#F3E6C8') + text(13.5, 0.37, 'OFF', 0.33, '#F3E6C8');

  function drawBoard() {
    var out = base, i, k, n, w;
    for (i = 0; i <= 25; i++) {
      n = Math.abs(board[i]); w = board[i] > 0;
      for (k = 0; k < Math.min(n, 5); k++) out += checker(pos(i, k), w);
      if (n > 5) out += count(pos(i, 4), n, w);
    }
    [true, false].forEach(function (w) {
      var off = 15 - (w ? B.myCount(board) : B.oppCount(board));
      if (off > 0) out += checker(offPos(w), w) + count(offPos(w), off, w);
    });
    if (selected >= 0 && board[selected]) {
      out += circle(pos(selected, Math.abs(board[selected]) - 1), R + 0.08, 'fill="none" stroke="#FFC107" stroke-width=".12"');
      B.targetsFrom(turn.legal, turn.played, toMover(selected)).forEach(function (m) {
        var i = fromMover(m, white);
        out += circle(i === OFF ? offPos(white) : pos(i, Math.max(0, white ? board[i] : -board[i])), 0.2, 'fill="#FFC107" stroke="#5D3A1A" stroke-width=".04"');
      });
    }
    if (advice) {
      var temp = moverBoard(!advice.black), me = !advice.black;
      advice.steps.forEach(function (s) {
        out += arrow(pos(fromMover(s[0], me), Math.max(1, temp[s[0]]) - 1), s[1] === 0 ? offPos(me) : pos(fromMover(s[1], me), Math.max(0, temp[s[1]])));
        B.applyStep(temp, s[0], s[1]);
      });
    }
    $('svg').innerHTML = out;
  }

  /* Tap areas: real buttons over the drawing, so the board also works with a keyboard and VoiceOver */
  var areas = [];
  function area(i, col, upper) {
    var b = document.createElement('button');
    b.type = 'button';
    b.style.left = col * 100 / 14 + '%';
    b.style.top = upper ? '0' : '50%';
    if (i === OFF) b.style.height = '100%';
    b.onclick = function () { tap(i); };
    $('board').appendChild(b);
    areas.push([i, b]);
  }
  for (p = 24; p >= 1; p--) area(p, colOf(p), p >= 13);
  area(25, 6, true); area(0, 6, false); area(OFF, 13, true);

  function render() {
    document.documentElement.lang = lang;
    document.documentElement.dir = lang === 'he' ? 'rtl' : 'ltr';
    document.title = t('title');
    document.querySelectorAll('[data-t]').forEach(function (e) { e.textContent = t(e.getAttribute('data-t')); });
    $('home').href = '/?lang=' + lang;
    [['move', t(moveOn ? 'moveOn' : 'moveOff'), moveOn], ['white', t('white'), white], ['black', t('black'), !white]].forEach(function (b) {
      $(b[0]).textContent = (b[2] ? '✔\uFE0E ' : '') + b[1];
      $(b[0]).className = b[2] ? 'on' : '';
      $(b[0]).setAttribute('aria-pressed', b[2]);
    });
    $('d1').setAttribute('aria-label', t('die') + ' 1');
    $('d2').setAttribute('aria-label', t('die') + ' 2');
    $('pips').textContent = fmt('pips', B.myPips(board), B.oppPips(board));
    $('result').textContent = over() ? winText() : message ? message() : '';
    areas.forEach(function (a) {
      var i = a[0], v = board[i];
      var name = i === OFF ? t('off') : i === 25 ? t('bar') + ' ' + t('white') : i === 0 ? t('bar') + ' ' + t('black') : t('point') + ' ' + i;
      a[1].setAttribute('aria-label', name + (i === OFF ? '' : ': ' + (v ? Math.abs(v) + ' ' + colorName(v > 0) : t('empty'))));
    });
    drawBoard();
    store.set('game', JSON.stringify({ board: turn ? turn.start : board, white: white }));
  }

  /* ---------- game ---------- */
  function over() { return B.result(board) !== 0; }
  function winText() { var r = B.result(board); return fmt('win' + Math.abs(r), colorName(r > 0)); }
  function clearResult() { advice = null; message = null; }
  function cancelTurn() {              // take back a half-played hand turn
    if (turn && turn.played.length) board = turn.start;
    turn = null; selected = -1;
  }
  function pass(text) { turn = null; selected = -1; white = !white; message = text; }
  function doneText(w, a, b) { return function () { return fmt('turnDone', colorName(w), a, b, colorName(!w)); }; }

  function tap(i) {
    if (over()) return toast(t('gameOver'));
    if (!moveOn) return toast(t('turnMoveOn'));
    if (selected < 0) {
      if (!chosen(i)) { if (i !== OFF && board[i]) toast(fmt('wrongColor', colorName(white))); return; }
      if (!turn) {
        clearResult();
        turn = { start: board.slice(), legal: B.legalMoves(moverBoard(white), die('d1'), die('d2')), played: [], d1: die('d1'), d2: die('d2') };
        if (!turn.legal.length) {
          var w = white, a = turn.d1, b = turn.d2;
          pass(function () { return fmt('noLegalPass', colorName(w), a, b, colorName(!w)); });
          return render();
        }
      }
      if (!B.targetsFrom(turn.legal, turn.played, toMover(i)).length) { toast(t('cantMove')); return render(); }
      selected = i;
      return render();
    }
    if (i === selected) { selected = -1; return render(); }
    var path = B.findPath(turn.legal, turn.played, toMover(selected), toMover(i));
    if (!path) {
      if (chosen(i) && B.targetsFrom(turn.legal, turn.played, toMover(i)).length) { selected = i; return render(); }
      return toast(t('illegal'));
    }
    var mb = moverBoard(white);
    path.forEach(function (s) { B.applyStep(mb, s[0], s[1]); });
    board = white ? mb : B.flipped(mb);
    turn.played = turn.played.concat(path);
    selected = -1;
    clearResult();
    if (over()) { turn = null; toast(winText()); }
    else if (B.isComplete(turn.legal, turn.played)) pass(doneText(white, turn.d1, turn.d2));
    render();
  }

  function ask() {
    if (over()) return toast(t('gameOver'));
    cancelTurn();
    var black = !white, me = moverBoard(white);
    var steps = B.bestMove(me, die('d1'), die('d2'));
    advice = { steps: steps, black: black, d1: die('d1'), d2: die('d2') };
    message = function () {
      if (!steps.length) return t('pass');
      var txt = steps.map(function (s) {
        return (s[0] === 25 ? 'bar' : black ? 25 - s[0] : s[0]) + '/' + (s[1] === 0 ? 'off' : black ? 25 - s[1] : s[1]);
      }).join(' ');
      return fmt('resultColor', colorName(!black), '\u2066' + txt + '\u2069');
    };
    render();
  }

  function apply() {
    if (!advice) return toast(t('noMove'));
    var a = advice, w = !a.black, mb = moverBoard(w);
    a.steps.forEach(function (s) { B.applyStep(mb, s[0], s[1]); });
    board = w ? mb : B.flipped(mb);
    turn = null; selected = -1;
    clearResult();
    if (over()) toast(winText());
    else { white = !w; message = doneText(w, a.d1, a.d2); }
    render();
  }

  /* ---------- controls ---------- */
  ['d1', 'd2'].forEach(function (id, k) {
    for (var i = 1; i <= 6; i++) $(id).add(new Option(i, i));
    $(id).value = k ? 1 : 3;
    $(id).onchange = function () { cancelTurn(); clearResult(); render(); };
  });
  $('roll').onclick = function () {
    $('d1').value = 1 + Math.floor(Math.random() * 6);
    $('d2').value = 1 + Math.floor(Math.random() * 6);
    cancelTurn(); clearResult(); render();
  };
  $('move').onclick = function () { cancelTurn(); clearResult(); moveOn = !moveOn; render(); };
  $('white').onclick = function () { cancelTurn(); clearResult(); white = true; render(); };
  $('black').onclick = function () { cancelTurn(); clearResult(); white = false; render(); };
  $('best').onclick = ask;
  $('apply').onclick = apply;
  $('start').onclick = function () { turn = null; selected = -1; board = B.start(); clearResult(); render(); };
  $('lang').onclick = function () { lang = lang === 'he' ? 'en' : 'he'; store.set('lang', lang); render(); };

  /* ---------- Home Screen hint, Apple devices only ---------- */
  var ua = navigator.userAgent;
  var apple = /iPhone|iPad|iPod/.test(ua) || (/Macintosh/.test(ua) && navigator.maxTouchPoints > 1);
  var installed = navigator.standalone || matchMedia('(display-mode: standalone)').matches;
  $('install').hidden = !apple || installed || store.get('noInstall') === '1';
  $('hideInstall').onclick = function () { store.set('noInstall', '1'); $('install').hidden = true; };

  render();
  if ('serviceWorker' in navigator) navigator.serviceWorker.register('sw.js').catch(function () {});
})();
