# ASCII Eye

Android live wallpaper: a black screen with a black-and-white eye drawn from ASCII
characters. The eye follows your finger, blinks every 2.5–6.5 s and drifts back to
the centre about 2.5 s after you lift the finger.

Kotlin, `WallpaperService` + `Engine`, plain `Canvas` text drawing. minSdk 26,
no WebView, no third-party libraries, no Compose.

## Port notes

The renderer is a 1:1 port of the reference HTML/JS: same `shade(u,v)`,
same ramp `' .:-=+*#%@'`, same gaze/blink/smoothing constants.

| JS | Android |
| --- | --- |
| `cols = round(W/3.4)` | same, clamped 90..260, divided by the density setting |
| `cw = W/cols`, `fs = cw/0.6`, `ch = fs*1.15` | same |
| `letter-spacing = cw - charWidth` | `Paint.setLetterSpacing((cw - measureText("M")) / fontSize)` |
| per-row `<pre>` text | one `drawText` per row on a monospace `Paint` |
| `requestAnimationFrame` | `Handler` loop at the fps setting (default 30), stopped when not visible |

## Touches

`setTouchEventsEnabled(true)` plus `onTouchEvent`. Many launchers do not forward
touches to live wallpapers, so `onCommand("android.wallpaper.tap")` taps are
forwarded too, and there is an accelerometer tilt fallback (on by default,
switchable in settings).

## Build

CI builds a debug-signed release APK on every push:

```
gh run list --workflow=build.yml
gh run watch <id>
gh run download <id> -n ascii-eye-apk -D apk
adb install -r apk/ascii-eye.apk
```

Then: long-press the home screen → Wallpapers → Live wallpapers → **ASCII Eye** →
Set wallpaper.

## Settings

Grid density, frame-rate limit (10–60 fps) and the tilt fallback. Stored in the
`ascii_eye` shared preferences, read on every wallpaper start.
