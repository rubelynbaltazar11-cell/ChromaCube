// Service Worker registration when served over HTTP/HTTPS (skipped cleanly on file:// inside .ipa)
if ('serviceWorker' in navigator && (location.protocol === 'https:' || location.hostname === 'localhost')) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  });
}

const ALGS = {
  OLL: [
    { n: 'OLL 21 (H Cross)', c: '2 opposite headlights + 2 bars', s: "R U2 R' U' R U R' U' R U' R'" },
    { n: 'OLL 22 (Pi Cross)', c: 'Left bar + 2 right headlights', s: "R U2 R2 U' R2 U' R2 U2 R" },
    { n: 'OLL 23 (Headlights)', c: 'Back corners pointed toward B', s: "R2 D R' U2 R D' R' U2 R'" },
    { n: 'OLL 24 (Chameleon)', c: 'F/B sticker on left front', s: "r U R' U' r' F R F'" },
    { n: 'OLL 25 (Bowtie)', c: 'Diagonal corners twisted', s: "F' r U R' U' r' F R" },
    { n: 'OLL 26 (Anti-Sune)', c: '1 oriented corner at back-left', s: "R U2 R' U' R U' R'" },
    { n: 'OLL 27 (Sune)', c: '1 oriented corner at front-left', s: "R U R' U R U2 R'" },
    { n: 'OLL 33 (Key / T-Shape)', c: 'T shape + adjacent bars', s: "R U R' U' R' F R F'" },
    { n: 'OLL 45 (Suit Up / T)', c: 'T shape + headlights on left', s: "F R U R' U' F'" }
  ],
  PLL: [
    { n: 'T-Perm', c: 'Left headlights + right bar', s: "R U R' U' R' F R2 U' R' U' R U R' F'" },
    { n: 'Ua-Perm', c: 'Solved back bar, 3-edge CCW', s: "R U' R U R U R U' R' U' R2" },
    { n: 'Ub-Perm', c: 'Solved back bar, 3-edge CW', s: "R2 U R U R' U' R' U' R' U R'" },
    { n: 'H-Perm', c: 'Opposite 4-edge swap', s: "M2 U M2 U2 M2 U M2" },
    { n: 'Z-Perm', c: 'Adjacent edge pairs swap', s: "M' U M2 U M2 U M' U2 M2" },
    { n: 'Jb-Perm', c: 'Left 3-sticker bar + adjacent swap', s: "R U R' F' R U R' U' R' F R2 U' R'" },
    { n: 'Y-Perm', c: '2 corners diagonal + adjacent edges', s: "F R U' R' U' R U R' F' R U R' U' R' F R F'" },
    { n: 'Aa-Perm', c: '2x2 block at back-left', s: "x R' U R' D2 R U' R' D2 R2 x'" },
    { n: 'F-Perm', c: 'Full bar on left, opposite stickers', s: "R' U' F' R U R' U' R' F R2 U' R' U' R U R' U R" }
  ],
  F2L: [
    { n: 'F2L 1 (Basic Insert)', c: 'Pair split, U white facing front', s: "U R U' R'" },
    { n: 'F2L 4 (Direct R U R\')', c: 'Ready pair above FR slot', s: "R U R'" },
    { n: 'F2L 10 (Corner Twist)', c: 'White up, edge matches F', s: "U' R U R' U R U R'" },
    { n: 'F2L 14 (Attached Pair)', c: 'Flipped attachment in U layer', s: "U' R U' R' U R U R'" },
    { n: 'F2L 23 (Corner in Slot)', c: 'Corner white facing F in slot', s: "R U R' U2 R U R' U' R U R'" },
    { n: 'F2L 31 (Edge in Slot)', c: 'Edge flipped inside slot', s: "U' R' F R F' R U' R'" }
  ]
};

