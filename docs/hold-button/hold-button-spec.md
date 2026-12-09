# Hold-to-commit button: spec for implementation

Give this file together with `hold-to-start-button.html` (lime / cyan) and `hold-to-end-button.html` (red).
The HTML files are working references. Port the behaviour and the numbers to the app's real stack.
Both variants share every timing and layout value. Only the colours and labels differ.

Measured frame by frame from the screen recording. The translucent circle under the finger in that
recording is Android's "Show taps" overlay. It is not part of the UI, so do not build it.

> The Kotlin port lives in `app/src/main/java/com/rajatxo/koma/ui/components/HoldButton.kt`.
> The end variant is already supported there: pass `colors = HoldColors.End` (add it with the red
> values below) and the `Hold to end` labels.

## 1. Look (this is what makes it feel premium; do not flatten it)

Pill shape, height 56dp, radius = height / 2, full width of its container. Layers, bottom to top:

1. **Surface**: solid `#1c1c1e`, 1px inset ring `rgba(255,255,255,.09)`.
2. **Labels (on-surface copy)**: white, weight 500, 16sp.
3. **Fill layer**, masked left to right by progress `p`. The mask edge is soft (feather 30% of width) and
   slanted about 16 degrees (bottom of the edge leads). Inside the mask:
   - Base colour (average of body A and body B).
   - Two **body blobs** (radial gradient, colour in the centre fading to transparent), large, drifting slowly.
   - Three **bottom-glow blobs** hugging the bottom edge, strongest at the centre, drifting sideways.
   - Two **wing blobs** at the upper left and right, about 50% opacity, drifting vertically.
   - **Top vignette**: dark colour, 96% opacity at the top edge, 55% at 17% height, 12% at 36%, clear by 48%.
   - A second copy of the labels in the "on-fill" colour, so text changes colour exactly where the edge passes.
   - While holding, the fill is a little brighter and more saturated than idle (saturate 1.18, brightness 1.07).
4. **Finish layer**: solid white, `Done` label, fades in at completion.
5. **Rim light**: 1px gradient border, `rgba(255,255,255,.55)` at the top to `.10` at the bottom. Drops to 45% opacity while pressed.

All blobs drift forever (translate and scale, 6 to 12s, ease-in-out, alternate, different durations) so the colours keep mixing.
On native, a shader, or a pre-blurred bitmap per blob, is cheaper than a live blur.

### Colours

| Role | START (lime / cyan) | END (red) |
|---|---|---|
| Bottom glow + wings | `#D4FF9C` | `#ff6a2b` (added) |
| Body A | `#9EF9FF` | `#ee0039` |
| Body B | `#B8A6FF` (added) | `#54091b` |
| Base mix (A to B) | 50% | 30% |
| Vignette | `12,14,16` | `30,3,10` |
| Text on lit part | `#0f2412` | `#ffffff` + soft shadow |
| Finish bg / text | `#fff` / `#5a5a5f` | `#fff` / `#54091b` |

## 2. Behaviour and timeline (default hold = 1700ms after the 280ms retract)

States: `idle` -> `pressing` -> `holding` -> `done`, plus `releasing` on an early lift.

| Time | What happens |
|---|---|
| 0 | Finger down. Button shrinks: width 100% to 95%, height 56 to 51dp (spring, ~300ms). Label swap starts: "Hold to start" blurs OUT (opacity 1 to 0, blur 0 to 7px, scale 1 to .94) while "Keep holding..." blurs IN (reverse), 300ms, overlapped. **Continuous vibration starts.** |
| 0 to 280ms | Mesh retracts to the left, `p` 1 to 0, ease-out cubic. The dark surface shows from the right. |
| 280 to 1980ms | `p` 0 to 1 with ease-in-out: `0.55*k + 0.45*smoothstep(k)`. Slow start, fast middle, soft landing. Blobs keep drifting. Vibration keeps running with no gaps. |
| 1980 | Done. Fill flashes brighter and desaturates (saturate .45, brightness 1.4, vignette to 35%), white finish layer fades in over 420ms, "Done" blurs in, button grows back to full size. Vibration stops, then one short success burst. `onComplete()` fires. |
| after | Return to idle after 1600ms (configurable, or stay). |

Early lift or finger moving more than 40dp outside the button: vibration stops immediately, size returns,
label swaps back, mesh re-fills to full over 340ms (ease-out).

Accessibility: keyboard hold (Space / Enter), visible focus ring, reduced motion = no blob drift, no blur (opacity-only swaps), keep the progress fill.

## 3. Haptics (the important part)

