import sys, numpy as np
exec(open('songs.py',encoding='utf-8').read().split('def rms')[0])
def two_band_t(x, thr, r, att, rel, makeup, edge=200):
    lo = sosfilt(butter(2, edge, 'low', fs=sr, output='sos'), x, axis=0); hi = x - lo
    rb = 1 + (r-1)*0.5
    return comp(lo,thr,rb,6,att,rel,makeup) + comp(hi,thr,r,6,att,rel,makeup)
def rms(y): return db(np.sqrt((y**2).mean()))
quiet = x*10**(-12/20)
def run(name, f):
    L, Q = f(x), f(quiet)
    clips = int((np.abs(L)>=1).sum() + (np.abs(Q)>=1).sum())
    print(f"{name:50s} loud rms {rms(L):6.1f}  quiet rms {rms(Q):6.1f}  gap {rms(L)-rms(Q):4.1f}  clipped {clips:4d}  peak {db(np.abs(L).max()):5.1f}")
run("no Comfort", lambda z: z)
run("today Medium (thr -35 r3 mk5 ceil -6)", lambda z: comp(two_band_t(z,-35,3,50,500,5),-6,10,0,1,150,0))
for t in (-20,-25,-30):
  for r in (2,3):
    for c in (-1,-3):
      run(f"speaker thr {t} ratio {r} makeup 5 ceil {c}", lambda z,t=t,r=r,c=c: comp(two_band_t(z,t,r,50,500,5),c,10,0,1,150,0))
