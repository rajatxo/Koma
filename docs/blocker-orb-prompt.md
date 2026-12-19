# Prompt for Claude — Koma Blocker page: chained glass orb

Copy everything below the line into Claude, and attach:
- a screenshot of Koma's **Focus** page (the silver pocket watch, dark chains, fog, cream title),
- my hand sketch of a circle crossed by lines with a lock at the crossing.

---

I am building a Jetpack Compose Android app called **Koma** (Kotlin, single Android app module). I need a new visual for the **Blocker** tab. Do not edit or ask for any other files; return one complete Kotlin file I can paste into my project.

## The idea

The Focus page has a silver pocket watch surrounded by dark metal chains, floating in dark fog. The Blocker page should feel like the same world, but be its own object:

**A translucent glass orb wrapped in heavy chains. Where the chains cross in front of the orb sits an old forged padlock. Inside the orb is an antique mechanical timer/clock face, seen through the curved glass.**

The metaphor: focus is a watch you open; blocking is time sealed inside glass and locked. Calm, premium, slightly mysterious — not neon, not cyberpunk, not a game HUD.

## Where it sits — exact

The page title `Blocker` at top-left and the bottom nav capsule are already drawn by my app around your composable. **Do not draw the title, nav, or any title text.**

Your composable fills the full page (`fillMaxSize`) behind those. The orb must sit exactly where the Focus page's pocket watch sits:

```kotlin
// Inside BoxWithConstraints:
val w = maxWidth
val h = maxHeight
val designW = minOf(w, h * 0.60f)          // same as Focus's uiW (phone width; capped on short/wide screens)
val orbCenter = Offset(w.toPx() / 2f, h.toPx() * 0.33f) // same centre as the Focus watch
val orbDiameter = designW.toPx() * 0.72f   // same diameter as the Focus watch case
```

Use the actual `constraints.maxWidth` / `constraints.maxHeight` pixel space for the `Canvas`, and convert the Dp formulas above with `LocalDensity`. Everything scales from `orbDiameter` / screen size; do not hardcode phone pixels. On tablets/foldables the orb stays the same proportional size and centre; chains/fog fill the rest of the screen.

## Art direction

- **Background:** transparent full-screen canvas over the app's near-black page (`#000000` with a very faint glow at the top). Draw your own local atmosphere around the orb: deep petrol/teal-black haze, soft bloom behind the glass, faint drifting fog or dust, chain shadows. It must look intentional at the screen edges, not like a clipped circular vignette.
- **Glass orb:** a real sphere, not a flat circle. Dark smoky teal/glassy interior, visible thickness at the rim, bright cool rim-light on one side, soft top-left highlight, refraction/specular streaks across the curved front, darker at the bottom, subtle inner glow. The timer inside must look *behind* the glass: slightly dimmed/refracted toward the rim, partially crossed by a reflection streak, never pasted on top.
- **Old-style timer inside the orb:** an antique mechanical dial — aged cream/parchment face, muted ink/sepia ticks and numerals, worn brass or aged-steel bezel, thin ornate hands. Make it distinct from the Focus pocket watch (which is silver/white with Arabic numerals): think old barometer/clockwork timer. It can be a 60-second-style dial or 12-hour-style dial — your call — but keep it legible at phone size and not crowded. No digital text, no progress ring, no app UI.
- **Chains:** heavy oxidized dark-iron chain links, each link with rounded metal volume, edge highlights, dark interiors and a little rust/patina variation. Two runs wrap around the orb in front/behind, crossing each other on the front face; some links pass behind the orb's silhouette and emerge at the sides, and the chains continue past the screen edges. Use shadows on the glass so the front chains feel physically in front. Avoid flat outlined clip-art; use layered gradients, highlights and soft shadows.
- **Lock at the crossing:** at the exact point where the two front chains cross sits an old forged padlock (small enough that the timer behind stays readable — around 25–32% of the orb diameter). It should feel heavy and functional: dark aged iron/steel body, thick shackle, visible seam/rivets, a warm brass keyhole or muted gold keyhole detail. Slight hanging tilt if it feels natural. One restrained glint of gold/sage on the metal is welcome. It must clearly read as "locked", and be layered above the chains and glass.
- **Palette:** Koma's palette is black, warm cream, muted sage and a little ginkgo gold:
  - `Canvas #000000`, `Cream #F4F1E8`, `Muted #8B9086`, `Sage #A9C7A4`, `Gold #D9BC7A`
  - Focus fog uses deep petrol/teal blacks around `#080E10`–`#17201D`
  - Aged iron: charcoal/gunmetal with cool silver highlights; timer face: parchment/ivory, sepia ink, aged brass accents.
  Keep saturation low and the lighting moody. One hero object, lots of quiet space.
- **Motion:** slow and restrained so the page feels alive but never busy: faint breathing glow inside the orb, tiny chain sway, a slow glint traveling along one chain link or the lock, optional very slow or frozen timer hands. All motion internal, no tap handlers required. If you animate with a frame loop, keep it cheap. Static fallback should still look finished.

## Technical rules (important)

- Return **exactly one Kotlin file**: `BlockerScreen.kt` (replace the placeholder in our repo at `app/src/main/java/com/rajatxo/koma/ui/screens/BlockerScreen.kt`).
- Package: `com.rajatxo.koma.ui.screens`
- Public entry point:

```kotlin
@Composable
fun BlockerScreen(modifier: Modifier = Modifier)
```

- Keep all helpers/classes `private` in the same file. Do not modify other files.
- Kotlin 2.x, Jetpack Compose BOM **2025.06.00**, `minSdk 29`, `compileSdk 36`, Material 3 available.
- **No new dependencies, no image assets, no XML/vector resources, no remote images, no Lottie, no Coil, no SVG libraries.** Draw everything with Compose `Canvas` / `DrawScope` primitives, gradients, paths, brushes and/or bitmaps you generate procedurally in code.
- Available app symbols if you want them:
  - `KomaColors.Canvas`, `KomaColors.Cream`, `KomaColors.Muted`, `KomaColors.Sage`, `KomaColors.Gold` in `com.rajatxo.koma.ui.theme`
  - `CalSansFamily` in `com.rajatxo.koma.ui.theme` (use for any real text; prefer hand-drawn numerals/ticks for the old dial)
- `Modifier.blur` / `RenderEffect` only behind `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S`; provide a normal-gradient fallback for older APIs.
- Performance matters: this runs on normal phones first. **Do not create large full-resolution bitmaps every frame**; if you pre-render a soft/blurred layer, keep it modest and cache it once in `remember`, never per frame. No `LocalConfiguration.current.screenHeightDp`—follow the `BoxWithConstraints` formulas above. Support tablets/foldables gracefully by filling the whole surface while keeping the orb on the same proportional centre/diameter.
- No text strings required on screen and no buttons. The lock is a visual object, not a control for now.
- No external APIs, no permissions, no side effects beyond optional animation.

## Style test

If someone screenshots the Blocker page next to the Focus page, it should look like two screens from the same app: same dark foggy world, same physical-object realism, same calm premium mood — but clearly a new artifact: **glass, chain, lock, antique timer**.

## What to return

1. The complete `BlockerScreen.kt` file, ready to paste (no TODOs/placeholders).
2. At the end, 3 short lines: anything you assumed, any limitation, and how you kept performance safe.
