# Compare Chaos Comfort leveler/limiter settings on SAce's 40 s Delta-V slice (model, not the device).
import sys, numpy as np, soundfile as sf
from scipy.signal import butter, sosfilt
x, sr = sf.read(sys.argv[1], always_2d=True); x = x.astype(np.float64)
def db(a): return 20*np.log10(np.maximum(a,1e-9))
def comp(x, thr, ratio, knee, att_ms, rel_ms, makeup):
    a = np.exp(-1/(sr*att_ms/1000)); r = np.exp(-1/(sr*rel_ms/1000))
    lvl = db(np.max(np.abs(x),axis=1)); env = np.empty_like(lvl); e = -120.0
    for i,v in enumerate(lvl):
        e = a*e+(1-a)*v if v>e else r*e+(1-r)*v; env[i]=e
    over = env-thr
    gain = np.where(over<=-knee/2, 0.0, np.where(over>=knee/2, (thr+over/ratio)-env, ((1/ratio-1)*(over+knee/2)**2/(2*knee))))
    return x*(10**((gain+makeup)/20))[:,None]
def two_band(x, edge, r_bass, r_main, att, rel, makeup):
    lo = sosfilt(butter(2, edge, 'low', fs=sr, output='sos'), x, axis=0)
    hi = x - lo
    return comp(lo,-35,r_bass,6,att,rel,makeup) + comp(hi,-35,r_main,6,att,rel,makeup)
def stats(name, y):
    clip = int((np.abs(y) >= 1.0).sum()); rms = db(np.sqrt((y**2).mean()))
    crest = db(np.abs(y).max()) - rms
    print(f"{name:52s} peak {db(np.abs(y).max()):6.2f}  clipped {clip:5d}  rms {rms:6.2f}  crest {crest:5.1f}")
stats("input", x)
M = 35*(1-1/3)*0.5
lim = lambda y, rel=60: comp(y, -6, 10, 0, 1, rel, 0)
stats("v0.1  20/300 makeup 11.7 lim 1/60", lim(comp(x,-35,3,6,20,300,M)))
stats("0.2b  2-band 50/500 makeup 11.7 lim 1/150", lim(two_band(x,200,2,3,50,500,M),150))
for mk in (4,6,8):
  for att in (5,20):
    stats(f"1band {att}/500 makeup {mk} lim 1/150", lim(comp(x,-35,3,6,att,500,mk),150))
stats("1band 5/500 makeup 6, ceiling -8 lim 1/150", comp(comp(x,-35,3,6,5,500,6),-8,10,0,1,150,0))
print("--- final pick")
for mk in (5,):
  stats(f"1band 20/300 makeup {mk} lim 1/60 (v0.1 + cap)", lim(comp(x,-35,3,6,20,300,mk)))
  stats(f"1band 20/500 makeup {mk} lim 1/150", lim(comp(x,-35,3,6,20,500,mk),150))
  stats(f"2band 20/500 makeup {mk} lim 1/150", lim(two_band(x,200,2,3,20,500,mk),150))
  stats(f"2band 50/500 makeup {mk} lim 1/150", lim(two_band(x,200,2,3,50,500,mk),150))
# the point of the app: a QUIET passage vs a LOUD one, how far apart before and after
q = x*10**(-20/20)
for name,f in (("input",lambda z:z),("v0.1",lambda z:lim(comp(z,-35,3,6,20,300,M))),("pick 2band 20/500 mk5",lambda z:lim(two_band(z,200,2,3,20,500,5),150))):
  a,b = f(x), f(q); print(f"{name:24s} loud-vs-quiet(-20 dB) gap: {db(np.sqrt((a**2).mean()))-db(np.sqrt((b**2).mean())):5.1f} dB")