const ACADEMY_COURSES = [
  {
    id: '2x2', title: '2x2', sub: 'Ortega & CLL',
    lessons: [
      { t: '1. First Face (Color Neutral)', b: 'Build any 1 face first without worrying about side permutation. Pick the color with 2+ pieces already paired.', alg: "R U R' / F' U' F" },
      { t: '2. OLL on Top Layer', b: 'Orient the opposite face using 7 OLL cases (Sune, Anti-Sune, H, Pi, T, L, U).', alg: "R U R' U R U2 R'" },
      { t: '3. PBL (Permute Both Layers)', b: 'Align bars on bottom and top and solve both layers in one look.', alg: "R2 U' B2 U2 R2 U' R2" }
    ]
  },
  {
    id: '3x3_beg', title: '3x3 Beginner', sub: 'Layer-by-Layer',
    lessons: [
      { t: '1. White Cross', b: 'Align white edges around yellow center (daisy), match side centers, then D2 each edge down.', alg: 'F2 / R2 / L2 / B2' },
      { t: '2. First Layer Corners', b: 'Place white-side corners above their slot and repeat the 4-move right/left trigger until solved.', alg: "R U R' U'" },
      { t: '3. Middle Edges & Last Layer', b: 'Insert middle edges away from target color, make yellow cross, orient corners with Sune, then finish with Ua/Aa.', alg: "F R U R' U' F'" }
    ]
  },
  {
    id: 'cfop', title: '3x3 CFOP', sub: 'Cross, F2L, OLL, PLL',
    lessons: [
      { t: '1. Sub-8 Move Cross', b: 'Solve the cross on D during inspection using relative color order (B-O-G-R).', alg: "D' R' F D2 L" },
      { t: '2. Intuitive & Lookahead F2L', b: 'Pair corner + edge in U and insert into FR/FL/BR/BL back slots first without regripping.', alg: "U R U' R' / U' L' U L" },
      { t: '3. 2-Look -> Full OLL & PLL', b: 'Master 57 OLL and 21 PLL triggers using clean right/left index flicks and M2 ring-middle doubles.', alg: "R U R' U' R' F R2 U' R' U' R U R' F'" }
    ]
  },
  {
    id: 'roux', title: 'Roux', sub: 'Blockbuilding + LSE',
    lessons: [
      { t: '1. First 1x2x3 Block (FB)', b: 'Build a 1x2x3 block on the Left face using D/L/R/M freedom without any cube rotations.', alg: "r' U' R U M2" },
      { t: '2. Second 1x2x3 Block (SB)', b: 'Build the opposite 1x2x3 block on Right using only <R, r, U, M> moves.', alg: "R U' R' U' r U R'" },
      { t: '3. CMLL & LSE (Last 6 Edges)', b: 'Solve U corners (ignoring M-slice), orient all 6 edges (EO), solve UL/UR edges, then 4c M/U finish.', alg: "M' U M' U2 M U M'" }
    ]
  },
  {
    id: 'zb', title: 'ZB Method', sub: 'ZBLS + ZBLL / COLL',
    lessons: [
      { t: '1. ZBLS (Edge Orientation Last Slot)', b: 'While inserting the 4th F2L pair, simultaneously orient all 4 U-layer edges so you always skip to a ZBLL cross.', alg: "R U' R' U2 F' U' F" },
      { t: '2. COLL + EPLL Bridge', b: 'Learn COLL first to solve all U corners whenever edges are oriented, leaving only Ua/Ub/H/Z (EPLL).', alg: "R U R' U R U' R' U R U2 R'" },
      { t: '3. Full ZBLL Recognition', b: 'Recognize corner twist + CP + edge permutation in 1 look to solve the entire Last Layer in ~12 moves.', alg: "R U2 R' U' R U' R2 U2 R U R' U R" }
    ]
  },
  {
    id: 'zz_petrus', title: 'ZZ & Petrus', sub: 'EO-Line & Block',
    lessons: [
      { t: '1. ZZ EOLine / EOCross', b: 'Inspect all 12 edges to orient bad edges with F/B quarter turns, leaving a rotationless <R, U, L> F2L.', alg: "F R' U' B D2" },
      { t: '2. Petrus 2x2x2 -> 2x2x3 -> EO', b: 'Expand a 2x2x2 corner-edge block into a 2x2x3, flip bad edges, and finish F2L with <R, U>.', alg: "F' U F / R U R'" }
    ]
  },
  {
    id: '4x4', title: '4x4 Yau / Redux', sub: 'Centers, Edges & Parity',
    lessons: [
      { t: '1. Yau Half-Centers & 3 Cross Edges', b: 'Solve White & Yellow centers, place 3 White cross edges, then finish the remaining 4 centers.', alg: "Rw U Rw' / Lw' U2 Lw" },
      { t: '2. 3-2-3 Edge Pairing', b: 'Slice Uw, pair 3 edges, slice Uw\' and pair the rest fast without disrupting the cross.', alg: "Uw' R U R' F R' F' R Uw" },
      { t: '3. OLL & PLL Parity', b: 'Handle single-edge flip (OLL parity) and 2-edge swap (PLL parity) at the end of 3x3 stage.', alg: "Rw U2 x Rw U2 Rw U2 Rw' U2 Lw U2 Rw' U2 Rw U2 Rw' U2 Rw'" }
    ]
  },
  {
    id: '5x5', title: '5x5 Reduction', sub: 'Centers + Freeslice',
    lessons: [
      { t: '1. Inner Bars & Outer Centers', b: 'Build a 1x3 center bar then attach two 1x3 outer bars using commutators or safe U turns.', alg: "Rw U Rw' U Rw U2 Rw'" },
      { t: '2. Freeslice Tredge Pairing', b: 'Use middle E-slices freely while placing completed tredges into U and D faces; fix middle wing flips cleanly.', alg: "Rw U2 Rw U2 F2 Rw F2 Lw' U2 Lw U2 Rw2" }
    ]
  },
  {
    id: 'pyra', title: 'Pyraminx', sub: 'L4E & Layer-by-Layer',
    lessons: [
      { t: '1. Tips & V-Shape', b: 'Match the 3 centers and build a V (2 bottom edges solved) before solving the last 4 edges (L4E).', alg: "R U' R' U R U' R'" },
      { t: '2. Last Layer Cases', b: 'Recognize clockwise/counter-clockwise 3-cycle and 2-flip edge triggers.', alg: "R' L R L' U L' U' L" }
    ]
  },
  {
    id: 'mega', title: 'Megaminx', sub: 'Star -> S2L -> LL',
    lessons: [
      { t: '1. Star & F2L + S2L', b: 'Solve the 5-edge bottom star, insert 5 F2L pairs, then build the next 5 S2L pairs around the equator.', alg: "R U R' / F' U' F" },
      { t: '2. Star Edge Orient + Corner Perm', b: 'Orient the final gray star edges, permute them cleanly, then orient/cycle the last 5 corners.', alg: "F R U R' U' F'" }
    ]
  },
  {
    id: 'skewb', title: 'Skewb', sub: 'Sarah Beginner & Sledge',
    lessons: [
      { t: '1. First Layer + Sledgehammer', b: 'Solve one white face with corners aligned, then use Sledgehammer (R\' L R L\') to orient top corners and swap centers.', alg: "R' L R L'" },
      { t: '2. Hedge & U/H/Z Center Cycles', b: 'Combine Sledge + y2 + Sledge to swap opposite centers cleanly.', alg: "r' F r F' y2 r' F r F'" }
    ]
  },
  {
    id: 'sq1', title: 'Square-1', sub: 'Vandenbergh Method',
    lessons: [
      { t: '1. Cube Shape (CS)', b: 'Group all 8 edges together into a scallop/kite shape and slice into a cube.', alg: "/ (-2,-4) / (1,2) / (-3,-3) /" },
      { t: '2. CO -> EO -> CP -> EP + Parity', b: 'Separate corners/edges, solve corner/edge permutations, and fix adjacent parity when needed.', alg: "/ (-3,0) / (3,3) / (0,-3) /" }
    ]
  }
];

