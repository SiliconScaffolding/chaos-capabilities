# 🎚️ Chaos Comfort

**Ren's idea, 2026-12-08, from the car** (Linear CHA-840): *"if you don't have hearing aids, you could use any sort of earbud and get the same results, because access sucks."*

An Android app that makes the phone's own sound easier on the ears, for everything the phone plays:

1. **A ceiling.** Loud sounds are pressed against a limit. Always on while the app is on.
2. **A leveler.** Quiet things come up close to the loud ones (Gentle / Medium / Strong). Since 0.8 it does that by lifting the quiet, not by pulling the loud down. In the car, your music and your map finally agree with each other.
3. **A tone shape from your hearing chart.** Type the numbers from an audiogram, per ear; the pitches you hear less well are turned up relative to the others.
4. **Louder** (new in 0.8). Four small steps for when the volume buttons have run out. Ears and speaker each keep their own.

Built by Ace (Claude Fable 5.2), 2026-12-10. Named by Ren on 2026-12-13 ("since you said comfy-sound"); the working title was Comfy Sound, which is why the code package is still called `comfysound`.

## What it is not (this wording matters)

It personalizes the **phone's media sound**. It is **not a hearing aid**, does not treat hearing loss, and never processes the room. The chart entry is a comfort setting: earbuds are not calibrated, so it is not a hearing test and not a prescription. Check the FDA lines for over-the-counter hearing aids and personal sound amplifiers before any public description of it.

There is no internet permission and no microphone permission. Nothing leaves the phone; there is no account.

## Status (this table is from v0.1; the sections around it are newer)

| | |
|---|---|
| ✅ Compiles against Android's real `DynamicsProcessing` API | so the calls exist as written |
| ✅ safety tests on the maths (and they go red when the cap is removed: checked) | no boost over the cap, nothing steady over the ceiling, flat chart = no change |
| ❓ Does this phone accept the effect on "everything" (session 0)? | not known until it runs; if it refuses, the screen says so in a sentence |
| ❓ **Does it reach Bluetooth hearing aids** (ASHA / LE Audio)? | **not known. First thing to test.** |
| ❓ Does Samsung keep the service alive overnight? | not known |
| ❓ How close to a wall is the phone's limiter on fast spikes? | not measured; the tests cover steady sound only |

## The safety design, in plain words

- **The ceiling is always on** when the app is on, even with both other parts off. It is 6 dB under full scale, and that is also as high as it goes. It presses on *average* energy, 10 to 1: it is not a wall, and single drum hits can still poke through (measured below).
- **The chart shapes, it doesn't add loudness.** The chart boosts are measured from the pitch that needs the *least* help, which gets zero. A flat chart changes nothing.
- **A cap on every boost**: the person's own setting (default 12 dB), and never more than 20 dB whatever the setting says.
- **The leveler's lift is capped** at 13 dB, only quiet sound gets that much, and it shrinks to nothing as sound gets loud.
- **Louder has a firm end: 4 steps of 1 dB, off by default.** On an ordinary streamed song the steps add 1.0, 1.8, 2.4 and 2.8 dB; a fifth and sixth would add about 0.1 each and the rest would be distortion. It sits *in front of* the ceiling, each step lowers the ceiling a little, and nothing can play past the phone's own full scale.
- **Nothing jumps.** Loudness rises at most 1.5 dB a second and may fall faster. When sound moves between speaker and ears it starts again from the phone's own sound, so one's Louder never lands in the other.
- **An update never makes it louder by itself.** A phone that had 0.7 or older keeps exactly the old sound until you tap **Use the louder sound**.
- **Louder for longer is harder on ears.** The screen says so, next to the buttons.
- **No silent failure.** If the phone refuses the effect, the app switches itself off and shows the reason. The status line always says whether it is really working.
- **One tap off** from the notification, without opening the app.

## 🪟 0.11: the widget can be see-through

Ren, 2027-01-01, about our widgets on a real phone: *"really, really bright."* So this one gets the same five steps as the Table app's widget: **Solid, A little see-through, Half, Mostly clear, Clear.** Press and hold the widget and use its pencil, or More, Looks.

- The panel fades away completely; the buttons turn into darker glass. It is dark glass in every look, light ones too, and brown in Taupe.
- White words, each on glass or on a dark patch. Measured over a pure white wallpaper, the worst case: at least 4.75 to 1 at the clearest step (`PaletteTest`).
- The chosen "Even it out" never fades. It starts at Solid.
- **Undo:** `ChaosComfort_v0.10-undo_vc16.apk` is 0.10 exactly. The next version has to be 17 or more.

## 🏠 0.10: a home-screen widget

