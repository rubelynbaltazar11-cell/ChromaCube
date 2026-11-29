let puzzle='3x3',inspectionOn=true,rgbOn=true,showNet=true,state='IDLE',holdTimer=null,rafId=null,inspInt=null,startTime=0,inspStart=0,sp8=false,sp12=false,curScramble='';
let solves=JSON.parse(localStorage.getItem('chromacube_ios_v2')||'[]');
const pad=document.getElementById('timerPad'),disp=document.getElementById('timeDisplay'),hint=document.getElementById('hintText');
const ALGS={
  OLL:[{n:'OLL 21 (H Cross)',s:"R U2 R' U' R U R' U' R U' R'"},{n:'OLL 22 (Pi Cross)',s:"R U2 R2 U' R2 U' R2 U2 R"},{n:'OLL 27 (Sune)',s:"R U R' U R U2 R'"},{n:'OLL 26 (Anti-Sune)',s:"R U2 R' U' R U' R'"},{n:'OLL 45 (T-Shape)',s:"F R U R' U' F'"}],
  PLL:[{n:'T-Perm',s:"R U R' U' R' F R2 U' R' U' R U R' F'"},{n:'Ua-Perm',s:"R U' R U R U R U' R' U' R2"},{n:'Ub-Perm',s:"R2 U R U R' U' R' U' R' U R'"},{n:'Jb-Perm',s:"R U R' F' R U R' U' R' F R2 U' R'"},{n:'Y-Perm',s:"F R U' R' U' R U R' F' R U R' U' R' F R F'"}],
  F2L:[{n:'F2L 1 (Basic Insert)',s:"U R U' R'"},{n:'F2L 4 (Split Pair)',s:"R U R'"},{n:'F2L 10 (Corner Twist)',s:"U' R U R' U R U R'"},{n:'F2L 23 (Corner in Slot)',s:"R U R' U2 R U R' U' R U R'"}]
};
function showToast(m){const t=document.getElementById('toast');t.textContent=m;t.classList.add('show');setTimeout(()=>t.classList.remove('show'),1600);}
function speak(m){if('speechSynthesis' in window){window.speechSynthesis.cancel();const u=new SpeechSynthesisUtterance(m);u.rate=1.1;window.speechSynthesis.speak(u);}}
function switchTab(id,el){document.querySelectorAll('.nav-item').forEach(n=>n.classList.remove('active'));el.classList.add('active');document.querySelectorAll('.view').forEach(v=>v.classList.remove('active'));document.getElementById('view-'+id).classList.add('active');if(id==='solves')renderSolves();if(id==='stats')renderStats();if(id==='lab')renderLab('OLL',document.querySelector('.tab-btn'));}
function toggleRgb(){rgbOn=!rgbOn;pad.classList.toggle('rgb-on',rgbOn);showToast(rgbOn?'RGB Glow On':'RGB Glow Off');}
function toggleNet(){showNet=!showNet;document.getElementById('cubeNet').classList.toggle('hidden',!showNet);document.getElementById('eyeBtn').classList.toggle('active',showNet);}
function toggleInspection(){inspectionOn=!inspectionOn;const b=document.getElementById('inspBadge');b.classList.toggle('off',!inspectionOn);b.textContent=inspectionOn?'15s':'OFF';hint.textContent=inspectionOn?'Tap anywhere for 15s WCA inspection':'Hold screen to start timer';}
function copyScramble(){navigator.clipboard?.writeText(curScramble);showToast('Scramble copied');}
function editScramble(){const s=prompt('Enter custom scramble:',curScramble);if(s&&s.trim()){curScramble=s.trim();document.getElementById('scrambleMoves').textContent=curScramble;drawNet(curScramble);}}
function genScramble(t){
  const r=a=>a[Math.floor(Math.random()*a.length)];
  if(t==='2x2'){const f=['R','U','F'],m=['',"'",'2'];let o=[],l='';while(o.length<9){const x=r(f);if(x!==l){o.push(x+r(m));l=x;}}return o.join(' ');}
  if(t==='4x4'){const f=['R','L','U','D','F','B','Rw','Uw','Fw'],m=['',"'",'2'];let o=[],l='';while(o.length<40){const x=r(f);if(x!==l){o.push(x+r(m));l=x;}}return o.join(' ');}
  if(t==='Pyraminx'){const f=['U','L','R','B'],m=['',"'"],tp=['u','l','r','b'];let o=[],l='';while(o.length<8){const x=r(f);if(x!==l){o.push(x+r(m));l=x;}}tp.forEach(k=>{if(Math.random()>0.5)o.push(k+r(m));});return o.join(' ');}
  if(t==='Skewb'){const f=['R','L','U','B'],m=['',"'",];let o=[],l='';while(o.length<8){const x=r(f);if(x!==l){o.push(x+r(m));l=x;}}return o.join(' ');}
  const f=['R','L','U','D','F','B'],ax={R:0,L:0,U:1,D:1,F:2,B:2},m=['',"'",'2'];let o=[],l='',pa=-1;
  while(o.length<20){const x=r(f);if(x!==l&&!(ax[x]===pa&&o.length>=2&&ax[o[o.length-2]]===pa)){pa=ax[x];l=x;o.push(x+r(m));}}
  return o.join(' ');
}
function drawNet(scr){
  const C={U:'#ffffff',L:'#f97316',F:'#22c55e',R:'#ef4444',B:'#3b82f6',D:'#facc15'};
  let st={U:Array(9).fill('U'),L:Array(9).fill('L'),F:Array(9).fill('F'),R:Array(9).fill('R'),B:Array(9).fill('B'),D:Array(9).fill('D')};
  const rotF=f=>{const a=st[f];st[f]=[a[6],a[3],a[0],a[7],a[4],a[1],a[8],a[5],a[2]];};
  const cyc=(arr)=>{const t=arr.map(([f,i])=>st[f][i]);for(let k=0;k<4;k++){const[f,i]=arr[(k+1)%4];st[f][i]=t[k];}};
  const turn=m=>{
    rotF(m);
    if(m==='U'){cyc([['F',0],['L',0],['B',0],['R',0]]);cyc([['F',1],['L',1],['B',1],['R',1]]);cyc([['F',2],['L',2],['B',2],['R',2]]);}
    if(m==='D'){cyc([['F',6],['R',6],['B',6],['L',6]]);cyc([['F',7],['R',7],['B',7],['L',7]]);cyc([['F',8],['R',8],['B',8],['L',8]]);}
    if(m==='R'){cyc([['U',2],['B',6],['D',2],['F',2]]);cyc([['U',5],['B',3],['D',5],['F',5]]);cyc([['U',8],['B',0],['D',8],['F',8]]);}
    if(m==='L'){cyc([['U',0],['F',0],['D',0],['B',8]]);cyc([['U',3],['F',3],['D',3],['B',5]]);cyc([['U',6],['F',6],['D',6],['B',2]]);}
    if(m==='F'){cyc([['U',6],['R',0],['D',2],['L',8]]);cyc([['U',7],['R',3],['D',1],['L',5]]);cyc([['U',8],['R',6],['D',0],['L',2]]);}
    if(m==='B'){cyc([['U',2],['L',0],['D',6],['R',8]]);cyc([['U',1],['L',3],['D',7],['R',5]]);cyc([['U',0],['L',6],['D',8],['R',2]]);}
  };
  scr.split(/\s+/).forEach(tok=>{const f=tok[0];if(!st[f])return;const n=tok.includes('2')?2:(tok.includes("'")?3:1);for(let i=0;i<n;i++)turn(f);});
  const order=[null,'U',null,null,'L','F','R','B',null,'D',null,null];
  const wrap=document.getElementById('cubeNet');wrap.innerHTML='';
  order.forEach(face=>{
    if(!face){wrap.appendChild(document.createElement('div'));return;}
    const g=document.createElement('div');g.className='face-grid';
    st[face].forEach(col=>{const d=document.createElement('div');d.className='sticker';d.style.background=C[col];g.appendChild(d);});
    wrap.appendChild(g);
  });
}
function newScramble(){curScramble=genScramble(puzzle);document.getElementById('scrambleMoves').textContent=curScramble;drawNet(curScramble);}
function changePuzzle(){puzzle=document.getElementById('puzzleSelect').value;document.getElementById('puzzleTag').textContent=puzzle;document.getElementById('wcaBadge').textContent='WCA '+puzzle;newScramble();updateMiniStats();}
function fmt(ms){if(ms===null)return'DNF';const s=ms/1000;if(s<60)return s.toFixed(2);const m=Math.floor(s/60);return m+':'+(s%60).toFixed(2).padStart(5,'0');}
function effTime(x){return x.dnf?null:(x.t+(x.p2?2000:0));}
function calcAvg(arr,n){if(arr.length<n)return'-';const sub=arr.slice(-n);const dnfs=sub.filter(x=>x===null).length;if(dnfs>=2)return'DNF';const clean=sub.map(x=>x===null?Infinity:x).sort((a,b)=>a-b).slice(1,-1);return fmt(clean.reduce((a,b)=>a+b,0)/clean.length);}
function updateMiniStats(){const f=solves.filter(x=>x.p===puzzle).map(effTime);const valid=f.filter(x=>x!==null);document.getElementById('mCount').textContent=f.length;document.getElementById('mBest').textContent=valid.length?fmt(Math.min(...valid)):'-';document.getElementById('mAo5').textContent=calcAvg(f,5);document.getElementById('mAo12').textContent=calcAvg(f,12);}
function renderSolves(){const box=document.getElementById('solvesList');const list=solves.map((x,i)=>({...x,idx:i})).filter(x=>x.p===puzzle).reverse();if(!list.length){box.innerHTML='<div style="color:var(--muted);text-align:center;padding:20px;">No solves recorded for '+puzzle+'</div>';return;}box.innerHTML=list.map((x,n)=>`<div class="solve-row"><div><b>#${list.length-n}</b> &nbsp; ${fmt(effTime(x))}${x.p2?'+':''}</div><div><button class="chip-btn" onclick="toggleP2(${x.idx})">+2</button><button class="chip-btn" onclick="toggleDnf(${x.idx})">DNF</button><button class="chip-btn" onclick="delSolve(${x.idx})">✕</button></div></div>`).join('');}
function toggleP2(i){solves[i].p2=!solves[i].p2;solves[i].dnf=false;save();renderSolves();}
function toggleDnf(i){solves[i].dnf=!solves[i].dnf;solves[i].p2=false;save();renderSolves();}
function delSolve(i){solves.splice(i,1);save();renderSolves();}
function save(){localStorage.setItem('chromacube_ios_v2',JSON.stringify(solves));updateMiniStats();}
function renderStats(){const f=solves.filter(x=>x.p===puzzle).map(effTime);const valid=f.filter(x=>x!==null);const mean=valid.length?fmt(valid.reduce((a,b)=>a+b,0)/valid.length):'-';document.getElementById('statsPanel').innerHTML=`<h3 style="margin:0 0 10px 0;">${puzzle} Session Stats</h3><div class="solve-row"><span>Total Solves</span><b>${f.length}</b></div><div class="solve-row"><span>Best Single</span><b>${valid.length?fmt(Math.min(...valid)):'-'}</b></div><div class="solve-row"><span>Session Mean</span><b>${mean}</b></div><div class="solve-row"><span>Current Ao5</span><b>${calcAvg(f,5)}</b></div><div class="solve-row"><span>Current Ao12</span><b>${calcAvg(f,12)}</b></div>`;}
function renderLab(cat,el){document.querySelectorAll('.tab-btn').forEach(b=>b.classList.remove('active'));if(el)el.classList.add('active');document.getElementById('labList').innerHTML=ALGS[cat].map(a=>`<div class="alg-card"><div class="alg-name">${a.n}</div><div class="alg-seq">${a.s}</div></div>`).join('');}
function clearSolves(){if(!confirm('Clear all '+puzzle+' solves?'))return;solves=solves.filter(x=>x.p!==puzzle);save();renderSolves();}
function startInspection(){state='INSPECTING';inspStart=performance.now();sp8=false;sp12=false;pad.className='timer-pad inspecting';hint.textContent='Hold screen to ready timer';inspInt=setInterval(()=>{const e=(performance.now()-inspStart)/1000,rem=Math.ceil(15-e);if(e>=8&&!sp8){sp8=true;speak('Eight seconds');}if(e>=12&&!sp12){sp12=true;speak('Twelve seconds');}disp.textContent=rem>0?rem.toString():(e<17?'+2':'DNF');},80);}
function beginHold(){state='HOLDING';pad.className='timer-pad holding';holdTimer=setTimeout(()=>{state='READY';pad.className='timer-pad ready';disp.textContent='0.00';hint.textContent='Release to start!';},300);}
function startSolve(){clearInterval(inspInt);state='RUNNING';pad.className='timer-pad'+(rgbOn?' rgb-on':'');hint.textContent='Tap anywhere to stop';startTime=performance.now();const tick=()=>{if(state!=='RUNNING')return;disp.textContent=fmt(performance.now()-startTime);rafId=requestAnimationFrame(tick);};rafId=requestAnimationFrame(tick);}
function stopSolve(){cancelAnimationFrame(rafId);const ms=Math.round(performance.now()-startTime);disp.textContent=fmt(ms);state='IDLE';pad.className='timer-pad'+(rgbOn?' rgb-on':'');hint.textContent=inspectionOn?'Tap anywhere for 15s WCA inspection':'Hold screen to start timer';solves.push({p:puzzle,t:ms,p2:false,dnf:false});save();newScramble();}
pad.addEventListener('pointerdown',e=>{e.preventDefault();if(state==='RUNNING'){stopSolve();return;}if(state==='IDLE'){if(inspectionOn)startInspection();else beginHold();}else if(state==='INSPECTING')beginHold();});
pad.addEventListener('pointerup',e=>{e.preventDefault();clearTimeout(holdTimer);if(state==='READY')startSolve();else if(state==='HOLDING'){state=inspectionOn?'INSPECTING':'IDLE';pad.className=inspectionOn?'timer-pad inspecting':'timer-pad'+(rgbOn?' rgb-on':'');}});
newScramble();updateMiniStats();
---

