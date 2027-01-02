package com.rajatxo.koma.ui.screens

import android.opengl.GLES30 as GL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

// The Reading scene in 3D: an open book in the grass, white blossoms and two butterflies. No picture is used.
//
// Grass and book never move, so they are drawn only once, very finely and in tiles, into two textures: one with the
// light of the sky and one with the light of the sun. Every frame joins the two with the shade of the leaves above and
// the shadows of the flowers and butterflies, and then draws those on top. That is why the lawn can be so dense.
//
// One unit is a hand's width or so; x goes right, y up, z towards the lower edge of the page.

private const val TURN = 6.2831855f
private fun gEase(a: Float, b: Float, x: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3f - 2f * t) }
private fun gMix(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun room(bytes: Int): ByteBuffer = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder())
private fun rewound(b: ByteBuffer): ByteBuffer { (b as java.nio.Buffer).position(0); return b }
private fun floats(a: FloatArray): ByteBuffer { val b = room(a.size * 4); b.asFloatBuffer().put(a); return rewound(b) }

/** Pictures painted by the phone itself: the print of both pages (one byte each), and wing and body of a butterfly (RGBA). */
internal class GardenArt(val print: ByteBuffer, val printW: Int, val printH: Int, val wing: ByteBuffer, val wingW: Int, val wingH: Int, val body: ByteBuffer, val bodyW: Int, val bodyH: Int)

/** How fine it is: blades of grass, tiles per side for the still part, size of the moving shadows, steps in a petal. */
internal class GardenDetail(val blades: Int, val tiles: Int, val shadow: Int, val petal: Int)

// ---------------------------------------------------------------- shaders

private const val HEAD = """#version 300 es
precision highp float;
precision highp int;
precision highp sampler2D;
precision highp sampler2DShadow;
uniform mat4 uVP, uSunVP;
uniform vec3 uSun, uEye;
uniform float uTime;
const vec3 SUN = vec3(3.90, 3.18, 2.20);
const vec3 SKY = vec3(0.225, 0.285, 0.325);
const vec3 LAWN = vec3(0.060, 0.110, 0.022);
float hash(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
float vnoise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y); }
vec3 inSun(vec3 p) { vec4 q = uSunVP * vec4(p, 1.0); return q.xyz * 0.5 + 0.5; }
float soft(sampler2DShadow m, vec3 q, float e, float bias) { q.z -= bias;
  return 0.25 * (texture(m, q + vec3(-0.9 * e, -0.4 * e, 0.0)) + texture(m, q + vec3(0.4 * e, -0.9 * e, 0.0)) + texture(m, q + vec3(0.9 * e, 0.4 * e, 0.0)) + texture(m, q + vec3(-0.4 * e, 0.9 * e, 0.0))); }
vec3 film(vec3 c) { c *= 0.60; c = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14); return pow(clamp(c, 0.0, 1.0), vec3(1.0 / 2.2)); }
"""

/** The shade of a tree which is not in the picture: 1 in the sun, towards 0 under its leaves. */
private const val LEAVES = """
uniform sampler2D uLeaves;
float dapple(vec3 p) {
  vec2 g = p.xz - uSun.xz / uSun.y * p.y;
  vec2 w = vec2(sin(uTime * 0.43) + 0.5 * sin(uTime * 0.71 + 1.0), cos(uTime * 0.37) + 0.5 * sin(uTime * 0.59)) * 0.035;
  float a = texture(uLeaves, (g + w) * 0.105 + vec2(0.13, 0.37)).r, b = texture(uLeaves, (g * 1.7 - w * 1.6) * 0.105 + vec2(0.61, 0.08)).r;
  float open = 0.20 * smoothstep(-4.6, -0.6, g.y) + 0.20 * smoothstep(1.2, 2.8, g.y) - 0.14 * smoothstep(1.6, 3.6, abs(g.x - 0.3));
  return mix(0.035, 1.0, smoothstep(0.66 - open, 1.08 - open, a * 0.62 + b * 0.38));
}
"""

// ---- the lawn: every blade is worked out from its number alone
private const val BLADE = """
uniform int uFrom; uniform float uAll; uniform vec4 uBook;
uint mixed(uint x) { x ^= x >> 16; x *= 0x7feb352du; x ^= x >> 15; x *= 0x846ca68bu; x ^= x >> 16; return x; }
float rnd(inout uint s) { s = mixed(s + 0x9e3779b9u); return float(s >> 8) / 16777216.0; }
// place, direction along the blade, and (height along it, a number of its own, length)
void blade(out vec3 p, out vec3 T, out vec3 S, out vec3 k) {
  int id = gl_InstanceID + uFrom; uint s = uint(id) * 747796405u + 2891336453u;
  vec2 b = vec2(rnd(s) * 9.6 - 4.8, (float(id) + rnd(s)) / uAll * 13.0 - 6.5);          // in order from top to bottom
  float tuft = vnoise(b * 1.5 + 7.0), own = rnd(s), a = (vnoise(b * 0.42) * 1.5 + vnoise(b * 1.9 + 31.0) * 0.55) * 6.2832 + (rnd(s) - 0.5) * 1.9;
  float len = (0.34 + 0.50 * tuft) * (0.50 + 0.75 * rnd(s)), lean = 0.62 + 0.50 * rnd(s), wide = 0.0050 + 0.0062 * rnd(s), curl = (rnd(s) - 0.5) * 1.5;
  vec2 q = b - uBook.xy; q = vec2(q.x * uBook.z - q.y * uBook.w, q.x * uBook.w + q.y * uBook.z);
  vec2 far = abs(q) - vec2(2.02, 1.46); float gap = max(far.x, far.y); if (gap < 0.0) len = 0.0; else len = min(len, 0.20 + gap * 1.1);
  int v = gl_VertexID; float t = float(v / 2) / 6.0, side = (v & 1) == 0 ? -1.0 : 1.0;
  float h = len * (0.74 - 0.35 * lean), d = a + curl * t; vec2 along = vec2(cos(d), sin(d));
  p = vec3(b.x, 0.0, b.y) + vec3(along.x * len * lean * t * (0.35 + 0.65 * t), h * (t * 1.25 - 0.62 * t * t), along.y * len * lean * t * (0.35 + 0.65 * t));
  T = normalize(vec3(along.x * lean * (0.35 + 1.3 * t), (0.74 - 0.35 * lean) * (1.25 - 1.24 * t) + 0.02, along.y * lean * (0.35 + 1.3 * t)));
  S = normalize(vec3(-along.y, 0.35 * sin(own * 40.0), along.x));
  p += S * side * wide * (1.0 - 0.92 * t * t * t) * step(0.001, len);
  k = vec3(t, own, tuft);
}
"""
private const val GrassV = HEAD + BLADE + """
out vec3 vP, vT, vS, vK;
void main() { blade(vP, vT, vS, vK); gl_Position = uVP * vec4(vP, 1.0); }
"""
private const val GrassShadeV = HEAD + BLADE + "void main() { vec3 p, a, b, c; blade(p, a, b, c); gl_Position = uSunVP * vec4(p, 1.0); }"
private const val ShadeF = "#version 300 es\nprecision mediump float; void main() {}"

