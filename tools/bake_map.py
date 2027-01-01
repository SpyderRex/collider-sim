"""The valley: heights (Terrain Tiles on AWS), the picture (NASA HLS, 10 August 2022), and the real paths of the rings (OpenStreetMap)."""
import json,math,struct,numpy as np; from PIL import Image,ImageFilter; from scipy.ndimage import map_coordinates,gaussian_filter
D='/home/claude/col/data/'; O='/home/claude/collider-sim/app/src/main/assets/'
LA0,LO0=46.275,6.065; S,W,N,E=46.13,5.86,46.42,6.27; KY=111170.; KX=111320*math.cos(math.radians(LA0))*1.0011
xy=lambda la,lo:((lo-LO0)*KX,(la-LA0)*KY)
t=np.asarray(Image.open(D+'terr/terr.png')).astype('f8'); h=t[...,0]*256+t[...,1]+t[...,2]/256-32768; X0,Y0,_,_=map(int,open(D+'terr/o.txt').read().split())
def height(la,lo): n=4096; x=((lo+180)/360*n-X0)*256-.5; y=((1-np.arcsinh(np.tan(np.radians(la)))/np.pi)/2*n-Y0)*256-.5; return map_coordinates(h,[np.atleast_1d(y),np.atleast_1d(x)],order=1,mode='nearest')
G=321; la=np.linspace(N,S,G); lo=np.linspace(W,E,G); LA,LO=np.meshgrid(la,lo,indexing='ij'); Z=height(LA.ravel(),LO.ravel()).reshape(G,G); print('height',Z.min(),Z.max(),'lake',Z[40,300])
x0,y0=xy(S,W); x1,y1=xy(N,E); print('size m',x1-x0,y1-y0)
open(O+'land.bin','wb').write(struct.pack('>iffff',G,x0,y0,x1,y1)+np.round(Z*10).astype('>i2').tobytes())
im=Image.open(D+'terr/sat.png').convert('RGB'); a=np.asarray(im).astype('f4')/255; L=a.mean(-1,keepdims=True); dark=np.clip((.12-L)/.12,0,1); a=a*(1-dark*.0)+dark*np.array([.03,.085,.13]); a=np.clip((a-.02)*1.18,0,1)**.92; Image.fromarray((a*255).astype('u1')).save(O+'valley.jpg',quality=88); im2=Image.fromarray((a*255).astype('u1'))
# the big ring: join the sections end to end
ways=[np.array([xy(q,p) for p,q in e['geojson']['coordinates']]) for e in json.load(open(D+'LHC.json'))]; path=list(ways.pop(0))
while ways:
    d=[(min(np.hypot(*(path[-1]-w[0])),np.hypot(*(path[-1]-w[-1]))),i) for i,w in enumerate(ways)]; g,i=min(d); w=ways.pop(i); w=w if np.hypot(*(path[-1]-w[0]))<np.hypot(*(path[-1]-w[-1])) else w[::-1]
    if g>60: print('gap',g)
    path+=list(w)
P=np.array(path); P=P[np.r_[True,np.hypot(*np.diff(P,axis=0).T)>.5]]; P=np.vstack([P,P[:1]]); s=np.r_[0,np.cumsum(np.hypot(*np.diff(P,axis=0).T))]; print('ring length',s[-1])
def even(P,n):
    s=np.r_[0,np.cumsum(np.hypot(*np.diff(P,axis=0).T))]; from scipy.interpolate import CubicSpline
    k=np.r_[True,np.diff(s)>0]; u=np.linspace(0,s[-1],n,endpoint=False); return np.stack([np.interp(u,s[k],P[k][:,i]) for i in(0,1)],1)
# the true design: eight arcs of 2,804 m bending radius packed into 2,900 m sweeps, and eight straights. Fit it to the mapped path.
from scipy.optimize import least_squares
def design(n=2666,LT=26658.883,LS=528.0+2*89.0):
    LA_=(LT-8*LS)/8; ds=LT/(n*8); c=np.zeros(n*8); u=(np.arange(n*8)+.5)*ds; v=u%(LT/8); c[(v>LS/2)&(v<LT/8-LS/2)]=1/(LA_/(math.pi/4)); th=np.cumsum(c)*ds; p=np.stack([np.cumsum(np.cos(th)),np.cumsum(np.sin(th))],1)*ds; return p-p.mean(0)
