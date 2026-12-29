package com.rajatxo.koma.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import java.util.Calendar
import kotlinx.coroutines.delay

/** Hand angles in degrees, clockwise from 12 o'clock. */
@Immutable
data class WatchHandAngles(val hour: Float, val minute: Float, val second: Float) {
    companion object {
        fun of(hour: Int, minute: Int, second: Int) = WatchHandAngles(
            hour = (hour % 12) * 30f + minute * 0.5f + second / 120f,
            minute = minute * 6f + second * 0.1f,
            second = second * 6f,
        )
    }
}

/** The current local time as hand angles, updated once a second. */
@Composable
fun rememberCurrentHandAngles(): State<WatchHandAngles> {
    fun now(): WatchHandAngles = Calendar.getInstance().run {
        WatchHandAngles.of(get(Calendar.HOUR_OF_DAY), get(Calendar.MINUTE), get(Calendar.SECOND))
    }
    return produceState(initialValue = now()) {
        while (true) {
            delay(1000L - System.currentTimeMillis() % 1000L)
            value = now()
        }
    }
}

/**
 * Silver pocket watch wrapped in teal-lit metal vines, with a torn opening over a glowing dial.
 * Transparent everywhere else, with no chain, background or ground shadow.
 *
 *     val time by rememberCurrentHandAngles()
 *     MetallicPocketWatch(handAngles = { time }, watchWidth = maxWidth * 0.72f)
 *
 * The case and dial are drawn once and kept in their own layer. Only the light
 * hand layer redraws when the time changes, without recomposing.
 *
 * Needs Android 13 (API 33) for RuntimeShader. Draws nothing on older versions.
 *
 * @param handAngles read while drawing, so changing it never recomposes the watch
 * @param watchWidth overall width, sized as a fraction of maxWidth; height follows (width x 1.4)
 * @param metallicIntensity contrast of the reflections: 0 = satin, 1 = default, about 1.5 = hard chrome
 * @param dialIllumination brightness of the dial grid: 0 = off, 1 = default
 * @param tealAccent teal in the vines: 0 = plain silver, 1 = default
 */
