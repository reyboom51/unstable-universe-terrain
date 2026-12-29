# In-game night sky, 6 faces in one 3x2 sheet: north east south / west up down (x right, y up, -z north).
import numpy as np,sys
from scipy.ndimage import map_coordinates
from PIL import Image
N=1024;R=np.random.default_rng(9)
v,u=np.mgrid[0:N,0:N];u=(u+.5)/N*2-1;v=(v+.5)/N*2-1;o=np.ones_like(u)
F=[(u,-v,-o),(o,-v,u),(-u,-v,o),(-o,-v,-u),(u,o,-v),(u,-o,v)]
G=[R.random((33,33,33)) for _ in range(5)]
def fbm(D,s):
    t=0;a=.5
    for i,g in enumerate(G):
        g=np.pad(g[:32,:32,:32],((0,1),)*3,mode='wrap');p=(D*s*2**i+7.3*i)%32;t=t+a*map_coordinates(g,[p[...,0],p[...,1],p[...,2]],order=1);a*=.5
    return t
S=R.normal(size=(2600,3));S/=np.linalg.norm(S,axis=1)[:,None]
C=np.array([[235,230,250],[255,214,222],[205,214,255]])[R.integers(0,3,2600)]
sheet=Image.new('RGB',(N*3,N*2))
mix=lambda c,k,t:c*(1-t[...,None])+np.array(k)*t[...,None]
m=np.array([.62,.52,-.59]);m/=np.linalg.norm(m)
for i,f in enumerate(F):
    D=np.stack(f,-1).astype(float);D/=np.linalg.norm(D,axis=-1)[...,None];e=D[...,1]
    c=mix(np.zeros(e.shape+(3,))+[46,24,44],[9,7,16],np.clip(e*1.7+.12,0,1)**.55)
    warp=fbm(D,2.1);n=fbm(D+warp[...,None]*.55,3.2);band=np.exp(-((D@np.array([.45,.55,.70])/.42)**2))
    c+=(np.clip((n-.44)*4.2,0,1)*band)[...,None]*np.array([92,30,62]);n2=fbm(D+[3,1,2]+warp[...,None]*.6,4.1)
    c+=(np.clip((n2-.47)*4,0,1)*band)[...,None]*np.array([44,38,92]);c+=(np.where(e>0,np.exp(-(e/.12)**2),1))[...,None]*np.array([40,8,16])
    k=D@m;c+=(np.clip((k-.8)/.2,0,1)**3)[...,None]*np.array([66,56,82])
    P=np.zeros(e.shape+(3,))
    a=np.array([f[0][0,0],f[1][0,0],f[2][0,0]]);X=np.array([f[q][0,-1]-f[q][0,0] for q in range(3)]);Y=np.array([f[q][-1,0]-f[q][0,0] for q in range(3)])
    nrm=np.array([f[q][N//2,N//2] for q in range(3)]).round()
    for s,col,z in zip(S,C,R.random(len(S))):
        d=s@nrm
        if d<.5 or s@m>.985:continue
        p=s/d-a;px=p@X/(X@X)*(N-1);py=p@Y/(Y@Y)*(N-1)
        if not(4<px<N-5 and 4<py<N-5):continue
        w=.75+2.0*z**9;x0,y0=int(px)-4,int(py)-4;yy,xx=np.mgrid[y0:y0+9,x0:x0+9];q=np.exp(-((xx-px)**2+(yy-py)**2)/w**2)
        P[y0:y0+9,x0:x0+9]+=q[...,None]*col*(.35+.75*z)*np.clip(s[1]*4+.6,0,1)
    c+=P
    disc=np.clip((k-.9945)*1500,0,1);cr=fbm(D,30);c=mix(c,[240,232,236],disc)-(disc*np.clip((cr-.48)*5,0,1))[...,None]*np.array([46,46,40])
    cl=fbm(D*np.array([1,3.4,1])+[9,2,4],3.0);t=np.clip((cl-.5)*4.5,0,1)*np.clip(1-np.abs(e-.2)/.3,0,1);c=mix(c,[24,17,31],t*.8)+((t*(1-t))*np.clip((k-.5)*2,0,1))[...,None]*np.array([150,130,160])
    c=mix(c,[84,31,58],np.clip(1-(e+.02)/.07,0,1)*.85);c=mix(c,[24,11,22],np.clip((-e-.12)*3,0,1));c+=R.uniform(-.7,.7,e.shape)[...,None]
    sheet.paste(Image.fromarray(np.clip(c,0,255).astype(np.uint8)),(i%3*N,i//3*N))
sheet.save(sys.argv[1])
