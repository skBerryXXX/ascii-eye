# ASCII Eye — three character-drawn live wallpapers

Android live wallpapers: everything is drawn from characters on a black screen.
One APK, three wallpapers in the system live-wallpaper list:

| Wallpaper | What moves |
| --- | --- |
| **ASCII Eye** | A realistic black-and-white eye drawn from ASCII. Looks toward the finger, blinks every 2.5–6.5 s, drifts back to the centre ~2.5 s after release. |
| **ASCII Spider** | A grey black-widow-style spider on a delicate orb web (spokes + logarithmic spiral, dew beads, silk shimmer). It walks after the direction you tilt the phone (or tap, if the launcher forwards taps), and its legs step while it moves. |
| **ASCII Rain** | Sparse ASCII rain. Tilt shifts the wind, drops fall at different speeds in three depth layers. |

Kotlin, `WallpaperService` + `Engine`, plain `Canvas` text. minSdk 26, no WebView,
no Compose, no third-party libraries.

## Shared engine

`AsciiSurface` builds the character grid in **dp** (so the cell size matches the
browser reference: on a 1080 px/393 dp phone that is 116×134 cells and ~15 px
monospace), and draws one `drawText` per row with `Paint.setLetterSpacing` so the
character advance equals the cell width.

`Scene` is the per-wallpaper maths: `update()` once per frame, `shade(u, v)` for
every cell. `u, v` are screen coordinates in units of `0.38 × width / 2`, so
`hypot(u, v)` is a true circle. Every scene gets `t`, `dt`, smoothed gaze `gx/gy`
(-1..1 from tilt or touch), `vHalf`, `cellU`, `cellV`.

Scenes are built from **soft distance fields** (gaussians as wide as a character
cell) instead of hairline geometry: at a 1 × 2.2 cell aspect a 1-pixel line either
breaks into dashes or eats a whole row, while a soft field stays continuous and
reads as shading.

## Input

Touches (`setTouchEventsEnabled`, `onTouchEvent`, `onCommand("android.wallpaper.tap")`)
plus an accelerometer tilt fallback that is **on by default**, because most
launchers never forward touches to live wallpapers on the home screen. Gaze decays
to the centre 2.5 s after the last input.

## Build

CI builds a debug-signed release APK on every push:

```
gh run list --workflow=build.yml
gh run watch <id>
gh run download <id> -n ascii-eye-apk -D apk
adb install -r apk/ascii-eye.apk
```

Then: long-press the home screen → Wallpapers → Live wallpapers → pick one.

## Settings

Grid density, frame-rate limit (10–60 fps), tilt fallback on/off. Stored in the
`ascii_eye` shared preferences and re-read whenever a wallpaper becomes visible.

## Tools

`tools/scenes.js` is the JavaScript prototype of every scene (the Kotlin classes
are transcriptions), `tools/scenegen.js` renders a scene into an ASCII grid and
`tools/render.py` turns that grid into a PNG preview.
`tools/check.js` compares the eye port against the original HTML reference.
