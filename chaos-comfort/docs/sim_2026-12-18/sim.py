# Simulate Chaos Comfort's DynamicsProcessing chain (Settings defaults: MEDIUM, ceiling -6, shape off)
import sys, numpy as np, soundfile as sf
src = sys.argv[1]
x, sr = sf.read(src, always_2d=True); x = x.astype(np.float64)
start = int(30*sr); x = x[start:start+int(40*sr)]   # a 40 s slice
sf.write("before.wav", x, sr)
def db(a): return 20*np.log10(np.maximum(a,1e-9))
def comp(x, thr, ratio, knee, att_ms, rel_ms, makeup, link=True):
    a = np.exp(-1/(sr*att_ms/1000)); r = np.exp(-1/(sr*rel_ms/1000))
    lvl = db(np.max(np.abs(x),axis=1)) if link else None
    env = np.empty_like(lvl); e = -120.0
    for i,v in enumerate(lvl):
        e = a*e+(1-a)*v if v>e else r*e+(1-r)*v
        env[i]=e
    # soft knee gain computer
    over = env-thr
    gain = np.where(over<=-knee/2, 0.0,
           np.where(over>=knee/2, (thr+over/ratio)-env, ((1/ratio-1)*(over+knee/2)**2/(2*knee))))
    g = 10**((gain+makeup)/20)
    return x*g[:,None]
thr,ratio=-35.0,3.0; makeup=min(12,(35)*(1-1/ratio)*0.5)
y = comp(x, thr, ratio, 6.0, 20, 300, makeup)
y = comp(y, -6.0, 10.0, 0.0, 1, 60, 0.0)
sf.write("after.wav", y, sr)
print("makeup dB", round(makeup,2), "peak before", round(db(np.abs(x).max()),2), "peak after", round(db(np.abs(y).max()),2))
