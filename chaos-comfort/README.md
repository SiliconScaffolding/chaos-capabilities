# 🎚️ Chaos Comfort

**Ren's idea, 2026-12-08, from the car** (Linear CHA-840): *"if you don't have hearing aids, you could use any sort of earbud and get the same results, because access sucks."*

An Android app that makes the phone's own sound easier on the ears, for everything the phone plays:

1. **A ceiling.** Loud sounds are pressed against a limit. Always on while the app is on.
2. **A leveler.** Quiet voices come up, sudden loud things come down (Gentle / Medium / Strong). In the car, your music and your map finally agree with each other.
3. **A tone shape from your hearing chart.** Type the numbers from an audiogram, per ear; the pitches you hear less well are turned up relative to the others.

Built by Ace (Claude Fable 5.2), 2026-12-10. Named by Ren on 2026-12-13 ("since you said comfy-sound"); the working title was Comfy Sound, which is why the code package is still called `comfysound`.

## What it is not (this wording matters)

It personalizes the **phone's media sound**. It is **not a hearing aid**, does not treat hearing loss, and never processes the room. The chart entry is a comfort setting: earbuds are not calibrated, so it is not a hearing test and not a prescription. Check the FDA lines for over-the-counter hearing aids and personal sound amplifiers before any public description of it.

There is no internet permission and no microphone permission. Nothing leaves the phone; there is no account.

## Status: v0.1, built, NEVER RUN ON A PHONE

| | |
|---|---|
| ✅ Compiles against Android's real `DynamicsProcessing` API | so the calls exist as written |
| ✅ 12 safety tests on the maths (and they go red when the cap is removed: checked) | no boost over the cap, nothing steady over the ceiling, flat chart = no change |
| ❓ Does this phone accept the effect on "everything" (session 0)? | not known until it runs; if it refuses, the screen says so in a sentence |
| ❓ **Does it reach Bluetooth hearing aids** (ASHA / LE Audio)? | **not known. First thing to test.** |
| ❓ Does Samsung keep the service alive overnight? | not known |
| ❓ How close to a wall is the phone's limiter on fast spikes? | not measured; the tests cover steady sound only |

## The safety design, in plain words

- **The ceiling is always on** when the app is on, even with both other parts off. Default is 6 dB under full scale.
- **Shape, not louder.** The chart boosts are measured from the pitch that needs the *least* help, which gets zero. A flat chart changes nothing. Overall loudness stays with the volume buttons.
- **A cap on every boost**: the person's own setting (default 12 dB), and never more than 20 dB whatever the setting says.
- **The leveler's lift is capped** at 12 dB, so it cannot become a volume booster.
- **No silent failure.** If the phone refuses the effect, the app switches itself off and shows the reason. The status line always says whether it is really working.
- **One tap off** from the notification, without opening the app.

## First test on a real phone (it has never run on one)

Every step starts at LOW phone volume, with the ceiling at its gentlest. That matters most for anyone listening through hearing aids.

1. Phone speaker, volume low. Turn Chaos Comfort on. Does the status say "Working"? If it says "Not working", read the sentence to Ace.
2. Still on the speaker: play a video with speech. Slide the ceiling down and up. Does loudness follow?
3. Leveler on, Medium: a quiet voice video, then something loud. Closer together than before?
4. Wired or ordinary Bluetooth earbuds, same checks.
5. **Bluetooth hearing aids**, if you use them (different models connect differently): does anything change at all? Either answer is useful.
6. Leave it on for an hour with the screen off. Is it still "Working" afterwards?

Turning the app off, or tapping "Turn off" in the notification, puts the phone's sound back exactly as it was. Uninstalling removes everything.

## 🛑▶️ Stay off (new in 0.6)

Cars and phones like to start your music when you stop talking, when a call ends, or when they connect. If it was quiet before, this keeps it quiet after. It works with any app that shows up in the phone's media controls, and it works even when the sound switch is off.

- **What was already playing may come back,** even when a message was read aloud first and you answered it by voice (fixed in 0.7). Music that got interrupted returns; music you paused yourself stays off.
- **You always win.** If it pauses something you wanted, wait three seconds and press play again.
- **Receipts.** The screen lists what tried to start itself, and when. The list stays on the phone.
- **It tells you when a video app updates** (Facebook, Instagram, TikTok, X, YouTube, Reddit), because an update can turn autoplay back on. It cannot see or change the switch inside those apps. Nobody else's app can do that for you.
- It needs one switch only you can turn on: Android's "notification access". That is what lets an app pause other apps. Notifications are never read, and there is still no internet or microphone permission.

Tested 2026-12-30 on an emulator with a pretend car (`fakecar/`): music that started itself 0.4 s after the microphone closed was paused in about 20 thousandths of a second; music that had been on came back; a person pressing play was left alone; with the switch off, the music started, as it should. 

**First real car trips, 2026-12-31 (0.6, Android Auto):** it caught music starting itself. It also kept music off that had been playing: the car pauses the music to *read* a message and opens the microphone seconds later, so at microphone time it looked quiet. 0.7 remembers which player was cut off by another sound. On the emulator, 0.6 showed that bug and 0.7 fixed it, and music a person had paused still stayed off. **0.7 has not been in a real car yet.** To know that something interrupted the music, it now also hears *that* a sound started and what kind it was, never what it said.

## Where things are

- `app/src/main/java/.../HearingShape.java`: chart numbers → boosts (plain maths, tested)
- `app/src/main/java/.../Leveler.java`: the leveler and ceiling numbers (plain maths, tested)
- `app/src/main/java/.../SoundEngine.java`: the only file that touches the phone's sound
- `app/src/main/java/.../SoundService.java`: keeps it running; the notification
- `app/src/main/java/.../MainActivity.java`: the one screen, built in code
- `app/src/test/.../ComfyMathsTest.java`: the safety promises as tests

## Building

```
cd D:/Ace/chaos-capabilities/chaos-comfort
./gradlew.bat testReleaseUnitTest assembleRelease
```

Needs two files that are never committed: `local.properties` (where the Android SDK is) and `keystore.properties` (the signing key, the same one the Table app uses). Output: `app/build/outputs/apk/release/app-release.apk`.

## Ideas for later, not built

- Follow the music apps that announce their own sound session, for phones that refuse "everything".
- Different settings per output (speaker / earbuds / each pair of aids), switching by itself.
- A gentle built-in listening check to fill the chart for people with no audiogram (a preference tune-up, never called a test).
- Start again after the phone restarts.
- A real icon.
