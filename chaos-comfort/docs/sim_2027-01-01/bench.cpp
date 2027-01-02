// 🧪 Runs Android's OWN compressor (AOSP DPFrequency.cpp, unmodified) over a file, off the phone.
// bench in.f32 out.f32 < schedule      (stereo float 48 kHz)
// schedule lines: time_s thresholdDb ratioBass ratioMain liftDb ceilingDb attackMs releaseMs limReleaseMs limRatio
#include "DPFrequency.h"
#include <cstdio>
#include <cstdlib>
#include <vector>
#include <array>
#include <iostream>
#include <sstream>
#include <string>
using namespace dp_fx;
int main(int c, char** v) {
    std::vector<std::array<float,10>> sch; std::string l;
    while (std::getline(std::cin, l)) { if (l.empty()) continue; std::stringstream s(l); std::array<float,10> a; for (auto& x : a) s >> x; sch.push_back(a); }
    DPFrequency dp;
    dp.init(2, false, 0, true, 2, false, 0, true);
    auto set = [&](const std::array<float,10>& a) {
        for (int ch = 0; ch < 2; ch++) {
            DPChannel* p = dp.getChannel(ch);
            DPMbc m; m.init(true, true, 2);
            DPMbcBand b;
            b.init(true, getenv("EDGE") ? atof(getenv("EDGE")) : 200, a[6], a[7], a[2], a[1], 6, -90, 1, 0, a[4]); m.setBand(0, b);
            b.init(true, getenv("EDGE") && atof(getenv("EDGE"))>20000 ? 23900 : 20000, a[6], a[7], a[3], a[1], 6, -90, 1, 0, a[4]); m.setBand(1, b);
            *p->getMbc() = m;
            DPLimiter lim; lim.init(true, true, 0, 1, a[8], a[9], a[5], 0); p->setLimiter(lim);
        }
    };
    set(sch[0]);
    dp.configure(512, 256, 48000);           // 10 ms preferred frame = 480, next power of two = 512
    FILE* f = fopen(v[1], "rb"); FILE* g = fopen(v[2], "wb");
    const int N = 960; std::vector<float> in(N * 2), out(N * 2); size_t n, done = 0, next = 1;
    while ((n = fread(in.data(), 8, N, f)) > 0) {
        while (next < sch.size() && done >= sch[next][0] * 48000) set(sch[next++]);
        dp.processSamples(in.data(), out.data(), n * 2);
        fwrite(out.data(), 8, n, g); done += n;
    }
}
