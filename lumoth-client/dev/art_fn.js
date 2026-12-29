
let seed=7;const R=()=>{seed=(seed*16807)%2147483647;return seed/2147483647},r=(a,b)=>a+R()*(b-a);
function mk(w,h){const c=document.createElement('canvas');c.width=w;c.height=h;return c}
function rg(g,x,y,rad,st){const q=g.createRadialGradient(x,y,0,x,y,rad);st.forEach(([p,c])=>q.addColorStop(p,c));return q}
function lg(g,x0,y0,x1,y1,st){const q=g.createLinearGradient(x0,y0,x1,y1);st.forEach(([p,c])=>q.addColorStop(p,c));return q}
function glow(g,x,y,rad,c,a){g.save();g.globalCompositeOperation='lighter';g.globalAlpha=a;g.fillStyle=rg(g,x,y,rad,[[0,c],[.35,c+'66'],[1,c+'00']]);g.fillRect(x-rad,y-rad,rad*2,rad*2);g.restore()}
function background(){seed=11;const W=1920,H=1080,c=mk(W,H),g=c.getContext('2d');
 g.fillStyle=lg(g,0,0,0,H,[[0,'#07141c'],[.45,'#0d2b36'],[.72,'#1d4d50'],[1,'#0a2027']]);g.fillRect(0,0,W,H);
 for(let i=0;i<420;i++){const y=r(0,620),s=r(.5,1.9);g.globalAlpha=r(.2,.9)*(1-y/760);g.fillStyle=R()<.2?'#ffd9a0':'#d8fff2';g.beginPath();g.arc(r(0,W),y,s,0,7);g.fill()}g.globalAlpha=1;
 glow(g,1390,330,620,'#7fd8c4',.32);g.fillStyle=rg(g,1340,280,330,[[0,'#fdf6dc'],[.7,'#e6e6c4'],[1,'#b9d3bd']]);g.beginPath();g.arc(1390,330,215,0,7);g.fill();
 g.save();g.beginPath();g.arc(1390,330,215,0,7);g.clip();for(let i=0;i<22;i++){g.globalAlpha=.10;g.fillStyle='#5f8f84';g.beginPath();g.ellipse(r(1200,1580),r(140,520),r(12,60),r(10,46),r(0,3),0,7);g.fill()}g.restore();
 const cloud=(y,n,col,a)=>{for(let i=0;i<n;i++){g.globalAlpha=a;const x=r(-100,W+100),w=r(160,420),yy=y+r(-40,40);g.save();g.translate(x,yy);g.scale(1,.14);g.fillStyle=rg(g,0,0,w,[[0,col],[1,col+'00']]);g.beginPath();g.arc(0,0,w,0,7);g.fill();g.restore()}g.globalAlpha=1};
 cloud(300,14,'#4f8f8c',.28);cloud(470,16,'#6fb0a4',.24);
 [[640,90,'#1b4a4f',.004],[735,75,'#133a41',.006],[830,60,'#0d2b33',.009]].forEach(([b,amp,col,f],k)=>{const p=r(0,9),Y=x=>b+Math.sin(x*f+p)*amp*.6+Math.sin(x*f*2.3+p*2)*amp*.3+Math.sin(x*f*7)*amp*.05;
  g.fillStyle=lg(g,0,b-90,0,b+260,[[0,col],[1,'#0a2027']]);g.beginPath();g.moveTo(0,H);for(let x=0;x<=W;x+=6)g.lineTo(x,Y(x));g.lineTo(W,H);g.fill();
  for(let i=0;i<90+k*30;i++){const x=r(0,W),h=r(18,46)*(1+k*.45),y=Y(x)+5;g.fillStyle=col;g.beginPath();for(let t=0;t<4;t++){const yy=y-h*t*.24,w=h*(.30-t*.06);g.moveTo(x-w,yy);g.lineTo(x,yy-h*.42);g.lineTo(x+w,yy)}g.fill()}
  cloud(b+70,12,'#8fd0bf',.10)});
 // lamp string
 const L=[];g.strokeStyle='#071116';g.lineWidth=4;g.beginPath();g.moveTo(760,-10);for(let i=0;i<=60;i++){const t=i/60;const x=760+t*1200,y=-10+Math.sin(t*Math.PI)*150+t*30;g.lineTo(x,y);if(i%12==6)L.push([x,y])}g.stroke();
 L.forEach(([x,y],i)=>{const s=[.8,1.05,.9,1.1,.8][i],h=74*s,w=52*s;g.strokeStyle='#071116';g.lineWidth=3;g.beginPath();g.moveTo(x,y);g.lineTo(x,y+22);g.stroke();const cy=y+22+h/2;glow(g,x,cy,190*s,'#ffb347',.5);
  g.fillStyle=rg(g,x,cy+6,h*.7,[[0,'#fff3c4'],[.5,'#ffc062'],[1,'#d97a34']]);g.beginPath();g.ellipse(x,cy,w*.6,h*.5,0,0,7);g.fill();g.strokeStyle='#a8551f88';g.lineWidth=1.6;for(let k=-2;k<=2;k++){g.beginPath();g.ellipse(x,cy+k*h*.17,w*.6*Math.sqrt(1-(k*.34)**2),3.5,0,0,3.14);g.stroke()}
  g.fillStyle='#152127';g.fillRect(x-w*.26,cy-h*.55,w*.52,8*s);g.fillRect(x-w*.26,cy+h*.45,w*.52,8*s)});
 // foreground plants
 for(let i=0;i<260;i++){const x=r(-20,W+20),h=r(60,210)*(.55+.45*Math.abs(x/W-.42)*2),b=r(-40,40);g.strokeStyle=['#061318','#081a20','#0b242a'][i%3];g.lineWidth=r(3,8);g.lineCap='round';g.beginPath();g.moveTo(x,H+10);g.quadraticCurveTo(x+b*.2,H-h*.6,x+b,H-h);g.stroke();
  if(i%7==0){const fx=x+b,fy=H-h;glow(g,fx,fy,46,'#8ff0cf',.35);g.fillStyle='#d6fff0';for(let k=0;k<5;k++){const a=k*1.257+x;g.beginPath();g.ellipse(fx+Math.cos(a)*7,fy+Math.sin(a)*7,7,4,a,0,7);g.fill()}g.fillStyle='#ffc062';g.beginPath();g.arc(fx,fy,4,0,7);g.fill()}}
 g.fillStyle=lg(g,0,0,1150,0,[[0,'rgba(4,12,17,.80)'],[.55,'rgba(4,12,17,.52)'],[1,'rgba(4,12,17,0)']]);g.fillRect(0,0,W,H);return c}
