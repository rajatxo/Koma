# Phone mock — handover

One job: make the phone drawn inside Koma's "How it works" onboarding screen look like a
real phone, not grey blocks. Three states of the same phone: home screen, social feed,
and the same feed with a Koma nudge on top. It sits on a black page and is about 55% of
the screen height.

You do not need the rest of the app. Everything you must keep is below.

---

## Environment

- Kotlin + Jetpack Compose only, Compose BOM 2025.06.00, minSdk 29, compileSdk 36.
- No new dependencies, no Lottie, no SVG/vector assets, no remote images.
- Dark UI. The page behind the phone is pure black.
- Any text must use `fontFamily = CalSansFamily` (defined in the app theme).
- Draw with `Canvas`/`drawWithContent`/layout primitives. `RenderEffect`/blur is allowed
  only behind `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S`.
- Sizes are fractions of the `unit: Dp` value passed in (≈ one third of screen width),
  never fixed dp, so it scales from a small phone to a tablet.
- The Koma logo asset is `R.drawable.koma_mark` (tri-comma mark, white on transparent).

## Palette already in the app

```kotlin
KomaColors.Sage   // 0xFFB9F6D8-ish mint accent, use sparingly
IntroButton       // Color(0xFF1E1E1E)  — cards / pill background
IntroDim          // Color(0xFF8A8A8A)  — secondary text
Color.Black
```

## Data you get

Real apps from the phone's usage stats, already sorted by time used. Icons are real
`ImageBitmap`s already drawn at 144 px. MeeTube, Chrome, Claude are real installed apps —
never hardcode a name, always use `label` and `icon` from this list.

```kotlin
private data class AppUse(
    val pkg: String,
    val label: String,      // e.g. "MeeTube", "Chrome"
    val icon: ImageBitmap,  // real launcher icon
    val todayMin: Int,      // minutes used today, 0 if unused
    val weekMs: Long,       // foreground time this week
)
```

## The API to keep (exact — the call site is written against it)

```kotlin
@Composable
fun PhoneMock(
    apps: List<AppUse>,          // up to 8, sorted by usage
    focus: AppUse?,              // the app the sentence above the phone is about
    scene: Int,                  // 1 = home, 2 = feed, 3 = feed + nudge
    unit: Dp,
    wallpaper: ImageBitmap? = null, // optional real wallpaper; default: charcoal screen, soft sage glow
    modifier: Modifier = Modifier,  // parent gives fillMaxSize; draw the phone inside
)
```

Everything else in the file is private helpers. Do not rename `AppUse`, do not change the
signature, do not add required parameters. Optional ones with defaults are fine.

## What each scene must show

**Scene 1 — home.** A believable Android home screen: device bezel, punch-hole camera,
status bar (time, wifi/signal/battery), app grid (4 columns), dock, gesture pill. The grid
shows the real icons from `apps` (top 8, no invented names, no blank circles): the `focus`
app — the person's most-used app — sits in the first slot at full colour, slightly lifted
and ringed in sage, as if just tapped. Every other icon stays in place but is faded to
~35% alpha (and a touch desaturated), so the eye lands on number one. A soft sage arrow
may hint at the tap.

**Scene 2 — feed.** The `focus` app opened: its real icon + `label` in a top bar, its real
chrome and accent colour (these are installed apps, e.g. MeeTube), a media card (thumbnail
block), title/handle lines, a row of engagement chips, and a caption block — enough
structure that it reads as that app at a glance. Short textual hints are fine (the app
label, generic counts); do not invent real people's names.
The page behind is dimmed, as if the phone is the only thing lit.

**Scene 3 — nudge.** Same feed, now with a Koma heads-up notification over it: the tri-comma
mark, "Look up for a second • now", and one line using the real number, e.g.
"You have had 43m of MeeTube today. Stretch, sip some water?". Frosted/dark glass card,
rounded corners, soft drop shadow, slide-in. The feed behind should look slightly blurred
or dimmed so the card reads first.

## Realism checklist

- Bezel: outer dark rim, inner screen with its own corner radius and a 1 px highlight along
  the top edge; side buttons can be suggested outside the rim.
- Punch-hole camera, status bar with plausible glyphs, bottom gesture pill.
- A subtle screen gradient/glare, and a faint glow under the phone so it sits in the scene
  rather than floating as a rectangle.
- Real app icons only; generic blocks only where no icon exists.
- Nothing may overflow the frame: clip the screen content, never the bezel shadow.

## What to return

One Kotlin file containing `PhoneMock` with the signature above plus its private helpers.
Keep the package line as `com.rajatxo.koma.ui.screens`. No other file, no build changes.

## Where it sits (target call site)

```kotlin
// Between the title and the "Tap to continue" hint.
Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = unit * 0.07f)) {
    PhoneMock(apps, focus, scene, unit)
}
```

The phone should fill that box's height, keep a phone aspect ratio (≈ 9:19.5), and be
centred horizontally. No tap handling inside the mock — the whole page is the tap target.

## Reference to look at

Attach with this brief: a screenshot of a real Android home screen (theirs), a screenshot of
the feed app they actually use (e.g. MeeTube), and the three current onboarding screenshots.
Match the device proportions and the status bar of the real screenshots, not a stock mockup.
