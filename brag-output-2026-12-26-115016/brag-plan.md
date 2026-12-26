# Calculator Plus for Android, second video

**Purpose:** announces version 4 (everything since 3.3.0) on social media and shows the rest of the app with it.
**Idea:** autocorrect, but for math. The red squiggle everybody knows from typing runs through the whole video.
**Format:** 1080×1920, 60 fps, 84 beats at 150 BPM = 33.6 s.
**Look:** paper, ink and flat pastel blocks, highlighter and red squiggles, captions on the left. The first video was centered white type on blue, the iOS one was glass.
**Music:** original Jersey club track in B♭ minor / D♭ major. A squiggle always sounds wrong, a fix always sounds right.

| Beats | Scene | On screen |
|---|---|---|
| 0–8 | Hook | `3+4)×2` with a squiggle. "You forgot a bracket." → "(" drops in, `= 14`, "Calculator Plus didn’t." |
| 8–16 | Version 4 | "Version 4 is here." over the 3.3 screen, which a wipe turns into 4.1: "New look." The launcher icon flips: "New icon." |
| 16–28 | New ways to use it | "Typo? Tap it." "Science? Pull down." "History? Swipe down.", each with a "New" sticker |
| 28–36 | Customization | "Make it yours." The real settings, each changing a live result. Stickers mark what is new |
| 36–40 | Colors | "6 new colors." Teal, Olive, Amber, Orange, Magenta, Mono, half of them in dark |
| 40–44 | Title | "Autocorrect. But for math." |
| 44–56 | Smart Calculation | "Missed the ×?" `2(3+4` → `2×(3+4`, 14. "Wrong key?" `8+` then `×` → `8×4`, 32. "Open bracket?" `5×(8+2` → 50. Each ends on "Fixed." |
| 56–68 | Comparison | "Some calculators" against Calculator Plus: `5×(3+2` Error / 25, `2+2×2` 8 / 6, pasted (new) `$1,299 x 3` Error / 3,897 |
| 68–76 | Plus | "Plus:" and eight more features, one key each |
| 76–84 | Outro | "Calculater Plus", squiggle, corrected. "Version 4 is here", "Free on Google Play" |

The cover is the still of beat 14.8.

## Where every claim comes from

- Every text and result is the output of the app's own `handleClick`, `parsePastedExpression`, `tryBalancingBrackets`, `getResult` and `formatResult` on `main` (v4.1.0).
- The app keeps an open bracket open on screen and balances it when it calculates, so the phone shows it that way. The "(" that drops in is only in the hook's typography.
- "Some calculators" names nobody and is true: GNOME Calculator 46 and `bc` both reject `5*(3+2` and `$1,299 x 3`, and the Standard mode of Windows Calculator works out `2+2×2` from left to right, which is 8.
- Settings and their values are named and formatted as in v4.1.0 (`strings.xml`, `SettingsActivity.describeNumberSeparator`, `NumberStyle`).

- "New" means new since v3.3.0, from `CHANGELOG.md` (4.0.0 and 4.1.0). Smart Calculation, answer precision, memory keys, light and dark, wallpaper colors and auto-delete existed before, so they carry no sticker.
- The 3.3 screen is rebuilt from `activity_main.xml`, `num_pad.xml` and `colors.xml` at the tag `v3.3.0` and checked against `docs/assets/light.png`. It uses Roboto, as that screenshot does (`src/v3.3/`, SIL Open Font License).

## Rendering it again (in `work/`)

```bash
node src/music.mjs track.wav
node src/shoot.js frames frames 4      # needs Playwright; then copy ../brag.jpg over frames/00000.jpg
ffmpeg -framerate 60 -i frames/%05d.jpg -i track.wav -c:v libx264 -crf 17 -pix_fmt yuv420p \
  -vf "scale=in_range=full:out_range=tv:out_color_matrix=bt709" -colorspace bt709 -color_primaries bt709 -color_trc bt709 -color_range tv \
  -af "aresample=192000,alimiter=limit=0.72:attack=2:release=60:level=disabled,aresample=48000" \
  -c:a aac -b:a 256k -t 33.6 -movflags +faststart ../brag.mp4
```
