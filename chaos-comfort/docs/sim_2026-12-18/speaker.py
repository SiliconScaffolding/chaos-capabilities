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
for st,(t,r) in {"Medium":(-35,3),"Strong":(-40,5)}.items():
  run(f"today {st}: makeup 5, ceiling -6", lambda z,t=t,r=r: comp(two_band_t(z,t,r,50,500,5),-6,10,0,1,150,0))
  for ceil in (-1,-2):
    for mk in (8,10,12,14):
      run(f"speaker {st}: makeup {mk}, ceiling {ceil}", lambda z,t=t,r=r,mk=mk,c=ceil: comp(two_band_t(z,t,r,50,500,mk),c,10,0,1,150,0))
