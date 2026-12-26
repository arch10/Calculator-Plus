# Calculator Plus, version 4 announcement

**Message:** the same calculator with a fresh new look and a lot of new features.
**For:** people who have never seen the app. One idea at a time: read it, watch it, see the result hold still.
**Format:** 1080×1920, 60 fps, 60 s, music at 120 BPM. One phone stays in one place and everything changes on it.

| Seconds | Text | Picture |
|---|---|---|
| 0–4 | This is the old Calculator Plus. | The release before version 4, `17×24` = 408 is typed |
| 4–10 | Meet version 4. / Same calculator. Fresh new look. | A line wipes from old to new, waits in the middle ("Old", "New"), then finishes |
| 10–13 | New icon, too. | The same wipe over the launcher icon |
| 13–16 | And a lot of new features. | |
| 16–20 | Made a typo? Tap it and fix it. | `17×24` → `19×24` = 456 |
| 20–25 | Need more keys? Pull down the keypad. | Scientific keys, `√144` = 12 |
| 25–30 | Need an old answer? Swipe down. | History, a tap brings `1,299−30%` back |
| 30–34 | Copied a price? Just paste it. | Long press, Paste, `1,299×3` = 3,897 |
| 34–38 | Pick your color. Six new ones. | Teal, Orange, Magenta |
| 38–42 | Write numbers your way. | `1,234,567.89`, `1’234’567.89`, `1 234 567,89` |
| 42–44 | And it still fixes your mistakes. | |
| 44–48 | Missed the ×? Fixed. | `2(3+4` → `2×(3+4` = 14 |
| 48–52 | Forgot a bracket? Fixed. | `5×(8+2` = 50 |
| 52–56 | Plus: | Live results, memory keys, dark theme, up to 10 decimals |
| 56–60 | Calculator Plus, Version 4 | "Same calculator. Fresh new look." "Free on Google Play" |

- Results are the output of the app's own code on `main` (v4.1.0). "New in version 4" follows `CHANGELOG.md` (4.0.0 and 4.1.0).
- The old screen is rebuilt from the layouts at the tag `v3.3.0` and uses Roboto, like `docs/assets/light.png`.
- The cover is the frame at 6.6 s.

## Rendering it again (in `work/`)

```bash
node src/music.mjs track.wav
node src/shoot.js frames frames 4      # needs Playwright; then copy ../brag.jpg over frames/00000.jpg
ffmpeg -framerate 60 -i frames/%05d.jpg -i track.wav -c:v libx264 -crf 17 -pix_fmt yuv420p \
  -vf "scale=in_range=full:out_range=tv:out_color_matrix=bt709" -colorspace bt709 -color_primaries bt709 -color_trc bt709 -color_range tv \
  -af "aresample=192000,alimiter=limit=0.63:attack=2:release=60:level=disabled,aresample=48000" \
  -c:a aac -b:a 256k -t 60 -movflags +faststart ../brag.mp4
```
