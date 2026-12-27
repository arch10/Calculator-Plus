# Calculator Plus, Google Play preview video

1920×1080, 60 fps, 30 s, because Google Play autoplays only the first 30 seconds, often without sound. The app is on screen the whole time and the words explain it when muted.

| Seconds | Words | App |
|---|---|---|
| 0–3 | Autocorrect for math. | `8+`, then `×` → `8×4` = 32 |
| 3–6.5 | Missed the ×? Fixed. | `2(3+4` → `2×(3+4` = 14 |
| 6.5–10 | Forgot a bracket? Fixed. | `5×(8+2` = 50 |
| 10–14 | Made a typo? Tap and fix it. | `17×24` → `19×24` = 456 |
| 14–18 | Need more keys? Pull down. | `√144` = 12 |
| 18–22.5 | Need an old answer? Swipe down. | `1,299−30%` from the history |
| 22.5–26.5 | Make it yours. Light or dark. | Teal, Orange, Magenta, dark |
| 26.5–30 | Calculator Plus. Autocorrect for math. | The app stays |

Left out on purpose, following https://support.google.com/googleplay/android-developer/answer/9866151: "new", version numbers, "free", store badges, calls to action, comparisons and hands. A dot marks touches, like Android's own "Show taps".

Results are the output of the app's own code on `main` (v4.1.0).

## Rendering it again (in `work/`)

```bash
node src/music.mjs track.wav
node src/shoot.js frames frames 4      # needs Playwright
ffmpeg -framerate 60 -i frames/%05d.jpg -i track.wav -c:v libx264 -crf 14 -pix_fmt yuv420p \
  -vf "scale=in_range=full:out_range=tv:out_color_matrix=bt709" -colorspace bt709 -color_primaries bt709 -color_trc bt709 -color_range tv \
  -af "aresample=192000,alimiter=limit=0.63:attack=2:release=60:level=disabled,aresample=48000" \
  -c:a aac -b:a 320k -t 30 -movflags +faststart ../play-store.mp4
```