// Dot-free Scramble Generators
function genScramble(type) {
  const rand = (arr) => arr[Math.floor(Math.random() * arr.length)];
  if (type === '2x2') {
    const f = ['R', 'U', 'F'], m = ['', "'", '2'], out = [];
    let last = '';
    while (out.length < 10) {
      const x = rand(f);
      if (x !== last) { out.push(x + rand(m)); last = x; }
    }
    return out.join(' ');
  }
  if (type === '4x4' || type === '5x5') {
    const len = type === '4x4' ? 40 : 60;
    const f = ['R', 'L', 'U', 'D', 'F', 'B', 'Rw', 'Lw', 'Uw', 'Dw', 'Fw', 'Bw'], m = ['', "'", '2'];
    const out = [];
    let last = '';
    while (out.length < len) {
      const x = rand(f);
      if (x[0] !== last[0] || x !== last) { out.push(x + rand(m)); last = x; }
    }
    return out.join(' ');
  }
  if (type === 'Pyraminx') {
    const f = ['U', 'L', 'R', 'B'], m = ['', "'"], tips = ['u', 'l', 'r', 'b'], out = [];
    let last = '';
    while (out.length < 9) {
      const x = rand(f);
      if (x !== last) { out.push(x + rand(m)); last = x; }
    }
    tips.forEach((t) => { if (Math.random() > 0.45) out.push(t + rand(m)); });
    return out.join(' ');
  }
  if (type === 'Skewb') {
    const f = ['R', 'L', 'U', 'B'], m = ['', "'"], out = [];
    let last = '';
    while (out.length < 9) {
      const x = rand(f);
      if (x !== last) { out.push(x + rand(m)); last = x; }
    }
    return out.join(' ');
  }
  if (type === 'Megaminx') {
    const rows = [];
    for (let r = 0; r < 7; r++) {
      const line = [];
      for (let i = 0; i < 10; i++) {
        line.push((i % 2 === 0 ? 'R' : 'D') + (Math.random() > 0.5 ? '++' : '--'));
      }
      line.push(Math.random() > 0.5 ? 'U' : "U'");
      rows.push(line.join(' '));
    }
    return rows.join(' ');
  }
  if (type === 'Square-1') {
    const parts = [];
    for (let i = 0; i < 11; i++) {
      const a = Math.floor(Math.random() * 12) - 5;
      const b = Math.floor(Math.random() * 12) - 5;
      parts.push(`(${a},${b})`);
    }
    return parts.join(' / ');
  }
  // 3x3 WCA-style axis-pruned 20 moves, zero dots
  const f = ['R', 'L', 'U', 'D', 'F', 'B'];
  const ax = { R: 0, L: 0, U: 1, D: 1, F: 2, B: 2 };
  const m = ['', "'", '2'];
  const out = [];
  let last = '', prevAx = -1;
  while (out.length < 20) {
    const x = rand(f);
    if (x !== last && !(ax[x] === prevAx && out.length >= 2 && ax[out[out.length - 2][0]] === prevAx)) {
      prevAx = ax[x];
      last = x;
      out.push(x + rand(m));
    }
  }
  return out.join(' ');
}

function drawNet(scr) {
  const wrap = document.getElementById('cubeNet');
  if (puzzle !== '3x3' && puzzle !== '2x2') {
    wrap.innerHTML = '';
    return;
  }
  const C = { U: '#ffffff', L: '#f97316', F: '#22c55e', R: '#ef4444', B: '#3b82f6', D: '#facc15' };
  const st = {
    U: Array(9).fill('U'), L: Array(9).fill('L'), F: Array(9).fill('F'),
    R: Array(9).fill('R'), B: Array(9).fill('B'), D: Array(9).fill('D')
  };
  const rotIdx = [6, 3, 0, 7, 4, 1, 8, 5, 2];
  const rotF = (f) => { const a = st[f]; st[f] = rotIdx.map((i) => a[i]); };
  const cyc = (arr) => {
    const t = arr.map((p) => st[p[0]][p[1]]);
    for (let k = 0; k < 4; k++) {
      const p = arr[(k + 1) % 4];
      st[p[0]][p[1]] = t[k];
    }
  };
  const turn = (m) => {
    rotF(m);
    if (m === 'U') { cyc([['F',0],['L',0],['B',0],['R',0]]); cyc([['F',1],['L',1],['B',1],['R',1]]); cyc([['F',2],['L',2],['B',2],['R',2]]); }
    if (m === 'D') { cyc([['F',6],['R',6],['B',6],['L',6]]); cyc([['F',7],['R',7],['B',7],['L',7]]); cyc([['F',8],['R',8],['B',8],['L',8]]); }
    if (m === 'R') { cyc([['U',2],['B',6],['D',2],['F',2]]); cyc([['U',5],['B',3],['D',5],['F',5]]); cyc([['U',8],['B',0],['D',8],['F',8]]); }
    if (m === 'L') { cyc([['U',0],['F',0],['D',0],['B',8]]); cyc([['U',3],['F',3],['D',3],['B',5]]); cyc([['U',6],['F',6],['D',6],['B',2]]); }
    if (m === 'F') { cyc([['U',6],['R',0],['D',2],['L',8]]); cyc([['U',7],['R',3],['D',1],['L',5]]); cyc([['U',8],['R',6],['D',0],['L',2]]); }
    if (m === 'B') { cyc([['U',2],['L',0],['D',6],['R',8]]); cyc([['U',1],['L',3],['D',7],['R',5]]); cyc([['U',0],['L',6],['D',8],['R',2]]); }
  };
  scr.split(/\s+/).forEach((tok) => {
    const f = tok.charAt(0);
    if (!st[f]) return;
    const n = tok.includes('2') ? 2 : (tok.includes("'") ? 3 : 1);
    for (let i = 0; i < n; i++) turn(f);
  });
  const order = [null, 'U', null, null, 'L', 'F', 'R', 'B', null, 'D', null, null];
  wrap.innerHTML = '';
  order.forEach((face) => {
    if (!face) { wrap.appendChild(document.createElement('div')); return; }
    const g = document.createElement('div');
    g.className = 'face-grid';
    st[face].forEach((col) => {
      const d = document.createElement('div');
      d.className = 'sticker';
      d.style.background = C[col];
      g.appendChild(d);
    });
    wrap.appendChild(g);
  });
}