### Step 3: Update `docs/index.html` (Clean HTML Only — No `<style>` or `<script>` Blocks to Strip!)
1. Open **`docs/index.html`** → **`...` → `Edit file`**, replace everything with this short HTML, and tap **`Commit changes...`**:

```html
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no, viewport-fit=cover" />
  <meta name="apple-mobile-web-app-capable" content="yes" />
  <meta name="apple-mobile-web-app-status-bar-style" content="black-translucent" />
  <meta name="apple-mobile-web-app-title" content="ChromaCube" />
  <title>ChromaCube</title>
  <link rel="stylesheet" href="style.css" />
</head>
<body>
  <div class="shell">
    <nav class="rail">
      <div class="nav-item active" onclick="switchTab('timer',this)">
        <div class="nav-pill"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><circle cx="12" cy="13" r="8"/><path d="M12 9v4l2.5 1.5M9 2h6"/></svg></div>
        <span>Timer</span>
      </div>
      <div class="nav-item" onclick="switchTab('solves',this)">
        <div class="nav-pill"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/></svg></div>
        <span>Solves</span>
      </div>
      <div class="nav-item" onclick="switchTab('stats',this)">
        <div class="nav-pill"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M18 20V10M12 20V4M6 20v-6"/></svg></div>
        <span>Stats</span>
      </div>
      <div class="nav-item" onclick="switchTab('lab',this)">
        <div class="nav-pill"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M9 3h6M10 3v5l-4 9a2 2 0 0 0 1.8 3h8.4a2 2 0 0 0 1.8-3l-4-9V3"/></svg></div>
        <span>Lab</span>
      </div>
    </nav>
    <main class="main">
      <header class="header">
        <div class="session-pill">
          <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="#38bdf8" stroke-width="2.2"><rect x="3" y="3" width="7" height="7"/><rect x="14" y="3" width="7" height="7"/><rect x="14" y="14" width="7" height="7"/><rect x="3" y="14" width="7" height="7"/></svg>
          <select id="puzzleSelect" onchange="changePuzzle()">
            <option value="3x3">Main 3×3</option>
            <option value="2x2">Main 2×2</option>
            <option value="4x4">Main 4×4</option>
            <option value="Pyraminx">Pyraminx</option>
            <option value="Skewb">Skewb</option>
          </select>
          <span id="puzzleTag" class="badge-3x3">3×3</span>
        </div>
        <div class="header-actions">
          <button id="rgbBtn" class="rgb-btn" onclick="toggleRgb()"><span>🎨</span><span>RGB</span></button>
          <button class="icon-btn" onclick="showToast('iOS PWA Mode Active')">
            <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="#38bdf8" stroke-width="2.2"><path d="M12 3l1.8 4.2L18 9l-4.2 1.8L12 15l-1.8-4.2L6 9l4.2-1.8z"/></svg>
          </button>
          <button class="icon-btn" onclick="clearSolves()">
            <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9c.26.604.852.997 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>
          </button>
        </div>
      </header>
      <section id="view-timer" class="view active">
        <div class="scramble-card">
          <div class="scramble-top">
            <div id="scrambleMoves" class="scramble-moves">Loading scramble...</div>
            <div id="cubeNet" class="net-wrap"></div>
          </div>
          <div class="scramble-bottom">
            <div class="tags">
              <span id="wcaBadge" class="tag-wca">WCA 3×3</span>
              <span id="inspBadge" class="tag-insp" onclick="toggleInspection()">15s</span>
              <span class="tag-1p">❖ 1P</span>
            </div>
            <div class="card-tools">
              <button id="eyeBtn" class="icon-btn active" onclick="toggleNet()">
                <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>
              </button>
              <button class="icon-btn" onclick="copyScramble()">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>
              </button>
              <button class="icon-btn" onclick="editScramble()">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M17 3a2.828 2.828 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5L17 3z"/></svg>
              </button>
              <button class="icon-btn" onclick="newScramble()">
                <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M23 4v6h-6"/><path d="M20.49 15a9 9 0 1 1-2.12-9.36L23 10"/></svg>
              </button>
            </div>
          </div>
        </div>
        <div id="timerPad" class="timer-pad rgb-on">
          <div id="timeDisplay" class="time-val">0.00</div>
          <div id="hintText" class="timer-sub">Tap anywhere for 15s WCA inspection</div>
          <div class="mini-stats">
            <span>BEST: <b id="mBest">-</b></span>
            <span>Ao5: <b id="mAo5">-</b></span>
            <span>Ao12: <b id="mAo12">-</b></span>
            <span>SOLVES: <b id="mCount">0</b></span>
          </div>
        </div>
      </section>
      <section id="view-solves" class="view"><div class="panel" id="solvesList">No solves yet.</div></section>
      <section id="view-stats" class="view"><div class="panel" id="statsPanel"></div></section>
      <section id="view-lab" class="view">
        <div class="tabs-row">
          <div class="tab-btn active" onclick="renderLab('OLL',this)">OLL</div>
          <div class="tab-btn" onclick="renderLab('PLL',this)">PLL</div>
          <div class="tab-btn" onclick="renderLab('F2L',this)">F2L</div>
        </div>
        <div id="labList"></div>
      </section>
    </main>
  </div>
  <div id="toast" class="toast"></div>
  <script src="app.js"></script>
</body>
</html>
