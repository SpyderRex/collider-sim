"""The hum of the machine and the sound of a collision, made from scratch."""
import numpy as np,subprocess
R=32000; O='/home/claude/collider-sim/app/src/main/res/raw/'; rng=np.random.default_rng(3)
def save(x,n,q=3):
    x=x/np.abs(x).max()*.8; open('/tmp/s.raw','wb').write((x*32767).astype('<i2').tobytes()); subprocess.run(['ffmpeg','-y','-loglevel','error','-f','s16le','-ar',str(R),'-ac',str(x.shape[1] if x.ndim>1 else 1),'-i','/tmp/s.raw','-c:a','libvorbis','-q:a',str(q),O+n+'.ogg'],check=True)
L=48; N=R*L; t=np.arange(N)/R; f=lambda h:round(h*L)/L; w=lambda h,p=0:np.sin(2*np.pi*f(h)*t+p); S=np.zeros((N,2)) # every tone fits the loop a whole number of times
for c,(a,hs) in enumerate((((.0),(55,82.5,110,164.8)),((.25),(49,73.4,98,146.8)),((.5),(41.2,82.4,123.5,164.8)),((.75),(49,73.4,110,146.8)))):
    e=np.clip(1.35-np.abs(((t/L-a+.5)%1)-.5)*8,0,1)**1.3
    for i,h in enumerate(hs):
        for s in(0,1): S[:,s]+=e*(w(h*(1+.0022*(s*2-1)),i)+.35*w(h*2.001,i*2+s))*(.5,.3,.22,.14)[i]*(1+.25*w(1/8+i/24,s))
z=rng.normal(size=N); F=np.fft.rfft(z); fr=np.fft.rfftfreq(N,1/R); n=np.fft.irfft(F*np.exp(-((fr-240)/130)**2)+F*.25*np.exp(-((fr-900)/260)**2)); n/=n.std(); p=(.5+.5*w(.75))**3; S+=(n*(.02+.03*p))[:,None]
for s in(0,1):
    for k,h in enumerate((659.3,587.3,440,493.9,329.6)): at=(k*9.6+3.1+s*.02); u=(t-at)%L; S[:,s]+=.055*np.exp(-u*.75)*np.sin(2*np.pi*h*u)*(1-np.exp(-u*40))
save(S,'hum',3)
t=np.arange(int(R*1.7))/R; x=np.exp(-t*5)*np.sin(2*np.pi*(62*t+26*(1-np.exp(-t*16))/16*6))*1.1+np.exp(-t*34)*rng.normal(size=len(t))*.35
for i in range(16): h=rng.uniform(700,3600); a=rng.uniform(0,.22); u=np.clip(t-a,0,None); x+=.06*np.exp(-u*rng.uniform(5,12))*np.sin(2*np.pi*h*u)*(t>a)
save(x*np.minimum(1,(1.7-t)*6),'hit',4); x=np.exp(-t*3)*np.sin(2*np.pi*(46*t+20*(1-np.exp(-t*7))/7*3))+.2*np.exp(-t*9)*np.convolve(rng.normal(size=len(t)),np.ones(30)/30,'same')*6; save(x*np.minimum(1,(1.7-t)*6),'low',4)
