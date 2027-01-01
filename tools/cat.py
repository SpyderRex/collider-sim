import sys,pickle,glob,os; sys.path.insert(0,'/home/claude/col'); import ig,parts,math
A={}
for f in sorted(glob.glob('data/*.ig')+glob.glob('data/*.part')):
    L=[]
    try:
        it=ig.events(f) if f.endswith('.ig') else ((n,ig.parse(u.decode('latin1'))) for n,u in parts.partial(f))
        for n,j in it:
            T={k:[x[0] for x in t] for k,t in j['Types'].items()}; L.append((n,T,j['Collections'],j.get('Associations',{})))
            if len(L)>=60: break
    except Exception as e: print(f,'ERR',repr(e)[:100])
    k=os.path.basename(f).split('.')[0]; A[k]=L; print(k,len(L),flush=True)
pickle.dump(A,open('/home/claude/col/all.pkl','wb'))
