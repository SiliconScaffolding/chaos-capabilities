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
# phone volume applied BEFORE the effect (what the A2DP track showed: PortVol -18 dB)
for vol in (0,-9,-18):
  g = 10**(vol/20)
  for comp_on in (False, True):
    sh = vol if comp_on else 0
    name = f"vol {vol:3d} dB, ears Medium, {'COMPENSATED' if comp_on else 'as in 0.4  '}"
    run(name, lambda z,g=g,sh=sh: comp(two_band_t(z*g,-35+sh,3,50,500,5),-6+min(0,sh),10,0,1,150,0))
