const ALGS={
  OLL:[{n:'OLL 21 (H Cross)',s:"R U2 R' U' R U R' U' R U' R'"},{n:'OLL 22 (Pi Cross)',s:"R U2 R2 U' R2 U' R2 U2 R"},{n:'OLL 27 (Sune)',s:"R U R' U R U2 R'"},{n:'OLL 26 (Anti-Sune)',s:"R U2 R' U' R U' R'"},{n:'OLL 45 (T-Shape)',s:"F R U R' U' F'"}],
  PLL:[{n:'T-Perm',s:"R U R' U' R' F R2 U' R' U' R U R' F'"},{n:'Ua-Perm',s:"R U' R U R U R U' R' U' R2"},{n:'Ub-Perm',s:"R2 U R U R' U' R' U' R' U R'"},{n:'Jb-Perm',s:"R U R' F' R U R' U' R' F R2 U' R'"},{n:'Y-Perm',s:"F R U' R' U' R U R' F' R U R' U' R' F R F'"}],
  F2L:[{n:'F2L 1 (Basic Insert)',s:"U R U' R'"},{n:'F2L 4 (Split Pair)',s:"R U R'"},{n:'F2L 10 (Corner Twist)',s:"U' R U R' U R U R'"},{n:'F2L 23 (Corner in Slot)',s:"R U R' U2 R U R' U' R U R'"}]
};
function genScramble(t){
  const r=a=>a.at(Math.floor(Math.random()*a.length));
  if(t==='2x2'){const f=['R','U','F'],m=['',"'",'2'];let o=[],l='';while(o.length<9){const x=r(f);if(x!==l){o.push(x+r(m));l=x;}}return o.join(' ');}
  if(t==='4x4'){const f=['R','L','U','D','F','B','Rw','Uw','Fw'],m=['',"'",'2'];let o=[],l='';while(o.length<40){const x=r(f);if(x!==l){o.push(x+r(m));l=x;}}return o.join(' ');}
  if(t==='Pyraminx'){const f=['U','L','R','B'],m=['',"'"],tp=['u','l','r','b'];let o=[],l='';while(o.length<8){const x=r(f);if(x!==l){o.push(x+r(m));l=x;}}tp.forEach(k=>{if(Math.random()>0.5)o.push(k+r(m));});return o.join(' ');}
  if(t==='Skewb'){const f=['R','L','U','B'],m=['',"'",];let o=[],l='';while(o.length<8){const x=r(f);if(x!==l){o.push(x+r(m));l=x;}}return o.join(' ');}
  const f=['R','L','U','D','F','B'],ax={R:0,L:0,U:1,D:1,F:2,B:2},m=['',"'",'2'];let o=[],l='',pa=-1;
  while(o.length<20){const x=r(f);if(x!==l&&!(ax[x]===pa&&o.length>=2&&ax[o.at(-2)]===pa)){pa=ax[x];l=x;o.push(x+r(m));}}
  return o.join(' ');
}
function drawNet(scr){
  const C={U:'#ffffff',L:'#f97316',F:'#22c55e',R:'#ef4444',B:'#3b82f6',D:'#facc15'};
  let st={U:Array(9).fill('U'),L:Array(9).fill('L'),F:Array(9).fill('F'),R:Array(9).fill('R'),B:Array(9).fill('B'),D:Array(9).fill('D')};
  const rotIdx=Array.of(6,3,0,7,4,1,8,5,2);
  const rotF=f=>{const a=st[f];st[f]=rotIdx.map(i=>a.at(i));};
  const cyc=arr=>{const t=arr.map(p=>st[p.at(0)].at(p.at(1)));for(let k=0;k<4;k++){const p=arr.at((k+1)%4);st[p.at(0)][p.at(1)]=t.at(k);}};
  const turn=m=>{
    rotF(m);
    if(m==='U'){cyc([['F',0],['L',0],['B',0],['R',0]]);cyc([['F',1],['L',1],['B',1],['R',1]]);cyc([['F',2],['L',2],['B',2],['R',2]]);}
    if(m==='D'){cyc([['F',6],['R',6],['B',6],['L',6]]);cyc([['F',7],['R',7],['B',7],['L',7]]);cyc([['F',8],['R',8],['B',8],['L',8]]);}
    if(m==='R'){cyc([['U',2],['B',6],['D',2],['F',2]]);cyc([['U',5],['B',3],['D',5],['F',5]]);cyc([['U',8],['B',0],['D',8],['F',8]]);}
    if(m==='L'){cyc([['U',0],['F',0],['D',0],['B',8]]);cyc([['U',3],['F',3],['D',3],['B',5]]);cyc([['U',6],['F',6],['D',6],['B',2]]);}
    if(m==='F'){cyc([['U',6],['R',0],['D',2],['L',8]]);cyc([['U',7],['R',3],['D',1],['L',5]]);cyc([['U',8],['R',6],['D',0],['L',2]]);}
    if(m==='B'){cyc([['U',2],['L',0],['D',6],['R',8]]);cyc([['U',1],['L',3],['D',7],['R',5]]);cyc([['U',0],['L',6],['D',8],['R',2]]);}
  };
  scr.split(/\s+/).forEach(tok=>{const f=tok.charAt(0);if(!st[f])return;const n=tok.includes('2')?2:(tok.includes("'")?3:1);for(let i=0;i<n;i++)turn(f);});
  const order=[null,'U',null,null,'L','F','R','B',null,'D',null,null];
  const wrap=document.getElementById('cubeNet');wrap.innerHTML='';
  order.forEach(face=>{
    if(!face){wrap.appendChild(document.createElement('div'));return;}
    const g=document.createElement('div');g.className='face-grid';
    st[face].forEach(col=>{const d=document.createElement('div');d.className='sticker';d.style.background=C[col];g.appendChild(d);});
    wrap.appendChild(g);
  });
}
let puzzle='3x3',inspectionOn=true,rgbOn=true,showNet=true,state='IDLE',holdTimer=null,rafId=null,inspInt=null,startTime=0,inspStart=0,sp8=false,sp12=false,curScramble='';
let solves=JSON.parse(localStorage.getItem('chromacube_ios_v2')||'[]');
const pad=document.getElementById('timerPad'),disp=document.getElementById('timeDisplay'),hint=document.getElementById('hintText');
function showToast(m){const t=document.getElementById('toast');t.textContent=m;t.classList.add('show');setTimeout(()=>t.classList.remove('show'),1600);}
function speak(m){if('speechSynthesis' in window){window.speechSynthesis.cancel();const u=new SpeechSynthesisUtterance(m);u.rate=1.1;window.speechSynthesis.speak(u);}}
function switchTab(id,el){document.querySelectorAll('.nav-item').forEach(n=>n.classList.remove('active'));if(el)el.classList.add('active');document.querySelectorAll('.view').forEach(v=>v.classList.remove('active'));document.getElementById('view-'+id).classList.add('active');if(id==='solves')renderSolves();if(id==='stats')renderStats();if(id==='lab')renderLab('OLL',document.querySelector('.tab-btn'));}
function toggleRgb(){rgbOn=!rgbOn;pad.classList.toggle('rgb-on',rgbOn);showToast(rgbOn?'RGB Glow On':'RGB Glow Off');}
function toggleNet(){showNet=!showNet;document.getElementById('cubeNet').classList.toggle('hidden',!showNet);document.getElementById('eyeBtn').classList.toggle('active',showNet);}
function toggleInspection(){inspectionOn=!inspectionOn;const b=document.getElementById('inspBadge');b.classList.toggle('off',!inspectionOn);b.textContent=inspectionOn?'15s':'OFF';hint.textContent=inspectionOn?'Tap anywhere for 15s WCA inspection':'Hold screen to start timer';}
function copyScramble(){if(navigator.clipboard)navigator.clipboard.writeText(curScramble);showToast('Scramble copied');}
function editScramble(){const s=prompt('Enter custom scramble:',curScramble);if(s&&s.trim()){curScramble=s.trim();document.getElementById('scrambleMoves').textContent=curScramble;drawNet(curScramble);}}
function newScramble(){curScramble=genScramble(puzzle);document.getElementById('scrambleMoves').textContent=curScramble;drawNet(curScramble);}
function changePuzzle(){puzzle=document.getElementById('puzzleSelect').value;document.getElementById('puzzleTag').textContent=puzzle;document.getElementById('wcaBadge').textContent='WCA '+puzzle;newScramble();updateMiniStats();}
function fmt(ms){if(ms===null)return'DNF';const s=ms/1000;if(s<60)return s.toFixed(2);const m=Math.floor(s/60);return m+':'+(s%60).toFixed(2).padStart(5,'0');}
function effTime(x){return x.dnf?null:(x.t+(x.p2?2000:0));}
function calcAvg(arr,n){if(arr.length<n)return'-';const sub=arr.slice(-n);const dnfs=sub.filter(x=>x===null).length;if(dnfs>=2)return'DNF';const clean=sub.map(x=>x===null?Infinity:x).sort((a,b)=>a-b).slice(1,-1);return fmt(clean.reduce((a,b)=>a+b,0)/clean.length);}
function updateMiniStats(){const f=solves.filter(x=>x.p===puzzle).map(effTime);const valid=f.filter(x=>x!==null);document.getElementById('mCount').textContent=f.length;document.getElementById('mBest').textContent=valid.length?fmt(Math.min(...valid)):'-';document.getElementById('mAo5').textContent=calcAvg(f,5);document.getElementById('mAo12').textContent=calcAvg(f,12);}
function renderSolves(){const box=document.getElementById('solvesList');const list=solves.map((x,i)=>({...x,idx:i})).filter(x=>x.p===puzzle).reverse();if(!list.length){box.innerHTML='<div style="color:var(--muted);text-align:center;padding:20px;">No solves recorded for '+puzzle+'</div>';return;}box.innerHTML=list.map((x,n)=>`<div class="solve-row"><div><b>#${list.length-n}</b> &nbsp; ${fmt(effTime(x))}${x.p2?'+':''}</div><div><button class="chip-btn" onclick="toggleP2(${x.idx})">+2</button><button class="chip-btn" onclick="toggleDnf(${x.idx})">DNF</button><button class="chip-btn" onclick="delSolve(${x.idx})">✕</button></div></div>`).join('');}
function toggleP2(i){const item=solves.at(i);item.p2=!item.p2;item.dnf=false;save();renderSolves();}
function toggleDnf(i){const item=solves.at(i);item.dnf=!item.dnf;item.p2=false;save();renderSolves();}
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