@Composable
fun MetallicPocketWatch(
    handAngles: () -> WatchHandAngles,
    watchWidth: Dp,
    modifier: Modifier = Modifier,
    metallicIntensity: Float = 1f,
    dialIllumination: Float = 1f,
    tealAccent: Float = 1f,
) {
    val sized = modifier.width(watchWidth).aspectRatio(WATCH_ASPECT)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Box(sized) {
            WatchBody(metallicIntensity.coerceIn(0f, 2f), dialIllumination.coerceIn(0f, 2f), tealAccent.coerceIn(0f, 2f))
            WatchHands(handAngles, metallicIntensity.coerceIn(0f, 2f))
        }
    } else {
        Spacer(sized)
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun WatchBody(metal: Float, glow: Float, teal: Float) {
    val shader = remember { RuntimeShader(COMMON_AGSL + BODY_AGSL) }
    Spacer(
        Modifier
            .fillMaxSize()
            // Offscreen: the expensive metal is rendered once, then reused as a texture.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                shader.setFloatUniform("uSize", size.width, size.height)
                shader.setFloatUniform("uMetal", metal)
                shader.setFloatUniform("uGlow", glow)
                shader.setFloatUniform("uTeal", teal)
                shader.setFloatUniform("uRim", OPENING)
                val brush = ShaderBrush(shader)
                onDrawBehind { drawRect(brush) }
            }
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun WatchHands(handAngles: () -> WatchHandAngles, metal: Float) {
    val shader = remember { RuntimeShader(COMMON_AGSL + HANDS_AGSL) }
    val angles by rememberUpdatedState(handAngles)
    Spacer(
        Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawBehind {
                val a = angles()
                shader.setFloatUniform("uSize", size.width, size.height)
                shader.setFloatUniform("uMetal", metal)
                shader.setFloatUniform("uRim", OPENING)
                shader.setFloatUniform("uAngles", a.hour.rad(), a.minute.rad(), a.second.rad())
                drawRect(ShaderBrush(shader))
            }
    )
}

private fun Float.rad(): Float = Math.toRadians(toDouble()).toFloat()

private const val WATCH_ASPECT = 1f / 1.4f

// Outline of the torn opening: 44 x,y points, dial centre at 0,0 and case radius about 1.
private val OPENING = floatArrayOf(
    -0.108f, 0.748f, -0.041f, 0.697f, 0.024f, 0.627f, 0.092f, 0.563f,
    0.166f, 0.509f, 0.244f, 0.467f, 0.328f, 0.444f, 0.416f, 0.443f,
    0.504f, 0.45f, 0.586f, 0.448f, 0.655f, 0.426f, 0.703f, 0.377f,
    0.737f, 0.302f, 0.76f, 0.209f, 0.763f, 0.107f, 0.737f, 0.002f,
    0.705f, -0.109f, 0.684f, -0.226f, 0.656f, -0.328f, 0.599f, -0.396f,
    0.511f, -0.438f, 0.4f, -0.468f, 0.281f, -0.502f, 0.17f, -0.552f,
    0.074f, -0.614f, -0.006f, -0.674f, -0.093f, -0.71f, -0.204f, -0.705f,
    -0.325f, -0.668f, -0.433f, -0.612f, -0.521f, -0.542f, -0.584f, -0.461f,
    -0.616f, -0.362f, -0.616f, -0.24f, -0.598f, -0.109f, -0.578f, 0.016f,
    -0.573f, 0.147f, -0.589f, 0.293f, -0.59f, 0.433f, -0.542f, 0.543f,
    -0.46f, 0.626f, -0.365f, 0.687f, -0.271f, 0.731f, -0.184f, 0.756f,
)

// Shared by both shaders: coordinates, noise, opening shape, studio reflections.
private const val COMMON_AGSL = """
uniform float2 uSize;
uniform float uMetal;   // reflection strength, 1 = default

uniform float2 uRim[44]; // outline of the torn opening

// Pixels -> watch space: dial centre at the origin, y up, case radius about 1.
float watchUnit() { return min(uSize.x / 2.10, uSize.y / 2.94); }
float2 watchSpace(float2 frag) {
    float2 p = (frag - 0.5 * uSize) / watchUnit();
    return float2(p.x, 0.41 - p.y);
}

float3 lightDir() { return normalize(float3(-0.48, 0.66, 0.62)); }

float hash3(float3 p) {
    p = fract(p * float3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

float corner(float3 i, float3 f, float3 o) {
    float3 c = i + o;
    float3 g = float3(hash3(c), hash3(c + 19.19), hash3(c + 47.77)) * 2.0 - 1.0;
    return dot(g, f - o);
}

// Smooth 3D gradient noise, roughly -0.7..0.7.
float gnoise(float3 p) {
    p += 60.0;
    float3 i = floor(p);
    float3 f = p - i;
    float3 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    float a = mix(corner(i, f, float3(0.0, 0.0, 0.0)), corner(i, f, float3(1.0, 0.0, 0.0)), u.x);
    float b = mix(corner(i, f, float3(0.0, 1.0, 0.0)), corner(i, f, float3(1.0, 1.0, 0.0)), u.x);
    float c = mix(corner(i, f, float3(0.0, 0.0, 1.0)), corner(i, f, float3(1.0, 0.0, 1.0)), u.x);
    float d = mix(corner(i, f, float3(0.0, 1.0, 1.0)), corner(i, f, float3(1.0, 1.0, 1.0)), u.x);
    return mix(mix(a, b, u.y), mix(c, d, u.y), u.z);
}

// Studio reflected by the metal: overhead softbox, side strips, dark flags between them.
float studio(float3 d) {
    float v = 0.30 + 0.26 * d.y;
    v += 0.30 * smoothstep(0.55, 1.0, d.z);
    v += 1.75 * smoothstep(0.70, 0.90, dot(d, normalize(float3(-0.50, 0.72, 0.48))));
    v += 0.95 * smoothstep(0.86, 0.95, dot(d, normalize(float3(0.86, 0.30, 0.42))));
    v += 0.50 * smoothstep(0.80, 0.97, dot(d, normalize(float3(-0.72, -0.60, 0.34))));
    v += 0.32 * smoothstep(0.84, 0.97, dot(d, normalize(float3(0.35, -0.85, 0.40))));
    float flag = smoothstep(0.17, 0.05, abs(d.y - 0.10 - 0.35 * d.x)) * smoothstep(0.96, 0.70, d.z);
    v *= 1.0 - 0.80 * flag;
    v *= 1.0 - 0.40 * smoothstep(0.1, -0.7, d.z);
    return max(v, 0.02);
}

// Cool silver: shadows lean graphite blue, highlights go neutral white.
float3 silver(float3 n, float occ, float lit) {
    float3 r = reflect(float3(0.0, 0.0, -1.0), n);
    float e = studio(r);
    e = 0.42 + (e - 0.42) * uMetal;
    float dif = max(dot(n, lightDir()), 0.0);
    float v = max(e, 0.015) * mix(0.55, 1.0, lit) + 0.16 * dif * lit;
    v *= occ;
    float3 tint = mix(float3(0.74, 0.90, 1.00), float3(0.97, 1.0, 1.01), smoothstep(0.05, 0.85, v));
    float hot = pow(max(dot(n, normalize(lightDir() + float3(0.0, 0.0, 1.0))), 0.0), 220.0);
    return v * tint + 1.3 * hot * lit * occ * uMetal;
}

float3 finish(float3 c) {
    c = max(c, 0.0);
    c = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14);
    return pow(clamp(c, 0.0, 1.0), float3(1.0 / 2.2));
}

// Premultiplied "src over dst".
float4 over(float4 dst, float3 c, float a) { return float4(c * a, a) + dst * (1.0 - a); }

float corner2(float2 i, float2 f, float2 o) {
    float3 c = float3(i + o, 5.0);
    return dot(float2(hash3(c), hash3(c + 31.31)) * 2.0 - 1.0, f - o);
}

float gnoise2(float2 p) {
    p += 80.0;
    float2 i = floor(p);
    float2 f = p - i;
    float2 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    return mix(mix(corner2(i, f, float2(0.0, 0.0)), corner2(i, f, float2(1.0, 0.0)), u.x),
               mix(corner2(i, f, float2(0.0, 1.0)), corner2(i, f, float2(1.0, 1.0)), u.x), u.y);
}

// Signed distance to the opening: negative over the dial, positive over metal.
float opening(float2 p) {
    p += 0.050 * float2(gnoise2(p * 6.0 + 2.0), gnoise2(p * 6.0 + 15.0));
    float2 vj = uRim[43];
    float d = dot(p - uRim[0], p - uRim[0]);
    float s = 1.0;
    for (int i = 0; i < 44; i++) {
        float2 vi = uRim[i];
        float2 e = vj - vi;
        float2 w = p - vi;
        float2 b = w - e * clamp(dot(w, e) / dot(e, e), 0.0, 1.0);
        d = min(d, dot(b, b));
        bool a1 = p.y >= vi.y;
        bool a2 = p.y < vj.y;
        bool a3 = e.x * w.y > e.y * w.x;
        if ((a1 && a2 && a3) || (!a1 && !a2 && !a3)) { s = -s; }
        vj = vi;
    }
    return s * sqrt(d) + 0.022 * gnoise2(p * 11.0);
}
"""

// Everything that stands still: case, vines, dial, crown, collar, ring.
private const val BODY_AGSL = """
uniform float uGlow;    // dial illumination, 1 = default
uniform float uTeal;    // teal light in the vines, 1 = default

const float TAU = 6.2831853;
const float DIAL = 0.765;
const float CASE = 0.985;

// ---------- Silver case ----------

// Flattens the ball, so the pattern bunches up towards the silhouette like it should.
float2 unwrap(float2 p) {
    float r = length(p) + 1e-5;
    return p / r * asin(min(r / 1.04, 1.0));
}

// Slow dents in the polished skin.
float skin(float2 p) {
    float2 q = unwrap(p);
    return 0.075 * gnoise2(q * 2.6 + 3.0) + 0.006 * gnoise2(q * 5.5 + 9.0);
}

// Zero along the borders of warped cells: a branching, interconnected web.
float webField(float2 p) {
    float2 q = unwrap(p) * 4.9 + 2.0;
    q += 0.95 * float2(gnoise2(q * 0.9 + 11.0), gnoise2(q * 0.9 + 37.0));
    q += 0.24 * float2(gnoise2(q * 2.3 + 5.0), gnoise2(q * 2.3 + 23.0));
    float2 i = floor(q);
    float f1 = 9.0;
    float f2 = 9.0;
    for (int k = 0; k < 9; k++) {
        float fk = float(k);
        float2 o = float2(mod(fk, 3.0), floor(fk / 3.0)) - 1.0;
        float3 id = float3(i + o + 80.0, 2.0);
        float d = length(i + o + 0.1 + 0.8 * float2(hash3(id), hash3(id + 27.1)) - q);
        if (d < f1) { f2 = f1; f1 = d; } else if (d < f2) { f2 = d; }
    }
    return f2 - f1;
}

// Loose curling strands laid between and over the web.
float curlField(float2 p) {
    float2 q = unwrap(p) * 5.6 + 19.0;
    q += 1.05 * float2(gnoise2(q * 0.8 + 11.0), gnoise2(q * 0.8 + 37.0));
    q += 0.12 * float2(gnoise2(q * 2.0 + 5.0), gnoise2(q * 2.0 + 23.0));
    return gnoise2(q);
}

float strand(float2 p, float kind) { return kind < 0.5 ? webField(p) : curlField(p); }

// A meandering tube. Returns xy = direction across it, z = position across (0 centre,
// 1 edge, more = outside), w = half width.
float4 vine(float2 p, float kind) {
    const float e = 0.0015;
    float a = strand(p, kind);
    float2 g = float2(strand(p + float2(e, 0.0), kind) - a, strand(p + float2(0.0, e), kind) - a) / e;
    float gl = max(length(g), 1e-4);
    float d = abs(a) / max(gl, 3.2);
    float2 q = unwrap(p);
    float n = gnoise2(q * 2.9 + 8.0 + kind * 21.0);
    float grow = kind < 0.5 ? smoothstep(-0.30, -0.12, n) : smoothstep(-0.02, 0.14, n);
    float w = 0.0185 * grow * (1.0 + 0.55 * gnoise2(q * 11.0 + kind * 9.0)) * mix(1.0, 0.72, smoothstep(0.75, 0.97, length(p)));
    return float4(g / gl * sign(a), d / (w + 1e-4), w + 1e-4);
}

float3 tealLight() { return float3(0.045, 0.50, 0.58); }

// Lays one tube over what is already there, with contact shadow and teal in the crease.
float3 layVine(float3 c, float4 v, float shadow, float3 n0, float px) {
    float aa = px / v.w;
    float on = smoothstep(0.004, 0.009, v.w);
    float outside = max(v.z - 1.0, 0.0) * v.w;
    c *= 1.0 - 0.78 * on * exp(-outside * 110.0);
    c *= 1.0 - 0.45 * on * shadow;
    c += tealLight() * 0.22 * uTeal * on * exp(-outside * 170.0);
    float a = on * smoothstep(1.0 + aa, 1.0 - aa, v.z);
    if (a > 0.0) {
        float x = min(v.z, 0.98);
        float3 n = normalize(n0 * sqrt(1.0 - x * x) + float3(v.xy * x, 0.0) * 1.05);
        float3 m = silver(n, 1.0, 1.0);
        float side = smoothstep(0.12, 0.72, x);
        m = mix(m, m * float3(0.12, 0.62, 0.68) + tealLight() * 0.24, side * 0.94 * min(uTeal, 1.0));
        m *= 1.0 - 0.70 * smoothstep(0.72, 1.0, x);
        c = mix(c, m, a);
    }
    return c;
}

float4 caseLayer(float2 p, float px, float4 dst) {
    float r = length(p);
    float gap = opening(p);
    if (gap < -0.03) { return dst; }
    const float e = 0.003;
    float2 g = float2(opening(p + float2(e, 0.0)) - gap, opening(p + float2(0.0, e)) - gap);
    g /= max(length(g), 1e-5);

    float2 L2 = normalize(lightDir().xy);
    float4 v1 = vine(p, 0.0);
    float4 v2 = vine(p, 1.0);
    float4 rope = float4(g * sign(gap - 0.010), abs(gap - 0.010) / 0.0110, 0.0110);

    // Silhouette: the ball, plus vines standing slightly proud of it.
    float bump = 0.007 * max(max(smoothstep(1.2, 0.3, v1.z) * smoothstep(0.004, 0.009, v1.w),
                                 smoothstep(1.2, 0.3, v2.z) * smoothstep(0.004, 0.009, v2.w)), 0.0);
    float a = smoothstep(-px, px, CASE + bump - r) * smoothstep(-px, px, gap + 0.004);
    if (a <= 0.0) { return dst; }

    float h = skin(p);
    float2 dent = float2(skin(p + float2(e, 0.0)) - h, skin(p + float2(0.0, e)) - h) / e;
    float rr = min(r / 1.005, 0.995);
    float3 n0 = float3(p / max(r, 1e-4) * rr * rr * 0.96, 0.0);
    n0.z = sqrt(1.0 - dot(n0.xy, n0.xy));
    float lip = smoothstep(0.055, 0.0, gap);
    float3 n = normalize(n0 + float3(-dent * 1.15 - g * lip * 0.55, 0.0));

    float occ = 1.0 - 0.35 * smoothstep(0.88, 1.0, r);
    float3 c = silver(n, occ, 1.0);

    // Large dark studio shapes mirrored in the skin, bent by the dents.
    float2 m = unwrap(p) * 1.9 + n.xy * 0.45;
    c *= mix(0.13, 1.08, smoothstep(-0.17, 0.02, gnoise2(m + 6.0)));

    float s1 = smoothstep(1.3, 0.5, vine(p + L2 * 0.019, 0.0).z);
    float s2 = smoothstep(1.3, 0.5, vine(p + L2 * 0.021, 1.0).z);
    c = layVine(c, v1, s1, n0, px);
    c = layVine(c, v2, s2, n0, px);
    c = layVine(c, rope, 0.0, n0, px);
    return over(dst, c, a);
}

// ---------- Dial ----------

float stroke(float d, float w, float px) { return smoothstep(w + px, w - px, abs(d)) * min(1.0, w / (0.5 * px)); }
float band(float r, float a, float b, float px) { return smoothstep(-px, px, r - a) * smoothstep(-px, px, b - r); }
// Distance to the nearest of n evenly spaced spokes.
float spoke(float ang, float n, float r) {
    return (abs(fract(ang * n / TAU + 0.5) - 0.5)) * TAU / n * r;
}
float ring(float r, float rad, float w, float px, float glow) {
    float d = abs(r - rad);
    return stroke(d, w, px) + glow * exp(-d * 70.0);
}

float4 dialLayer(float2 p, float px, float4 dst) {
    float r = length(p);
    float a = smoothstep(px, -px, r - 0.86);
    if (a <= 0.0) { return dst; }
    float ang = atan(p.x, p.y);
    float2 dir = p / max(r, 1e-4);

    float3 base = mix(float3(0.0040, 0.0270, 0.0310), float3(0.0018, 0.0105, 0.0125), smoothstep(0.45, DIAL, r));

    // Glowing core: a polar grid whose cells light up unevenly.
    float g = 0.0;
    float core = smoothstep(0.545, 0.505, r);
    float2 cell = float2(floor(r * 34.0), floor(ang * 72.0 / TAU + 36.0));
    float rnd = hash3(float3(cell, 3.0));
    float patchy = 0.5 + 0.9 * gnoise2(p * 5.0 + 4.0);
    float fill = (0.14 + 0.34 * rnd * rnd * rnd + 0.62 * max(patchy - 0.42, 0.0)) * core;
    fill += 0.75 * exp(-r * r * 22.0);
    fill *= 1.0 - 0.45 * smoothstep(0.36, 0.52, r);
    float rings = abs(fract(r * 34.0 + 0.5) - 0.5) / 34.0;
    float glint = 0.45 + 0.75 * hash3(float3(cell.x, floor(ang * 14.0 / TAU + 7.0), 8.0));
    g += 0.62 * stroke(rings, 0.0028, px) * core * step(0.05, r) * glint;
    g += 0.48 * stroke(spoke(ang, 72.0, r), 0.0020, px) * core * smoothstep(0.05, 0.12, r);
    g += 0.18 * stroke(spoke(ang, 144.0, r), 0.0009, px) * band(r, 0.33, 0.52, px);
    g += 0.75 * smoothstep(0.0065, 0.0015, max(rings, spoke(ang, 72.0, r))) * core * step(0.62, rnd) * step(0.1, r);
    g += 0.70 * ring(r, 0.462, 0.0030, px, 0.20) + 0.60 * ring(r, 0.500, 0.0022, px, 0.10);
    g += 0.90 * ring(r, 0.545, 0.0034, px, 0.24);

    // Twenty-four spokes ending in small indicators
    g += 0.72 * stroke(spoke(ang, 24.0, r), 0.0026, px) * band(r, 0.30, 0.572, px);
    g += 0.14 * exp(-spoke(ang, 24.0, r) * 110.0) * band(r, 0.30, 0.572, 0.02);
    float id = floor(ang * 24.0 / TAU + 0.5);
    float a24 = (fract(ang * 24.0 / TAU + 0.5) - 0.5) * TAU / 24.0;
    float2 c24 = float2(sin(a24), cos(a24)) * r - float2(0.0, 0.590);
    float major = step(abs(fract(id * 0.5 + 0.25) - 0.25), 0.1);
    float o1 = stroke(length(c24) - 0.0150, 0.0032, px) + 0.22 * exp(-abs(length(c24) - 0.0150) * 90.0);
    float o2 = smoothstep(px, -px, length(c24) - 0.0062);
    g += mix(0.60 * o2, 0.88 * o1, major);

    // Quiet outer field
    g += 0.50 * ring(r, 0.668, 0.0018, px, 0.07);
    g += 0.13 * stroke(spoke(ang, 24.0, r), 0.0011, px) * band(r, 0.612, DIAL, px);
    g += 0.24 * stroke(spoke(ang, 120.0, r), 0.0010, px) * band(r, 0.668, 0.682, px);
    g += 0.34 * stroke(spoke(ang, 24.0, r), 0.0016, px) * band(r, 0.668, 0.696, px);
    g += 0.16 * ring(r, 0.735, 0.0010, px, 0.0);

    float3 c = base;
    c += mix(float3(0.025, 0.36, 0.40), float3(0.42, 0.95, 0.95), clamp(fill * 0.95, 0.0, 1.0)) * fill * 1.25 * uGlow;
    c += mix(float3(0.05, 0.52, 0.56), float3(0.52, 1.0, 1.0), clamp(g * 0.9, 0.0, 1.0)) * g * 0.95 * uGlow;
    c += float3(0.004, 0.050, 0.055) * uGlow * smoothstep(0.75, 0.45, r);

    // Pale glassy bezel, seen where the opening is widest
    float bz = clamp((r - 0.790) / 0.026, -1.0, 1.0);
    float ba = smoothstep(px, -px, abs(r - 0.790) - 0.026);
    if (ba > 0.0) {
        float3 n = normalize(float3(-dir * (0.45 + 0.45 * bz), 0.75));
        c = mix(c, (silver(n, 0.9, 1.0) * 0.8 + 0.25) * float3(0.42, 0.86, 0.88), ba);
    }
    c = mix(c, float3(0.003, 0.010, 0.012), smoothstep(-px, px, r - 0.816));

    // The torn metal overhead shades the dial.
    float2 L2 = normalize(lightDir().xy);
    c *= 0.30 + 0.70 * smoothstep(0.012, -0.050, opening(p + L2 * 0.034));
    c *= 0.55 + 0.45 * smoothstep(0.0, -0.030, opening(p));
    return over(dst, c, a);
}

// ---------- Ring, crown, collar, stem ----------

float4 hoop(float2 p, float px, float4 dst) {
    const float TUBE = 0.0375;
    const float RAD = 0.306;
    float2 d = p - float2(0.0, 1.470);
    float r = length(d);
    float a = smoothstep(px, -px, abs(r - RAD) - TUBE);
    if (a <= 0.0) { return dst; }
    float x = clamp((r - RAD) / TUBE, -1.0, 1.0);
    float3 n = normalize(float3(d / r * x, sqrt(max(1.0 - x * x, 0.0))));
    float occ = 0.55 * mix(1.0, 0.40, smoothstep(0.25, -0.95, x)) * mix(1.0, 0.55, smoothstep(0.70, 1.0, x));
    occ *= mix(0.30, 1.0, smoothstep(0.0, 0.09, length(float2(max(abs(p.x) - 0.215, 0.0), max(p.y - 1.315, 0.0)))));
    return over(dst, silver(n, occ, 1.0), a);
}

float roundBox(float2 p, float2 b, float k) {
    float2 q = abs(p) - b + k;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - k;
}

// A smooth turned cylinder seen slightly from above; its edges curve with the form.
float4 drum(float2 p, float px, float4 dst, float cy, float2 ext, float rnd, float shade) {
    float s = clamp(p.x / ext.x, -0.995, 0.995);
    float bow = 0.075 * ext.x * (1.0 - sqrt(1.0 - s * s));
    float2 c = float2(p.x, p.y - cy - bow);
    float a = smoothstep(px, -px, roundBox(c, ext, rnd));
    if (a <= 0.0) { return dst; }
    float up = smoothstep(ext.y - rnd * 1.3, ext.y, c.y);
    float down = smoothstep(-ext.y + rnd * 1.3, -ext.y, c.y);
    float3 n = normalize(float3(s, 1.2 * up - 1.0 * down, sqrt(1.0 - s * s)));
    float occ = shade * mix(0.40, 1.0, smoothstep(1.0, 0.72, abs(s))) * (1.0 - 0.45 * down);
    float3 m = silver(n, occ, 1.0);
    m *= 1.0 - 0.45 * smoothstep(0.006, 0.001, abs(c.y - ext.y + rnd * 1.5));   // turned line
    return over(dst, m, a);
}

float4 crownLayer(float2 p, float px, float4 dst) {
    dst = drum(p, px, dst, 1.115, float2(0.056, 0.060), 0.004, 0.50);     // stem
    dst = drum(p, px, dst, 1.030, float2(0.106, 0.042), 0.014, 0.58);     // foot on the case

    // Ribbed grip. Grooves are even around the cylinder, so they bunch up at the sides.
    float w = 0.146;
    float s = clamp(p.x / w, -0.995, 0.995);
    float phi = asin(s);
    float2 c = float2(p.x, p.y - 1.420 + 0.012 * (1.0 - cos(phi)));
    float ph = phi * 34.0;
    float rib = cos(ph);
    float a = smoothstep(px, -px, roundBox(c, float2(w - 0.003 * (1.0 - rib) * smoothstep(0.8, 1.0, abs(s)), 0.105), 0.016));
    if (a > 0.0) {
        float grip = smoothstep(0.088, 0.080, c.y);
        float tilt = phi + 0.85 * sin(ph) * grip;
        float up = smoothstep(0.084, 0.105, c.y);
        float3 n = normalize(float3(sin(tilt), 1.1 * up, max(cos(tilt), 0.05)));
        float occ = 0.55 * mix(1.0, mix(0.06, 1.0, smoothstep(-0.80, 0.35, rib)), grip);
        occ *= mix(0.40, 1.0, smoothstep(1.50, 0.95, abs(phi)));
        occ *= mix(0.45, 1.0, smoothstep(-0.105, -0.055, c.y));
        dst = over(dst, silver(n, occ, 1.0), a);
    }
    return drum(p, px, dst, 1.232, float2(0.212, 0.092), 0.022, 0.62);    // wide collar
}

half4 main(float2 frag) {
    float2 p = watchSpace(frag);
    float px = 0.75 / watchUnit();
    float4 o = float4(0.0);
    if (p.y > 0.85) {
        o = hoop(p, px, o);
        o = crownLayer(p, px, o);
    }
    if (length(p) < 1.05) {
        o = dialLayer(p, px, o);
        o = caseLayer(p, px, o);
    }
    if (o.a <= 0.0) { return half4(0.0); }
    float3 c = finish(o.rgb / o.a);
    return half4(half3(c * o.a), half(o.a));
}
"""

// Hour, minute and second hands with their shadows, plus the centre pivot.
private const val HANDS_AGSL = """
uniform float3 uAngles;  // hour, minute, second in radians, clockwise from 12

float2 along(float2 p, float a) {
    float s = sin(a);
    float c = cos(a);
    return float2(p.x * c - p.y * s, p.x * s + p.y * c);
}

// Signed distances, negative inside. x = across the hand, y = towards the tip.
float lance(float2 l, float len, float tail, float base, float wide, float at) {
    float w = mix(base, wide, smoothstep(0.02, at, l.y));
    w = min(w, (len - l.y) * wide / (len - at));
    w = min(w, base + 0.25 * max(-l.y - 0.02, 0.0));
    return max(abs(l.x) - w, -l.y - tail);
}
float hourHand(float2 l) { return lance(l, 0.390, 0.075, 0.0140, 0.0265, 0.220); }
float minuteHand(float2 l) { return lance(l, 0.700, 0.125, 0.0120, 0.0200, 0.340); }
float secondHand(float2 l) {
    return max(abs(l.x) - mix(0.0045, 0.0016, smoothstep(0.0, 0.5, l.y)), max(l.y - 0.545, -l.y - 0.090));
}
float handDist(float2 l, float id) {
    return id < 0.5 ? hourHand(l) : (id < 1.5 ? minuteHand(l) : secondHand(l));
}

float4 hand(float2 p, float px, float ang, float id, float4 dst) {
    float3 L = lightDir();
    float2 drop = normalize(L.xy);
    float lift = 0.014 + 0.007 * id;
    float sh = smoothstep(0.010 + 0.003 * id, -0.007, handDist(along(p + drop * lift, ang), id));
    dst = over(dst, float3(0.0005, 0.0010, 0.0012), 0.72 * sh);

    // Side wall, visible below the top face
    float3 wall = id < 1.5 ? float3(0.002, 0.003, 0.004) : float3(0.050, 0.006, 0.007);
    dst = over(dst, wall, smoothstep(px, -px, handDist(along(p + drop * 0.0045, ang), id)));

    float2 l = along(p, ang);
    float d = handDist(l, id);
    float a = smoothstep(px, -px, d);
    if (a > 0.0) {
        float e = 0.0012;
        float2 g = float2(handDist(l + float2(e, 0.0), id) - handDist(l - float2(e, 0.0), id),
                          handDist(l + float2(0.0, e), id) - handDist(l - float2(0.0, e), id)) / (2.0 * e);
        float edge = smoothstep(-0.0042, -0.0008, d);
        float2 nl = float2(clamp(l.x * 90.0, -1.0, 1.0) * 0.34, 0.0) * (1.0 - edge) + g * 0.85 * edge;
        float2 nw = float2(nl.x * cos(ang) + nl.y * sin(ang), -nl.x * sin(ang) + nl.y * cos(ang));
        float3 n = normalize(float3(nw, 1.0));
        float3 m = silver(n, 1.0, 1.0);
        float3 tone = id < 1.5 ? float3(0.030, 0.034, 0.038) : float3(0.62, 0.060, 0.050);
        float3 c = m * tone + edge * max(dot(n, L) - 0.35, 0.0) * (id < 1.5 ? float3(0.16, 0.20, 0.22) : float3(0.45, 0.16, 0.15));
        dst = over(dst, c, a);
    }
    return dst;
}

float4 pivot(float2 p, float px, float4 dst) {
    float r = length(p);
    float2 dir = p / max(r, 1e-4);
    float2 drop = normalize(lightDir().xy);
    dst = over(dst, float3(0.0005), 0.75 * smoothstep(0.066, 0.036, length(p + drop * 0.016)));
    float t = clamp((r - 0.030) / 0.017, -1.0, 1.0);
    float3 n = normalize(float3(dir * t * 0.95, 1.05 - 0.75 * abs(t)));
    float3 c = silver(n, 1.0, 1.0) * float3(0.050, 0.056, 0.062);
    c += 0.25 * smoothstep(0.55, 0.95, t) * max(dot(dir, drop), 0.0);          // metal outer ring
    float cup = smoothstep(px, -px, r - 0.0165);
    c = mix(c, float3(0.0015, 0.003, 0.004) + 0.07 * smoothstep(0.3, -0.9, dot(dir, drop)) * smoothstep(0.010, 0.0165, r), cup);
    c += 0.8 * smoothstep(0.0040, 0.0010, length(p - drop * 0.031));
    return over(dst, c, smoothstep(px, -px, r - 0.046));
}

half4 main(float2 frag) {
    float2 p = watchSpace(frag);
    if (length(p) > 0.80) { return half4(0.0); }
    float px = 0.75 / watchUnit();
    float4 o = float4(0.0);
    o = hand(p, px, uAngles.x, 0.0, o);
    o = hand(p, px, uAngles.y, 1.0, o);
    o = hand(p, px, uAngles.z, 2.0, o);
    o = pivot(p, px, o);
    // The hands run underneath the torn metal.
    float gap = opening(p);
    o *= smoothstep(px, -px, gap);
    o.rgb *= 0.35 + 0.65 * smoothstep(0.0, -0.05, gap);
    if (o.a <= 0.0) { return half4(0.0); }
    float3 c = finish(o.rgb / o.a);
    return half4(half3(c * o.a), half(o.a));
}
"""