/** The still part is kept as two lights; the square root saves the dark tones. */
private const val KEEP = """
layout(location = 0) out vec4 oSky; layout(location = 1) out vec4 oSun;
uniform sampler2DShadow uStill;
void keep(vec3 sky, vec3 sun) { oSky = vec4(sqrt(clamp(sky, 0.0, 1.0)), 1.0); oSun = vec4(sqrt(clamp(sun * 0.25, 0.0, 1.0)), 1.0); }
"""
private const val GrassF = HEAD + KEEP + """
in vec3 vP, vT, vS, vK;
void main() {
  vec3 T = normalize(vT), N = normalize(cross(normalize(vS), T)), V = normalize(uEye - vP); if (N.y < 0.0) N = -N;
  float t = vK.x; float dry = smoothstep(0.90, 1.0, vK.y);
  vec3 a = mix(vec3(0.010, 0.027, 0.006), vec3(0.021, 0.050, 0.010), smoothstep(0.05, 0.75, t));
  a = mix(a, vec3(0.072, 0.100, 0.017), smoothstep(0.55, 1.0, t) * (0.35 + 0.55 * vK.y));
  a = mix(a, vec3(0.20, 0.165, 0.065), dry * 0.55); a *= 0.72 + 0.5 * vnoise(vP.xz * 0.8 + 3.0);
  float deep = smoothstep(0.0, 0.20, vP.y);
  float s = soft(uStill, inSun(vP + uSun * 0.006), 0.0011, 0.0008);
  float d = dot(N, uSun), through = max(-d, 0.0) * 0.6 + 0.22;
  float hair = pow(max(0.0, sqrt(max(0.0, 1.0 - pow(dot(T, normalize(uSun + V)), 2.0)))), 42.0);
  keep(a * (SKY * (0.35 + 0.65 * N.y) + LAWN) * mix(0.10, 1.0, deep), (a * (max(d, 0.0) + through * vec3(1.05, 1.15, 0.55)) + vec3(0.020, 0.022, 0.012) * hair) * SUN * s * mix(0.45, 1.0, deep));
}
"""
private const val SoilV = HEAD + "layout(location = 0) in vec2 aAt; out vec3 vP; void main() { vP = vec3(aAt.x * 7.0, 0.0, aAt.y * 9.0); gl_Position = uVP * vec4(vP, 1.0); }"
private const val SoilF = HEAD + KEEP + "in vec3 vP; void main() { vec3 a = mix(vec3(0.014, 0.020, 0.007), vec3(0.030, 0.042, 0.012), vnoise(vP.xz * 9.0)); keep(a * SKY * 0.4, a * SUN * 0.5 * soft(uStill, inSun(vP), 0.0011, 0.001)); }"

// ---- the book
private const val BookV = HEAD + """
layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNor; layout(location = 2) in vec3 aUV;
out vec3 vP, vN, vU;
void main() { vP = aPos; vN = aNor; vU = aUV; gl_Position = uVP * vec4(aPos, 1.0); }
"""
private const val BookShadeV = HEAD + "layout(location = 0) in vec3 aPos; void main() { gl_Position = uSunVP * vec4(aPos, 1.0); }"
private const val BookF = HEAD + KEEP + """
in vec3 vP, vN, vU; uniform sampler2D uPrint;
void main() {
  vec3 N = normalize(vN), V = normalize(uEye - vP); vec3 a; float shut = 1.0, shine = 0.0; float kind = vU.z;
  if (kind < 1.5) {                                                        // 0 the left page, 1 the right one; u runs from the fold to the edge
    vec2 m = vec2(kind < 0.5 ? 0.5 - vU.x * 0.5 : 0.5 + vU.x * 0.5, vU.y);
    float ink = texture(uPrint, m).r;
    a = vec3(0.700, 0.652, 0.565) * (0.955 + 0.06 * vnoise(vP.xz * 7.0) + 0.045 * (vnoise(vP.xz * 130.0) - 0.5));
    a = mix(a, vec3(0.66, 0.50, 0.31), 0.55 * smoothstep(0.90, 1.0, vU.x) + 0.30 * smoothstep(0.045, 0.0, min(vU.y, 1.0 - vU.y)));
    a = mix(a, vec3(0.030, 0.026, 0.024), min(1.0, ink * 1.35) * 0.97);
    shut = mix(0.22, 1.0, smoothstep(0.0, 0.10, vU.x));
  } else if (kind < 2.5) {                                                 // the edges of all the other pages
    float n = vU.y * 24.0; float lines = 0.5 + 0.5 * sin(n * 6.2832 + 1.5 * vnoise(vec2(vU.x * 9.0, n * 0.3))), each = vnoise(vec2(vU.x * 3.0, floor(n) * 7.3));
    a = mix(vec3(0.20, 0.125, 0.065), vec3(0.56, 0.42, 0.26), lines * 0.55 + each * 0.45); shut = 0.55 + 0.45 * vU.y; a *= 0.72 + 0.28 * lines;
  } else {                                                                 // leather
    float g = vnoise(vP.xz * 55.0) * 0.6 + vnoise(vP.xz * 130.0) * 0.4; a = mix(vec3(0.012, 0.008, 0.010), vec3(0.034, 0.019, 0.021), g); shine = 0.10 * g;
  }
  float s = soft(uStill, inSun(vP + N * 0.012), 0.0013, 0.0010);
  vec3 H = normalize(uSun + V);
  keep(a * (SKY * vec3(1.55, 1.25, 1.02) * (0.62 + 0.38 * N.y) + LAWN * 0.5) * shut, (a * max(dot(N, uSun), 0.0) + shine * pow(max(dot(N, H), 0.0), 30.0)) * SUN * s * mix(0.6, 1.0, shut));
}
"""

// ---- joining the tiles, and the two lights
private const val QuadV = "#version 300 es\nlayout(location = 0) in vec2 aAt; out vec2 v; void main() { v = aAt * 0.5 + 0.5; gl_Position = vec4(aAt, 0.0, 1.0); }"
private const val ShrinkF = """#version 300 es
precision highp float; precision highp sampler2D;
uniform sampler2D uA, uB, uD; uniform int uTiles; uniform vec2 uFrom;
layout(location = 0) out vec4 oA; layout(location = 1) out vec4 oB;
void main() {
  ivec2 p = ivec2(gl_FragCoord.xy - uFrom) * uTiles; vec3 a = vec3(0.0), b = vec3(0.0); float d = 1.0;
  for (int y = 0; y < uTiles; y++) for (int x = 0; x < uTiles; x++) { ivec2 q = p + ivec2(x, y); vec3 e = texelFetch(uA, q, 0).rgb, f = texelFetch(uB, q, 0).rgb; a += e * e; b += f * f; d = min(d, texelFetch(uD, q, 0).r); }
  float n = float(uTiles * uTiles); oA = vec4(sqrt(a / n), 1.0); oB = vec4(sqrt(b / n), 1.0); gl_FragDepth = d;
}
"""
private const val JoinF = HEAD + LEAVES + """
in vec2 v; out vec4 o; uniform sampler2D uA, uB, uD; uniform sampler2DShadow uMoving; uniform mat4 uBack;
void main() {
  ivec2 p = ivec2(gl_FragCoord.xy); vec3 a = texelFetch(uA, p, 0).rgb, b = texelFetch(uB, p, 0).rgb; float d = texelFetch(uD, p, 0).r;
  vec4 w = uBack * vec4(v * 2.0 - 1.0, d * 2.0 - 1.0, 1.0); vec3 P = w.xyz / w.w; vec3 q = inSun(P);
  float s = 0.5 * soft(uMoving, q, 0.0012, 0.0022) + 0.5 * soft(uMoving, q, 0.0034, 0.0030);
  float near = soft(uMoving, q + vec3(0.0, 0.0, -0.002), 0.0095, 0.0030);                // it is darker all around a flower
  o = vec4(film(a * a * mix(0.55, 1.0, near) + b * b * 4.0 * dapple(P) * s), 1.0); gl_FragDepth = d;
}
"""