function fur(g,cx,cy,rx,ry,n,len,cols,squash){for(let i=0;i<n;i++){const q=Math.sqrt(1-i/n),a=r(0,6.283),x=cx+Math.cos(a)*rx*q,y=cy+Math.sin(a)*ry*q,sh=(Math.cos(a)*q*-.5+Math.sin(a)*q*.8+1)/2;
  const c=cols[Math.min(cols.length-1,Math.max(0,Math.floor((1-sh)*cols.length+r(-.7,.7))))];const L=len*r(.6,1.3),dx=Math.cos(a)*.75*q,dy=Math.sin(a)*.55*q+.55;g.strokeStyle=c;g.lineWidth=r(2,5.5);g.lineCap='round';g.beginPath();g.moveTo(x-dx*L*.6,y-dy*L*.6);g.quadraticCurveTo(x,y,x+dx*L*.5+r(-4,4),y+dy*L*.5);g.stroke()}}
function wing(g,s){g.save();g.scale(s,1);
 const up=()=>{g.beginPath();g.moveTo(60,-30);g.bezierCurveTo(130,-330,330,-420,440,-350);g.bezierCurveTo(470,-250,430,-110,330,-20);g.bezierCurveTo(240,40,120,40,60,-30)},lo=()=>{g.beginPath();g.moveTo(60,0);g.bezierCurveTo(190,-20,330,30,350,130);g.bezierCurveTo(350,240,270,330,215,300);g.bezierCurveTo(130,260,70,130,60,0)};
 [[lo,'#ffcf87','#d8793a','#7c3a2b',235,150],[up,'#fff0cb','#f0ab59','#a24f30',330,-220]].forEach(([p,a,b,c,ex,ey],k)=>{g.save();p();g.shadowColor='#041015aa';g.shadowBlur=24;g.fillStyle=rg(g,90,0,k?470:340,[[0,a],[.55,b],[1,c]]);g.fill();g.shadowBlur=0;g.clip();
  g.lineCap='round';for(let i=0;i<(k?700:420);i++){const t=k?r(-1.5,.1):r(-.1,1.35),d=r(60,k?560:340);const x=60+Math.cos(t)*d,y=-10+Math.sin(t)*d,L=r(10,30);g.globalAlpha=.20;g.strokeStyle=R()<.5?'#fff6dc':'#7c3326';g.lineWidth=r(1,3);g.beginPath();g.moveTo(x,y);g.lineTo(x+Math.cos(t)*L,y+Math.sin(t)*L);g.stroke()}g.globalAlpha=1;
  for(let v=0;v<5;v++){const t=k?-1.25+v*.27:.15+v*.24;g.strokeStyle='#7c332655';g.lineWidth=4;g.beginPath();g.moveTo(70,-10);g.quadraticCurveTo(60+Math.cos(t+.1)*220,-10+Math.sin(t+.1)*220,60+Math.cos(t)*600,-10+Math.sin(t)*600);g.stroke()}
  g.lineWidth=k?34:26;g.strokeStyle='#5b2a2a99';p();g.stroke();g.lineWidth=k?14:11;g.strokeStyle='#ffe2ab';p();g.stroke();
  [[62,'#5b2a2a'],[48,'#ffe2ab'],[36,'#1f6f6b'],[20,'#0b2f35']].forEach(([q,cc])=>{g.fillStyle=cc;g.beginPath();g.ellipse(ex,ey,q*(k?1:.72),q*(k?1.1:.8),.4,0,7);g.fill()});g.fillStyle='#d6fff0';g.beginPath();g.arc(ex-10,ey-14,k?9:6,0,7);g.fill();g.restore()});g.restore()}
