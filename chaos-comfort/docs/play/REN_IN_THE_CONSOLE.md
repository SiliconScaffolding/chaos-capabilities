# 👆 What only Ren can do, in order

1. **Say whether the hearing chart goes in the Play version.** (The looks are settled: all three, Bold first.)
2. **Play Console → Create app.** Name "Chaos Comfort: Even Sound", App, Free. Free can't become paid later.
3. **Test and release → App integrity → Play app signing → Change key**, and give Play a copy of the existing key. Before any release. The key file and password are needed here.
4. **Put the privacy page on the web** (an arm can do this after a yes), then paste its address under App content → Privacy policy.
5. **App content forms.** The answers are in `CONSOLE_ANSWERS.md`: ads, app access (no login), content rating, target audience (18 and up is simplest), data safety, health apps, foreground service and its video.
6. **Store listing.** Paste from `LISTING.md`, add the pictures from `graphics/` and `screenshots/`.
7. **Internal testing first.** Upload the .aab, add your own email, and update your own phone from Play. Do your settings survive? Does it still reach your hearing aids? If it refuses to update, stop: step 3 didn't take.
8. **Production → send for review.** The first release makes the app id permanent.

If the Play account is an organization account, Google's 12-testers-for-14-days rule doesn't apply. That rule is for personal accounts made after 2023-11-13.