**Requirement: the phone vibrates NON-STOP from finger-down until Done appears. Never build this from separate taps or clicks.**
Total buzz length = 280 + holdMs + ~200ms safety. Cancel it the moment the finger lifts or the gesture is cancelled.

### Traps
- Flutter `HapticFeedback.*`, Compose `LocalHapticFeedback`, `expo-haptics` impacts, iOS `UIImpactFeedbackGenerator`: **single clicks only**. They cannot do this.
- Web Vibration API (the HTML prototype) works only in **Chrome on Android**, and Chrome blocks it until the page has had one tap. It does not exist on iPhone or in many in-app viewers. A silent prototype is not proof the idea fails. Test in the real app.
- Android needs `<uses-permission android:name="android.permission.VIBRATE"/>`. Some phones skip vibration when touch vibration is off or battery saver is on.

### Android (Kotlin, API 26+)
```kotlin
class HoldHaptics(ctx: Context) {
  private val vibrator: Vibrator =
    if (Build.VERSION.SDK_INT >= 31)
      (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    else @Suppress("DEPRECATION") ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator

  fun startHold(totalMs: Long) {
    if (vibrator.hasAmplitudeControl()) {
      // 20ms steps, amplitude ramps 40 -> 255, never 0, so there are no gaps
      val steps = (totalMs / 20).toInt().coerceAtLeast(1)
      val timings = LongArray(steps) { 20L }
      val amps = IntArray(steps) { i -> (40 + 215 * i / steps.toFloat()).toInt().coerceIn(1, 255) }
      vibrator.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
    } else {
      vibrator.vibrate(VibrationEffect.createOneShot(totalMs, VibrationEffect.DEFAULT_AMPLITUDE))
    }
  }
  fun success() {
    vibrator.cancel()
    vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(60, 40, 140), intArrayOf(255, 0, 255), -1))
  }
  fun cancel() = vibrator.cancel()
}
```

### Flutter
```dart
// pubspec.yaml: vibration: ^2.0.0
final total = 280 + holdMs + 200;
if (await Vibration.hasVibrator() ?? false) {
  Vibration.vibrate(duration: total, amplitude: 255); // one continuous buzz
}
Vibration.cancel();                                   // on lift / cancel
Vibration.vibrate(pattern: [0, 60, 40, 140]);         // success burst
```

### React Native
```js
import { Vibration } from 'react-native';
Vibration.vibrate(total);      // Android: one continuous buzz
Vibration.cancel();            // Android only
// iOS: Vibration ignores the duration (fixed short buzz) and cancel() does nothing.
// For iOS use a small native module around Core Haptics (below).
```

### iOS (Swift, Core Haptics)
```swift
import CoreHaptics
final class HoldHaptics {
  private var engine: CHHapticEngine?
  private var player: CHHapticAdvancedPatternPlayer?
  func start(duration: TimeInterval) throws {
    guard CHHapticEngine.capabilitiesForHardware().supportsHaptics else { return }
    engine = try CHHapticEngine(); try engine?.start()
    let event = CHHapticEvent(eventType: .hapticContinuous, parameters: [
      CHHapticEventParameter(parameterID: .hapticIntensity, value: 1),
      CHHapticEventParameter(parameterID: .hapticSharpness, value: 0.4),
      CHHapticEventParameter(parameterID: .sustained, value: 1)   // stops the natural fade
    ], relativeTime: 0, duration: duration)
    let ramp = CHHapticParameterCurve(parameterID: .hapticIntensityControl, controlPoints: [
      .init(relativeTime: 0, value: 0.3), .init(relativeTime: duration, value: 1.0)
    ], relativeTime: 0)
    player = try engine?.makeAdvancedPlayer(with: try CHHapticPattern(events: [event], parameterCurves: [ramp]))
    try player?.start(atTime: CHHapticTimeImmediate)
  }
  func stop() { try? player?.stop(atTime: CHHapticTimeImmediate); engine?.stop() }
}
// success: UINotificationFeedbackGenerator().notificationOccurred(.success) after stop()
```

These snippets use standard platform APIs but I could not run them on a device. Test on a real phone.
Expose a `haptics: Boolean` option and respect the system haptics setting.

## 4. Component API (build one, reuse everywhere)

`labels {idle, hold, done}`, `colors {glow, bodyA, bodyB}`, `baseMix`, `vignette`, `onSurface`, `onFill`,
`finishBg`, `finishText`, `holdMs` (default 1700), `haptics`, `resetAfterMs`, `onComplete`, `onCancel`.