// ---- flowers. a petal is a small sheet; where its points lie is worked out here
private const val PETALS = """
layout(location = 0) in vec4 aAt; layout(location = 1) in vec4 iPos; layout(location = 2) in vec4 iForm;
// aAt: along, across, which one, kind (0 petal, 1 thread, 2 its tip, 3 the middle). iPos: place and size. iForm: turn, lean, lean direction, own number
float own(float n) { return fract(sin(n * 91.17 + iForm.w * 437.3) * 4375.85); }
vec3 form(vec2 m) {
  float u = m.x, v = m.y, a = aAt.z;
  if (aAt.w < 0.5) {
    float open = 0.42 + 0.34 * own(7.0) + 0.16 * (own(a + 1.0) - 0.5), wide = 0.445 + 0.06 * own(a + 11.0);
    float w = wide * pow(u + 0.004, 0.62) * (1.0 - 0.30 * u * u * u), r = u * (1.0 - 0.30 * v * v * u * u) - 0.085 * exp(-v * v * 26.0) * pow(u, 9.0) + 0.018 * sin(v * 9.0 + own(a) * 6.0) * u * u;
    float h = 0.05 + open * (0.62 * u * u - 0.22 * u * u * u) + 0.17 * v * v * u * (1.0 - 0.45 * u) + 0.030 * sin(v * 5.5 + own(a + 3.0) * 6.3) * u * u + 0.05 * (own(a + 5.0) - 0.5) * u;
    float t = (a + 0.16 * (own(a + 9.0) - 0.5)) * 1.256637; vec2 d = vec2(cos(t), sin(t));
    vec2 f = d * r * (1.0 - 0.16 * open) + vec2(-d.y, d.x) * v * w; return vec3(f.x, h, f.y);
  }
  if (aAt.w < 2.5) {
    float t = a * 2.399963 + own(1.0) * 6.0, l = 0.25 + 0.20 * own(a + 20.0), e = aAt.w < 1.5 ? u : 1.0; vec2 d = vec2(cos(t), sin(t));
    vec3 p = vec3(d.x * l * e * 0.92, 0.06 + e * (0.17 + 0.14 * own(a + 40.0)), d.y * l * e * 0.92); vec3 s = vec3(-d.y, 0.0, d.x);
    return aAt.w < 1.5 ? p + s * v * 0.0095 : p + s * v * 0.030 + vec3(d.x, 0.15, d.y) * (u - 0.5) * 0.075;
  }
  return vec3(cos(v * 3.14159) * u * 0.085, 0.10 + 0.05 * (1.0 - u * u), sin(v * 3.14159) * u * 0.085);
}
// the breeze: a slow wave over the meadow, and every flower nods in its own time
vec2 nod() { float w = uTime * 1.25 - iPos.x * 0.55 - iPos.z * 0.30, g = 0.55 + 0.45 * sin(uTime * 0.47 - iPos.x * 0.35 + iPos.z * 0.2), n = iForm.w * 6.2832;
  return g * vec2(0.085 * sin(w + n * 0.3) + 0.035 * sin(uTime * 2.3 + n), 0.050 * sin(w * 0.9 + 1.0 + n * 0.4) + 0.030 * sin(uTime * 1.9 + n * 2.0)); }
vec3 place(vec3 p, vec2 b) {
  float c = cos(iForm.x), s = sin(iForm.x); p = vec3(p.x * c - p.z * s, p.y, p.x * s + p.z * c);
  vec2 l = vec2(cos(iForm.z), sin(iForm.z)) * iForm.y + b * 1.6; float a = length(l) + 1e-4; vec3 k = vec3(l.y / a, 0.0, -l.x / a);
  p = p * cos(a) + cross(k, p) * -sin(a) + k * dot(k, p) * (1.0 - cos(a));
  return p * iPos.w + iPos.xyz + vec3(b.x, -0.3 * dot(b, b), b.y) * 0.55;
}
"""
private const val FlowerV = HEAD + PETALS + """
out vec3 vP, vN; out vec4 vK; out float vOwn;
void main() {
  vec2 b = nod(), m = aAt.xy; vec3 c = form(m); vP = place(c, b); float e = 0.02;
  vec3 du = form(m + vec2(m.x > 0.5 ? -e : e, 0.0)) - c, dv = form(m + vec2(0.0, m.y > 0.0 ? -e : e)) - c; if (m.x > 0.5) du = -du; if (m.y > 0.0) dv = -dv;
  vec3 n = aAt.w > 0.5 ? vec3(c.x, 0.5, c.z) : cross(dv, du); vec3 o = place(vec3(0.0), b); vN = (place(normalize(n + vec3(0.0, 1e-5, 0.0)), b) - o) / iPos.w;
  vK = vec4(aAt.xy, aAt.z, aAt.w); vOwn = iForm.w; gl_Position = uVP * vec4(vP, 1.0);
}
"""
private const val FlowerShadeV = HEAD + PETALS + "void main() { gl_Position = uSunVP * vec4(place(form(aAt.xy), nod()), 1.0); }"
private const val FlowerF = HEAD + LEAVES + """
in vec3 vP, vN; in vec4 vK; in float vOwn; out vec4 o; uniform sampler2DShadow uMoving;
void main() {
  vec3 N = normalize(vN), V = normalize(uEye - vP); if (dot(N, V) < 0.0) N = -N; vec3 a; float shut = 1.0, through = 0.0; float u = vK.x, v = vK.y;
  if (vK.w < 0.5) {
    float veins = vnoise(vec2(v * 15.0 * (0.55 + 0.45 * u) + vOwn * 50.0 + vK.z * 9.0, u * 2.2)), fine = vnoise(vec2(v * 42.0 + vK.z * 5.0, u * 5.0 + vOwn * 20.0));
    a = vec3(0.700, 0.668, 0.640) * (0.78 + 0.24 * veins + 0.10 * fine) * (1.0 - 0.16 * v * v * v * v); a = mix(a, vec3(0.93, 0.80, 0.77), 0.30 * smoothstep(0.55, 1.0, u) * vOwn);
    a = mix(a, vec3(0.46, 0.20, 0.13), 0.85 * smoothstep(0.42, 0.06, u + 0.16 * abs(v) - 0.10 * veins)); shut = mix(0.28, 1.0, smoothstep(0.02, 0.62, u)); through = 0.52;
  } else if (vK.w < 1.5) { a = mix(vec3(0.42, 0.18, 0.13), vec3(0.72, 0.56, 0.46), u); shut = 0.5 + 0.5 * u; through = 0.3; }
  else if (vK.w < 2.5) { a = mix(vec3(0.30, 0.13, 0.045), vec3(0.58, 0.33, 0.10), fract(vK.z * 0.37 + vOwn)); }
  else { a = mix(vec3(0.36, 0.30, 0.10), vec3(0.42, 0.16, 0.11), u); shut = 0.6; }
  float s = soft(uMoving, inSun(vP + N * 0.012), 0.0011, 0.0016) * dapple(vP), d = dot(N, uSun);
  vec3 sun = SUN * s * (max(d, 0.0) * 0.86 + through * (max(-d, 0.0) * vec3(1.0, 0.90, 0.72) + 0.16)) * mix(0.55, 1.0, shut);
  o = vec4(film(a * (sun + (SKY * 1.15 * (0.62 + 0.38 * N.y) + LAWN * 0.7) * shut)), 1.0);
}
"""

// ---- butterflies: bent sheets, worked out on the processor
private const val FlyV = HEAD + "layout(location = 0) in vec3 aPos; layout(location = 1) in vec2 aUV; out vec3 vP; out vec2 vU; void main() { vP = aPos; vU = aUV; gl_Position = uVP * vec4(aPos, 1.0); }"
private const val FlyShadeV = HEAD + "layout(location = 0) in vec3 aPos; layout(location = 1) in vec2 aUV; out vec2 vU; void main() { vU = aUV; gl_Position = uSunVP * vec4(aPos, 1.0); }"
private const val FlyShadeF = "#version 300 es\nprecision mediump float; in vec2 vU; uniform sampler2D uSkin; void main() { if (texture(uSkin, vU).a < 0.5) discard; }"
private const val FlyF = HEAD + LEAVES + """
in vec3 vP; in vec2 vU; out vec4 o; uniform sampler2D uSkin; uniform float uThere, uThin;
void main() {
  vec4 t = texture(uSkin, vU); if (t.a < 0.02) discard; vec3 N = normalize(cross(dFdx(vP), dFdy(vP))), V = normalize(uEye - vP); if (dot(N, V) < 0.0) N = -N;
  vec3 a = pow(t.rgb, vec3(4.2)) * 0.66; float d = dot(N, uSun), s = mix(0.30, 1.0, dapple(vP));
  vec3 c = a * (SUN * s * (max(d, 0.0) * 0.85 + uThin * (max(-d, 0.0) + 0.18)) + SKY * 1.6);
  o = vec4(film(c), t.a * uThere);
}
"""

/** Warm haze from the sun's side and darker corners. */
private const val AirF = """#version 300 es
precision highp float; in vec2 v; out vec4 o; uniform float uTime;
void main() {
  vec2 p = v * 2.0 - 1.0; float edge = smoothstep(0.55, 1.55, length(p * vec2(0.92, 0.86)));
  float warm = 0.085 * smoothstep(1.7, 0.0, length(p - vec2(0.95, 1.05))) * (0.9 + 0.1 * sin(uTime * 0.4));
  o = vec4(vec3(1.0, 0.86, 0.60) * warm, 1.0 - 0.46 * edge);
}
"""

