package com.rajatxo.koma.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp

/**
 * Aged-bronze armillary globe with a sand hourglass inside. No base, transparent background.
 *
 *     ArmillaryHourglass(globeSize = maxWidth * 0.89f)
 *
 * The shader ray-marches real 3D shapes, so this is meant as a still object: it is drawn
 * once and kept in its own layer. Move, fade or scale it with graphicsLayer, which reuses
 * that layer. Changing any parameter below renders the whole globe again.
 *
 * Needs Android 13 (API 33) for RuntimeShader. Draws nothing on older versions.
 *
 * @param globeSize width and height
 * @param yaw turns the globe left or right, in degrees
 * @param pitch looks from higher (positive) or lower (negative), in degrees
 * @param samples rays per pixel, 1..4: 4 = smoothest edges, 1 = about four times cheaper
 */
@Composable
fun ArmillaryHourglass(
    modifier: Modifier = Modifier,
    globeSize: Dp,
    yaw: Float = 0f,
    pitch: Float = 0f,
    samples: Int = 4,
) {
    val sized = modifier.size(globeSize)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Box(sized, contentAlignment = Alignment.Center) {
            GlobeShader(
                modifier = Modifier
                    .size(globeSize * RenderScale)
                    .graphicsLayer {
                        scaleX = 1f / RenderScale
                        scaleY = 1f / RenderScale
                    },
                yaw = yaw,
                pitch = pitch,
                samples = samples.coerceIn(1, 4),
            )
        }
    } else {
        Spacer(sized)
    }
}

// The ray march is heavy on phones: rasterise at reduced resolution, then scale the cached layer.
private const val RenderScale = 0.7f

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun GlobeShader(modifier: Modifier, yaw: Float, pitch: Float, samples: Int) {
    val shader = remember { runCatching { RuntimeShader(GLOBE_AGSL) }.getOrNull() }
    if (shader == null) {
        Spacer(modifier)
        return
    }
    Spacer(
        modifier
            // Offscreen: rendered once, then reused as a texture.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                shader.setFloatUniform("uSize", size.width, size.height)
                shader.setFloatUniform("uView", yaw.rad(), pitch.rad())
                shader.setFloatUniform("uSamples", samples.toFloat())
                val brush = ShaderBrush(shader)
                onDrawBehind { drawRect(brush) }
            }
    )
}

private fun Float.rad(): Float = Math.toRadians(toDouble()).toFloat()

