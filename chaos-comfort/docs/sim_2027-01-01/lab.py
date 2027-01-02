# 🧪 measuring kit: runs the real Android compressor (bench) and measures what comes out
import numpy as np, subprocess, sys, os, hashlib
from scipy.signal import lfilter
SR=48000
def db(a): return 20*np.log10(max(a,1e-9))
def load(n): return np.fromfile(n,dtype=np.float32).reshape(-1,2)
def rms(x): return db(np.sqrt((x.astype(float)**2).mean()))
def kw(x):   # ITU-R BS.1770 weighting at 48 kHz
    y=lfilter([1.53512485958697,-2.69169618940638,1.19839281085285],[1,-1.69065929318241,0.73248077421585],x,axis=0)
    return lfilter([1,-2,1],[1,-1.99004745483398,0.99007225036621],y,axis=0)
def blocks(x,win=.4,hop=.1):
    p=(kw(x.astype(float))**2).sum(1); c=np.concatenate([[0],np.cumsum(p)]); w=int(win*SR);h=int(hop*SR)
    i=np.arange(0,len(p)-w,h); return (c[i+w]-c[i])/w
def lufs(x):
    b=blocks(x); l=-.691+10*np.log10(b+1e-12); b=b[l>-70]; g=-.691+10*np.log10(b.mean())-10
    return -.691+10*np.log10(b[-.691+10*np.log10(b)>g].mean())
def clip(x): return int((np.abs(x)>1.0).sum())
def run(x,sch):
    if isinstance(sch,dict): sch=[(0,sch)]
    k=str(os.getpid()); x.astype(np.float32).tofile('/tmp/ccbench/i'+k)
    t='\n'.join(f"{t} {s['thr']} {s['rb']} {s['r']} {s['mk']} {s['ceil']} {s.get('att',50)} {s.get('rel',500)} {s.get('lrel',150)} {s.get('lr',10)}" for t,s in sch)
    subprocess.run(['/tmp/ccbench/bench','/tmp/ccbench/i'+k,'/tmp/ccbench/o'+k],input=t,text=True,check=True)
    y=load('/tmp/ccbench/o'+k); return y
def S(thr,r,mk,ceil,rb=None,**k): return dict(thr=thr,r=r,rb=1+(r-1)*.5 if rb is None else rb,mk=mk,ceil=ceil,**k)
M=load('music.f32'); H=load('hot.f32'); V=load('speech.f32')
def g(x,d): return x*10**(d/20)
def ev(x):   # clipped moments per second: how many 10 ms slots hold any clipped sample
    b=(np.abs(x).max(1)>1.0); n=len(b)//480; return b[:n*480].reshape(n,480).any(1).sum()/(n/100)
def crunch(x):   # energy thrown away by clipping, in dB under the music itself (more negative = cleaner)
    e=x-np.clip(x,-1,1); return 10*np.log10((e.astype(float)**2).sum()/(x.astype(float)**2).sum()+1e-12)
