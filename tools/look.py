import pickle,math
A=pickle.load(open('all.pkl','rb'))
def get(e,base):
    n,T,C,S=e; L=[k for k in C if k.split('_V')[0]==base]
    for k in sorted(L,reverse=True):
        return [dict(zip(T[k],r)) for r in C[k]]
    return []
def p4(pt,eta,phi,m=0): px,py,pz=pt*math.cos(phi),pt*math.sin(phi),pt*math.sinh(eta); return (math.sqrt(px*px+py*py+pz*pz+m*m),px,py,pz)
def mass(v): s=[sum(c) for c in zip(*v)]; return math.sqrt(max(0,s[0]**2-s[1]**2-s[2]**2-s[3]**2))
if __name__=='__main__':
    for k,L in A.items():
        print('##',k,sorted(x for x in L[0][2] if 'Trig' not in x and L[0][2][x]))
        for e in L[:60]:
            mu=[m for m in get(e,'GlobalMuons') if m['pt']>3]; el=[m for m in get(e,'GsfElectrons') if m['pt']>5]; ph=[m for m in get(e,'Photons') if m['et']>20]; j=[m for m in get(e,'PFJets') or get(e,'Jets') if m['et']>30]; met=get(e,'PFMETs') or get(e,'METs') or [{'pt':0}]; tr=get(e,'Tracks')
            lp=[p4(m['pt'],m['eta'],m['phi'],.1057) for m in mu]+[p4(m['pt'],m['eta'],m['phi']) for m in el]
            print(' ',e[0].split('/',1)[1][4:],get(e,'Event')[0]['time'][:20],'mu',[f"{m['pt']:.0f}{'+' if m['charge']>0 else '-'}" for m in mu],'e',[f"{m['pt']:.0f}{'+' if m['charge']>0 else '-'}" for m in el],'g',[f"{m['et']:.0f}" for m in ph],'j',len(j),round(max([x['et'] for x in j] or [0])),'met',round(met[0]['pt']),'trk',len(tr),'vtx',len(get(e,'Vertices')),'m(l)',round(mass(lp),1) if len(lp)>1 else '','m(gg)',round(mass([p4(m['et'],m['eta'],m['phi']) for m in ph[:2]]),1) if len(ph)>1 else '')