Q=design(); E0=even(P,2666); c0=E0.mean(0)
def res(a): c,d=math.cos(a[2]),math.sin(a[2]); q=Q@np.array([[c,d],[-d,c]])+a[:2]; from scipy.spatial import cKDTree; return cKDTree(q).query(E0)[0]
best=min((least_squares(res,[*c0,k*math.pi/4+j*.1]) for k in range(1) for j in range(8)),key=lambda r:r.cost); print('fit to the map: rms',np.sqrt(np.mean(best.fun**2)),'max',np.abs(best.fun).max())
a=best.x; c,d=math.cos(a[2]),math.sin(a[2]); R=Q@np.array([[c,d],[-d,c]])+a[:2]; IP=dict(ATLAS=(46.2355,6.0553),ALICE=(46.2514,6.0207),CMS=(46.3100,6.0766),LHCb=(46.2411,6.0968)); n=len(R)
# the first point of the list is ATLAS, and it runs the way beam 1 does: clockwise seen from above
i0=np.argmin(np.hypot(*(R-np.array(xy(*IP['ATLAS']))).T)); area=np.sum(R[:,0]*np.roll(R[:,1],-1)-R[:,1]*np.roll(R[:,0],-1)); print('turning',area)
# straights are centred on multiples of n/8
i0=int(round(i0/(n/8)))*(n//8)%n; R=np.roll(R,-i0,0); 
if area>0: R=np.roll(R[::-1],1,0)
for k,v in IP.items(): dd=np.hypot(*(R-np.array(xy(*v))).T); print(k,'at point',dd.argmin()/(n/8)+1,'miss m',dd.min())
# its plane: fixed by the known depths of the four caverns, tipped 1.4 percent toward the lake
dep=dict(ATLAS=92,ALICE=56,CMS=92,LHCb=100); A=[];b=[]
for k,v in IP.items(): A.append([*xy(*v),1]); b.append(height(v[0],v[1])[0]-dep[k])
pl,*_=np.linalg.lstsq(np.array(A),np.array(b),rcond=None); print('tilt %',math.hypot(*pl[:2])*100,'toward',math.degrees(math.atan2(-pl[1],-pl[0])),'alt',pl[2],b)
g=pl[:2]/np.hypot(*pl[:2])*.0142; c=np.mean(np.array(b)-np.array(A)[:,:2]@g); z=R@g+c; surf=height(R[:,1]/KY+LA0,R[:,0]/KX+LO0); print('depth min/max',(surf-z).min(),(surf-z).max())
step=n//2048 if n%2048==0 else None; u=np.linspace(0,n,4097)[:-1]; RR=np.stack([np.interp(u,np.arange(n+1),np.r_[q,q[:1]]) for q in(R[:,0],R[:,1],z)],1)
out=[('LHC',RR[::4])]
for nm,f,m,al in(('SPS','Super_n.json',400,None),('PS','Proton_n.json',120,None),('Booster','osm_309914733.json',48,None),('Linac 4','osm_80305783.json',0,None),('Transfer line','osm_317804190.json',0,None)):
    e=json.load(open(D+f)); e=e[0] if isinstance(e,list) else e; co=e['geojson']['coordinates']; co=co[0] if e['geojson']['type']=='Polygon' else co; p=np.array([xy(q,pp) for pp,q in co])
    if nm=='Linac 4': # the long axis of the building
        q=p-p.mean(0); w=np.linalg.svd(q)[2][0]; k=q@w; p=np.stack([p.mean(0)+w*k.min(),p.mean(0)+w*k.max()])
    if m: p=even(np.vstack([p,p[:1]]) if np.hypot(*(p[0]-p[-1]))>1 else p,m)
    sf=height(p[:,1]/KY+LA0,p[:,0]/KX+LO0); zz=sf-(45 if nm=='SPS' else 8) if nm!='Transfer line' else np.linspace(sf[0]-8,sf[-1]-45,len(p)); zz=np.full(len(p),np.median(zz)) if m else zz; L=np.sum(np.hypot(*np.diff(np.vstack([p,p[:1]]) if m else p,axis=0).T)); print(nm,len(p),'length',round(L)); out.append((nm,np.c_[p,zz]))
# the two lines that feed the big ring, drawn straight between the real ends
sps=out[1][1]
for nm,pt in(('TI 2',IP['ALICE']),('TI 8',IP['LHCb'])):
    q=np.array(xy(*pt)); i=np.argmin(np.hypot(*(out[0][1][:,:2]-q).T)); tgt=out[0][1][(i+(-16 if nm=='TI 2' else 16))%1024]; j=np.argmin(np.hypot(*(sps[:,:2]-tgt[:2]).T)); out.append((nm,np.array([sps[j],tgt])))
b=bytearray(struct.pack('>i',len(out)))
for nm,p in out: e=nm.encode(); b+=struct.pack('>b',len(e))+e+struct.pack('>i',len(p))+p.astype('>f4').tobytes()
open(O+'rings.bin','wb').write(b)
open(O+'rail.bin','wb').write(struct.pack('>i',len(RR))+RR.astype('>f4').tobytes())
from PIL import ImageDraw
v=im2.resize((1000,1023)); dr=ImageDraw.Draw(v); f=lambda q:((q[0]-x0)/(x1-x0)*1000,(y1-q[1])/(y1-y0)*1023)
for (nm,p),cc in zip(out,('yellow','cyan','magenta','white','red','lime','orange','orange')): dr.line([f(q) for q in p],fill=cc,width=2)
v.crop((250,300,800,850)).save('/tmp/c.jpg')