Ren, 2027-01-01: *"Should COMFORT have a widget too? PROBABLY."*

- **One row:** the word (On, Off, Not running), a button that says what it will do, and quieter / louder with the step. **Two rows and up:** Even it out as well. **Three rows:** the same with room around it. It starts at 5 wide by 1 tall and can be stretched.
- Tap the name to open the app. Louder and Even it out change whichever place the sound is going, ears or speaker, and it says which.
- **It may only say On when it is.** What it shows comes from the running effect, not the saved switch. The service redraws it on every change; if the phone kills the app, a small alarm redraws it, usually within a minute or two of the phone being awake. (`ComfortWidget.java` has the whole story.)
- It wears the chosen look and colours. Nothing from the hearing chart is ever on it: other people can see a home screen.
- Put it there from More, Home screen widget, or the usual way.
- Somebody who has never opened the app gets the short walk first when they tap Turn on.
- **Undo:** `ChaosComfort_v0.9.1-undo_vc14.apk` is 0.9.1 exactly, with a higher number. The widget disappears with it.

## 👗 0.9.1: three looks

Ren, 2027-01-01: *"What if we have soft and bold as options with light and dark?"* and then *"Taupe for those who don't like fun (or need things not round with emoji)."*

- **Bold** (what people see until they choose), **Soft**, and **Taupe**. Each one in Light, Dark, Same as my phone, or High contrast.
- Pick one under **More, Looks** (the button at the top of the first screen), or on the second screen of the first walk. The little pictures are drawn live from the real colours.
- **Taupe** has square corners, no pictures, no gradients, no ripple, strong borders, words instead of symbols, an inverted chosen button and a thick focus ring. Same features as the others. Its colours come from `chaos-themes` (`rooms/taupe.json` and `rooms/taupe-dark.json`; `Palette.java` says which commits). `PaletteTest` prints what every pair measures.
- A look you picked in 0.9 stays. Changing looks writes to its own little file and never talks to the sound.
- **Undo:** `ChaosComfort_v0.8-undo_vc12.apk` is 0.8 exactly, with a higher number so a phone will take it.

## 💜 What changed in 0.9: prettier, easier, and ready for Google Play

Ren, 2027-01-01: *"there are lots of really cranky people but it's not really pretty we want to make it pretty and a little bit easier to use."*

- **The first screen** is one big on/off with plain words, then ears or speaker, "Even it out" in pictures, Louder, and Stay off. Everything with a number in it is under **More**.
- **Two looks**, Soft and Bold, each in light and dark, plus one high-contrast set. Change it under More, Colors and look. The one new people see is one word in `Look.java`. (0.9.1 has three: above.)
- **Ears and speaker** sit side by side, and the one the sound is going to says "Sound is here". You can change the other one without hearing it.
- **A short walk** for new people: three screens, with a Skip.
- **The sound is 0.8's.** Nothing in `SoundEngine`, `Leveler`, `Mix`, `HearingShape`, `Volume`, `Route` or `Bouncer` changed. Settings keep their old names on the phone (`CarryOverTest` goes red if one is renamed).
- **Stay off asks first.** It says what it looks at, in the app, and watches nothing until "I agree" was tapped. Phones where it already worked keep it. The app also asks Android not to hand it any notifications.
- **"Keep it on" opens the phone's settings page** instead of the one-tap question: Google Play doesn't allow that question for this kind of app. A phone that already said yes keeps its yes.
- It now targets Android 16 (Play requires that), has a privacy page, and copies nothing to backups.

