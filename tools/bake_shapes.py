"""Builds CMS and the LHC tunnel from their published dimensions. Meters, z along the beam, y up."""
import numpy as np,struct,os,math
O='/home/claude/collider-sim/app/src/main/assets/mesh/'; os.makedirs(O,exist_ok=True)
RED=(.60,.085,.07);RED2=(.48,.06,.055);IRON=(.44,.45,.47);SIL=(.72,.74,.77);DK=(.16,.17,.19);BRASS=(.66,.50,.24);BRASS2=(.55,.41,.19);ICE=(.62,.82,.84);ICE2=(.50,.72,.78);COP=(.72,.42,.25);BLUE=(.06,.22,.55);BLUE2=(.05,.17,.45);CONC=(.56,.55,.52);CONC2=(.47,.46,.44);YEL=(.80,.62,.12);WHITE=(.86,.87,.88);ORA=(.85,.42,.10);GRN=(.25,.42,.33)
class M:
    def __init__(s): s.P=[];s.N=[];s.C=[]
    def tri(s,a,b,c,col,n=None):
        a,b,c=(np.asarray(v,float) for v in(a,b,c)); m=np.cross(b-a,c-a); l=np.linalg.norm(m)
        if l<1e-12: return
        m=m/l; s.P+=[a,b,c]; s.N+=list(n) if n is not None else [m]*3; s.C+=[col]*3
    def quad(s,a,b,c,d,col,n=None): s.tri(a,b,c,col,None if n is None else (n[0],n[1],n[2])); s.tri(a,c,d,col,None if n is None else (n[0],n[2],n[3]))
    def box(s,lo,hi,col,skip=()):
        lo,hi=np.array(lo,float),np.array(hi,float)
        for ax in range(3):
            u,v=(ax+1)%3,(ax+2)%3
            for sg in(0,1):
                if (ax,sg) in skip: continue
                q=[]
                for x,y in((0,0),(1,0),(1,1),(0,1)): p=np.zeros(3); p[ax]=(lo,hi)[sg][ax]; p[u]=(lo,hi)[x][u]; p[v]=(lo,hi)[y][v]; q.append(p)
                s.quad(*(q if sg else q[::-1]),col)
    def ring(s,r0,r1,z0,z1,a0,a1,col,seg=None,caps=True,inner=True,ends=True):
        """A piece of a thick pipe from angle a0 to a1 (degrees), smooth."""
        n=seg or max(1,int(round((a1-a0)/6))); t=np.radians(np.linspace(a0,a1,n+1)); full=abs(a1-a0)>=359.9
        c=lambda r,a,z:(r*math.cos(a),r*math.sin(a),z); N=lambda a,g=1:np.array((g*math.cos(a),g*math.sin(a),0.))
        for a,b in zip(t,t[1:]):
            s.quad(c(r1,a,z0),c(r1,b,z0),c(r1,b,z1),c(r1,a,z1),col,(N(a),N(b),N(b),N(a)))
            if inner and r0>0: s.quad(c(r0,b,z0),c(r0,a,z0),c(r0,a,z1),c(r0,b,z1),col,(N(b,-1),N(a,-1),N(a,-1),N(b,-1)))
            if ends: s.quad(c(r0,a,z1),c(r1,a,z1),c(r1,b,z1),c(r0,b,z1),col); s.quad(c(r0,b,z0),c(r1,b,z0),c(r1,a,z0),c(r0,a,z0),col)
        if caps and not full:
            a=t[0]; s.quad(c(r0,a,z0),c(r1,a,z0),c(r1,a,z1),c(r0,a,z1),col); a=t[-1]; s.quad(c(r0,a,z1),c(r1,a,z1),c(r1,a,z0),c(r0,a,z0),col)
    def slab(s,a0,a1,z0,z1,k,col,w=1.,t0=-15,t1=15,n=12):
        """One flat side of a twelve-sided ring: apothem a0 to a1, side number k."""
        m=math.radians(360/n*k); u=np.array((math.cos(m),math.sin(m),0)); v=np.array((-math.sin(m),math.cos(m),0)); p=lambda a,t,z:u*a+v*a*math.tan(math.radians(t))*w+np.array((0,0,z))
        A,B,C,D=[lambda z,a=a,t=t:p(a,t,z) for a,t in((a0,t0),(a1,t0),(a1,t1),(a0,t1))]
        s.quad(A(z1),B(z1),C(z1),D(z1),col); s.quad(D(z0),C(z0),B(z0),A(z0),col); s.quad(B(z0),C(z0),C(z1),B(z1),col); s.quad(D(z0),A(z0),A(z1),D(z1),col); s.quad(A(z0),B(z0),B(z1),A(z1),col); s.quad(C(z0),D(z0),D(z1),C(z1),col)
    def cyl(s,a,b,r0,r1,col,n=14,cap=True):
        a,b=np.array(a,float),np.array(b,float); d=(b-a)/np.linalg.norm(b-a); u=np.cross(d,[0,0,1] if abs(d[2])<.9 else [1,0,0]); u/=np.linalg.norm(u); v=np.cross(d,u); R=[math.cos(x)*u+math.sin(x)*v for x in np.linspace(0,2*np.pi,n+1)]
        for i in range(n):
            s.quad(a+r0*R[i],a+r0*R[i+1],b+r1*R[i+1],b+r1*R[i],col,(R[i],R[i+1],R[i+1],R[i]))
            if cap: s.tri(a,a+r0*R[i+1],a+r0*R[i],col); s.tri(b,b+r1*R[i],b+r1*R[i+1],col)
    def save(s,name):
        P,N,C=np.array(s.P),np.array(s.N),np.clip(np.array(s.C),0,1); sc=np.abs(P).max(); q=np.concatenate([np.round(P/sc*32000),np.round(N*127),np.round(C*255)],1).astype('i8'); u,ix,inv=np.unique(q,axis=0,return_index=True,return_inverse=True); inv=inv.ravel(); nv=len(u); big=nv>65535
        v=np.zeros(nv,dtype=[('p','<i2',3),('w','<i2'),('n','i1',3),('k','i1'),('c','u1',4)]); v['p']=u[:,:3]; v['n']=u[:,3:6]; v['c'][:,:3]=u[:,6:]; v['c'][:,3]=255
        open(O+name+'.msh','wb').write(b'MSH1'+struct.pack('<iiif',nv,len(inv),int(big),sc*32767/32000)+v.tobytes()+inv.astype('<u4' if big else '<u2').tobytes()); print(name,nv,len(inv)//3,round(sc,2))
# ---- CMS. Everything is made twice: the body, and the quarter that lifts off (from -15 to 75 degrees).
BODY=(75,345); LID=(-15,75); inlid=lambda k:k%12 in(0,1,2)
def both(f,name):
    for nm,ang,lid in((name,BODY,False),(name+'_lid',LID,True)): m=M(); f(m,ang,lid); m.save(nm)
def pipe(m): 
    m.cyl((0,0,-2),(0,0,2),.029,.029,SIL,16,False)
    for g in(1,-1): m.cyl((0,0,g*2),(0,0,g*10.9),.030,.11,SIL,16,False); m.cyl((0,0,g*10.9),(0,0,g*26.4),.06,.06,SIL,16,False); m.cyl((0,0,g*13.2),(0,0,g*26.4),.9,.9,CONC2,24)
m=M(); pipe(m); m.save('cms_pipe')
def tracker(m,a,lid): # thin support shells behind the real silicon
    for r in(1.14,): m.ring(r,r+.025,-2.8,2.8,*a,(.30,.32,.35))
    m.ring(.215,.222,-.7,.7,*a,(.26,.27,.30)); m.ring(.56,.566,-1.1,1.1,*a,(.26,.27,.30))
both(tracker,'cms_tracker')
def ecal(m,a,lid):
    w=10
    for i in range(int(a[0]//w),int(math.ceil(a[1]/w))+1):
        x0,x1=max(a[0],i*w-5+.25),min(a[1],i*w+5-.25)
        if x1-x0<.3: continue
        for g in(1,-1):
            for j,(z0,z1) in enumerate(((.01,.66),(.68,1.16),(1.18,1.84),(1.86,2.9))): m.ring(1.29+.02*j,1.52+.05*j,min(g*z0,g*z1),max(g*z0,g*z1),x0,x1,ICE if (i+j)%2 else ICE2,2)
    for g in(1,-1):
        for i in range(9):
            r0,r1=.32+i*.154,.32+(i+1)*.154-.008; m.ring(r0,r1,*sorted((g*3.17,g*3.42)),*a,ICE if i%2 else ICE2)
        m.ring(.45,1.23,*sorted((g*2.98,g*3.12)),*a,(.45,.47,.50))
both(ecal,'cms_ecal')
def hcal(m,a,lid):
    for i in range(18):
        x0,x1=i*20-10+.2,i*20+10-.2
        for of in(0,-360,360):
            p0,p1=max(a[0],x0+of),min(a[1],x1+of)
            if p1-p0<.5: continue
            for g in(1,-1):
                for j in range(4): r0=1.78+j*.29; m.ring(r0,r0+.27,*sorted((g*.01,g*(3.3+.27*j+.1))),p0,p1,BRASS if (i+j)%2 else BRASS2,3)
    for g in(1,-1):
        for j in range(6): z=3.95+j*.29; m.ring(.42+.02*j,min(2.62,1.75+.25*j+.3),*sorted((g*z,g*(z+.255))),*a,BRASS if j%2 else BRASS2)
both(hcal,'cms_hcal')
def coil(m,a,lid):
    m.ring(3.0,3.06,-6.45,6.45,*a,SIL); m.ring(3.72,3.8,-6.45,6.45,*a,SIL); m.ring(3.12,3.43,-6.25,6.25,*a,COP)
    for z in(-6.45,6.38): m.ring(3.06,3.72,z,z+.07,*a,SIL)
both(coil,'cms_coil')
for w in range(5):
    def yoke(m,a,lid,w=w):
        z=(w-2)*2.68; z0,z1=z-1.268,z+1.268
        for k in range(12):
            if inlid(k)!=lid: continue
            for j,(r0,r1) in enumerate(((4.61,4.905),(5.28,5.91),(6.37,7.0))): m.slab(r0,r1,z0,z1,k,RED if k%2 else RED2)
            for r0,r1 in((4.905,5.28),(5.91,6.37)):
                for t in(-15,13.6): m.slab(r0,r1,z0,z1,k,RED2,1,t,t+1.4)
            # the plates that hang over the outermost chambers
            for t in(-15,13.6): m.slab(7.0,7.35,z0,z1,k,RED,1,t,t+1.4)
        if w==2 and not lid: pass
        if not lid: # feet
            for x in(-3.6,2.6): m.box((x,-8.55,z0+.3),(x+1.,-6.6,z1-.3),GRN)
    both(yoke,f'cms_wheel{w}')
# the endcaps: three iron disks a side, and the steel nose
for g,s in((1,'p'),(-1,'m')):
    for n,(z0,z1,r0,r1) in enumerate(((7.22,7.80,1.05,6.95),(8.47,9.07,1.25,6.95),(9.60,9.88,1.45,6.95))):
        def disk(m,a,lid):
            for k in range(12):
                if inlid(k)!=lid: continue
                zz=sorted((g*z0,g*z1)); m.slab(r0,2.72,*zz,k,IRON if n else RED2); m.slab(2.72,r1,*zz,k,RED if k%2 else RED2)
            if n==0: m.ring(.98 if False else .55,2.63,*sorted((g*5.72,g*5.95)),*a,IRON)
            if not lid: 
                for x in(-3.2,2.4): m.box((x,-8.55,min(g*z0,g*z1)-.1),(x+.8,-6.6,max(g*z0,g*z1)+.1),GRN)
        both(disk,f'cms_disk{n}{s}')
    def hf(m,a,lid):
        for k in range(18):
            x0,x1=k*20-15+.3,k*20+5-.3
            if (x0<75)!=lid and not(lid and x0>=345): 
                if x0<75 or lid: continue
            if lid and x0>75: continue
            m.ring(.13,1.30,*sorted((g*11.15,g*12.8)),x0,x1,IRON if k%2 else (.38,.39,.41),4)
        if not lid: m.box((-1.5,-8.55,min(g*11.2,g*12.9)),(1.5,-1.5,max(g*11.2,g*12.9)),YEL)
    both(hf,f'cms_hf{s}')
# the hall, 53 m long, 26.5 m wide, 24 m high
m=M(); X,Y0,Y1,Z=13.25,-8.6,15.4,26.5
def wall(m,a,b,c,d,col,nu,nv):
    a,b,c,d=(np.array(v,float) for v in(a,b,c,d))
    for i in range(nu):
        for j in range(nv):
            p=lambda u,v:(a*(1-u)+b*u)*(1-v)+(d*(1-u)+c*u)*v; u0,u1,v0,v1=i/nu,(i+1)/nu,j/nv,(j+1)/nv; k=.985+.02*((i*7+j*3)%5)/4; m.quad(p(u0,v0),p(u1,v0),p(u1,v1),p(u0,v1),tuple(x*k for x in col))
wall(m,(-X,Y0,Z),(X,Y0,Z),(X,Y0,-Z),(-X,Y0,-Z),(.36,.38,.36),6,12); wall(m,(-X,Y0,-Z),(-X,Y1,-Z),(-X,Y1,Z),(-X,Y0,Z),CONC,5,11); wall(m,(X,Y0,Z),(X,Y1,Z),(X,Y1,-Z),(X,Y0,-Z),CONC,5,11); wall(m,(-X,Y0,-Z),(X,Y0,-Z),(X,Y1,-Z),(-X,Y1,-Z),CONC2,6,5); wall(m,(X,Y0,Z),(-X,Y0,Z),(-X,Y1,Z),(X,Y1,Z),CONC2,6,5); wall(m,(-X,Y1,-Z),(X,Y1,-Z),(X,Y1,Z),(-X,Y1,Z),CONC2,6,11)
for z in range(-22,23,6):
    for sx in(-1,1): m.box((sx*7-.9,Y1-.35,z-.25),(sx*7+.9,Y1-.2,z+.25),(1,1,1))
m.save('hall')
for sx,nm in((-1,'walk_l'),(1,'walk_r')):
    m=M()
    for lv in(-5.2,-1.8,1.6,5.0): # walkways
        x0,x1=sorted((sx*8.9,sx*12.9)); m.box((x0,lv-.12,-15),(x1,lv,15),(.33,.35,.38)); e=sx*8.95
        for h in(.55,1.1): m.cyl((e,lv+h,-15),(e,lv+h,15),.025,.025,YEL,5,False)
        for z in range(-15,16,3): m.cyl((e,lv,z),(e,lv+1.1,z),.025,.025,YEL,5,False)
    for z in(-15,-7.5,0,7.5,15): x=sx*12.9; m.cyl((x-sx*.15,Y0,z),(x-sx*.15,6.1,z),.12,.12,(.3,.32,.35),8,False)

    m.save(nm)

def person(m,x,y,z,c=(.95,.55,.08)):
    for s in(-.1,.1): m.cyl((x+s,y,z),(x+s*.8,y+.85,z),.07,.09,(.12,.15,.25),8)
    m.cyl((x,y+.82,z),(x,y+1.42,z),.15,.2,c,10); m.cyl((x,y+1.42,z),(x,y+1.5,z),.2,.07,c,10)
    for s in(-1,1): m.cyl((x+s*.24,y+1.4,z),(x+s*.27,y+.82,z+.04),.055,.05,c,7)
    for i in range(6): t0,t1=math.pi*i/6,math.pi*(i+1)/6; m.cyl((x,y+1.62-.115*math.cos(t0),z),(x,y+1.62-.115*math.cos(t1),z),max(.002,.1*math.sin(t0)),max(.002,.1*math.sin(t1)),(.78,.58,.46) if i<4 else (.95,.95,.95),10,False)
m=M(); person(m,0,0,0); m.save('person')
# ---- the tunnel: 3.8 m wide, beams 95 cm over the floor. x points away from the middle of the ring.
L=15.66; FL=-1.25; BX=.42; BY=FL+.95
m=M(); R=1.9; t=np.linspace(0,2*np.pi,41)
for a,b in zip(t,t[1:]):
    p=lambda a,z:(R*math.cos(a),max(FL-.02,R*math.sin(a)),z); n=lambda a:np.array((-math.cos(a),-math.sin(a),0.))
    for i in range(6): z0,z1=L*i/6,L*(i+1)/6; k=1-.06*(i%2); m.quad(p(b,z0),p(a,z0),p(a,z1),p(b,z1),tuple(x*k for x in CONC),(n(b),n(a),n(a),n(b)))
m.quad((-1.45,FL,L),(1.45,FL,L),(1.45,FL,0),(-1.45,FL,0),(.40,.40,.39)); m.box((-.62,FL,0),(-.58,FL+.004,L),YEL)
for y in(.55,.75,.95): m.box((1.42-.25*(y-.55)*2,y,0),(1.72-.45*(y-.55),y+.03,L),(.55,.56,.58)); [m.cyl((1.48-.2*(y-.55)*2+.06*i,y+.06,0),(1.48-.2*(y-.55)*2+.06*i,y+.06,L),.025,.025,c,6,False) for i,c in enumerate((DK,(.55,.12,.08),DK))]
m.box((-.25,1.62,0),(-.15,1.72,L),(.30,.31,.33)); m.box((-.95,1.45,L*.35),(-.75,1.53,L*.35+1.3),(1,1,1)); m.box((-1.0,1.53,L*.33),(-.7,1.58,L*.35+1.45),(.4,.4,.4)); m.save('tube')
def qrl(m,l):
    m.cyl((1.18,BY+.12,0),(1.18,BY+.12,l),.325,.325,SIL,20,False)
    for z in(l*.25,l*.75): m.cyl((1.18,BY+.12,z-.05),(1.18,BY+.12,z+.05),.345,.345,(.5,.52,.55),20); m.box((1.08,FL,z-.06),(1.28,BY-.2,z+.06),DK)
def dip(name,l,col,c2):
    m=M(); qrl(m,l); m.cyl((BX,BY,.55),(BX,BY,l-.55),.457,.457,col,28)
    for z in(0,l-.55): m.cyl((BX,BY,z),(BX,BY,z+.55),.40,.40,SIL,26); [m.cyl((BX,BY,z+.08+.13*i),(BX,BY,z+.14+.13*i),.435,.435,(.60,.62,.65),26) for i in range(4)]
    for f in((.5,) if l<9 else (.17,.5,.83)): z=l*f; m.cyl((BX,BY,z-.12),(BX,BY,z+.12),.475,.475,c2,28); m.box((BX-.34,FL,z-.16),(BX-.2,BY-.3,z+.16),DK); m.box((BX+.2,FL,z-.16),(BX+.34,BY-.3,z+.16),DK)
    m.box((BX-.30,FL+.02,.8),(BX+.30,FL+.08,l-.8),DK); m.save(name)
dip('dipole',L,BLUE,BLUE2); dip('quad',6.47,WHITE,ORA)
m=M(); qrl(m,L) # the warm straight: two bare pipes on stands
for s in(-.097,.097): m.cyl((BX+s,BY,0),(BX+s,BY,L),.04,.04,SIL,12,False)
for z in(2.6,7.8,13.): m.box((BX-.18,FL,z-.06),(BX+.18,BY-.1,z+.06),(.35,.36,.4)); m.cyl((BX-.097,BY,z-.25),(BX-.097,BY,z+.25),.09,.09,COP,12); m.cyl((BX+.097,BY,z-.25),(BX+.097,BY,z+.25),.09,.09,COP,12)
m.save('warm')
# the slice of a magnet, for looking inside one
m=M(); l=2.2; A=(-90,180)
m.ring(.445,.457,0,l,*A,BLUE,40); m.ring(.27,.285,0,l-.15,*A,SIL,36); m.ring(.095+.0,.262,0,l-.25,*A,(.17,.18,.21),36)
for s in(-.097,.097):
    for r0,r1,c in((.028,.044,COP),(.045,.062,(.80,.50,.30)),(.063,.1,(.62,.63,.60))): m2=M(); m2.ring(r0,r1,0,l-.0+(.0 if r0>.05 else .12),0,360,c,24); m.P+=[p+np.array((s,0,0)) for p in m2.P]; m.N+=m2.N; m.C+=m2.C
m.save('slice')
