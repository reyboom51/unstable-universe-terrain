# Draws the button, hotbar and panorama textures.
import numpy as np, json, os, sys
from PIL import Image, ImageDraw
P=sys.argv[1]; S=P+'/assets/minecraft/textures/gui/sprites/'
json.dump({"pack":{"description":"Lantern-lit buttons, hotbar and menu sky","min_format":75,"max_format":75}},open(P+'/pack.mcmeta','w'))
INK=(10,32,39,235);TEAL=(63,140,134,255);AMB=(255,192,98,255);PALE=(255,226,171,255);DIM=(38,62,66,255)
def save(im,n,scale=None):
    f=S+n+'.png';os.makedirs(os.path.dirname(f),exist_ok=True);im.save(f)
    if scale:json.dump({"gui":{"scaling":scale}},open(f+'.mcmeta','w'))
def box(w,h,edge,fill,inner=None):
    im=Image.new('RGBA',(w,h));d=ImageDraw.Draw(im);d.rectangle((1,0,w-2,h-1),edge);d.rectangle((0,1,w-1,h-2),edge);d.rectangle((1,1,w-2,h-2),fill)
    if inner:d.rectangle((1,1,w-2,h-2),None,inner)
    return im
ns=lambda w,h,b:{"type":"nine_slice","width":w,"height":h,"border":b}
save(box(200,20,TEAL,INK),'widget/button',ns(200,20,3));save(box(200,20,AMB,(30,50,50,240),(122,96,58,255)),'widget/button_highlighted',ns(200,20,3));save(box(200,20,DIM,(12,24,28,200)),'widget/button_disabled',ns(200,20,3))
save(box(200,20,DIM,(7,20,26,235)),'widget/slider',ns(200,20,3));save(box(200,20,TEAL,(7,20,26,235)),'widget/slider_highlighted',ns(200,20,3))
save(box(8,20,TEAL,(31,122,114,255),(63,181,162,255)),'widget/slider_handle',ns(8,20,2));save(box(8,20,PALE,(240,150,70,255),AMB),'widget/slider_handle_highlighted',ns(8,20,2))
save(box(200,20,TEAL,(5,14,18,255)),'widget/text_field',ns(200,20,1));save(box(200,20,AMB,(5,14,18,255)),'widget/text_field_highlighted',ns(200,20,1))
h=box(182,22,TEAL,(10,32,39,205));d=ImageDraw.Draw(h)
for i in range(1,9):d.line((i*20+1,4,i*20+1,17),(63,140,134,130))
save(h,'hud/hotbar')
s=Image.new('RGBA',(24,23));d=ImageDraw.Draw(s);d.rectangle((1,0,22,22),None,PALE);d.rectangle((0,1,23,21),None,AMB);d.rectangle((1,1,22,21),None,AMB);d.rectangle((2,2,21,20),(255,192,98,40));save(s,'hud/hotbar_selection')
for side,x in(('left',0),('right',7)):
    o=Image.new('RGBA',(29,24));o.paste(box(22,22,TEAL,(10,32,39,205)),(x,1));save(o,'hud/hotbar_offhand_'+side)
save(box(182,5,DIM,(5,14,18,255)),'hud/experience_bar_background')
x=np.zeros((5,182,4),np.uint8);t=np.linspace(0,1,182)[:,None];c=(1-t)*np.array([127,224,198])+t*np.array([255,192,98]);x[...,:3]=c;x[...,3]=255;x[0,:,:3]=c*.3+178;x[4,:,:3]=c*.6;save(Image.fromarray(x),'hud/experience_bar_progress')
# sky cube
N=768;R=np.random.default_rng(5);st=R.normal(size=(900,3));st/=np.linalg.norm(st,axis=1)[:,None];st=st[st[:,1]>-.02];b=R.uniform(.3,1,len(st));W=R.uniform(.0011,.0024,len(st))
v,u=np.mgrid[0:N,0:N];u=(u+.5)/N*2-1;v=(v+.5)/N*2-1;o=np.ones_like(u)
F=[(u,-v,-o),(o,-v,u),(-u,-v,o),(-o,-v,-u),(u,o,v),(u,-o,-v)]
os.makedirs(P+'/assets/minecraft/textures/gui/title/background',exist_ok=True)
L=lambda a,b,t:np.array(a)*(1-t[...,None])+np.array(b)*t[...,None]
for i,f in enumerate(F):
    D=np.stack(f,-1);D/=np.linalg.norm(D,axis=-1)[...,None];e=D[...,1];az=np.arctan2(D[...,0],-D[...,2])
    c=L((40,98,98),(7,20,28),np.clip(e*1.5+.05,0,1)**.6)
    m=np.array([.45,.27,-.85]);m/=np.linalg.norm(m);k=D@m;c+=np.clip((k-.72)/.28,0,1)[...,None]**3*np.array([70,110,95])
    for s,q,w in zip(st,b,W):
        z=D@s
        if z.max()>.999995-w*w:c+=(np.clip(1-(1-np.clip(z,-1,1))*2/(w*w),0,1)*q)[...,None]*np.array([215,245,235])
    disc=np.clip((k-.9905)*900,0,1)[...,None];c=c*(1-disc)+disc*np.array([253,244,215])
    for base,amp,col,p in((.10,.045,(27,74,79),0),(.03,.04,(18,54,62),2),(-.05,.03,(10,34,41),4)):
        H=base+amp*(np.sin(az*3+p)*.6+np.sin(az*7+p*2)*.3+np.abs((az*60/np.pi)%1-.5)*.35)
        t=np.clip((H-e)*260,0,1)[...,None];c=c*(1-t)+t*np.array(col)
    Image.fromarray(np.clip(c,0,255).astype(np.uint8)).save(P+f'/assets/minecraft/textures/gui/title/background/panorama_{i}.png')