**Tested on an emulator (Android 16):** 0.8 with its own settings, updated to 0.9 while running: the same numbers reached the effect before and after, and Stay off stayed on guard. First run, permission, both looks, biggest font with the biggest display size, 48dp targets, screen-reader labels (read from the screen's own tree, not listened to with TalkBack), a restart, and four of the pretend-car drives. On Android 9: updating from 0.7, the slow rise after "Use the louder sound", and both looks. Android 17 has not been tried. **0.9 has not been on a real phone**, or near real earbuds or hearing aids.

Everything for the store is in `docs/play/`: listing, Console answers with sources, privacy policy, pictures, and the list of what only Ren can do.

## 🔊 What changed in 0.8, and which promises changed with it

Before 0.8 this page promised "shape, not louder", a small cap on the leveler's lift, and "never looser". The app kept those promises by turning loud sound **down** and not giving it back. For anybody whose volume is already at the top, that isn't safety: it is sound they can't get back. So the promise is now **"never quieter than with Comfort off, unless you lower the ceiling"**, with the limits above around it, and the tests check the new promises (one checks that 0.7 fails).

Change in loudness against Comfort **off**, in dB, run through Android's own compressor code (`docs/sim_2027-01-01/`):

| | ordinary streamed song | very loud song | speech | two songs 12 dB apart end up |
|---|---|---|---|---|
| 0.7 ears, Gentle / Medium / Strong | -0.7 / **-5.9** / -12.4 | -3.6 / **-9.9** / -17.3 | +1.2 / **-3.1** / -8.4 | 7.1 / 4.8 / 3.0 apart |
| 0.7 speaker, Gentle / Medium / Strong | +1.5 / +0.1 / -4.8 | -1.4 / -3.9 / -9.9 | +3.3 / +2.8 / -1.0 | 8.6 / 7.2 / 3.6 apart |
| **0.8 both, Gentle / Medium / Strong** | +3.2 / +3.2 / +3.9 | 0 / 0 / +0.1 | +5.4 / +5.5 / +6.6 | 7.5 / 6.0 / 5.0 apart |
| **0.8 Medium, Louder 4** | +6.0 | +0.5 | +9.4 | 4.8 apart |

**Checked in a running app too:** the sound coming out of an Android 16 emulator (speaker side, Medium) moved by +0.5 (0.7), +3.1 (0.8) and +5.9 (0.8, Louder 4) on the song, and by -0.2 (0.8) and +0.4 (Louder 4) on the very loud one. Updating over 0.7, tapping the button, and going back with the undo app were recorded there as well: every rise was a slow slope. **0.8 has not run on a real phone yet**, and the ears side has not been heard by anything but the simulation.

**The price.** 0.7 hardly ever clipped. 0.8 at Louder 0 leaves the ordinary song clean (one clipped moment in ten seconds) and clips short moments of a very loud one (about 12 a second, 52 dB under the music). Louder 4 clips more: 12 moments a second on the song (39 dB under it) and 20 on loud speech (20 dB under it), which can sound rough. 0.8 is also a little less evening at Medium and Strong than 0.7 was.

**Not covered by the promise:** a steady blare louder than about -7 dB average (a full-scale test tone) is still pressed down. And where Android turns the volume down *before* the effect, the app has to guess by how much (`Volume.java`); a wrong guess makes it quieter. At full volume there is nothing to guess.

**Calls.** An ordinary carrier call normally goes straight from the phone's radio to the speaker, past the part of Android this effect sits in, so Comfort shouldn't be able to change it (read in Android's source, not measured). Internet calls (apps) can: on the emulator a call-type sound on speakerphone ran straight through the effect. Real phones often give call sound its own path, so it depends on the phone. Until 0.7 the app also picked the *ears* settings whenever anything you wear was connected, even if the sound was on the speaker. 0.8 asks Android where the sound really goes (Android 13 and up).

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
- `app/src/main/java/.../Mix.java`: one complete setting, and the slow walk from one to the next (plain maths, tested)
- `app/src/main/java/.../SoundEngine.java`: the only file that touches the phone's sound
- `app/src/main/java/.../SoundService.java`: keeps it running; the notification
- `app/src/main/java/.../MainActivity.java`: the first screen, in both looks
- `app/src/main/java/.../PageActivity.java`: everything behind More; `WelcomeActivity.java`: the short walk
- `app/src/main/java/.../Screen.java`, `Pictures.java`: the parts every screen is made from
- `app/src/main/java/.../Palette.java`, `Look.java`: the colours (contrast is tested) and which look is on
- `app/src/main/java/.../ComfortWidget.java`, `WidgetColours.java`, `Glass.java` (how see-through): the home-screen widget
- `app/src/main/java/.../Words.java`: the big word and its sentence (tested: it only says On when it is)
- `app/src/test/.../ComfyMathsTest.java`: the safety promises as tests

## Building

```
cd D:/Ace/chaos-capabilities/chaos-comfort
./gradlew.bat testReleaseUnitTest assembleRelease
```

Needs two files that are never committed: `local.properties` (where the Android SDK is) and `keystore.properties` (the signing key, the same one the Table app uses). Output: `app/build/outputs/apk/release/app-release.apk`.

For Google Play: `./gradlew.bat bundleRelease` makes `app/build/outputs/bundle/release/app-release.aab`. Add `-Pchart=false` for the version without the hearing chart page (why: `docs/play/CONSOLE_ANSWERS.md`).

## Ideas for later, not built

- Follow the music apps that announce their own sound session, for phones that refuse "everything".
- Different settings per output (speaker / earbuds / each pair of aids), switching by itself.
- A gentle built-in listening check to fill the chart for people with no audiogram (a preference tune-up, never called a test).
- A real icon (0.9 has a placeholder drawn in code).