private class GardenProgram(v: String, f: String) {
    val id: Int = GL.glCreateProgram()
    private val at = HashMap<String, Int>()
    init {
        for ((type, src) in listOf(GL.GL_VERTEX_SHADER to v, GL.GL_FRAGMENT_SHADER to f)) {
            val s = GL.glCreateShader(type); GL.glShaderSource(s, src); GL.glCompileShader(s)
            val ok = IntArray(1); GL.glGetShaderiv(s, GL.GL_COMPILE_STATUS, ok, 0); check(ok[0] != 0) { "Garden shader: " + GL.glGetShaderInfoLog(s) }
            GL.glAttachShader(id, s)
        }
        GL.glLinkProgram(id); val ok = IntArray(1); GL.glGetProgramiv(id, GL.GL_LINK_STATUS, ok, 0); check(ok[0] != 0) { "Garden program: " + GL.glGetProgramInfoLog(id) }
    }
    operator fun get(name: String) = at.getOrPut(name) { GL.glGetUniformLocation(id, name) }
}

// ---------------------------------------------------------------- the two butterflies: how they fly

/** They chase each other all over the page, catch up, circle around each other and race off again. */
internal class Chase {
    val at = Array(2) { FloatArray(3) }; val look = FloatArray(2); val veer = FloatArray(2)
    private val q = FloatArray(2); private val o = FloatArray(2); private var seen = -1f

    private fun way(t: Float, out: FloatArray) {
        val u = t * TURN / 20f                     // a lying eight which slowly changes its shape: it never stops, and never turns on the spot
        out[0] = (2.52f + 0.38f * sin(t * 0.053f)) * sin(u) + 0.09f * sin(t * 2.1f) + 0.04f * sin(t * 4.7f + 1f)
        out[1] = -1.18f + 0.55f * sin(t * 0.073f + 2f) + (2.38f + 0.62f * sin(t * 0.089f)) * sin(2f * u + 0.6f * sin(t * 0.11f)) + 0.10f * sin(t * 2.7f + 1f) + 0.05f * sin(t * 5.3f)
    }
    private fun course(t: Float): Float { way(t + 0.25f, o); val x = o[0]; val y = o[1]; way(t - 0.25f, o); return atan2(y - o[1], x - o[0]) }
    private fun wrap(a: Float): Float { var x = a; while (x > PI.toFloat()) x -= TURN; while (x < -PI.toFloat()) x += TURN; return x }

    private fun place(i: Int, t: Float, out: FloatArray) {
        val beat = (t % 14f) / 14f; val dance = gEase(0.48f, 0.64f, beat) * (1f - gEase(0.82f, 0.98f, beat))
        val late = (0.92f + 0.14f * sin(t * 0.7f)) * (1f - gEase(0.35f, 1f, dance)); val lap = t - (t % 14f)
        val a0 = course(lap + 7.6f); val a1 = course(lap + 12.4f)
        val a = a0 + (2f * TURN + wrap(a1 - a0)) * gEase(0.56f, 0.90f, beat) + (if (i == 0) 0f else PI.toFloat()); val r = 0.60f * gEase(0f, 0.6f, dance)
        way(if (i == 0) t else t - late, out); out[0] += r * cos(a); out[1] += r * sin(a)
    }

    fun step(t: Float) {
        val dt = t - seen; val fresh = seen < 0f || dt < 0f || dt > 0.5f; seen = t
        for (i in 0..1) {
            place(i, t + 0.10f, q); val x = q[0]; val y = q[1]; place(i, t - 0.10f, q); val dx = x - q[0]; val dy = y - q[1]
            val to = wrap(atan2(dy, dx) - look[i])
            if (fresh) { look[i] += to; veer[i] = 0f } else { val s = (to * (1f - exp(-dt * 9f)) * gEase(0.01f, 0.08f, hypot(dx, dy))).coerceIn(-7f * dt, 7f * dt); look[i] += s; veer[i] += ((if (dt > 0f) s / dt else 0f) * 0.13f - veer[i]) * (1f - exp(-dt * 6f)) }
            place(i, t, q); val own = t + i * 2.7f
            at[i][0] = q[0]; at[i][2] = q[1]; at[i][1] = 1.12f + 0.26f * sin(own * 0.9f + 1f) + 0.18f * i - 0.035f * beat(i, t)
        }
    }

    /** The stroke of the wings, -1..1: down fast, up a little slower. */
    fun beat(i: Int, t: Float): Float { val a = (t + i * 2.7f) * (if (i == 0) 41f else 45f) + 1.5f * sin(t * 1.3f + i); return sin(a + 0.35f * sin(a)) }
    fun glide(i: Int, t: Float): Float { val own = t + i * 2.7f; return 0.92f * gEase(0.70f, 0.92f, 0.5f + 0.5f * sin(own * 1.15f) * sin(own * 0.43f + 1f)) }
}

// ---------------------------------------------------------------- the garden

/** Draws the scene. All calls come from one GL thread. */
internal class ReadingGarden(private val art: GardenArt, private val detail: GardenDetail) {
    var target = 0                                          // framebuffer to draw into
    private var w = 0; private var h = 0; private var clock = 4f
    private val eye = FloatArray(3); private val vp = FloatArray(16); private val back = FloatArray(16); private val tile = FloatArray(16)
    private val sun = FloatArray(3); private val sunVP = FloatArray(16)
    private lateinit var grass: GardenProgram; private lateinit var soil: GardenProgram; private lateinit var book: GardenProgram; private lateinit var shrink: GardenProgram; private lateinit var join: GardenProgram
    private lateinit var flower: GardenProgram; private lateinit var fly: GardenProgram; private lateinit var air: GardenProgram
    private lateinit var grassShade: GardenProgram; private lateinit var bookShade: GardenProgram; private lateinit var flowerShade: GardenProgram; private lateinit var flyShade: GardenProgram
    private var quad = 0; private var none = 0; private var bookVao = 0; private var bookCount = 0
    private var flowerVao = 0; private var flowerCount = 0; private var shapeVao = 0; private var shapeCount = 0; private var flowers = 0
    private var flyVao = 0; private var flyVbo = 0; private var flyCount = 0
    private var leaves = 0; private var print = 0; private var wing = 0; private var body = 0
    private var stillMap = 0; private var stillFbo = 0; private var movingMap = 0; private var movingFbo = 0
    private val tileTex = IntArray(3); private var tileFbo = 0; private val keepTex = IntArray(3); private var keepFbo = 0
    private var tw = 0; private var th = 0; private var todo = 0                                    // tiles still to be drawn
    private val chase = Chase()

