# Song-to-song evening: the same 40 s clip as a "loud song" and 12 dB down as a "quiet song".
import sys, numpy as np, soundfile as sf
exec(open('variants.py',encoding='utf-8').read().split('def stats')[0].replace("x, sr = sf.read(sys.argv[1], always_2d=True); x = x.astype(np.float64)","x, sr = sf.read(sys.argv[1], always_2d=True); x = x.astype(np.float64)"))
def rms(y): return db(np.sqrt((y**2).mean()))
def two_band_t(x, thr, r, att, rel, makeup, edge=200):
    lo = sosfilt(butter(2, edge, 'low', fs=sr, output='sos'), x, axis=0); hi = x - lo
    rb = 1 + (r-1)*0.5
    return comp(lo,thr,rb,6,att,rel,makeup) + comp(hi,thr,r,6,att,rel,makeup)
lim = lambda y, rel=150: comp(y, -6, 10, 0, 1, rel, 0)
quiet = x*10**(-12/20)
def run(name, f):
    L, Q = f(x), f(quiet)
    clips = int((np.abs(L)>=1).sum() + (np.abs(Q)>=1).sum())
    print(f"{name:46s} song gap {rms(L)-rms(Q):5.1f} dB  loud rms {rms(L):6.1f}  clipped {clips:4d}  crest {db(np.abs(L).max())-rms(L):5.1f}")
run("no Comfort", lambda z: z)
run("0.1 Medium (makeup 11.7, 20/300)", lambda z: comp(comp(z,-35,3,6,20,300,35*(2/3)*.5),-6,10,0,1,60,0))
for st,(t,r) in {"Gentle":(-30,2),"Medium":(-35,3),"Strong":(-40,5)}.items():
    run(f"0.2 {st} (2band 50/500, makeup 5)", lambda z,t=t,r=r: lim(two_band_t(z,t,r,50,500,5)))
for att,rel in ((500,3000),(1000,5000)):
  for t,r in ((-35,3),(-40,5),(-45,8)):
    run(f"slow {att}/{rel} thr {t} ratio {r} makeup 5", lambda z,t=t,r=r,a=att,re=rel: lim(two_band_t(z,t,r,a,re,5)))
