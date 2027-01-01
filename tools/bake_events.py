"""Turns CERN's open data (event-display files and lepton tables) into the small files the game carries."""
import pickle,math,struct,csv,itertools,sys,numpy as np
sys.path.insert(0,'/home/claude/col'); from look import get,p4,mass
A=pickle.load(open('/home/claude/col/all.pkl','rb')); D='/home/claude/col/data/'; O='/home/claude/collider-sim/app/src/main/assets/'
C,TD=pickle.load(open('/home/claude/col/geo.pkl','rb')); chid={k:i for i,k in enumerate(sorted(C))}
four={}
for f in('4mu_2011','4mu_2012','4e_2011','4e_2012','2e2mu_2011','2e2mu_2012'):
    for r in csv.DictReader(open(D+f+'.csv')): four[(int(r['Run']),int(r['Event']))]=([(0 if abs(int(r[f'PID{i}']))==13 else 1,float(r[f'pt{i}']),float(r[f'eta{i}']),float(r[f'phi{i}']),int(r[f'Q{i}'])) for i in range(1,5)],float(r['M']))
gg={(int(r['Run']),int(r['Event'])):([(2,float(r[f'pt{i}']),float(r[f'eta{i}']),float(r[f'phi{i}']),0) for i in(1,2)],float(r['M'])) for r in csv.DictReader(open(D+'diphoton.csv'))}
dphi=lambda a,b:(a-b+math.pi)%(2*math.pi)-math.pi
dr=lambda a,b:math.hypot(a[2]-b[2],dphi(a[3],b[3]))
def key(e): v=get(e,'Event')[0]; return int(v['run']),int(v['event'])
def obj(e,pmu=3,pe=10,pj=30,soft=False):
    mu=[(0,m['pt'],m['eta'],m['phi'],int(m['charge'])) for m in get(e,'GlobalMuons') if m['pt']>pmu]
    el=[(1,m['pt'],m['eta'],m['phi'],int(m['charge'])) for m in get(e,'GsfElectrons') if m['pt']>pe]
    ph=[(2,m['et'],m['eta'],m['phi'],0) for m in get(e,'Photons') if m['et']>25 and m['hadronicOverEm']<.05 and m['sigmaIetaIeta']<(.011 if abs(m['eta'])<1.5 else .03)]
    j=[(3,m['et'],m['eta'],m['phi'],0) for m in (get(e,'PFJets') or get(e,'Jets')) if m['et']>pj]
    return mu,el,ph,j
out=[]; done=set()
def add(kind,e,hero,jets=True):
    k=key(e)
    if k in done: return
    done.add(k); _,_,_,j=obj(e,pj=30 if k[0]>160000 else 20); j=[x for x in j if all(dr(x,h)>.4 for h in hero)] if jets else []; out.append((kind,e,hero,sorted(j,key=lambda x:-x[1])[:8]))
H=lambda L,n:sorted(L,key=lambda x:-x[1])[:n]
for k in('Hto4l_120-130GeV','4lepton'):
    for e in A[k]:
        if key(e) in four: add(0,e,four[key(e)][0])
        else: m,l,_,_=obj(e,3,5); add(0,e,(m+l)[:4]); print('not in table',k,key(e),round(mass([p4(x[1],x[2],x[3]) for x in (m+l)[:4]]),1))
for e in A['diphoton']: add(1,e,gg[key(e)][0])
nz=nzz=0
for e in A['Hto4l_2011A']+A['Hto4l_2012B']:
    if key(e) not in four: continue
    h,m=four[key(e)]
    if 86<m<96 and nz<7: add(2,e,h); nz+=1
    if m>185 and nzz<8 and min(x[1] for x in h)>20: add(3,e,h); nzz+=1
def pair(L): 
    b=[(a,c) for a,c in itertools.combinations(H(L,4),2) if a[4]*c[4]<0]; return list(max(b,key=lambda p:p[0][1]+p[1][1])) if b else None
for e in A['Zmumu_0']: 
    p=pair(obj(e)[0]); m=mass([p4(x[1],x[2],x[3]) for x in p]); 
    if 84<m<98 and sum(x[0]==4 for x in out)<10: add(4,e,p)