    private fun gen(f: (Int, IntArray, Int) -> Unit): Int { val a = IntArray(1); f(1, a, 0); return a[0] }
    private fun array(data: ByteBuffer, use: Int = GL.GL_STATIC_DRAW): Int { val b = gen(GL::glGenBuffers); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, b); GL.glBufferData(GL.GL_ARRAY_BUFFER, data.capacity(), data, use); return b }
    private fun order(list: List<Int>) { val b = room(list.size * 2); for (i in list) b.putShort(i.toShort()); GL.glBindBuffer(GL.GL_ELEMENT_ARRAY_BUFFER, gen(GL::glGenBuffers)); GL.glBufferData(GL.GL_ELEMENT_ARRAY_BUFFER, b.capacity(), rewound(b), GL.GL_STATIC_DRAW) }
    private fun attribute(i: Int, n: Int, stride: Int, from: Int, each: Int = 0) { GL.glEnableVertexAttribArray(i); GL.glVertexAttribPointer(i, n, GL.GL_FLOAT, false, stride, from); if (each > 0) GL.glVertexAttribDivisor(i, each) }

    fun create() {
        grass = GardenProgram(GrassV, GrassF); soil = GardenProgram(SoilV, SoilF); book = GardenProgram(BookV, BookF); shrink = GardenProgram(QuadV, ShrinkF); join = GardenProgram(QuadV, JoinF)
        flower = GardenProgram(FlowerV, FlowerF); fly = GardenProgram(FlyV, FlyF); air = GardenProgram(QuadV, AirF)
        grassShade = GardenProgram(GrassShadeV, ShadeF); bookShade = GardenProgram(BookShadeV, ShadeF); flowerShade = GardenProgram(FlowerShadeV, ShadeF); flyShade = GardenProgram(FlyShadeV, FlyShadeF)
        none = gen(GL::glGenVertexArrays); quad = gen(GL::glGenVertexArrays); GL.glBindVertexArray(quad); array(floats(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f))); attribute(0, 2, 8, 0)
        light(); makeBook(); makeFlowers(); makeFlies(); paintLeaves()
        print = picture(art.print, art.printW, art.printH, GL.GL_R8, GL.GL_RED); wing = picture(art.wing, art.wingW, art.wingH, GL.GL_RGBA8, GL.GL_RGBA); body = picture(art.body, art.bodyW, art.bodyH, GL.GL_RGBA8, GL.GL_RGBA)
        stillMap = depth(2048, 2048, true); stillFbo = frame(intArrayOf(), stillMap); movingMap = depth(detail.shadow, detail.shadow, true); movingFbo = frame(intArrayOf(), movingMap)
        stillShadows()
    }

    private fun picture(data: ByteBuffer, w: Int, h: Int, inner: Int, outer: Int): Int {
        val t = gen(GL::glGenTextures); GL.glActiveTexture(GL.GL_TEXTURE0); GL.glBindTexture(GL.GL_TEXTURE_2D, t); var n = 1; while (max(w, h) shr n > 0) n++
        GL.glPixelStorei(GL.GL_UNPACK_ALIGNMENT, 1); GL.glTexStorage2D(GL.GL_TEXTURE_2D, n, inner, w, h); GL.glTexSubImage2D(GL.GL_TEXTURE_2D, 0, 0, 0, w, h, outer, GL.GL_UNSIGNED_BYTE, rewound(data)); GL.glGenerateMipmap(GL.GL_TEXTURE_2D)
        GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MIN_FILTER, GL.GL_LINEAR_MIPMAP_LINEAR); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MAG_FILTER, GL.GL_LINEAR)
        return t
    }
    private fun depth(w: Int, h: Int, compare: Boolean): Int {
        val t = gen(GL::glGenTextures); GL.glActiveTexture(GL.GL_TEXTURE0); GL.glBindTexture(GL.GL_TEXTURE_2D, t); GL.glTexStorage2D(GL.GL_TEXTURE_2D, 1, GL.GL_DEPTH_COMPONENT24, w, h); edges(if (compare) GL.GL_LINEAR else GL.GL_NEAREST)
        if (compare) { GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_COMPARE_MODE, GL.GL_COMPARE_REF_TO_TEXTURE); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_COMPARE_FUNC, GL.GL_LEQUAL) }
        return t
    }
    private fun colour(w: Int, h: Int): Int { val t = gen(GL::glGenTextures); GL.glActiveTexture(GL.GL_TEXTURE0); GL.glBindTexture(GL.GL_TEXTURE_2D, t); GL.glTexStorage2D(GL.GL_TEXTURE_2D, 1, GL.GL_RGB10_A2, w, h); edges(GL.GL_NEAREST); return t }
    private fun edges(filter: Int) { GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MIN_FILTER, filter); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MAG_FILTER, filter); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_WRAP_S, GL.GL_CLAMP_TO_EDGE); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_WRAP_T, GL.GL_CLAMP_TO_EDGE) }
    private fun frame(colours: IntArray, depth: Int): Int {
        val f = gen(GL::glGenFramebuffers); GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, f)
        for (i in colours.indices) GL.glFramebufferTexture2D(GL.GL_FRAMEBUFFER, GL.GL_COLOR_ATTACHMENT0 + i, GL.GL_TEXTURE_2D, colours[i], 0)
        GL.glFramebufferTexture2D(GL.GL_FRAMEBUFFER, GL.GL_DEPTH_ATTACHMENT, GL.GL_TEXTURE_2D, depth, 0)
        if (colours.isEmpty()) { GL.glDrawBuffers(1, intArrayOf(GL.GL_NONE), 0); GL.glReadBuffer(GL.GL_NONE) } else GL.glDrawBuffers(colours.size, IntArray(colours.size) { GL.GL_COLOR_ATTACHMENT0 + it }, 0)
        check(GL.glCheckFramebufferStatus(GL.GL_FRAMEBUFFER) == GL.GL_FRAMEBUFFER_COMPLETE) { "Garden frame" }; return f
    }

    fun size(width: Int, height: Int) {
        if (width == w && height == h) return
        if (w != 0) { GL.glDeleteTextures(3, tileTex, 0); GL.glDeleteTextures(3, keepTex, 0); GL.glDeleteFramebuffers(2, intArrayOf(tileFbo, keepFbo), 0) }
        w = width; h = height; camera()
        val n = detail.tiles; tw = (w + n - 1) / n; th = (h + n - 1) / n
        for (t in listOf(tileTex, keepTex)) { t[0] = colour(tw * n, th * n); t[1] = colour(tw * n, th * n); t[2] = depth(tw * n, th * n, false) }
        tileFbo = frame(intArrayOf(tileTex[0], tileTex[1]), tileTex[2]); keepFbo = frame(intArrayOf(keepTex[0], keepTex[1]), keepTex[2]); todo = detail.tiles * detail.tiles
    }

    // ------------------------------------------------ eye and sun
    private fun mul(a: FloatArray, b: FloatArray, o: FloatArray) { for (c in 0..3) for (r in 0..3) { var s = 0f; for (k in 0..3) s += a[k * 4 + r] * b[c * 4 + k]; o[c * 4 + r] = s } }

    /** Almost straight from above. The page shows as much of the meadow as fits, and never less than it is wide. */
    private fun camera() {
        val aspect = w / h.toFloat(); val wide = min(7.36f, 10.47f * aspect); val half = tan(0.24f); val d = wide / 2f / half; val c = cos(PITCH); val s = sin(PITCH); val mid = 0f
        eye[0] = 0f; eye[1] = d * s; eye[2] = mid + d * c
        val view = FloatArray(16); view[0] = 1f; view[5] = c; view[9] = -s; view[6] = s; view[10] = c; view[15] = 1f; view[13] = -(c * eye[1] - s * eye[2]); view[14] = -(s * eye[1] + c * eye[2])
        val near = d * 0.55f; val far = d * 1.5f; val proj = FloatArray(16); proj[0] = 1f / half; proj[5] = aspect / half; proj[10] = -(far + near) / (far - near); proj[11] = -1f; proj[14] = -2f * far * near / (far - near)
        mul(proj, view, vp); invert(vp, back)
    }
    private fun light() {
        sun[0] = 0.56f; sun[1] = 0.92f; sun[2] = -0.62f; val l = sqrt(sun[0] * sun[0] + sun[1] * sun[1] + sun[2] * sun[2]); for (i in 0..2) sun[i] /= l
        // right, up, back of the sun's own view
        val r = floatArrayOf(-sun[2], 0f, sun[0]); val m = hypot(r[0], r[2]); r[0] /= m; r[2] /= m
        val u = floatArrayOf(sun[1] * r[2] - sun[2] * r[1], sun[2] * r[0] - sun[0] * r[2], sun[0] * r[1] - sun[1] * r[0])
        var x = 0f; var y = 0f; var z = 0f
        for (sx in intArrayOf(-1, 1)) for (sz in intArrayOf(-1, 1)) for (top in floatArrayOf(0f, 1.6f)) { val px = sx * 4.0f; val pz = sz * 5.6f; x = max(x, abs(px * r[0] + pz * r[2])); y = max(y, abs(px * u[0] + top * u[1] + pz * u[2])); z = max(z, abs(px * sun[0] + top * sun[1] + pz * sun[2])) }
        for (i in 0..2) { sunVP[i * 4] = r[i] / x; sunVP[i * 4 + 1] = u[i] / y; sunVP[i * 4 + 2] = -sun[i] / z }; sunVP[15] = 1f
    }
    private fun invert(m: FloatArray, o: FloatArray) {
        val a = Array(4) { r -> DoubleArray(8) { c -> if (c < 4) m[c * 4 + r].toDouble() else if (c - 4 == r) 1.0 else 0.0 } }
        for (c in 0..3) { var p = c; for (r in c..3) if (abs(a[r][c]) > abs(a[p][c])) p = r; val t = a[c]; a[c] = a[p]; a[p] = t; val k = a[c][c]; for (j in 0..7) a[c][j] /= k; for (r in 0..3) if (r != c) { val f = a[r][c]; for (j in 0..7) a[r][j] -= f * a[c][j] } }
        for (r in 0..3) for (c in 0..3) o[c * 4 + r] = a[r][c + 4].toFloat()
    }

    // ------------------------------------------------ the book
    private fun makeBook() {
        val v = ArrayList<Float>(); val order = ArrayList<Int>()
        fun sheet(nu: Int, nv: Int, kind: Float, flip: Boolean, p: (Float, Float) -> FloatArray) {
            val base = v.size / 9
            for (j in 0..nv) for (i in 0..nu) {
                val a = i / nu.toFloat(); val b = j / nv.toFloat(); val e = 0.004f; val c = p(a, b); val x = p(min(1f, a + e), b); val x0 = p(max(0f, a - e), b); val y = p(a, min(1f, b + e)); val y0 = p(a, max(0f, b - e))
                val dx = FloatArray(3) { x[it] - x0[it] }; val dy = FloatArray(3) { y[it] - y0[it] }; val n = floatArrayOf(dy[1] * dx[2] - dy[2] * dx[1], dy[2] * dx[0] - dy[0] * dx[2], dy[0] * dx[1] - dy[1] * dx[0])
                val l = sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]) * (if (flip) -1f else 1f) + 1e-9f
                fun put(q0: Float, q1: Float, q2: Float, o: Float) { v.add(q0 * TILT_C + q2 * TILT_S + BOOK_X * o); v.add(q1); v.add(-q0 * TILT_S + q2 * TILT_C + BOOK_Z * o) }
                put(c[0], c[1], c[2], 1f); put(n[0] / l, n[1] / l, n[2] / l, 0f); v.add(a); v.add(b); v.add(kind)
            }
            for (j in 0 until nv) for (i in 0 until nu) { val a = base + j * (nu + 1) + i; val b = a + nu + 1; order.add(a); order.add(b); order.add(a + 1); order.add(a + 1); order.add(b); order.add(b + 1) }
        }
        val deep = 1.40f
        for (side in intArrayOf(-1, 1)) {
            val thick = if (side < 0) 0.29f else 0.33f; val wide = if (side < 0) 1.70f else 1.66f
            // the paper rises out of the fold, swells and sinks slowly towards its edge; a free corner lifts a little
            fun top(u: Float, z: Float) = 0.13f + (thick - 0.13f) * (1f - exp(-u * 26f)) + 0.060f * sin(PI.toFloat() * u.pow(0.55f)) - 0.055f * u * u + 0.050f * gEase(0.7f, 1f, u) * gEase(0.55f, 1f, z * (if (side < 0) 1f else -1f))
            fun page(u: Float, t: Float): FloatArray { val z = t * 2f - 1f; return floatArrayOf(side * wide * (u - 0.035f * sin(PI.toFloat() * u)), top(u, z), z * deep) }
            sheet(44, 10, if (side < 0) 0f else 1f, side < 0) { u, t -> page(u, t) }
            sheet(24, 8, 2f, side < 0) { t, k -> val p = page(1f, t); val out = 1f - k; floatArrayOf(p[0] + side * (0.26f * out.pow(0.8f) + 0.015f * sin(t * 9f) * out), gMix(0.075f, p[1], k.pow(0.85f)), p[2]) }.let { }
            for (end in intArrayOf(-1, 1)) sheet(36, 6, 2f, (side < 0) != (end > 0)) { u, k -> val p = page(u, if (end < 0) 0f else 1f); val out = 1f - k; floatArrayOf(p[0] + side * 0.26f * out.pow(0.8f) * gEase(0.6f, 1f, u), gMix(0.075f, p[1], k), p[2] + end * 0.035f * out) }
            // the board under it
            val far = 2.06f; val edge = 1.50f
            sheet(8, 8, 3f, side < 0) { u, t -> floatArrayOf(side * far * u, 0.070f - 0.05f * (1f - gEase(0f, 0.08f, u)), (t * 2f - 1f) * edge) }
            sheet(8, 2, 3f, side < 0) { t, k -> floatArrayOf(side * (far + 0.012f * sin(PI.toFloat() * k)), 0.070f * k, (t * 2f - 1f) * edge) }
            for (end in intArrayOf(-1, 1)) sheet(8, 2, 3f, (side < 0) != (end > 0)) { u, k -> floatArrayOf(side * far * u, 0.070f * k, end * edge) }
        }
        bookCount = order.size; bookVao = gen(GL::glGenVertexArrays); GL.glBindVertexArray(bookVao); array(floats(v.toFloatArray())); for (i in 0..2) attribute(i, 3, 36, i * 12); order(order); GL.glBindVertexArray(0)
    }

    // ------------------------------------------------ flowers
    private fun petals(nu: Int, nv: Int, threads: Int): Pair<FloatArray, List<Int>> {
        val v = ArrayList<Float>(); val order = ArrayList<Int>()
        fun sheet(a: Int, b: Int, which: Float, kind: Float, from: Float = 0f) { val base = v.size / 4; for (j in 0..b) for (i in 0..a) { v.add(gMix(from, 1f, i / a.toFloat())); v.add(j * 2f / b - 1f); v.add(which); v.add(kind) }; for (j in 0 until b) for (i in 0 until a) { val p = base + j * (a + 1) + i; val q = p + a + 1; order.add(p); order.add(q); order.add(p + 1); order.add(p + 1); order.add(q); order.add(q + 1) } }
        for (k in 0..4) sheet(nu, nv, k.toFloat(), 0f, 0.03f)
        if (threads > 0) sheet(2, 8, 0f, 3f); for (k in 0 until threads) { sheet(2, 1, k.toFloat(), 1f); sheet(1, 1, k.toFloat(), 2f) }
        return v.toFloatArray() to order
    }

    private fun makeFlowers() {
        val r = Random(11); val all = ArrayList<FloatArray>()
        for (s in SPOTS.split(' ')) {
            val (px, py, pr) = s.split(',').map { it.toFloat() }; val x = (px - 368f) / 100f; val z = (py - 523.5f) / 100f; val wide = pr / 100f
            val n = if (wide < 0.215f) 1 else if (wide < 0.27f) 2 else if (wide < 0.33f) 3 else if (wide < 0.39f) 4 else 5; var tries = 0; var made = 0
            while (made < n && tries++ < 60) {
                val a = r.nextFloat() * TURN; val d = if (n == 1) 0f else wide * (0.35f + 0.55f * r.nextFloat()); val fx = x + cos(a) * d; val fz = z + sin(a) * d; val size = 0.172f + 0.055f * r.nextFloat() - (if (wide < 0.14f) 0.05f else 0f)
                if (all.any { hypot(it[0] - fx, it[2] - fz) < 0.74f * (size + it[3]) }) continue
                // nothing grows through the book; a flower beside it may hang over its edge a little
                val bx = fx - BOOK_X; val bz = fz - BOOK_Z; val lx = bx * TILT_C - bz * TILT_S; val lz = bx * TILT_S + bz * TILT_C; if (abs(lx) < 2.06f + size * 0.75f && abs(lz) < 1.50f + size * 0.75f) continue
                val lean = 0.10f + 0.50f * r.nextFloat() * r.nextFloat() + (if (n > 1) 0.22f else 0f)
                all.add(floatArrayOf(fx, 0.33f + 0.15f * r.nextFloat(), fz, size, r.nextFloat() * TURN, lean, if (n > 1) a else r.nextFloat() * TURN, r.nextFloat())); made++
            }
        }
        flowers = all.size; val each = array(floats(FloatArray(flowers * 8) { all[it / 8][it % 8] }))
        fun model(mesh: Pair<FloatArray, List<Int>>): Int { val a = gen(GL::glGenVertexArrays); GL.glBindVertexArray(a); array(floats(mesh.first)); attribute(0, 4, 16, 0); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, each); attribute(1, 4, 32, 0, 1); attribute(2, 4, 32, 16, 1); order(mesh.second); GL.glBindVertexArray(0); return a }
        val fine = petals(detail.petal, detail.petal + 1, 15); flowerVao = model(fine); flowerCount = fine.second.size
        val rough = petals(4, 4, 0); shapeVao = model(rough); shapeCount = rough.second.size
    }

    // ------------------------------------------------ leaves overhead: many soft ovals along a few twigs, seen only as shade
    private fun paintLeaves() {
        val n = 256; var m = FloatArray(n * n) { 1f }; val r = Random(5)
        fun leaf(cx: Float, cy: Float, a: Float, l: Float) { val c = cos(a); val s = sin(a); val b = (l + 2f).toInt(); for (y in -b..b) for (x in -b..b) { val u = (x * c + y * s) / l; val v = (-x * s + y * c) / (l * 0.42f); if (abs(u) < 1f && abs(v) < (1f - u * u)) m[((cy + y).toInt() and 255) * n + ((cx + x).toInt() and 255)] = 0f } }
        repeat(22) { var x = r.nextFloat() * n; var y = r.nextFloat() * n; var a = r.nextFloat() * TURN; repeat(9) { k -> x += cos(a) * 11f; y += sin(a) * 11f; a += (r.nextFloat() - 0.5f) * 0.5f; leaf(x, y, a + (if (k % 2 == 0) 0.9f else -0.9f), 7f + 8f * r.nextFloat()) } }
        repeat(3) { val o = FloatArray(n * n); for (y in 0 until n) for (x in 0 until n) { var s = 0f; for (d in -2..2) s += m[y * n + (x + d and 255)]; o[y * n + x] = s / 5f }; val q = FloatArray(n * n); for (y in 0 until n) for (x in 0 until n) { var s = 0f; for (d in -2..2) s += o[(y + d and 255) * n + x]; q[y * n + x] = s / 5f }; m = q }
        val b = room(n * n); for (f in m) b.put((f * 255f).toInt().toByte()); leaves = picture(b, n, n, GL.GL_R8, GL.GL_RED)
    }

    // ------------------------------------------------ butterflies
    private val sheet = FloatArray(2 * (2 * POINTS * POINTS + 4) * 5); private val sheetBytes = room(sheet.size * 4)
    private fun makeFlies() {
        val order = ArrayList<Int>()
        for (k in 0..1) for (j in 0 until POINTS - 1) for (i in 0 until POINTS - 1) { val a = k * POINTS * POINTS + j * POINTS + i; val b = a + POINTS; order.add(a); order.add(b); order.add(a + 1); order.add(a + 1); order.add(b); order.add(b + 1) }
        flyCount = order.size; val b = 2 * POINTS * POINTS; order.addAll(listOf(b, b + 1, b + 2, b + 2, b + 1, b + 3)); val one = b + 4; order.addAll(order.toList().map { it + one })
        flyVao = gen(GL::glGenVertexArrays); GL.glBindVertexArray(flyVao); flyVbo = array(rewound(sheetBytes), GL.GL_DYNAMIC_DRAW); attribute(0, 3, 20, 0); attribute(1, 2, 20, 12); order(order); GL.glBindVertexArray(0)
    }

    /** Both of them at [t], with the wings where they were [ago]. */
    private fun bend(t: Float, ago: Float) {
        var n = 0
        for (i in 0..1) {
            val own = t + i * 2.7f; val glide = chase.glide(i, t); val lean = (0.35f * chase.veer[i] + 0.10f * sin(own * 2.1f)).coerceIn(-0.4f, 0.4f); val pitch = 0.16f + 0.10f * sin(own * 1.7f) - 0.09f * chase.beat(i, t) * (1f - glide)
            val turn = chase.look[i] + 0.09f * sin(own * 2.9f); val fx = cos(turn); val fz = sin(turn); val size = if (i == 0) 0.43f else 0.385f; val p = chase.at[i]; val cp = cos(pitch); val sp = sin(pitch)
            fun put(x: Float, along: Float, y: Float, u: Float, v: Float) { val f = along * cp - y * sp; val up = along * sp + y * cp; sheet[n++] = p[0] + (fx * f - fz * x) * size; sheet[n++] = p[1] + up * size; sheet[n++] = p[2] + (fz * f + fx * x) * size; sheet[n++] = u; sheet[n++] = v }
            for (side in intArrayOf(-1, 1)) for (r in 0 until POINTS) for (k in 0 until POINTS) {
                val u = k / (POINTS - 1f); val v = r / (POINTS - 1f); val sx = (u * art.wingW - ReadingArt.ROOT_X) / ReadingArt.UNIT; val sy = (v * art.wingH - ReadingArt.ROOT_Y) / ReadingArt.UNIT
                val late = 0.016f * max(0f, sx) + 0.014f * max(0f, sy + 0.2f); val up = ((0.38f + 0.80f * chase.beat(i, t - ago - late)) * (1f - glide) + (0.16f + 0.10f * sx) * glide + lean * side).coerceIn(-0.75f, 1.36f)
                put(sx * cos(up) * side, -sy, sx * sin(up), u, v)
            }
            val bw = art.bodyW / 2f / ReadingArt.UNIT; val y0 = ReadingArt.ROOT_Y / ReadingArt.UNIT; val y1 = (art.bodyH - ReadingArt.ROOT_Y) / ReadingArt.UNIT
            put(-bw, y0, 0.035f, 0f, 0f); put(bw, y0, 0.035f, 1f, 0f); put(-bw, -y1, 0.035f, 0f, 1f); put(bw, -y1, 0.035f, 1f, 1f)
        }
        val b = sheetBytes.asFloatBuffer(); b.put(sheet); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, flyVbo); GL.glBufferData(GL.GL_ARRAY_BUFFER, sheetBytes.capacity(), rewound(sheetBytes), GL.GL_DYNAMIC_DRAW)
    }

    // ------------------------------------------------ drawing
    private fun use(p: GardenProgram, m: FloatArray) {
        GL.glUseProgram(p.id); GL.glUniformMatrix4fv(p["uVP"], 1, false, m, 0); GL.glUniformMatrix4fv(p["uSunVP"], 1, false, sunVP, 0); GL.glUniform3f(p["uSun"], sun[0], sun[1], sun[2]); GL.glUniform3f(p["uEye"], eye[0], eye[1], eye[2]); GL.glUniform1f(p["uTime"], clock)
    }
    private fun put(p: GardenProgram, name: String, unit: Int, texture: Int) { GL.glActiveTexture(GL.GL_TEXTURE0 + unit); GL.glBindTexture(GL.GL_TEXTURE_2D, texture); GL.glUniform1i(p[name], unit) }
    /** The blades between [z0] and [z1]. In portions: some phones keep every corner of a picture in memory until it is finished. */
    private fun lawn(p: GardenProgram, z0: Float = -6.5f, z1: Float = 6.5f) {
        GL.glUniform4f(p["uBook"], BOOK_X, BOOK_Z, TILT_C, TILT_S); GL.glUniform1f(p["uAll"], detail.blades.toFloat()); GL.glBindVertexArray(none)
        var i = (((z0 + 6.5f) / 13f).coerceIn(0f, 1f) * detail.blades).toInt(); val end = (((z1 + 6.5f) / 13f).coerceIn(0f, 1f) * detail.blades).toInt()
        while (i < end) { val n = min(PORTION, end - i); GL.glUniform1i(p["uFrom"], i); GL.glDrawArraysInstanced(GL.GL_TRIANGLE_STRIP, 0, 14, n); GL.glFlush(); i += n }
    }
    private fun solid() { GL.glEnable(GL.GL_DEPTH_TEST); GL.glDepthFunc(GL.GL_LEQUAL); GL.glDepthMask(true); GL.glDisable(GL.GL_BLEND); GL.glDisable(GL.GL_CULL_FACE); GL.glColorMask(true, true, true, true) }

    private fun stillShadows() {
        solid(); GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, stillFbo); GL.glViewport(0, 0, 2048, 2048); GL.glClear(GL.GL_DEPTH_BUFFER_BIT)
        use(grassShade, vp); lawn(grassShade); use(bookShade, vp); GL.glBindVertexArray(bookVao); GL.glDrawElements(GL.GL_TRIANGLES, bookCount, GL.GL_UNSIGNED_SHORT, 0)
    }

    /** One tile of the still part: drawn as large as the whole page, then shrunk into its place. */
    private fun still() {
        val n = detail.tiles; val k = n * n - todo; val tx = k % n; val ty = k / n; val mx = w / tw.toFloat(); val my = h / th.toFloat(); val ax = mx - 1f - 2f * tx; val ay = my - 1f - 2f * ty
        for (c in 0..3) { tile[c * 4] = vp[c * 4] * mx + vp[c * 4 + 3] * ax; tile[c * 4 + 1] = vp[c * 4 + 1] * my + vp[c * 4 + 3] * ay; tile[c * 4 + 2] = vp[c * 4 + 2]; tile[c * 4 + 3] = vp[c * 4 + 3] }
        solid(); GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, tileFbo); GL.glViewport(0, 0, tw * n, th * n); GL.glClearColor(0f, 0f, 0f, 1f); GL.glClear(GL.GL_COLOR_BUFFER_BIT or GL.GL_DEPTH_BUFFER_BIT)
        use(book, tile); put(book, "uStill", 0, stillMap); put(book, "uPrint", 1, print); GL.glBindVertexArray(bookVao); GL.glDrawElements(GL.GL_TRIANGLES, bookCount, GL.GL_UNSIGNED_SHORT, 0)
        use(grass, tile); put(grass, "uStill", 0, stillMap)
        val low = 5.35f - 10.7f * ty / n; lawn(grass, low - 10.7f / n - 0.9f, low + 0.9f)
        use(soil, tile); put(soil, "uStill", 0, stillMap); GL.glBindVertexArray(quad); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4)
        GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, keepFbo); GL.glDepthFunc(GL.GL_ALWAYS); GL.glViewport(tx * tw, ty * th, tw, th)
        GL.glUseProgram(shrink.id); put(shrink, "uA", 0, tileTex[0]); put(shrink, "uB", 1, tileTex[1]); put(shrink, "uD", 2, tileTex[2]); GL.glUniform1i(shrink["uTiles"], n); GL.glUniform2f(shrink["uFrom"], (tx * tw).toFloat(), (ty * th).toFloat())
        GL.glBindVertexArray(quad); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4); GL.glDepthFunc(GL.GL_LEQUAL); todo--
    }

    /** Draws the next picture. False while the still part is being prepared: then there is nothing to show yet. */
    fun frame(dt: Float): Boolean {
        if (todo > 0) { still(); GL.glFlush(); return false }
        clock += dt; val t = clock; chase.step(t); bend(t, 0f)
        // shadows of everything that moves
        solid(); GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, movingFbo); GL.glViewport(0, 0, detail.shadow, detail.shadow); GL.glClear(GL.GL_DEPTH_BUFFER_BIT)
        use(flowerShade, vp); GL.glBindVertexArray(shapeVao); GL.glDrawElementsInstanced(GL.GL_TRIANGLES, shapeCount, GL.GL_UNSIGNED_SHORT, 0, flowers)
        use(flyShade, vp); flies(flyShade)

        GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, target); GL.glViewport(0, 0, w, h); GL.glClearColor(0f, 0f, 0f, 1f); GL.glClear(GL.GL_COLOR_BUFFER_BIT or GL.GL_DEPTH_BUFFER_BIT)
        use(join, vp); GL.glUniformMatrix4fv(join["uBack"], 1, false, back, 0); put(join, "uA", 0, keepTex[0]); put(join, "uB", 1, keepTex[1]); put(join, "uD", 2, keepTex[2]); put(join, "uMoving", 3, movingMap); put(join, "uLeaves", 4, leaves)
        GL.glDepthFunc(GL.GL_ALWAYS); GL.glBindVertexArray(quad); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4); GL.glDepthFunc(GL.GL_LEQUAL)
        use(flower, vp); put(flower, "uMoving", 3, movingMap); put(flower, "uLeaves", 4, leaves); GL.glBindVertexArray(flowerVao); GL.glDrawElementsInstanced(GL.GL_TRIANGLES, flowerCount, GL.GL_UNSIGNED_SHORT, 0, flowers)

        GL.glEnable(GL.GL_BLEND); GL.glBlendFuncSeparate(GL.GL_SRC_ALPHA, GL.GL_ONE_MINUS_SRC_ALPHA, GL.GL_ZERO, GL.GL_ONE); GL.glDepthMask(false)
        use(fly, vp); put(fly, "uLeaves", 4, leaves)
        for (ghost in 3 downTo 0) { if (ghost < 3) bend(t, 0.0042f * ghost) else bend(t, 0.0126f); GL.glUniform1f(fly["uThere"], if (ghost == 0) 1f else 0.28f); flies(fly) }
        GL.glDisable(GL.GL_DEPTH_TEST); GL.glBlendFuncSeparate(GL.GL_ONE, GL.GL_SRC_ALPHA, GL.GL_ZERO, GL.GL_ONE)
        GL.glUseProgram(air.id); GL.glUniform1f(air["uTime"], t); GL.glBindVertexArray(quad); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4)
        GL.glDepthMask(true); GL.glDisable(GL.GL_BLEND); GL.glBindVertexArray(0)
        return true
    }
    private fun flies(p: GardenProgram) {
        GL.glBindVertexArray(flyVao)
        for (i in 1 downTo 0) { val from = i * (flyCount + 6) * 2; GL.glUniform1f(p["uThin"], 0.5f); put(p, "uSkin", 0, wing); GL.glDrawElements(GL.GL_TRIANGLES, flyCount, GL.GL_UNSIGNED_SHORT, from); GL.glUniform1f(p["uThin"], 0f); put(p, "uSkin", 0, body); GL.glDrawElements(GL.GL_TRIANGLES, 6, GL.GL_UNSIGNED_SHORT, from + flyCount * 2) }
    }

    private companion object {
        const val PITCH = 1.40f; const val PORTION = 20000; const val POINTS = 9; const val BOOK_X = 0.36f; const val BOOK_Z = 0.03f
        val TILT_C = cos(0.283f); val TILT_S = sin(0.283f)
        /** Where flowers grow: middle and size of every tuft. */
        const val SPOTS = "0,0,40 41,0,40 105,0,10 171,0,28 289,0,16 311,0,16 386,0,40 415,0,40 449,0,40 735,2,18 128,12,10 557,16,18 524,25,12 43,32,40 372,40,28 716,49,38 " +
            "735,49,40 0,51,40 428,51,20 168,62,12 240,70,16 173,89,12 590,90,20 664,100,40 412,108,20 204,109,16 637,112,40 251,118,10 25,119,14 127,120,12 478,124,26 335,125,20 " +
            "713,127,16 54,137,10 290,155,16 511,169,18 23,170,20 550,176,10 231,178,26 122,193,16 11,194,32 623,199,22 92,201,18 515,202,16 205,219,24 52,229,18 622,229,22 721,229,16 " +
            "152,231,16 320,233,38 413,236,22 286,262,20 47,264,18 0,267,20 466,269,20 243,281,32 72,296,16 365,297,14 735,306,18 285,310,20 329,310,12 170,314,24 17,321,34 194,339,40 " +
            "46,340,40 735,351,18 161,356,40 98,359,12 689,361,18 628,379,20 161,380,32 0,386,10 603,405,16 735,413,26 90,434,24 105,435,26 687,439,22 115,460,26 52,488,22 661,500,16 " +
            "0,504,32 82,536,28 42,541,18 735,562,20 684,566,12 39,603,20 115,618,20 689,619,12 64,671,10 532,674,22 735,685,10 187,707,24 153,717,36 557,719,14 645,722,32 735,726,34 " +
            "81,727,20 383,732,30 627,743,20 642,745,26 292,749,26 535,749,36 27,758,22 548,760,20 211,785,20 678,786,26 503,787,30 369,789,36 561,789,28 94,793,18 47,803,14 427,808,24 " +
            "300,822,24 505,823,20 622,826,20 268,833,20 161,835,34 643,842,32 0,844,32 55,846,10 95,850,10 138,852,26 516,855,12 565,863,26 654,868,30 485,869,38 507,881,40 159,895,18 " +
            "352,899,40 510,899,40 314,910,28 82,911,34 272,915,40 372,919,40 548,919,40 200,926,18 511,926,38 492,929,34 565,931,22 710,941,12 622,943,32 631,966,26 252,972,34 409,977,22 " +
            "576,979,20 94,992,18 215,993,40 358,1008,24 337,1019,36 676,1023,14 207,1029,38 233,1046,36 389,1046,14 631,1046,10"
    }
}