private const val GLOBE_AGSL = """
uniform float2 uSize;
uniform float2 uView;     // yaw, pitch in radians
uniform float uSamples;   // 1..4 rays per pixel

const float TAU = 6.2831853;

// Hourglass: centre and axis. Everything else is built around a sphere of radius 1.
const float3 HC = float3(0.02, 0.06, 0.0);
const float3 HA = float3(0.4472, 0.8944, 0.0);

float hash(float3 p) {
    p = fract(p * float3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

float noise(float3 p) {
    p += 50.0;
    float3 i = floor(p);
    float3 f = p - i;
    f = f * f * (3.0 - 2.0 * f);
    float a = mix(hash(i), hash(i + float3(1.0, 0.0, 0.0)), f.x);
    float b = mix(hash(i + float3(0.0, 1.0, 0.0)), hash(i + float3(1.0, 1.0, 0.0)), f.x);
    float c = mix(hash(i + float3(0.0, 0.0, 1.0)), hash(i + float3(1.0, 0.0, 1.0)), f.x);
    float d = mix(hash(i + float3(0.0, 1.0, 1.0)), hash(i + float3(1.0, 1.0, 1.0)), f.x);
    return mix(mix(a, b, f.y), mix(c, d, f.y), f.z);
}

float box2(float2 q, float2 b, float r) {
    q = abs(q) - b + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}
float smin(float a, float b, float k) {
    float h = max(k - abs(a - b), 0.0) / k;
    return min(a, b) - h * h * k * 0.25;
}
float wrap(float x, float n) { return (fract(x * n / TAU + 0.5) - 0.5) * TAU / n; }

// A flat strap bent round the sphere, with raised rails and an engraved scale between them.
float strap(float3 p, float3 n, float3 u, float rad, float w, float th, float ticks) {
    float h = dot(p, n);
    float3 q = p - n * h;
    float r = length(q);
    float d = box2(float2(r - rad, h), float2(th, w), 0.008);
    if (d < 0.05) {
        float ang = atan(dot(q, cross(n, u)), dot(q, u));
        float rail = box2(float2(r - rad, abs(h) - w + 0.010), float2(th + 0.012, 0.010), 0.006);
        float cut = max(abs(wrap(ang, ticks)) * rad - 0.0045, abs(h) - w * 0.50);
        d = max(d, -max(cut, rad + th - 0.010 - r));
        float stud = length(float3(wrap(ang, ticks / 8.0) * rad, h, r - rad - th)) - 0.018;
        d = min(d, min(rail, stud));
    }
    return d;
}

// Distance to a spiral line in the plane, about 1.6 turns.
float spiral(float2 q, float size) {
    float b = size / 10.0;
    float a = atan(q.y, q.x);
    float r = length(q);
    float k = clamp(floor((r / b - a) / TAU + 0.5), 0.0, 1.0);
    float line = abs(r - b * (a + TAU * k));
    return max(line, r - size);
}

float scroll(float3 p, float3 dir, float3 u, float size) {
    float3 v = cross(dir, u);
    float2 q = float2(dot(p, u), dot(p, v));
    if (length(p - dir) > size + 0.12) { return length(p - dir) - size - 0.05; }
    float s = max(spiral(q, size), 0.0);
    float w = 0.009 + 0.009 * smoothstep(0.0, size, length(q));
    return length(float2(s, (length(p) - 0.99) * 0.7)) - w;
}

float cog(float2 q, float rad, float teeth, float deep) {
    float a = atan(q.y, q.x);
    return length(q) - rad - deep * clamp(1.6 * cos(a * teeth), -1.0, 1.0);
}
float slab(float d, float z, float h) { return max(d, abs(z) - h); }

// Clockwork roundel, upper left
float roundelA(float3 l) {
    float r = length(l.xy);
    float d = box2(float2(r, l.z + 0.020), float2(0.265, 0.016), 0.006);
    d = min(d, box2(float2(r - 0.262, l.z), float2(0.026, 0.040), 0.010));
    float2 q = l.xy;
    d = min(d, slab(cog(q - float2(-0.075, 0.070), 0.108, 18.0, 0.008), l.z - 0.010, 0.014));
    d = min(d, slab(cog(q - float2(0.100, 0.020), 0.078, 14.0, 0.008), l.z - 0.022, 0.012));
    d = min(d, slab(cog(q - float2(-0.005, -0.120), 0.090, 16.0, 0.008), l.z - 0.014, 0.014));
    float hubs = min(length(q - float2(-0.075, 0.070)), min(length(q - float2(0.100, 0.020)), length(q - float2(-0.005, -0.120))));
    d = max(d, -max(abs(hubs - 0.044) - 0.012, 0.008 - l.z));
    d = min(d, length(float2(max(hubs - 0.012, 0.0), l.z - 0.030)) - 0.014);
    return d;
}

// Great toothed wheel, lower right
float roundelB(float3 l) {
    float r = length(l.xy);
    float a = atan(l.y, l.x);
    float d = slab(cog(l.xy, 0.375, 44.0, 0.012), l.z, 0.022);
    float slot = max(abs(wrap(a, 36.0)) * r - 0.0095, abs(r - 0.268) - 0.050);
    d = max(d, -slot);
    d = min(d, box2(float2(r - 0.340, l.z - 0.022), float2(0.012, 0.014), 0.007));
    d = min(d, box2(float2(r - 0.200, l.z - 0.022), float2(0.012, 0.018), 0.007));
    float petals = max(abs(wrap(a, 12.0)) * r - 0.020, abs(r - 0.140) - 0.034);
    d = max(d, -max(petals, 0.004 - l.z));
    d = min(d, box2(float2(r - 0.085, l.z - 0.024), float2(0.010, 0.016), 0.006));
    d = min(d, length(float3(l.xy, l.z - 0.005)) - 0.058);
    return d;
}

// Engraved lid on top
float roundelC(float3 l) {
    float r = length(l.xy);
    float a = atan(l.y, l.x);
    float d = box2(float2(r, l.z), float2(0.400, 0.018), 0.008);
    d = min(d, box2(float2(r - 0.392, l.z), float2(0.022, 0.036), 0.012));
    if (d < 0.06) {
        float bead = length(float3(wrap(a, 40.0) * r, r - 0.345, l.z - 0.018)) - 0.013;
        d = min(d, bead);
        float2 q = float2(abs(l.x) - 0.175, l.y);
        float line = min(abs(spiral(q, 0.125)) - 0.007, abs(r - 0.310) - 0.005);
        float2 e = float2(l.x, abs(l.y) + 0.10);
        float eye = length(e) - 0.200;
        line = min(line, abs(eye) - 0.007);
        line = min(line, max(abs(wrap(a, 24.0)) * r - 0.004, abs(r - 0.285) - 0.018));
        d = max(d, -max(line, 0.007 - l.z));
        d = min(d, length(float3(l.xy, l.z + 0.012)) - 0.058);
    }
    return d;
}

float3 place(float3 p, float3 dir, float3 u, float rad) {
    p -= dir * rad;
    return float3(dot(p, u), dot(p, cross(dir, u)), dot(p, dir));
}

// The lid is hinged open, so its engraved face turns towards the viewer.
float3 lid(float3 q) {
    const float3 N = float3(0.2997, 0.6594, 0.6894);
    float3 u = normalize(float3(N.z, 0.0, -N.x));
    return float3(dot(q, u), dot(q, cross(N, u)), dot(q, N));
}

// Hourglass body in (radius, height along its axis)
float glassShape(float2 h) {
    float y = abs(h.y);
    float bulb = length(float2(h.x, (y - 0.345) * 0.92)) - 0.295;
    float neck = max(h.x - 0.040, y - 0.30);
    return smin(bulb, neck, 0.13);
}

float2 toGlass(float3 p) {
    p -= HC;
    float y = dot(p, HA);
    return float2(length(p - HA * y), y);
}

float hourglassMetal(float3 p, float2 h) {
    float g = glassShape(h);
    float y = abs(h.y);
    float d = box2(float2(h.x, y - 0.655), float2(0.170, 0.022), 0.010);
    d = min(d, box2(float2(h.x, y - 0.695), float2(0.110, 0.025), 0.010));
    d = min(d, max(h.x - 0.036, abs(y - 0.85) - 0.16));
    d = min(d, length(float2(h.x - 0.062, h.y)) - 0.020);
    if (g < 0.10) {
        float3 q = p - HC;
        float3 bx = float3(HA.y, -HA.x, 0.0);
        float phi = atan(q.z, dot(q, bx)) + 0.25;
        // Mirrored vines weave ogee frames; a curl fills each frame.
        float wave = 0.50 * sin((y - 0.05) * 8.6);
        float v1 = abs(wrap(phi - wave, 5.0));
        float v2 = abs(wrap(phi + wave, 5.0));
        float slope = 1.0 / sqrt(1.0 + pow(h.x * 4.3 * cos((y - 0.05) * 8.6), 2.0));
        float vine = min(v1, v2) * h.x * slope;
        float2 c = float2(wrap(phi + TAU / 10.0 * step(0.36, y), 5.0) * h.x, (y - 0.36 + 0.10 - 0.23 * step(0.36, y)));
        float curl = spiral(c, 0.080);
        vine = min(vine, max(curl, 0.0));
        float tube = length(float2(max(vine, 0.0), g - 0.020)) - 0.0125;
        d = min(d, max(tube, 0.085 - y) * 0.55);
    } else {
        d = min(d, g - 0.05);   // do not step over the vines
    }
    return d;
}

float sandShape(float3 p, float2 h) {
    float inside = glassShape(h) + 0.022;
    float3 q = p - HC;
    // Upper bulb: a dip above the neck. Lower bulb: a heap below it.
    float up = max(inside, max(q.y - 0.335 - 0.22 * length(q.xz - float2(0.15, 0.0)), -h.y + 0.02));
    float low = max(inside, max(q.y + 0.215 + 0.42 * sqrt(dot(q.xz - float2(-0.13, 0.0), q.xz - float2(-0.13, 0.0)) + 0.0025), h.y + 0.02));
    float stream = max(length(q.xz) - 0.009, abs(q.y + 0.11) - 0.13);
    return min(min(up, low), stream) * 0.85;
}

// x = distance, y = material (1 bronze, 2 sand)
float2 map(float3 p) {
    float R = length(p);
    float d = 9.0;
    if (R > 0.80) {
        d = strap(p, float3(0.0, 1.0, 0.0), float3(1.0, 0.0, 0.0), 1.075, 0.034, 0.075, 96.0);
        d = min(d, strap(p, normalize(float3(0.22, 0.04, 0.97)), normalize(float3(0.97, 0.0, -0.22)), 0.985, 0.062, 0.030, 96.0));
        d = min(d, strap(p, normalize(float3(0.654, 0.600, 0.458)), normalize(float3(0.600, -0.654, 0.0)), 0.960, 0.088, 0.024, 72.0));
        d = min(d, strap(p, normalize(float3(-0.80, 0.42, 0.43)), normalize(float3(0.42, 0.80, 0.0)), 0.935, 0.050, 0.022, 72.0));
        d = min(d, scroll(p, normalize(float3(-0.70, -0.42, 0.58)), normalize(float3(0.58, 0.0, 0.70)), 0.20));
        d = min(d, scroll(p, normalize(float3(0.10, -0.80, 0.59)), normalize(float3(-0.59, 0.0, 0.10)), 0.21));

        float3 A = normalize(float3(-0.56, 0.50, 0.66));
        float3 B = normalize(float3(0.64, -0.36, 0.68));
        float3 C = normalize(float3(0.46, 0.80, 0.40));
        float b = length(p - A) - 0.30;
        d = min(d, b > 0.08 ? b : roundelA(place(p, A, normalize(float3(A.z, 0.0, -A.x)), 1.015)));
        b = length(p - B) - 0.40;
        d = min(d, b > 0.08 ? b : roundelB(place(p, B, normalize(float3(B.z, 0.0, -B.x)), 1.015)));
        b = length(p - C) - 0.43;
        d = min(d, b > 0.08 ? b : roundelC(lid(p - C * 1.03)));
    } else {
        d = 0.88 - R;
    }
    float2 h = toGlass(p);
    float2 res = float2(d, 1.0);
    float cage = max(h.x - 0.36, abs(h.y) - 1.02);
    if (cage < 0.06) {
        d = min(d, hourglassMetal(p, h));
        float s = sandShape(p, h);
        res = s < d ? float2(s, 2.0) : float2(d, 1.0);
    } else {
        res.x = min(d, cage);
    }
    return res;
}

float3 normalAt(float3 p, float e) {
    float2 k = float2(1.0, -1.0);
    return normalize(k.xyy * map(p + k.xyy * e).x + k.yyx * map(p + k.yyx * e).x
                   + k.yxy * map(p + k.yxy * e).x + k.xxx * map(p + k.xxx * e).x);
}

float3 glassNormal(float3 p) {
    float e = 0.002;
    float a = glassShape(toGlass(p));
    return normalize(float3(glassShape(toGlass(p + float3(e, 0.0, 0.0))) - a,
                            glassShape(toGlass(p + float3(0.0, e, 0.0))) - a,
                            glassShape(toGlass(p + float3(0.0, 0.0, e))) - a));
}

// Sunlit courtyard: blue sky, warm bright walls at the horizon, dark floor, one big soft key.
float3 world(float3 d) {
    float3 c = mix(float3(0.075, 0.050, 0.035), float3(0.42, 0.58, 0.85), smoothstep(-0.12, 0.55, d.y));
    float wall = smoothstep(-0.28, -0.02, d.y) * smoothstep(0.42, 0.10, d.y);
    float arches = 0.35 + 0.65 * smoothstep(-0.25, 0.45, sin(atan(d.x, d.z) * 5.0 + 0.6));
    c = mix(c, float3(1.25, 0.98, 0.66) * arches, wall * 0.85);
    c += float3(3.6, 3.1, 2.4) * smoothstep(0.80, 0.95, dot(d, normalize(float3(-0.42, 0.72, 0.55))));
    c += float3(1.5, 1.5, 1.6) * smoothstep(0.88, 0.97, dot(d, normalize(float3(0.90, 0.25, 0.36))));
    return c;
}

float3 shade(float3 p, float3 rd, float mat, float t) {
    float3 L = normalize(float3(-0.42, 0.72, 0.55));
    float3 n = normalAt(p, 0.0012 + 0.0003 * t);
    float ao = 0.0;
    ao += max(0.020 - map(p + n * 0.020).x, 0.0) * 14.0;
    ao += max(0.060 - map(p + n * 0.060).x, 0.0) * 6.0;
    ao += max(0.150 - map(p + n * 0.150).x, 0.0) * 2.6;
    ao = clamp(1.0 - ao, 0.06, 1.0);
    float sh = 1.0;
    float s = 0.02;
    for (int i = 0; i < 22; i++) {
        float d = map(p + n * 0.006 + L * s).x;
        sh = min(sh, 14.0 * d / s);
        s += clamp(d, 0.015, 0.14);
        if (sh < 0.01 || s > 1.9) { break; }
    }
    sh = clamp(sh, 0.0, 1.0);

    if (mat > 1.5) {
        float g = noise(p * 190.0);
        float3 alb = mix(float3(0.66, 0.50, 0.28), float3(0.96, 0.82, 0.56), g);
        float lit = max(dot(n, L) + 0.25, 0.0) / 1.25;
        return alb * (lit * (0.35 + 0.65 * sh) * float3(1.45, 1.30, 1.05) + float3(0.24, 0.27, 0.32) * ao);
    }

    // Aged bronze: dark patina in the hollows, rubbed bright on the edges.
    float grime = noise(p * 5.0) * 0.6 + noise(p * 17.0) * 0.4;
    float fine = noise(p * 70.0);
    float edge = clamp(1.0 + map(p - n * 0.014).x / 0.014, 0.0, 1.0);
    float worn = clamp(0.14 + 0.80 * smoothstep(0.36, 0.74, grime) - 0.55 * (1.0 - ao) + 0.9 * edge * edge, 0.0, 1.0);
    float3 f0 = mix(float3(0.080, 0.056, 0.038), float3(0.80, 0.55, 0.29), worn * 0.76);
    f0 *= 0.86 + 0.28 * fine;
    float3 nb = normalize(n + 0.10 * (float3(noise(p * 34.0), noise(p * 34.0 + 9.0), noise(p * 34.0 + 21.0)) - 0.5));
    float3 r = reflect(rd, nb);
    float3 env = world(r) * 0.55 + 0.225 * (world(normalize(r + 0.30 * n)) + world(normalize(r + float3(0.16, -0.12, 0.10))));
    float fres = pow(1.0 - max(dot(nb, -rd), 0.0), 5.0);
    float3 F = f0 + (1.0 - f0) * fres * 0.55;
    float block = mix(0.25, 1.0, smoothstep(0.0, 0.16, map(p + r * 0.16).x));
    float3 c = env * F * ao * block;
    float nh = max(dot(nb, normalize(L - rd)), 0.0);
    c += F * sh * max(dot(n, L), 0.0) * (1.5 * pow(nh, 26.0) + 3.5 * pow(nh, 160.0)) * float3(1.3, 1.15, 0.95);
    c += f0 * (0.42 * max(dot(n, L), 0.0) * sh + 0.10 * ao) * float3(1.1, 1.0, 0.9);
    return c;
}

// One ray. Returns premultiplied linear light.
float4 trace(float2 s) {
    if (length(s) > 1.34) { return float4(0.0); }
    float cy = cos(uView.x); float sy = sin(uView.x);
    float cx = cos(uView.y - 0.11); float sx = sin(uView.y - 0.11);
    float3 ro = float3(0.0, 0.0, 5.2);
    float3 rd = normalize(float3(s, -5.2));
    ro = float3(ro.x, cx * ro.y + sx * ro.z, cx * ro.z - sx * ro.y);
    rd = float3(rd.x, cx * rd.y + sx * rd.z, cx * rd.z - sx * rd.y);
    ro = float3(cy * ro.x + sy * ro.z, ro.y, cy * ro.z - sy * ro.x);
    rd = float3(cy * rd.x + sy * rd.z, rd.y, cy * rd.z - sy * rd.x);

    float b = dot(ro, rd);
    float disc = b * b - dot(ro, ro) + 1.69;
    if (disc < 0.0) { return float4(0.0); }
    float t = -b - sqrt(disc);
    float far = -b + sqrt(disc);
    float start = t;
    float2 m = float2(1.0, 0.0);
    bool hit = false;
    for (int i = 0; i < 170; i++) {
        m = map(ro + rd * t);
        if (m.x < 0.0010) { hit = true; break; }
        t += m.x * 0.80;
        if (t > far) { break; }
    }
    float4 o = float4(0.0);
    if (hit) { o = float4(shade(ro + rd * t, rd, m.y, t), 1.0); }

    // Glass, front and back wall, laid over whatever lies behind it.
    float g = start + 0.7;
    float end = hit ? t : far;
    float4 lay = float4(0.0);
    float side = 1.0;
    float into = 0.0;
    for (int i = 0; i < 72; i++) {
        float3 p = ro + rd * g;
        float2 h = toGlass(p);
        float d = glassShape(h) * side;
        if (d < 0.0012) {
            float3 n = glassNormal(p) * side;
            float ndv = max(dot(n, -rd), 0.0);
            float fr = 0.05 + 0.95 * pow(1.0 - ndv, 4.0);
            float3 refl = world(reflect(rd, n));
            float a = clamp(fr * 0.72 + 0.045, 0.0, 0.92) * (side > 0.0 ? 1.0 : 0.55);
            float3 c = refl * fr * 0.85 + float3(0.50, 0.66, 0.80) * 0.050;
            c *= side > 0.0 ? 1.0 : 0.6;
            lay += (1.0 - lay.a) * float4(c, a);
            if (side < 0.0) { side = 1.0; g += 0.03; } else { side = -1.0; g += 0.006; }
        }
        g += max(abs(d) * 0.85, 0.002);
        if (g > end) { break; }
    }
    return lay + (1.0 - lay.a) * o;
}

half4 main(float2 frag) {
    float unit = min(uSize.x, uSize.y) / 2.56;
    float4 sum = float4(0.0);
    float n = clamp(floor(uSamples + 0.5), 1.0, 4.0);
    for (int i = 0; i < 4; i++) {
        float k = float(i);
        if (k >= n) { break; }
        float2 j = n < 1.5 ? float2(0.0) : float2(fract(k * 0.5 + 0.125 + 0.25 * step(1.5, k)), (k + 0.5) / n) - 0.5;
        float2 s = (frag + j - 0.5 * uSize) / unit;
        float4 c = trace(float2(s.x, -s.y));
        float3 v = max(c.rgb / max(c.a, 0.001), 0.0) * 0.92;
        v = (v * (2.51 * v + 0.03)) / (v * (2.43 * v + 0.59) + 0.14);
        v = pow(clamp(v, 0.0, 1.0), float3(1.0 / 2.2));
        sum += float4(v * c.a, c.a);
    }
    sum /= n;
    return half4(half3(sum.rgb), half(sum.a));
}
"""