for e in A['Zee_0']:
    p=pair(obj(e)[1]); m=mass([p4(x[1],x[2],x[3]) for x in p])
    if 84<m<98 and sum(x[0]==5 for x in out)<9: add(5,e,p)
for e in A['Wenu_0']:
    if (get(e,'PFMETs') or get(e,'METs'))[0]['pt']>28: add(6,e,H(obj(e)[1],1))
for e in A['dimuon-Jpsi_7']:
    L=[(0,m['pt'],m['eta'],m['phi'],int(m['charge'])) for m in get(e,'TrackerMuons')]; p=pair(L)
    if p and 2.9<mass([p4(x[1],x[2],x[3],.1057) for x in p])<3.25: add(7,e,p)
for e in A['MuEG_Run2012C_0']:
    m,l,_,j=obj(e,10,10); m=H(m,1);l=H(l,1)
    if m and l and m[0][4]*l[0][4]<0:
        jj=[x for x in j if all(dr(x,h)>.4 for h in m+l) and abs(x[2])<2.5]; met=(get(e,'PFMETs') or [{'pt':0}])[0]['pt']
        if len(jj)>=2 and met>18: print('top-like',key(e),round(m[0][1]),round(l[0][1]),[round(x[1]) for x in jj],round(met)); add(8,e,m+l)
for e in A['JetHT_Run2012C_0'][:9]+A['MultiJet'][:9]: add(9,e,[])
for e in sorted(A['MET_Run2012C_0'],key=lambda e:-(get(e,'PFMETs') or [{'pt':0}])[0]['pt'])[:3]: add(10,e,[])
for e in A['MinimumBias_Run2012C_0']:
    if len(get(e,'Tracks'))>20 and sum(x[0]==11 for x in out)<9: add(11,e,[],False)
for e in A['NoBPTX_Run2012C_0']:
    if len(e[2].get('MuonChambers_V1',[]))>=7: add(12,e,[],False)
for e in A['DoublePhoton_Run2012C_0']:
    _,l,p,_=obj(e); p=[x for x in p if all(dr(x,y)>.15 for y in l)]
    if len(p)==2 and sum(x[0]==13 for x in out)<4: add(13,e,p)
