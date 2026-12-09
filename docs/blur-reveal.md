# The blur reveal

The travelling blur that every line of onboarding copy uses.

**The file:** [`app/src/main/java/com/rajatxo/koma/ui/components/RevealText.kt`](../app/src/main/java/com/rajatxo/koma/ui/components/RevealText.kt)

Copy that one file into any Compose project and it works — it has no imports from
Koma, pulls its font from `LocalTextStyle`, and has no resources of its own.

---

## What it looks like

A sentence is revealed left to right, one glyph at a time, at a steady pace:

- behind the leading edge the text is already perfectly sharp;
- at the edge there is a soft smear about two letters wide that tightens into each
  glyph as the edge passes it;
- line 1 finishes, then line 2, then line 3;
- when the last line lands the text becomes a plain, static text node — no layers,
  no animation, nothing left running.

It is a *travelling edge*, not a haze over the whole line.

## How it works

A single `Animatable(0f..1f)` is the only animation state. It is read in the **draw
phase** only, so a reveal causes zero recomposition and zero layout.

Per layout we cache, once:

- `Geo` — every glyph's left/right box, each line's band and first glyph, and a
  "virtual timeline" in glyph units (`vs[l]` is where line `l` starts).
- A blurred copy of the same text, drawn **once** into a `GraphicsLayer` with a
  fixed `BlurEffect`. The radius never animates, so Android rasterises it once
  instead of re-blurring every frame.

Per frame we then draw only:

1. the live sharp text, clipped by a horizontal `DstIn` gradient positioned at the
   edge (`sharp`), which fades from opaque behind the edge to 0 at it;
2. the pre-blurred layer, clipped by a second, narrower `DstIn` gradient centred on
   the edge (`soft`) — the smear.

Both masks are *continuous pixel-space gradients*, translated to the current glyph.
That is why the smear is smooth instead of stepping letter by letter.

The gradient is built in `drawWithCache`, the mask rects are precomputed, and
nothing allocates in the hot path beyond the two `saveLayer` calls.

### Older Android

`RenderEffect` needs Android 12 (API 31). On 29–30 the blurred layer is skipped and
the same travelling wipe reveals the sharp text on its own — a clean fade-in edge,
no blur.

### Settled text

When the clock reaches the end, the modifier is dropped entirely and the composable
returns a plain `BasicText`. A finished page costs exactly what normal text costs.

---

## Usage

```kotlin
RevealText(
    text = "Almost on autopilot,\nyou open Telegram.",
    fontSize = (unit.value * 0.068f).sp,
    lineHeight = (unit.value * 0.09f).sp,
    delayMillis = 300,
)
```

| Parameter | Meaning |
|---|---|
| `text` | Sentences with `\n` for hard line breaks. Wraps and centres like `Text`. |
| `fontSize` | `TextUnit` (use `.sp`). |
| `start` | Hold at the start (`false`) until the page is ready. |
| `delayMillis` | Wait before the first letter. |
| `instant` | Already settled — no animation at all. |
| `color` | Flat colour. |
| `gradient` | `List<Color>` painted as a linear gradient instead of `color`. |
| `highlight` / `highlightColor` | Recolour one phrase (a span, so it does not break a gradient elsewhere). |
| `fontFamily` | Defaults to `LocalTextStyle.current.fontFamily`, i.e. the app's font. |
| `maxBlur` | Softness of the smear. 5.dp by default, 10.dp for a big hero line. |
| `charMs` | How long one letter takes to go from smear to sharp. 220 ms default. |
| `staggerMs` | Gap between one letter and the next. Defaults to `staggerFor(length)`. |

`revealMs(text)` returns how long a line takes, so callers can chain the next line
after it. `staggerFor(length)` spreads long sentences so they never take more than
`REVEAL_BUDGET_MS`.

## Tuning

Everything that shapes the timing is at the top of the file:

- `REVEAL_CHAR_MS` — per-letter duration (lower = crisper, more frantic).
- `REVEAL_BUDGET_MS` — a ceiling on a whole sentence.
- `REVEAL_MIN_STAGGER` / `REVEAL_MAX_STAGGER` — the stagger range.

The smear width is `zone = charMs / staggerMs × 0.3` glyphs, clamped to 1..4. Raise
the `0.3f` for a wider, softer edge; lower it for a tighter one.

## Cost notes

- Two offscreen layers while a reveal runs, one of them blurred at a fixed radius.
- One animation clock per line, independent of the others.
- Nothing per letter in the hot path, unlike a per-glyph alpha/rect loop.

If a device still struggles, the levers in order are: smaller `maxBlur`, larger
`staggerMs` (fewer letters in flight), or `maxBlur = 0.dp` for the alpha-only wipe.
