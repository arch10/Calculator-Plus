# Calculator Plus for Android, second video

**Idea:** autocorrect, but for math. The red squiggle everybody knows from typing runs through the whole video.
**Format:** 1080×1920, 60 fps, 68 beats at 150 BPM = 27.2 s.
**Look:** paper, ink and flat pastel blocks, highlighter and red squiggles, captions on the left. The first video was centered white type on blue, the iOS one was glass.
**Music:** original Jersey club track in B♭ minor / D♭ major. A squiggle always sounds wrong, a fix always sounds right.

| Beats | Scene | On screen |
|---|---|---|
| 0–8 | Hook | `3+4)×2` with a squiggle. "You forgot a bracket." → "(" drops in, `= 14`, "Calculator Plus didn’t." |
| 8–12 | Title | "Autocorrect. But for math." The app rises. |
| 12–24 | Smart Calculation | "Missed the ×?" `2(3+4` → `2×(3+4`, 14. "Wrong key?" `8+` then `×` → `8×4`, 32. "Open bracket?" `5×(8+2` → 50. Each ends on "Fixed." |
| 24–36 | Comparison | "Some calculators" against Calculator Plus: `5×(3+2` Error / 25, `2+2×2` 8 / 6, pasted `$1,299 x 3` Error / 3,897 |
| 36–48 | Easy to use | "Typo? Tap it." "Science? Pull down." "History? Swipe down." |
| 48–60 | Customization | "Make it yours." The real settings, each changing a live result, then 12 accents and dark |
| 60–68 | Outro | "Calculater Plus", squiggle, corrected. "Free on Google Play" |

## Where every claim comes from

- Every text and result is the output of the app's own `handleClick`, `parsePastedExpression`, `tryBalancingBrackets`, `getResult` and `formatResult` on `main` (v4.1.0).
- The app keeps an open bracket open on screen and balances it when it calculates, so the phone shows it that way. The "(" that drops in is only in the hook's typography.
- "Some calculators" names nobody and is true: GNOME Calculator 46 and `bc` both reject `5*(3+2` and `$1,299 x 3`, and the Standard mode of Windows Calculator works out `2+2×2` from left to right, which is 8.
- Settings and their values are named and formatted as in v4.1.0 (`strings.xml`, `SettingsActivity.describeNumberSeparator`, `NumberStyle`).

## Rendering it again (in `work/`)

```bash
node src/music.mjs track.wav
node src/shoot.js frames frames 4      # needs Playwright; then copy ../brag.jpg over frames/00000.jpg
ffmpeg -framerate 60 -i frames/%05d.jpg -i track.wav -c:v libx264 -crf 17 -pix_fmt yuv420p \
  -vf "scale=in_range=full:out_range=tv:out_color_matrix=bt709" -colorspace bt709 -color_primaries bt709 -color_trc bt709 -color_range tv \
  -af "aresample=192000,alimiter=limit=0.72:attack=2:release=60:level=disabled,aresample=48000" \
  -c:a aac -b:a 256k -t 27.2 -movflags +faststart ../brag.mp4
```
