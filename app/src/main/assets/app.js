(()=>{'use strict';
const $=id=>document.getElementById(id),canvas=$('art'),ctx=canvas.getContext('2d');
let W=32,H=32,tool='pencil',color='#8b5cf6',layers=[],li=0,frames=[],fi=0,fps=6,grid=true,iso=true,drawing=false,start=null,undo=[],timer=null,playing=false;
const palette=['#171725','#ffffff','#8b5cf6','#a78bfa','#f472b6','#fb7185','#f97316','#facc15','#4ade80','#2dd4bf','#38bdf8','#2563eb','#78350f','#a1a1aa'];
const blank=()=>Array(W*H).fill(null),clone=src=>src.map(l=>({...l,data:l.data.slice()})),newLayer=(name='Capa 1')=>({name,visible:true,data:blank()});
function sync(){if(frames[fi])frames[fi].layers=clone(layers)}
function init(){layers=[newLayer()];frames=[{layers:clone(layers)}];restore();render()}
function render(){draw();showLayers();showFrames();showPalette();$('canvasInfo').textContent=W+' × '+H+' px';$('width').value=W;$('height').value=H;$('fps').value=fps}
function draw(){canvas.width=W;canvas.height=H;layers.filter(l=>l.visible).forEach(l=>l.data.forEach((c,i)=>{if(c){ctx.fillStyle=c;ctx.fillRect(i%W,Math.floor(i/W),1,1)}}));ctx.save();ctx.lineWidth=.035;if(grid){ctx.strokeStyle='#ffffff35';for(let x=0;x<=W;x++){ctx.beginPath();ctx.moveTo(x,0);ctx.lineTo(x,H);ctx.stroke()}for(let y=0;y<=H;y++){ctx.beginPath();ctx.moveTo(0,y);ctx.lineTo(W,y);ctx.stroke()}}if(iso){ctx.strokeStyle='#a78bfa70';ctx.lineWidth=.06;for(let x=-H;x<W;x+=4){ctx.beginPath();ctx.moveTo(x,0);ctx.lineTo(x+H,H);ctx.stroke();ctx.beginPath();ctx.moveTo(x,0);ctx.lineTo(x-H,H);ctx.stroke()}}ctx.restore()}
function showLayers(){$('layers').innerHTML='';layers.forEach((l,i)=>{let d=document.createElement('div');d.className='layer '+(i===li?'selected':'');let b=document.createElement('button');b.textContent=(l.visible?'◉ ':'○ ')+l.name;b.onclick=()=>{li=i;showLayers()};let v=document.createElement('button');v.textContent='◉';v.onclick=()=>{l.visible=!l.visible;draw();showLayers()};d.append(b,v);$('layers').append(d)})}
function showPalette(){$('palette').innerHTML='';palette.forEach(c=>{let b=document.createElement('button');b.className='swatch';b.style.background=c;b.onclick=()=>setColor(c);$('palette').append(b)});$('color').value=color;$('hex').textContent=color.toUpperCase()}
function setColor(c){color=c;$('color').value=c;$('hex').textContent=c.toUpperCase()}
function showFrames(){$('frames').innerHTML='';frames.forEach((f,i)=>{let b=document.createElement('button');b.className='frame '+(i===fi?'active':'');b.textContent=i+1;b.onclick=()=>setFrame(i);$('frames').append(b)})}
function setFrame(i){sync();fi=Math.max(0,Math.min(frames.length-1,i));layers=clone(frames[fi].layers);li=Math.min(li,layers.length-1);render()}
function pos(e){let r=canvas.getBoundingClientRect();return{x:Math.floor((e.clientX-r.left)/r.width*W),y:Math.floor((e.clientY-r.top)/r.height*H)}}
function paint(p,c=color){if(p.x>=0&&p.y>=0&&p.x<W&&p.y<H)layers[li].data[p.y*W+p.x]=c}
function snapshot(){undo.push(clone(layers));if(undo.length>25)undo.shift()}
function fill(p){let d=layers[li].data,old=d[p.y*W+p.x];if(old===color)return;let q=[p],seen=new Set([p.y*W+p.x]);while(q.length){let a=q.pop();paint(a);[[1,0],[-1,0],[0,1],[0,-1]].forEach(([x,y])=>{let X=a.x+x,Y=a.y+y,k=Y*W+X;if(X>=0&&Y>=0&&X<W&&Y<H&&!seen.has(k)&&d[k]===old){seen.add(k);q.push({x:X,y:Y})}})}}
function line(a,b){let dx=Math.abs(b.x-a.x),sx=a.x<b.x?1:-1,dy=-Math.abs(b.y-a.y),sy=a.y<b.y?1:-1,err=dx+dy;for(;;){paint(a);if(a.x===b.x&&a.y===b.y)break;let e=2*err;if(e>=dy){err+=dy;a.x+=sx}if(e<=dx){err+=dx;a.y+=sy}}}
canvas.addEventListener('pointerdown',e=>{e.preventDefault();canvas.setPointerCapture(e.pointerId);let p=pos(e);if(tool==='picker'){let c=layers[li].data[p.y*W+p.x];if(c)setColor(c);return}drawing=true;start=p;snapshot();if(tool==='fill')fill(p);else if(tool==='pencil')paint(p);else if(tool==='eraser')paint(p,null);draw()});
canvas.addEventListener('pointermove',e=>{if(!drawing)return;let p=pos(e);if(tool==='pencil')paint(p);if(tool==='eraser')paint(p,null);draw()});
canvas.addEventListener('pointerup',e=>{if(!drawing)return;let p=pos(e);if(tool==='line')line({...start},p);drawing=false;sync();draw();save()});
document.querySelectorAll('.tool').forEach(b=>b.onclick=()=>{tool=b.dataset.tool;document.querySelectorAll('.tool').forEach(x=>x.classList.toggle('active',x===b))});
$('color').oninput=e=>setColor(e.target.value);$('addColor').onclick=()=>{if(!palette.includes(color))palette.push(color);showPalette()};
$('gridToggle').onchange=e=>{grid=e.target.checked;draw()};$('isoToggle').onchange=e=>{iso=e.target.checked;draw()};
$('zoomIn').onclick=()=>scale(1.25);$('zoomOut').onclick=()=>scale(.8);function scale(n){let r=canvas.getBoundingClientRect();canvas.style.width=(r.width*n)+'px';canvas.style.height=(r.width*n*H/W)+'px';$('zoomLabel').textContent=Math.round(r.width*n/W)+'×'}
$('resizeBtn').onclick=()=>{let nw=Math.max(8,Math.min(128,+$('width').value||32)),nh=Math.max(8,Math.min(128,+$('height').value||32));if(!confirm('Cambiar tamaño del lienzo?'))return;let ow=W,oh=H;W=nw;H=nh;layers=layers.map(l=>{let d=blank();for(let y=0;y<Math.min(H,oh);y++)for(let x=0;x<Math.min(W,ow);x++)d[y*W+x]=l.data[y*ow+x];return{...l,data:d}});sync();render();save()};
$('clearBtn').onclick=()=>{snapshot();layers[li].data=blank();sync();draw();save()};
$('addLayer').onclick=()=>{layers.push(newLayer('Capa '+(layers.length+1)));li=layers.length-1;sync();render();save()};$('delLayer').onclick=()=>{if(layers.length<2)return;layers.splice(li,1);li=Math.max(0,li-1);sync();render();save()};
$('addFrame').onclick=()=>{sync();frames.splice(fi+1,0,{layers:clone(layers)});setFrame(fi+1);save()};$('dupFrame').onclick=()=>$('addFrame').click();$('prevFrame').onclick=()=>setFrame(fi-1);$('nextFrame').onclick=()=>setFrame(fi+1);
$('fps').onchange=e=>{fps=Math.max(1,Math.min(24,+e.target.value||6));if(playing){clearInterval(timer);timer=setInterval(()=>setFrame((fi+1)%frames.length),1000/fps)}save()};
$('playBtn').onclick=()=>{playing=!playing;$('playBtn').textContent=playing?'Ⅱ':'▶';clearInterval(timer);if(playing)timer=setInterval(()=>setFrame((fi+1)%frames.length),1000/fps)};
function project(){sync();return{format:'a25d',version:1,app:'Pixel-Studios',width:W,height:H,fps,frames:frames.map(f=>({layers:f.layers.map(l=>({name:l.name,visible:l.visible,pixels:l.data}))}))}}
function download(blob,name){let a=document.createElement('a'),u=URL.createObjectURL(blob);a.href=u;a.download=name;a.click();setTimeout(()=>URL.revokeObjectURL(u),1200)}
$('saveBtn').onclick=()=>{download(new Blob([JSON.stringify(project())],{type:'application/json'}),'proyecto.a25d');save()};
$('openBtn').onclick=()=>$('fileInput').click();$('fileInput').onchange=async e=>{let f=e.target.files[0];if(!f)return;try{let p=JSON.parse(await f.text());if(p.format!=='a25d'||!p.frames?.length||!p.width||!p.height)throw Error('Formato no válido');W=p.width;H=p.height;fps=p.fps||6;frames=p.frames.map(fr=>({layers:fr.layers.map(l=>({name:l.name,visible:l.visible,data:l.pixels}))}));fi=0;layers=clone(frames[0].layers);li=0;render();save()}catch(err){alert('No se pudo abrir: '+err.message)}e.target.value=''};
function composite(f){let c=document.createElement('canvas');c.width=W;c.height=H;let x=c.getContext('2d');f.layers.filter(l=>l.visible).forEach(l=>l.data.forEach((v,i)=>{if(v){x.fillStyle=v;x.fillRect(i%W,Math.floor(i/W),1,1)}}));return c}
$('pngBtn').onclick=()=>{sync();composite(frames[fi]).toBlob(b=>download(b,'pixel-studios.png'))};
$('sheetBtn').onclick=()=>{sync();let c=document.createElement('canvas');c.width=W*frames.length;c.height=H;let x=c.getContext('2d');frames.forEach((f,i)=>x.drawImage(composite(f),i*W,0));c.toBlob(b=>download(b,'spritesheet.png'))};
function save(){try{localStorage.setItem('pixelstudios-project',JSON.stringify(project()))}catch(e){}}
function restore(){try{let p=JSON.parse(localStorage.getItem('pixelstudios-project')||'null');if(p?.format==='a25d'&&p.frames?.length){W=p.width;H=p.height;fps=p.fps||6;frames=p.frames.map(f=>({layers:f.layers.map(l=>({name:l.name,visible:l.visible,data:l.pixels}))}));layers=clone(frames[0].layers)}}catch(e){}}
$('newBtn').onclick=()=>{if(!confirm('Crear un proyecto nuevo?'))return;W=32;H=32;layers=[newLayer()];frames=[{layers:clone(layers)}];fi=li=0;render();save()};
window.addEventListener('beforeunload',save);init();
})();