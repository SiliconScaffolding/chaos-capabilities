# 0.7 against 0.8, through Android's own compressor

`sim_2026-12-18` was a hand-written model that watched peaks. Android's real effect watches average energy in 5 ms steps,
so that model got the loudness wrong: it said the speaker setting left a loud song as loud as with Comfort off.

`bench.cpp` runs the real code, unmodified, from
[AOSP `dynamicsproc/dsp`](https://android.googlesource.com/platform/frameworks/av/+/refs/heads/main/media/libeffects/dynamicsproc/dsp/)
(`DPFrequency`, `DPBase`, `RDsp.h`, `SHCircularBuffer.h`), with AOSP's `external/eigen` and an empty `log/log.h`:

    g++ -O2 -std=c++17 -include math.h -I. -Ieigen -o bench bench.cpp DPFrequency.cpp DPBase.cpp
    python3 final.py     # paths at the top of lab.py

Inputs (not included), stereo float at 48 kHz: `music.f32` is the same 40 s as December (Delta-V, from 0:30, -14.1 LUFS, which is
about what streaming services play); `hot.f32` is that clip pushed to -7.3 LUFS, like a very loud master; `speech.f32` is a
computer voice at -20.7 LUFS. `results.txt` is the output.

A phone maker may ship its own version of this effect. These numbers are Android's, not any one phone's.
