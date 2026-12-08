# Prompt — realistic phone mock for an Android onboarding screen

Copy everything below the line into the other Claude, and attach the screenshots.

---

I am building the onboarding for an Android app called **Koma** (Jetpack Compose, Kotlin).
One screen shows a phone, and I want that phone to look real. Right now it is drawn with
grey blocks and circles and it looks like a wireframe. Rewrite just that phone mock.

You cannot see my project, so everything you need is in this message. Write plain Kotlin +
Jetpack Compose, one file, and I will paste it into my app.

## What the screen is

A black full-screen page. A title sits at the top ("How it works" + a sentence), then the
phone fills the middle ~55% of the screen, then a small "Tap to continue" hint. The page
has three steps, and the same phone shows a different state in each:

1. **Home** — the person's Android home screen. Their most-used apps sit in a 4-column grid
   as real icons. The number-one app is the one the sentence talks about: it is full colour,
   slightly lifted, ringed in the app's mint/sage accent. **Every other icon stays in the
   grid but is faded** (about 35% alpha, slightly desaturated) so the eye lands on the first.
2. **Feed** — that same number-one app is now open. Its real icon and name in a top bar, its
   real accent colour, a media/thumbnail card, title and handle lines, engagement chips, a
   caption block. It must read as that actual app at a glance (the example in my screenshots
   is MeeTube, a real installed YouTube client).
3. **Nudge** — the same feed, dimmed, with a Koma heads-up notification floating on top:
   the Koma tri-comma mark, "Look up for a second • now", and "You have had 43m of MeeTube
   today. Stretch, sip some water?" using the app's real name and real minutes from the data.

Every step is the *same* phone in the *same* place; only the screen content changes.

## The data you get at runtime

The app already reads Android usage stats and passes this list, sorted by time used, with
real launcher icons. Do not invent app names, brands or icons — always use these values.

```kotlin
private data class AppUse(
    val pkg: String,        // package name, unique key
    val label: String,      // e.g. "MeeTube", "Chrome", "Claude"
    val icon: ImageBitmap,  // real launcher icon, already 144x144
    val todayMin: Int,      // minutes used today, 0 = not opened today
    val weekMs: Long,       // foreground milliseconds this week
)
```

The list can be empty, or have one item, or eight. Handle all three without crashing:
show the frame and the grid layout even when there is no icon to draw.

## The exact API to keep

I call it from my page like this, and I am not changing the call:

```kotlin
@Composable
fun PhoneMock(
    apps: List<AppUse>,              // up to 8, sorted, real icons
    focus: AppUse?,                  // the app the sentence is about, may be null
    scene: Int,                      // 1 = home, 2 = feed, 3 = feed + nudge
    unit: Dp,                        // ~ 1/3 of screen width; every size derives from it
    wallpaper: ImageBitmap? = null,  // I may pass the phone's real wallpaper; may be null
    modifier: Modifier = Modifier,
)
```

Rules for the signature: do not rename `AppUse`, do not add required parameters, do not add
another file, do not change the package line: `com.rajatxo.koma.ui.screens`. Private helper
composables/functions in the same file are welcome.

## Environment and limits

- Kotlin + Jetpack Compose, Compose BOM **2025.06.00**, Kotlin 2.x, minSdk **29**, compileSdk 36.
- Compose Material 3 and `androidx.compose.material.icons` **core** are available. Core icons
  include: `Home`, `Search`, `Person`, `PlayArrow`, `Star`, `ThumbUp`, `Favorite`, `Lock`,
  `Email`, `DateRange`, `Close`, `Menu`, `MoreVert`, `Settings`, `Share`, `Add`, `Check`.
  Anything outside that set must be drawn with `Canvas` instead.
- No new dependencies. No Coil, no Lottie, no SVG, no vector XML, no remote images,
  no `painterResource` except `R.drawable.koma_mark` (my existing white tri-comma logo).
- `Modifier.blur` / `RenderEffect` only behind `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S`;
  below that fall back to removing the effect.
- Every `Text` must set `fontFamily = CalSansFamily` (my theme font). Sizes in `sp` derived
  from `unit.value * fraction`, never fixed.
- The page behind is pure black. The phone is the only lit object.
- No tap handlers inside the mock: the whole page is the tap target. Animations are fine
  (a nudge sliding in, the highlighted icon easing up), but they must be internal.

## Colours already in my app

```kotlin
val KomaSage  = Color(0xFFB9F6D8)   // mint accent, use sparingly
val IntroButton = Color(0xFF1E1E1E) // dark card / pill
val IntroDim  = Color(0xFF8A8A8A)   // secondary text
```

## How it is used on the page

```kotlin
Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = unit * 0.07f)) {
    PhoneMock(apps = apps, focus = topApp, scene = scene, unit = unit)
}
```

So: fill that box's height, keep a phone aspect ratio (~9:19.5), centre it horizontally,
and let the bezel/shadow fit inside. Do not assume a fixed height.

## Realism checklist

- Outer bezel: dark rim, inner screen with its own corner radius, a 1px top highlight,
  suggested side buttons, a soft glow/shadow under the phone so it sits in the scene.
- Punch-hole front camera, a believable status bar (time like 6:44, wifi/signal/battery
  glyphs), a bottom gesture pill.
- Screen content clipped by the screen's rounded rect (icons must not spill over the bezel).
- Real app icons only, masked to their circle/rounded-square shape; no blank grey circles.
- Scene 2/3: the feed must look like the *actual* app in my screenshots (dark video app
  chrome, its accent colour), not a generic list of grey boxes.
- The nudge card: dark frosted glass, generous corner radius, soft drop shadow, laid over a
  dimmed feed, with the tri-comma mark on the left.
- It must look right at 360dp width and on a tall 20:9 phone, and must not overflow when
  the available height is short.

## What to return

Exactly one Kotlin file (`.kt`): `PhoneMock` with the signature above plus its private
helpers, ready to paste. At the end, list anything you changed or assumed in 3 lines.

## What I will attach

- Three screenshots of the current onboarding page (home grid, feed, nudge).
- One screenshot of my real Android home screen.
- One screenshot of the feed app (MeeTube) so you can copy its real chrome and accent.
