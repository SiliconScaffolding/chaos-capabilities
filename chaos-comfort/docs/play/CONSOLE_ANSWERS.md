# 📋 Play Console: the answers, and where each rule came from

All pages read 2027-01-01. Most Google help pages show no date of their own. 🧩 marks our own reading, not Google's words.

| Form | Answer | Rule |
|---|---|---|
| Target API level | 36 ✅ | New apps "must target Android 16 (API level 36) or higher" since 2026-08-31. [11926878](https://support.google.com/googleplay/android-developer/answer/11926878) |
| Ads / account / purchases | No / No / No | |
| Data safety | Collects nothing, shares nothing | Data "only processed locally on the user's device and not sent off device does not need to be disclosed", but the form and a privacy policy link are still required. [10787469](https://support.google.com/googleplay/android-developer/answer/10787469) |
| Privacy policy | public web address of `privacy-policy.html`; the app has its own copy under More | Needed on the listing and in the app; not a PDF. [10144311](https://support.google.com/googleplay/android-developer/answer/10144311) |
| Health apps | see below | Every app must answer. [14738291](https://support.google.com/googleplay/android-developer/answer/14738291) |
| App id | `live.sentientsystems.comfysound` | "unique and permanent". [9859152](https://support.google.com/googleplay/android-developer/answer/9859152) |

## Foreground service: special use
[Declaration](https://support.google.com/googleplay/android-developer/answer/13392821) · [policy](https://support.google.com/googleplay/android-developer/answer/16559646) · [types](https://developer.android.com/develop/background-work/services/fgs/service-types)

**What it does:** The user taps the big button to turn on a loudness leveler and limiter for the sound their phone plays. Android's DynamicsProcessing effect only exists while the process that made it is alive.

**Why no other type fits:** The app plays nothing (not mediaPlayback), records nothing (not microphone), and connects to nothing (not connectedDevice).

**If it is delayed or interrupted:** The sound goes back to its unlimited level in the middle of a song. Somebody listening in earbuds with the volume up can get a sudden loud sound.

**How the user stops it:** The big button, or Turn off in the notification.

**Video (somebody has to record it):** open the app → tap the big button → the word changes to On → play music in another app → pull down the notification → tap Turn off → the app says Off. An emulator recording of the same steps can be made if the phone one is a bother. 🧩 Showing the quiet-to-loud difference will help.

## Notification access
No Play form or policy page naming notification access was found. 🧩 One could still appear inside the Console. The [User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311) wants a disclosure in the app, in normal use, not buried in a menu, that says what is accessed and why, followed at once by a yes the person has to tap, before access starts. What we do:
- the Stay off switch is on the first screen, and turning it on opens that page;
- "I agree" and "Not now" are both there; Back counts as no;
- nothing is watched until "I agree" was tapped, even if Android's own switch is already on;
- the manifest asks Android 12 and up not to hand the app any kind of notification.

## Battery
Google only allows the one-tap exemption for a few kinds of app, and sound shaping isn't in its [table](https://developer.android.com/training/monitoring-device-state/doze-standby). 0.9 dropped that permission. "Keep it on" opens the app's own settings page and says what to tap.

## ⚠️ Health form, FDA, and the hearing chart
- [FDA's guidance (2022-08-17)](https://www.fda.gov/media/87330/download) lists things that would "generally cause the product to meet the device definition". One is "providing hearing thresholds or a measure of hearing loss/impaired hearing ... to match the user's hearing loss/impaired hearing profile". Typing in an audiogram is very close to that.
- FDA treated Apple's software-only Hearing Aid Feature as a [medical app](https://www.fda.gov/news-events/press-announcements/fda-authorizes-first-over-counter-hearing-aid-software) (2024-09-12).
- 🧩 On our side: it changes the phone's own media and never the room. Nothing we found says whether that is enough. A "not a hearing aid" line alone probably isn't.
- Google's form lists "hearing care" under Diseases and Conditions Management. 🧩 With the chart in, "no health features" is hard to defend. Without it, that answer is reasonable.
- So there are two bundles: one with the chart, one without (`-Pchart=false`). **Ace's recommendation: put the one without it on Play first.**

Description text Google asks of non-regulated health apps ([16679511](https://support.google.com/googleplay/android-developer/answer/16679511)) is already at the bottom of the listing.

## 🔑 Signing
The bundle is signed with the key every earlier Chaos Comfort used, so the phones that have it can update. Google's default is to make its own key for what people install. 🧩 Then Play could not update a copy that was installed by hand: it would have to be removed first, and its settings go with it. To prevent that: Play app signing page → Change key → provide a copy of the existing key. It has to happen before the first open-testing or production release. [9842756](https://support.google.com/googleplay/android-developer/answer/9842756)

One reason somebody might still want a fresh key: this one is shared with another of our apps. A fresh key means removing and reinstalling once on phones that already have the app.

## Coming up
- Android developer verification starts rolling out worldwide in January 2027. Apps on Play are registered automatically. [Guide](https://developer.android.com/developer-verification/guides)
- Android 17 silences some audio from services started at boot. Sound effects are not on Google's [list](https://developer.android.com/about/versions/17/changes/bg-audio), but this app has not been tried on Android 17.
- Google calls some whole-phone effects [deprecated](https://developer.android.com/reference/android/media/audiofx/AudioEffect) (equalizer, bass boost, virtualizer). Ours isn't named there. A later Android could still take it away.