let puzzle='3x3',inspectionOn=true,rgbOn=true,showNet=true,state='IDLE',holdTimer=null,rafId=null,inspInt=null,startTime=0,inspStart=0,sp8=false,sp12=false,curScramble='';
let solves=JSON.parse(localStorage.getItem('chromacube_ios_v2')||'[]');
const pad=document.getElementById('timerPad'),disp=document.getElementById('timeDisplay'),hint=document.getElementById('hintText');
function showToast(m){const t=document.getElementById('toast');t.textContent=m;t.classList.add('show');setTimeout(()=>t.classList.remove('show'),1600);}
function speak(m){if('speechSynthesis' in window){window.speechSynthesis.cancel();const u=new SpeechSynthesisUtterance(m);u.rate=1.1;window.speechSynthesis.speak(u);}}
function switchTab(id,el){document.querySelectorAll('.nav-item').forEach(n=>n.classList.remove('active'));if(el)el.classList.add('active');document.querySelectorAll('.view').forEach(v=>v.classList.remove('active'));document.getElementById('view-'+id).classList.add('active');if(id==='solves')renderSolves();if(id==='stats')renderStats();if(id==='lab')renderLab('OLL',document.querySelector('.tab-btn'));}
function toggleRgb(){rgbOn=!rgbOn;pad.classList.toggle('rgb-on',rgbOn);showToast(rgbOn?'RGB Glow On':'RGB Glow Off');}
function toggleNet(){showNet=!showNet;document.getElementById('cubeNet').classList.toggle('hidden',!showNet);document.getElementById('eyeBtn').classList.toggle('active',showNet);}
function toggleInspection(){inspectionOn=!inspectionOn;const b=document.getElementById('inspBadge');b.classList.toggle('off',!inspectionOn);b.textContent=inspectionOn?'15s':'OFF';hint.textContent=inspectionOn?'Tap anywhere for 15s WCA inspection':'Hold screen to start timer';}
function copyScramble(){if(navigator.clipboard)navigator.clipboard.writeText(curScramble);showToast('Scramble copied');}
function editScramble(){const s=prompt('Enter custom scramble:',curScramble);if(s&&s.trim()){curScramble=s.trim();document.getElementById('scrambleMoves').textContent=curScramble;drawNet(curScramble);}}
function newScramble(){curScramble=genScramble(puzzle);document.getElementById('scrambleMoves').textContent=curScramble;drawNet(curScramble);}
function changePuzzle(){puzzle=document.getElementById('puzzleSelect').value;document.getElementById('puzzleTag').textContent=puzzle;document.getElementById('wcaBadge').textContent='WCA '+puzzle;newScramble();updateMiniStats();}
function fmt(ms){if(ms===null)return'DNF';const s=ms/1000;if(s<60)return s.toFixed(2);const m=Math.floor(s/60);return m+':'+(s%60).toFixed(2).padStart(5,'0');}
function effTime(x){return x.dnf?null:(x.t+(x.p2?2000:0));}
function calcAvg(arr,n){if(arr.length<n)return'-';const sub=arr.slice(-n);const dnfs=sub.filter(x=>x===null).length;if(dnfs>=2)return'DNF';const clean=sub.map(x=>x===null?Infinity:x).sort((a,b)=>a-b).slice(1,-1);return fmt(clean.reduce((a,b)=>a+b,0)/clean.length);}
function updateMiniStats(){const f=solves.filter(x=>x.p===puzzle).map(effTime);const valid=f.filter(x=>x!==null);document.getElementById('mCount').textContent=f.length;document.getElementById('mBest').textContent=valid.length?fmt(Math.min(...valid)):'-';document.getElementById('mAo5').textContent=calcAvg(f,5);document.getElementById('mAo12').textContent=calcAvg(f,12);}
function renderSolves(){const box=document.getElementById('solvesList');const list=solves.map((x,i)=>({...x,idx:i})).filter(x=>x.p===puzzle).reverse();if(!list.length){box.innerHTML='<div style="color:var(--muted);text-align:center;padding:20px;">No solves recorded for '+puzzle+'</div>';return;}box.innerHTML=list.map((x,n)=>`<div class="solve-row"><div><b>#${list.length-n}</b> &nbsp; ${fmt(effTime(x))}${x.p2?'+':''}</div><div><button class="chip-btn" onclick="toggleP2(${x.idx})">+2</button><button class="chip-btn" onclick="toggleDnf(${x.idx})">DNF</button><button class="chip-btn" onclick="delSolve(${x.idx})">✕</button></div></div>`).join('');}
function toggleP2(i){const item=solves.at(i);item.p2=!item.p2;item.dnf=false;save();renderSolves();}
function toggleDnf(i){const item=solves.at(i);item.dnf=!item.dnf;item.p2=false;save();renderSolves();}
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