S=lambda v,k:max(-32767,min(32767,int(round(v*k))))
b=bytearray(struct.pack('>i',len(out))); DET=dict(EBRecHits=0,EERecHits=1,HBRecHits=3,HERecHits=4,HORecHits=5,HFRecHits=6); nt=nh=0
import collections; print(collections.Counter(x[0] for x in out))
for kind,e,hero,jets in out:
    ev=get(e,'Event')[0]; met=(get(e,'PFMETs') or get(e,'METs') or [{'pt':0,'phi':0}])[0]; t=ev['time'][:20].strip().split('.')[0].encode()
    b+=struct.pack('>biqB',kind,int(ev['run']),int(ev['event']),len(t))+t+struct.pack('>ff',met['pt'],met['phi'])
    V=[v['pos'] for v in get(e,'Vertices') if v['isValid'] and not v['isFake']][:60]; b+=struct.pack('>h',len(V)); [b.extend(struct.pack('>hhh',*(S(x,20000) for x in v))) for v in V]
    tk=[x for x in e[2] if x.startswith('Tracks_')]; L=[]
    if tk:
        T=[dict(zip(e[1][tk[0]],r)) for r in e[2][tk[0]]]; X=e[2].get('Extras_V1',[])
        for a in e[3].get('TrackExtras_V1',[]):
            t=T[a[0][1]]; x=X[a[1][1]]; 
            if t['pt']>.35: L.append((t,x[2]))
    L.sort(key=lambda q:-q[0]['pt']); L=L[:260]; b+=struct.pack('>h',len(L)); nt+=len(L)
    for t,x in L: b+=struct.pack('>fhhbhhhhh',t['pt'],S(t['eta'],5000),S(t['phi'],10000),int(t['charge']),*(S(c,20000) for c in t['pos']),S(math.hypot(x[0],x[1]),10000),S(x[2],5000))
    Q=[]
    for n,d in DET.items():
        for h in get(e,n):
            if h['energy']>(.45 if d<2 else 1.2 if d!=6 else 6): Q.append((h['energy'],d,np.mean([h[f'front_{i}'] for i in(1,2,3,4)],0)))
    Q.sort(key=lambda q:-q[0]); Q=Q[:900]; b+=struct.pack('>h',len(Q)); nh+=len(Q)
    for en,d,p in Q: b+=struct.pack('>bfhhh',d,en,*(S(c,2500) for c in p))
    P=[(x,1) for x in hero]+[(x,0) for x in jets]
    if kind==12: P=[((0,m['pt'],m['eta'],m['phi'],int(m['charge'])),2+i) for i,m in enumerate(get(e,'StandaloneMuons')[:2])]
    b+=struct.pack('>b',len(P))
    for x,h in P:
        pos=V[0] if V else (0,0,0)
        if kind==12: pos=get(e,'StandaloneMuons')[h-2]['pos']
        elif x[0]<2 or x[0]==2:
            M=get(e,'GlobalMuons' if x[0]==0 else 'GsfElectrons' if x[0]==1 else 'Photons') or get(e,'TrackerMuons'); c=[(math.hypot(m['eta']-x[2],dphi(m['phi'],x[3])),i) for i,m in enumerate(M)]
            if c and min(c)[0]<.05: m=M[min(c)[1]]; pos=m.get('rp') or m.get('pos') or pos
        b+=struct.pack('>bbfffbfff',x[0],h,x[1],x[2],x[3],x[4],*pos)
    ch=[chid[r[0]] for r in e[2].get('MuonChambers_V1',[]) if r[0] in chid]; b+=struct.pack('>h',len(ch))+b''.join(struct.pack('>h',c) for c in ch)
open(O+'events.bin','wb').write(b); print('events',len(out),'bytes',len(b),'tracks',nt,'hits',nh)
# the true shapes of the chambers and tracker modules
g=bytearray(struct.pack('>i',len(C)))
for k in sorted(C):
    for p in C[k]: g+=struct.pack('>hhh',*(S(c,2500) for c in p))
g+=struct.pack('>i',len(TD))
for k in sorted(TD):
    for p in TD[k][:4]: g+=struct.pack('>hhh',*(S(c,10000) for c in p))
open(O+'modules.bin','wb').write(g)
# the mass tables
R=[r for r in csv.DictReader(open(D+'MuRun2010B.csv')) if int(r['Q1'])*int(r['Q2'])<0]; m=np.array([float(r['M']) for r in R]); u=np.clip(np.round(np.log10(np.clip(m,.2,400)/.2)*19000),0,65535).astype('>u2')
ze=[]
for r in csv.DictReader(open(D+'Zee.csv')):
    if int(r['Q1'])*int(r['Q2'])<0: ze.append(mass([p4(float(r[f'pt{i}']),float(r[f'eta{i}']),float(r[f'phi{i}'])) for i in(1,2)]))
ze=np.clip(np.round(np.array(ze)*100),0,65535).astype('>u2'); f=sorted((k[0],k[1],v[1],sum(x[0]==0 for x in v[0])) for k,v in four.items())
open(O+'mass.bin','wb').write(struct.pack('>i',len(u))+u.tobytes()+struct.pack('>i',len(ze))+ze.tobytes()+struct.pack('>i',len(f))+b''.join(struct.pack('>ifb',a,c,d) for a,_,c,d in f))
h,x=np.histogram(m,bins=np.arange(2.5,4,.05)); print('J/psi peak',x[h.argmax()]+.025,h.max()); h,x=np.histogram(m,bins=np.arange(8.5,11.5,.06)); print(h); h,x=np.histogram(m,bins=np.arange(60,120,1)); print('Z',x[h.argmax()],h.max()); h,x=np.histogram(ze/100.,bins=np.arange(60,120,1)); print('Zee',len(ze),x[h.argmax()],h.max())