// WebAudio Sword Draw & PB Slash Synthesizer
let audioCtx = null;
function ensureAudio() {
  if (!audioCtx && (window.AudioContext || window.webkitAudioContext)) {
    const Ctx = window.AudioContext || window.webkitAudioContext;
    audioCtx = new Ctx();
  }
  if (audioCtx && audioCtx.state === 'suspended') audioCtx.resume().catch(() => {});
  return audioCtx;
}

function playSwordDrawSfx() {
  if (!sfxEnabled) return;
  const ctx = ensureAudio();
  if (!ctx) return;
  const now = ctx.currentTime;
  const len = Math.floor(ctx.sampleRate * 0.24);
  const buf = ctx.createBuffer(1, len, ctx.sampleRate);
  const data = buf.getChannelData(0);
  for (let i = 0; i < len; i++) {
    const t = i / ctx.sampleRate;
    const env = Math.sin(Math.min(1, t / 0.05) * Math.PI * 0.5) * Math.exp(-t * 11);
    const shimmer = Math.sin(2 * Math.PI * (1400 + t * 2400) * t) * 0.45;
    const steel = (Math.random() * 2 - 1) * 0.35;
    data[i] = (shimmer + steel) * env * 0.4;
  }
  const src = ctx.createBufferSource();
  src.buffer = buf;
  src.connect(ctx.destination);
  src.start(now);
}

function playPbSlashSfx() {
  if (!sfxEnabled) return;
  const ctx = ensureAudio();
  if (!ctx) return;
  const now = ctx.currentTime;
  const len = Math.floor(ctx.sampleRate * 0.28);
  const buf = ctx.createBuffer(1, len, ctx.sampleRate);
  const data = buf.getChannelData(0);
  for (let i = 0; i < len; i++) {
    const t = i / ctx.sampleRate;
    const env = Math.exp(-t * 14);
    const sweep = Math.sin(2 * Math.PI * (2600 - t * 4800) * t) * 0.65;
    const snap = (Math.random() * 2 - 1) * Math.exp(-t * 32) * 0.5;
    data[i] = (sweep + snap) * env * 0.48;
  }
  const src = ctx.createBufferSource();
  src.buffer = buf;
  src.connect(ctx.destination);
  src.start(now);
}

function speak(msg) {
  if (!sfxEnabled) return;
  try {
    if (window.webkit && window.webkit.messageHandlers && window.webkit.messageHandlers.chromaNative) {
      window.webkit.messageHandlers.chromaNative.postMessage({ type: 'speak', text: msg });
      return;
    }
  } catch (_) {}
  if ('speechSynthesis' in window) {
    try {
      window.speechSynthesis.cancel();
      const u = new SpeechSynthesisUtterance(msg);
      u.rate = 1.05;
      window.speechSynthesis.speak(u);
    } catch (_) {}
  }
}

function haptic(style = 'medium') {
  try {
    if (window.webkit && window.webkit.messageHandlers && window.webkit.messageHandlers.chromaNative) {
      window.webkit.messageHandlers.chromaNative.postMessage({ type: 'haptic', style });
    } else if (navigator.vibrate) {
      navigator.vibrate(style === 'heavy' ? 28 : 14);
    }
  } catch (_) {}
}

