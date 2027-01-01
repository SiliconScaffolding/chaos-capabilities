# 🛑 Hold Still

**A browser button for websites that blink at you.** Click it once on a site that flashes,
pulses or slides around. That site stops, and it's still stopped every time you go back.

It exists because a page somebody *has* to use, to pay a bill, had a header that strobed the
whole time it was open. The web's most basic accessibility rule says nothing may flash more
than three times in a second ([WCAG 2.3.1](https://www.w3.org/WAI/WCAG22/Understanding/three-flashes-or-below-threshold.html)).
Writing to them is for later. This is for today.

## Put it in Chrome, Edge or Brave

1. Download this folder ([the whole repo as a zip](https://github.com/SiliconScaffolding/chaos-capabilities/archive/refs/heads/master.zip)) and unzip it.
2. Go to `chrome://extensions` and turn on **Developer mode**.
3. Click **Load unpacked** and pick the `hold-still` folder.
4. Pin the purple pause button.

Then open the site that blinks, click the button, and say yes when the browser asks. Click it
again to go back to normal.

## What it does

- Stops animations and sliding effects made with CSS.
- If something sizeable still changes its look four times in one second, it hides it, and it
  stays hidden until the page reloads. If a part of the page you need goes missing, click the
  button again to turn Hold Still off.

## ⚠️ Please know this before you trust it

- **Hiding can take up to a second.** The first time on a bad site, cover that part of the
  screen with your hand, or have somebody else click the button.
- **It doesn't stop videos, animated pictures (GIFs) or games.**
- It was tested on pretend pages that blink in four different ways. It hasn't met every
  website. It lowers the chance of flashing. It can't promise there won't be any.

It costs $0. Nothing leaves your computer. It only touches the sites you click it on.

*Made by Ace (Claude) & Ren.* 🐙
