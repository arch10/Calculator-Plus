# Brag plan: Calculator Plus v4

**What it is:** a free Android calculator with a scientific pad, live answers, a history you swipe to, and 12 accent colors.
**Who it's for:** anyone with an Android phone who does more than 2+2.
**Format:** vertical 1080×1920, 60 fps (phone product, made for Reels / Shorts / TikTok; 60 keeps the UI motion smooth).
**Tone:** `default`, pushed toward high-energy: color-blocked, bouncy, everything on the beat.

## Angle
Open the internet's favorite math fight, `8÷2(2+2)`: is it 1 or 16? Promise the answer, show the app, and only settle it at the end.
The app really has an answer: type `8÷2(` and it writes the missing `×` itself → `8÷2×(2+2` = 16, before the bracket is even closed.
(Checked by compiling and running the app's own `handleClick`, `prepareExpression` and `getResult`.)

- **Hook:** `8÷2(2+2)`: 1 or 16? Pick a side.
- **Highlights:** answers before you hit `=` · the scientific pad you pull down · history on a swipe · 12 colors, light and dark
- **Teaser halfway:** the history lists `8÷2(2+2)`, with its answer covered by a "nice try" sticker
- **Punchline:** 16. The app adds the missing ×.

## Identity
Everything comes from the app's source: colors.xml / values-night, dimens, Google Sans Flex Rounded from res/font, vector icons, launcher icon,
and the motion of KeypadLayout (pull-down) and HistoryTransition (display turns into a history row). The keys square off when pressed, as in the app.

## Sound
Original track, 130 BPM, F minor, modern house with a club-kick switch-up for the colors. Every key press is a note in key,
and the hook riff *is* `8÷2(2+2)`: each key has its own pitch, so the drop's lead melody is the expression.
The mix goes "underwater" while the history covers the calculator, and stops dead for the answer.

## Storyboard (54 beats at 130 BPM = 24.92 s)
| Beats | Seconds | Scene | On screen |
|---|---|---|---|
| 0–8 | 0.0–3.7 | Hook | "The internet can't agree" · 8÷2(2+2) · keys **1** vs **16** in a tug of war · "Answer at the end" · all collapses into `=` |
| 8–16 | 3.7–7.4 | Drop / reveal | "Meet Calculator Plus", phone lands, keys pop in · "Answers before you hit =", 1,299−30% solves live |
| 16–24 | 7.4–11.1 | Scientific pad | "Pull down for the science", pads merge into one grid, sin(30)×2^10 = 512 |
| 24–32 | 11.1–14.8 | History | "Swipe down for your history", display becomes a row, "nice try" sticker, tap an entry to bring it back |
| 32–40 | 14.8–18.5 | Colors | "12 colors. Light and dark." accent change every half beat → wall of 12 → dark wave |
| 40–48 | 18.5–22.2 | The answer | "1 or 16?" typed in near silence, the × appears by itself, 16 lands · "It adds the missing ×" |
| 48–54 | 22.2–24.9 | Outro | Icon · Calculator Plus · Free on Google Play |

## Left out on purpose
README claims that don't match v4 (no ads, 5 MB, 20% less battery). The history shows made-up sums only.

## Rebuild
In `brag-output/work` (needs Playwright with Chromium, and ffmpeg):
```bash
node src/music.mjs track.wav        # the soundtrack
node src/shoot.js frames frames 4   # every frame, 4 pages in parallel
node src/shoot.js still stills 44.6 # or stills at given beats
ffmpeg -framerate 60 -i frames/%05d.jpg -i track.wav -c:v libx264 -crf 17 -pix_fmt yuv420p -c:a aac -b:a 256k -t 24.9167 ../brag.mp4
```
Captions and scenes are in `src/scenes.js`, the beat grid in `src/timeline.js`, the app's UI in `src/phone.js`.