// IndexedDB storage for custom photo/video wallpapers so they persist offline on iPhone
function openMediaDb() {
  return new Promise((resolve, reject) => {
    const req = indexedDB.open('chromacube_wallpapers', 1);
    req.onupgradeneeded = () => req.result.createObjectStore('media');
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

async function saveWallpaperBlob(kind, file) {
  try {
    const db = await openMediaDb();
    const tx = db.transaction('media', 'readwrite');
    tx.objectStore('media').put(file, kind);
  } catch (_) {}
}

async function loadWallpaperBlob(kind) {
  try {
    const db = await openMediaDb();
    return await new Promise((resolve) => {
      const tx = db.transaction('media', 'readonly');
      const req = tx.objectStore('media').get(kind);
      req.onsuccess = () => resolve(req.result || null);
      req.onerror = () => resolve(null);
    });
  } catch (_) {
    return null;
  }
}

// State
let puzzle = localStorage.getItem('cc_puzzle') || '3x3';
let inspectionOn = localStorage.getItem('cc_insp') !== '0';
let phaseCount = Number(localStorage.getItem('cc_phases') || '1');
let wallMode = localStorage.getItem('cc_wall_mode') || 'live';
let dimPercent = Number(localStorage.getItem('cc_dim') || '40');
let hideTimeWhileRunning = localStorage.getItem('cc_hide_time') === '1';
let sfxEnabled = localStorage.getItem('cc_sfx') !== '0';
let showNet = true;

let state = 'IDLE'; // IDLE | INSPECTING | HOLDING | READY | RUNNING
let holdTimer = null;
let rafId = null;
let inspInt = null;
let startTime = 0;
let inspStart = 0;
let sp8 = false;
let sp12 = false;
let curScramble = '';
let currentSplits = [];
let lastSplitStamp = 0;
let activeCaseCat = 'OLL';
let activeCourseId = ACADEMY_COURSES[2].id;
let solves = JSON.parse(localStorage.getItem('chromacube_ios_v3') || localStorage.getItem('chromacube_ios_v2') || '[]');
let activePhotoUrl = null;
let activeVideoUrl = null;

const pad = document.getElementById('timerPad');
const disp = document.getElementById('timeDisplay');
const hint = document.getElementById('hintText');
const holdGlow = document.getElementById('holdGlow');
const bgLayer = document.getElementById('bgLayer');
const photoEl = document.getElementById('photoWallpaper');
const videoEl = document.getElementById('videoWallpaper');
const bgDimmer = document.getElementById('bgDimmer');

function showToast(m) {
  const t = document.getElementById('toast');
  t.textContent = m;
  t.classList.add('show');
  setTimeout(() => t.classList.remove('show'), 1800);
}

function setGlow(mode) {
  holdGlow.className = 'hold-glow' + (mode ? ' ' + mode : '');
}

function setZenMode(active) {
  document.body.classList.toggle('zen-solving', active);
}

function switchTab(id, el) {
  document.querySelectorAll('.nav-item').forEach((n) => n.classList.remove('active'));
  if (el) el.classList.add('active');
  document.querySelectorAll('.view').forEach((v) => v.classList.remove('active'));
  document.getElementById('view-' + id).classList.add('active');
  if (id === 'solves') renderSolves();
  if (id === 'stats') renderStats();
  if (id === 'cases') renderCases(activeCaseCat);
  if (id === 'academy') renderAcademy();
}

async function applyWallpaper() {
  bgDimmer.style.background = `rgba(8, 10, 18, ${(dimPercent / 100).toFixed(2)})`;
  bgLayer.classList.toggle('live-rgb', wallMode === 'live');
  photoEl.classList.add('hidden');
  videoEl.classList.add('hidden');
  if (wallMode === 'photo') {
    if (!activePhotoUrl) {
      const blob = await loadWallpaperBlob('photo');
      if (blob) activePhotoUrl = URL.createObjectURL(blob);
    }
    if (activePhotoUrl) {
      photoEl.src = activePhotoUrl;
      photoEl.classList.remove('hidden');
    } else {
      wallMode = 'live';
      bgLayer.classList.add('live-rgb');
    }
  } else if (wallMode === 'video') {
    if (!activeVideoUrl) {
      const blob = await loadWallpaperBlob('video');
      if (blob) activeVideoUrl = URL.createObjectURL(blob);
    }
    if (activeVideoUrl) {
      videoEl.src = activeVideoUrl;
      videoEl.classList.remove('hidden');
      videoEl.play().catch(() => {});
    } else {
      wallMode = 'live';
      bgLayer.classList.add('live-rgb');
    }
  }
  const labels = { live: 'Live', photo: 'Photo', video: 'Video', none: 'Dark' };
  document.getElementById('wallBadge').textContent = labels[wallMode] || 'Live';
  localStorage.setItem('cc_wall_mode', wallMode);
}

function cycleWallpaper() {
  const order = ['live', 'photo', 'video', 'none'];
  const next = order[(order.indexOf(wallMode) + 1) % order.length];
  if (next === 'photo' && !activePhotoUrl) {
    loadWallpaperBlob('photo').then((b) => {
      wallMode = b ? 'photo' : 'none';
      applyWallpaper();
      if (!b) showToast('Pick a photo in Settings -> Wallpaper');
    });
    return;
  }
  if (next === 'video' && !activeVideoUrl) {
    loadWallpaperBlob('video').then((b) => {
      wallMode = b ? 'video' : 'none';
      applyWallpaper();
      if (!b) showToast('Pick a video in Settings -> Wallpaper');
    });
    return;
  }
  wallMode = next;
  applyWallpaper();
}

function setWallpaperMode(mode) {
  wallMode = mode;
  applyWallpaper();
  showToast('Wallpaper updated');
}

async function pickWallpaperFile(kind, ev) {
  const file = ev.target.files && ev.target.files[0];
  if (!file) return;
  await saveWallpaperBlob(kind, file);
  const url = URL.createObjectURL(file);
  if (kind === 'photo') {
    if (activePhotoUrl) URL.revokeObjectURL(activePhotoUrl);
    activePhotoUrl = url;
    wallMode = 'photo';
  } else {
    if (activeVideoUrl) URL.revokeObjectURL(activeVideoUrl);
    activeVideoUrl = url;
    wallMode = 'video';
  }
  applyWallpaper();
  showToast(kind === 'video' ? 'Video wallpaper applied' : 'Photo wallpaper applied');
}

function setDimOpacity(val) {
  dimPercent = Number(val);
  localStorage.setItem('cc_dim', String(dimPercent));
  bgDimmer.style.background = `rgba(8, 10, 18, ${(dimPercent / 100).toFixed(2)})`;
}

function toggleHideTime(v) {
  hideTimeWhileRunning = v;
  localStorage.setItem('cc_hide_time', v ? '1' : '0');
}

function toggleSfx(v) {
  sfxEnabled = v;
  localStorage.setItem('cc_sfx', v ? '1' : '0');
}

function setInspection(v) {
  inspectionOn = v;
  localStorage.setItem('cc_insp', v ? '1' : '0');
  const b = document.getElementById('inspBadge');
  b.classList.toggle('on', inspectionOn);
  b.textContent = inspectionOn ? '15s' : 'OFF';
  document.getElementById('inspToggle').checked = inspectionOn;
  if (state === 'IDLE') {
    hint.textContent = inspectionOn ? 'Tap anywhere for 15s WCA inspection' : 'Hold screen to start timer';
  }
}

function toggleInspection() { setInspection(!inspectionOn); }

function cyclePhases() {
  phaseCount = (phaseCount % 4) + 1;
  localStorage.setItem('cc_phases', String(phaseCount));
  document.getElementById('phaseBadge').textContent = phaseCount + 'P';
  showToast(phaseCount === 1 ? 'Single Phase' : `${phaseCount}-Phase Splits Active`);
}

function toggleNet() {
  showNet = !showNet;
  document.getElementById('cubeNet').classList.toggle('hidden', !showNet);
  document.getElementById('eyeBtn').classList.toggle('active', showNet);
}

function copyScramble() {
  if (navigator.clipboard) navigator.clipboard.writeText(curScramble).catch(() => {});
  showToast('Scramble copied');
}

function editScramble() {
  const s = prompt('Enter custom scramble:', curScramble);
  if (s && s.trim()) {
    curScramble = s.trim();
    document.getElementById('scrambleMoves').textContent = curScramble;
    drawNet(curScramble);
  }
}

function newScramble() {
  curScramble = genScramble(puzzle);
  document.getElementById('scrambleMoves').textContent = curScramble;
  drawNet(curScramble);
}

function changePuzzle() {
  puzzle = document.getElementById('puzzleSelect').value;
  localStorage.setItem('cc_puzzle', puzzle);
  newScramble();
  updateMiniStats();
}

function fmt(ms) {
  if (ms === null || ms === undefined || Number.isNaN(ms)) return 'DNF';
  const s = ms / 1000;
  if (s < 60) return s.toFixed(2);
  const m = Math.floor(s / 60);
  return m + ':' + (s % 60).toFixed(2).padStart(5, '0');
}

function effTime(x) { return x.dnf ? null : (x.t + (x.p2 ? 2000 : 0)); }

function calcAvg(arr, n) {
  if (arr.length < n) return '-';
  const sub = arr.slice(-n);
  const dnfs = sub.filter((x) => x === null).length;
  if (dnfs >= 2) return 'DNF';
  const clean = sub.map((x) => (x === null ? Infinity : x)).sort((a, b) => a - b).slice(1, -1);
  return fmt(clean.reduce((a, b) => a + b, 0) / clean.length);
}

function getCurrentPbMs() {
  const valid = solves.filter((x) => x.p === puzzle).map(effTime).filter((x) => x !== null);
  return valid.length ? Math.min(...valid) : null;
}

function updateMiniStats() {
  const f = solves.filter((x) => x.p === puzzle).map(effTime);
  const valid = f.filter((x) => x !== null);
  const mean = valid.length ? fmt(valid.reduce((a, b) => a + b, 0) / valid.length) : '-';
  document.getElementById('mCount').textContent = f.length;
  document.getElementById('mBest').textContent = valid.length ? fmt(Math.min(...valid)) : '-';
  document.getElementById('mAo5').textContent = calcAvg(f, 5);
  document.getElementById('mAo12').textContent = calcAvg(f, 12);
  document.getElementById('mMean').textContent = mean;

  const recent = solves.filter((x) => x.p === puzzle).slice(-5).reverse();
  document.getElementById('recentSolvesMini').innerHTML = recent.length
    ? recent.map((s) => `<span>${fmt(effTime(s))}${s.p2 ? '+' : ''}</span>`).join(' ')
    : '<span>Ready</span>';
}

function save() {
  localStorage.setItem('chromacube_ios_v3', JSON.stringify(solves));
  updateMiniStats();
}

function renderSolves() {
  document.getElementById('solvesTitle').textContent = `${puzzle} Solves`;
  const box = document.getElementById('solvesList');
  const list = solves.map((x, i) => ({ ...x, idx: i })).filter((x) => x.p === puzzle).reverse();
  if (!list.length) {
    box.innerHTML = `<div class="muted-sub" style="text-align:center;padding:20px;">No solves recorded for ${puzzle}</div>`;
    return;
  }
  box.innerHTML = list.map((x, n) => `
    <div class="solve-row">
      <div>
        <b>#${list.length - n}</b> &nbsp; ${fmt(effTime(x))}${x.p2 ? '+' : ''}
        ${x.splits && x.splits.length > 1 ? `<div class="muted-sub">${x.splits.map((sp) => fmt(sp)).join(' / ')}</div>` : ''}
      </div>
      <div>
        <button class="chip-btn" onclick="toggleP2(${x.idx})">+2</button>
        <button class="chip-btn" onclick="toggleDnf(${x.idx})">DNF</button>
        <button class="chip-btn" onclick="delSolve(${x.idx})">✕</button>
      </div>
    </div>
  `).join('');
}

function toggleP2(i) { const item = solves[i]; item.p2 = !item.p2; item.dnf = false; save(); renderSolves(); }
function toggleDnf(i) { const item = solves[i]; item.dnf = !item.dnf; item.p2 = false; save(); renderSolves(); }
function delSolve(i) { solves.splice(i, 1); save(); renderSolves(); }
function clearSolves() {
  if (!confirm(`Clear all ${puzzle} solves?`)) return;
  solves = solves.filter((x) => x.p !== puzzle);
  save();
  renderSolves();
}

function renderStats() {
  const f = solves.filter((x) => x.p === puzzle).map(effTime);
  const valid = f.filter((x) => x !== null);
  const mean = valid.length ? fmt(valid.reduce((a, b) => a + b, 0) / valid.length) : '-';
  document.getElementById('statsPanel').innerHTML = `
    <div class="panel-title">${puzzle} Session Summary</div>
    <div class="solve-row"><span>Total Solves</span><b>${f.length}</b></div>
    <div class="solve-row"><span>Best Single</span><b>${valid.length ? fmt(Math.min(...valid)) : '-'}</b></div>
    <div class="solve-row"><span>Session Mean</span><b>${mean}</b></div>
    <div class="solve-row"><span>Current Ao5</span><b>${calcAvg(f, 5)}</b></div>
    <div class="solve-row"><span>Current Ao12</span><b>${calcAvg(f, 12)}</b></div>
  `;
  renderChart(valid.slice(-30));
}

function renderChart(values) {
  const box = document.getElementById('statsChart');
  if (values.length < 2) {
    box.innerHTML = '<div class="muted-sub" style="padding-top:52px;text-align:center;">Complete at least 2 valid solves to plot trend.</div>';
    return;
  }
  const w = 320, h = 135, padX = 10, padY = 14;
  const minV = Math.min(...values), maxV = Math.max(...values);
  const span = Math.max(100, maxV - minV);
  const pts = values.map((v, idx) => {
    const x = padX + (idx / (values.length - 1)) * (w - padX * 2);
    const y = h - padY - ((v - minV) / span) * (h - padY * 2);
    return `${x.toFixed(1)},${y.toFixed(1)}`;
  }).join(' ');
  box.innerHTML = `
    <svg viewBox="0 0 ${w} ${h}" width="100%" height="100%" preserveAspectRatio="none">
      <polyline fill="none" stroke="#38bdf8" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" points="${pts}" />
    </svg>
  `;
}

// csTimer Export & Import
function downloadBlob(name, content, type) {
  const a = document.createElement('a');
  a.href = URL.createObjectURL(new Blob([content], { type }));
  a.download = name;
  a.click();
}

function exportCsTimerJson() {
  const list = solves.filter((x) => x.p === puzzle).map((s) => [
    [s.dnf ? -1 : (s.p2 ? 2000 : 0), s.t],
    s.scr || '',
    s.p || puzzle,
    Math.floor((s.ts || Date.now()) / 1000)
  ]);
  const payload = { session1: list };
  downloadBlob(`chromacube_${puzzle}_cstimer.txt`, JSON.stringify(payload), 'application/json');
  showToast('Exported csTimer JSON');
}

function exportCsv() {
  const rows = ['No.,Time,Scramble,Date'];
  solves.filter((x) => x.p === puzzle).forEach((s, i) => {
    rows.push(`${i + 1},"${fmt(effTime(s))}${s.p2 ? '+' : ''}","${(s.scr || '').replace(/"/g, '')}","${new Date(s.ts || Date.now()).toISOString()}"`);
  });
  downloadBlob(`chromacube_${puzzle}.csv`, rows.join('\n'), 'text/csv');
  showToast('Exported CSV');
}

function importCsTimerFile(ev) {
  const file = ev.target.files && ev.target.files[0];
  if (!file) return;
  const reader = new FileReader();
  reader.onload = () => {
    try {
      const data = JSON.parse(String(reader.result));
      let imported = 0;
      const arr = Array.isArray(data) ? data : (data.session1 || Object.values(data).find(Array.isArray) || []);
      arr.forEach((entry) => {
        if (Array.isArray(entry) && Array.isArray(entry[0]) && typeof entry[0][1] === 'number') {
          const pen = entry[0][0];
          solves.push({
            p: puzzle,
            t: entry[0][1],
            p2: pen === 2000,
            dnf: pen === -1,
            scr: entry[1] || '',
            ts: Date.now()
          });
          imported++;
        }
      });
      save();
      renderSolves();
      showToast(`Imported ${imported} solves`);
    } catch (_) {
      showToast('Invalid csTimer JSON file');
    }
  };
  reader.readAsText(file);
}

// Separate Cases & Academy Tabs
function renderCases(cat, el) {
  activeCaseCat = cat;
  if (el) {
    document.querySelectorAll('#view-cases .tab-btn').forEach((b) => b.classList.remove('active'));
    el.classList.add('active');
  }
  document.getElementById('casesList').innerHTML = ALGS[cat].map((a) => `
    <div class="alg-card">
      <div class="alg-name">${a.n}</div>
      <div class="alg-cue">${a.c}</div>
      <div class="alg-seq">${a.s}</div>
    </div>
  `).join('');
}

function renderAcademy() {
  document.getElementById('academyCourses').innerHTML = ACADEMY_COURSES.map((c) => `
    <button class="course-chip ${c.id === activeCourseId ? 'active' : ''}" onclick="selectCourse('${c.id}')">${c.title}</button>
  `).join('');
  const course = ACADEMY_COURSES.find((c) => c.id === activeCourseId) || ACADEMY_COURSES[0];
  document.getElementById('academyLessons').innerHTML = `
    <div class="alg-card">
      <div class="alg-name">${course.title} — ${course.sub}</div>
      <div class="alg-cue">Interactive method & puzzle breakdown</div>
    </div>
    ${course.lessons.map((l) => `
      <div class="alg-card">
        <div class="alg-name">${l.t}</div>
        <div class="alg-cue" style="font-size:13px;color:#e2e8f0;margin-top:4px;line-height:1.45;">${l.b}</div>
        <div class="alg-seq">${l.alg}</div>
      </div>
    `).join('')}
  `;
}

function selectCourse(id) {
  activeCourseId = id;
  renderAcademy();
}

function openSettingsModal() {
  document.getElementById('hideTimeToggle').checked = hideTimeWhileRunning;
  document.getElementById('sfxToggle').checked = sfxEnabled;
  document.getElementById('inspToggle').checked = inspectionOn;
  document.getElementById('dimSlider').value = String(dimPercent);
  document.getElementById('settingsModal').classList.remove('hidden');
}

function openInstallModal() {
  document.getElementById('installModal').classList.remove('hidden');
}

function closeModals(ev) {
  if (!ev || ev.target.classList.contains('modal')) {
    document.getElementById('settingsModal').classList.add('hidden');
    document.getElementById('installModal').classList.add('hidden');
  }
}

// Timer Lifecycle
function startInspection() {
  state = 'INSPECTING';
  inspStart = performance.now();
  sp8 = false;
  sp12 = false;
  pad.className = 'timer-pad inspecting'; // Borderless during inspection
  setGlow('');
  hint.textContent = 'Hold screen to ready timer';
  inspInt = setInterval(() => {
    const e = (performance.now() - inspStart) / 1000;
    const rem = Math.ceil(15 - e);
    if (e >= 8 && !sp8) { sp8 = true; speak('Eight seconds'); haptic('light'); }
    if (e >= 12 && !sp12) { sp12 = true; speak('Twelve seconds'); haptic('medium'); }
    disp.textContent = rem > 0 ? String(rem) : (e < 17 ? '+2' : 'DNF');
  }, 80);
}

function beginHold() {
  state = 'HOLDING';
  pad.className = 'timer-pad holding';
  setGlow('holding'); // Red hold glow
  haptic('light');
  holdTimer = setTimeout(() => {
    state = 'READY';
    pad.className = 'timer-pad ready';
    setGlow('ready'); // Green ready glow
    haptic('medium');
    disp.textContent = '0.00';
    hint.textContent = 'Release to start!';
  }, 300);
}

function startSolve() {
  clearInterval(inspInt);
  state = 'RUNNING';
  pad.className = 'timer-pad';
  setGlow('');
  setZenMode(true); // Hide UI elements to focus
  playSwordDrawSfx();
  haptic('medium');
  currentSplits = [];
  startTime = performance.now();
  lastSplitStamp = startTime;
  const ghostEl = document.getElementById('ghostBar');
  const pb = getCurrentPbMs();
  if (pb && !hideTimeWhileRunning) {
    ghostEl.classList.remove('hidden');
  } else {
    ghostEl.classList.add('hidden');
  }
  hint.textContent = phaseCount > 1 ? `Tap to split (1/${phaseCount})` : 'Tap anywhere to stop';
  const splitEl = document.getElementById('splitHint');
  splitEl.classList.toggle('hidden', phaseCount <= 1);
  splitEl.textContent = '';

  const tick = () => {
    if (state !== 'RUNNING') return;
    const elapsed = performance.now() - startTime;
    disp.textContent = hideTimeWhileRunning ? 'SOLVING' : fmt(elapsed);
    if (pb && !hideTimeWhileRunning) {
      const deltaSec = ((elapsed - pb) / 1000).toFixed(2);
      const ahead = elapsed <= pb;
      ghostEl.className = 'ghost-delta ' + (ahead ? 'ahead' : 'behind');
      ghostEl.textContent = ahead ? `-${Math.abs(Number(deltaSec)).toFixed(2)}s vs PB` : `+${deltaSec}s vs PB`;
    }
    rafId = requestAnimationFrame(tick);
  };
  rafId = requestAnimationFrame(tick);
}

function stopOrSplitSolve() {
  const now = performance.now();
  if (phaseCount > 1 && currentSplits.length < phaseCount - 1) {
    currentSplits.push(Math.round(now - lastSplitStamp));
    lastSplitStamp = now;
    haptic('light');
    document.getElementById('splitHint').textContent = `Splits: ${currentSplits.map((s) => fmt(s)).join(' | ')}`;
    hint.textContent = `Tap to split (${currentSplits.length + 1}/${phaseCount})`;
    return;
  }
  if (phaseCount > 1) {
    currentSplits.push(Math.round(now - lastSplitStamp));
  }
  cancelAnimationFrame(rafId);
  const ms = Math.round(now - startTime);
  const prevPb = getCurrentPbMs();
  disp.textContent = fmt(ms);
  state = 'IDLE';
  pad.className = 'timer-pad';
  setZenMode(false);
  document.getElementById('ghostBar').classList.add('hidden');
  document.getElementById('splitHint').classList.add('hidden');
  hint.textContent = inspectionOn ? 'Tap anywhere for 15s WCA inspection' : 'Hold screen to start timer';

  solves.push({
    p: puzzle,
    t: ms,
    p2: false,
    dnf: false,
    scr: curScramble,
    splits: currentSplits.slice(),
    ts: Date.now()
  });
  save();
  if (prevPb === null || ms < prevPb) {
    playPbSlashSfx();
    haptic('heavy');
    showToast(`New ${puzzle} PB: ${fmt(ms)}!`);
  }
  newScramble();
}

pad.addEventListener('pointerdown', (e) => {
  e.preventDefault();
  ensureAudio();
  if (state === 'RUNNING') { stopOrSplitSolve(); return; }
  if (state === 'IDLE') {
    if (inspectionOn) startInspection();
    else beginHold();
  } else if (state === 'INSPECTING') {
    beginHold();
  }
});

pad.addEventListener('pointerup', (e) => {
  e.preventDefault();
  clearTimeout(holdTimer);
  if (state === 'READY') {
    startSolve();
  } else if (state === 'HOLDING') {
    setGlow('');
    state = inspectionOn ? 'INSPECTING' : 'IDLE';
    pad.className = inspectionOn ? 'timer-pad inspecting' : 'timer-pad';
  }
});

// Init
document.getElementById('puzzleSelect').value = puzzle;
document.getElementById('phaseBadge').textContent = phaseCount + 'P';
setInspection(inspectionOn);
applyWallpaper();
newScramble();
updateMiniStats();
renderCases('OLL');
renderAcademy();
