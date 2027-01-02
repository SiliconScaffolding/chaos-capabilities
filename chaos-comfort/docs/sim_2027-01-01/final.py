# 🧪 Chaos Comfort 0.7 against 0.8, through Android's own compressor. Prints the table in the README.
from lab import *
from multiprocessing import Pool
def old(T,R,c,lo=0): return S(T,R,5+lo,c-.25*lo,rb=1+(R-1)*.5,att=50,rel=500)
def new(M_,R,lo=0,c=-6): return S(-7-M_/(1-1/R),R,M_+lo,c-.25*lo,rb=R,att=3,rel=2500)
NEW={'Gentle':(8,2),'Medium':(12,2),'Strong':(13,2.5)}
jobs=[('0.1 Medium (the crunchy one)',S(-35,3,11.67,-6,rb=3,att=20,rel=300,lrel=60))]
for n,a in {'Gentle':(-30,2),'Medium':(-35,3),'Strong':(-40,5)}.items(): jobs.append((f'0.7 ears {n}',old(*a,-6)))
for n,a in {'Gentle':(-25,2),'Medium':(-25,3),'Strong':(-30,5)}.items(): jobs.append((f'0.7 speaker {n}',old(*a,-1)))
for n,a in NEW.items():
    for lo in (0,2,4): jobs.append((f'0.8 {n}, Louder {lo}',new(*a,lo)))
W={'loud':H,'song':M,'song-12':g(M,-12),'speech':V,'speech-12':g(V,-12)}
def one(j):
    r={}
    for n,x in W.items():
        y=run(x,j[1]); r[n]=(lufs(y)-lufs(x),ev(y),crunch(y))
    return j[0],r
if __name__=='__main__':
    print('change in loudness (LU) against Comfort OFF; (moments per second with any clipping / clipped energy in dB under the sound)')
    with Pool(16) as p:
        for n,r in p.imap(one,jobs):
            print(f'{n:30s}',' '.join(f'{k} {v[0]:+5.1f} ({v[1]:4.1f}/{v[2]:4.0f})' for k,v in r.items()),f" songs 12 apart -> {12+r['song'][0]-r['song-12'][0]:.1f}")