function moth(blink){seed=29;const c=mk(1000,1100),g=c.getContext('2d');g.translate(500,520);
 wing(g,-1);wing(g,1);
 // feet
 g.fillStyle='#5b2a2a';[[-62,330],[62,330]].forEach(([x,y])=>{g.beginPath();g.ellipse(x,y,44,24,0,0,7);g.fill()});
 fur(g,0,170,150,165,2600,34,['#fffaf0','#fbeacb','#f0d3a4','#d9ac78','#b07e58']);
 // belly stripes
 for(const y of [235,285]){for(let i=0;i<150;i++){const t=r(-1,1),w=132*Math.sqrt(1-((y-170)/185)**2);const x=t*w,yy=y+18*(1-t*t)+r(-8,8);g.strokeStyle=['#d8793a','#c46530','#eda05a'][i%3];g.globalAlpha=.8;g.lineWidth=4;g.beginPath();g.moveTo(x,yy-9);g.lineTo(x+t*5,yy+11);g.stroke()}}g.globalAlpha=1;
 // antennae
 for(const s of [-1,1]){g.save();g.scale(s,1);const P=t=>[60+t*150,-215-Math.sin(t*2.2)*165+t*t*50];g.strokeStyle='#7c3a2b';g.lineCap='round';for(let i=2;i<=26;i++){const t=i/26,[x,y]=P(t),[u,v]=P(t+.02),a=Math.atan2(v-y,u-x),L=46*Math.sin(Math.min(1,t*1.05)*2.6)+8;for(const d of [-1,1]){g.lineWidth=6;g.strokeStyle=d>0?'#d8793a':'#eda05a';g.beginPath();g.moveTo(x,y);g.quadraticCurveTo(x+Math.cos(a+d*1.2)*L*.6,y+Math.sin(a+d*1.2)*L*.6,x+Math.cos(a+d*.8)*L,y+Math.sin(a+d*.8)*L);g.stroke()}}g.strokeStyle='#7c3a2b';g.lineWidth=8;g.beginPath();g.moveTo(...P(0));for(let i=1;i<=26;i++)g.lineTo(...P(i/26));g.stroke();g.restore()}
 // head
 fur(g,0,-80,190,165,3600,34,['#fffdf6','#fff3da','#f8e0b8','#e6bf8c','#c08e64']);
 // scarf
 g.save();g.shadowColor='#0410158a';g.shadowBlur=16;g.shadowOffsetY=8;g.fillStyle='#1f7a72';g.beginPath();g.moveTo(-60,70);g.lineTo(-128,215);g.lineTo(-70,232);g.lineTo(-22,95);g.fill();g.fillStyle=lg(g,0,30,0,120,[[0,'#3fb5a2'],[1,'#17605d']]);g.beginPath();g.moveTo(-158,30);g.quadraticCurveTo(0,130,158,30);g.quadraticCurveTo(172,66,148,86);g.quadraticCurveTo(0,176,-148,86);g.quadraticCurveTo(-172,66,-158,30);g.fill();g.restore();
 g.strokeStyle='#d6fff055';g.lineWidth=5;for(let i=-6;i<=6;i++){const x=i*22,y=82-(i*i)*1.35;g.beginPath();g.moveTo(x,y-4);g.lineTo(x+7,y+34);g.stroke()}
 // face
 for(const s of [-1,1]){const x=s*82,y=-70;glow(g,s*128,-12,46,'#ff8f5a',.42);if(blink){g.strokeStyle='#2a1a22';g.lineWidth=11;g.lineCap='round';g.beginPath();g.arc(x,y-14,38,.35,2.8);g.stroke()}else{g.fillStyle='#1b1420';g.beginPath();g.ellipse(x,y,47,56,0,0,7);g.fill();g.fillStyle=rg(g,x,y+30,52,[[0,'#48c9b0'],[.6,'#1b6a69'],[1,'#1b142000']]);g.beginPath();g.ellipse(x,y+8,40,44,0,0,7);g.fill();g.fillStyle='#fff';g.beginPath();g.ellipse(x-14,y-22,15,18,0,0,7);g.fill();g.beginPath();g.arc(x+17,y+22,7,0,7);g.fill()}}
 g.strokeStyle='#5b2a2a';g.lineWidth=7;g.lineCap='round';g.beginPath();g.arc(-13,-16,13,.2,2.9);g.stroke();g.beginPath();g.arc(13,-16,13,.2,2.9);g.stroke();
 // lantern + arms
 const lx=0,ly=268;glow(g,lx,ly,330,'#ffb347',.55);g.strokeStyle='#26343a';g.lineWidth=8;g.beginPath();g.arc(lx,ly-62,30,3.3,6.1);g.stroke();
 g.fillStyle='#26343a';g.beginPath();g.moveTo(lx-46,ly-44);g.lineTo(lx,ly-78);g.lineTo(lx+46,ly-44);g.fill();g.fillStyle=rg(g,lx,ly+8,70,[[0,'#fffbe2'],[.45,'#ffd777'],[1,'#f08a3a']]);g.fillRect(lx-40,ly-44,80,98);g.fillStyle='#26343a';g.fillRect(lx-50,ly+50,100,16);[-40,-3,34].forEach(o=>g.fillRect(lx+o,ly-44,6,98));g.fillRect(lx-46,ly-50,92,10);
 for(const s of [-1,1]){fur(g,s*62,190,40,30,420,20,['#fff3da','#f8e0b8','#e6bf8c']);}
 return c}
function badge(){const c=mk(256,256),g=c.getContext('2d');g.save();g.beginPath();g.arc(128,128,112,0,7);g.clip();g.fillStyle=lg(g,0,0,0,256,[[0,'#14414a'],[1,'#0a2027']]);g.fillRect(0,0,256,256);glow(g,128,130,150,'#7fd8c4',.4);g.drawImage(moth(false),210,130,580,580,10,20,236,236);g.restore();ring(g);return c}
function ring(g){g.shadowColor='#ffc062';g.shadowBlur=14;g.strokeStyle='#ffe2ab';g.lineWidth=7;g.beginPath();g.arc(128,128,113,0,7);g.stroke()}
function ringOnly(){const c=mk(256,256);ring(c.getContext('2d'));return c}
window.out={background:()=>background().toDataURL(),moth:()=>moth(false).toDataURL(),moth_blink:()=>moth(true).toDataURL(),badge:()=>badge().toDataURL(),ring:()=>ringOnly().toDataURL()};
