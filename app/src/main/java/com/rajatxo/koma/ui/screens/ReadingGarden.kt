package com.rajatxo.koma.ui.screens

import android.opengl.GLES30 as GL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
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
uniform vec3 uPer;                                                         // one unit of the world, measured in the sun's own picture
const vec3 SUN = vec3(3.90, 3.18, 2.20);
const vec3 SKY = vec3(0.225, 0.285, 0.325);
const vec3 LAWN = vec3(0.060, 0.110, 0.022);
float hash(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
float vnoise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y); }
vec3 inSun(vec3 p) { vec4 q = uSunVP * vec4(p, 1.0); return q.xyz * 0.5 + 0.5; }
float soft(sampler2DShadow m, vec3 q, float e, float bias) { q.z -= bias * uPer.z; vec2 k = e * uPer.xy;
  return 0.25 * (texture(m, q + vec3(vec2(-0.9, -0.4) * k, 0.0)) + texture(m, q + vec3(vec2(0.4, -0.9) * k, 0.0)) + texture(m, q + vec3(vec2(0.9, 0.4) * k, 0.0)) + texture(m, q + vec3(vec2(-0.4, 0.9) * k, 0.0))); }
vec3 film(vec3 c) { c *= 0.60; c = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14); return pow(clamp(c, 0.0, 1.0), vec3(1.0 / 2.2)); }
"""

/** The shade of a tree which is not in the picture: 1 in the sun, towards 0 under its leaves. */
private const val LEAVES = """
uniform sampler2D uLeaves;
float dapple(vec3 p) {
  vec2 g = p.xz - uSun.xz / uSun.y * p.y;
  vec2 w = vec2(sin(uTime * 0.43) + 0.5 * sin(uTime * 0.71 + 1.0), cos(uTime * 0.37) + 0.5 * sin(uTime * 0.59)) * 0.035;
  float a = texture(uLeaves, (g + w) * 0.105 + vec2(0.13, 0.37)).r, b = texture(uLeaves, (g * 1.7 - w * 1.6) * 0.105 + vec2(0.61, 0.08)).r;
  float open = 0.20 * smoothstep(-4.6, -0.6, g.y) + 0.20 * smoothstep(1.2, 2.8, g.y) - 0.14 * smoothstep(1.6, 3.6, abs(g.x - 0.3)) - 0.20 * smoothstep(4.2, 7.5, g.y);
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
uniform sampler2DShadow uStill; float gPaper = 0.0;
void keep(vec3 sky, vec3 sun) { oSky = vec4(sqrt(clamp(sky, 0.0, 1.0)), gPaper); oSun = vec4(sqrt(clamp(sun * 0.25, 0.0, 1.0)), 1.0); }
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
  float s = soft(uStill, inSun(vP + uSun * 0.006), 0.0145, 0.010);
  float d = dot(N, uSun), through = max(-d, 0.0) * 0.6 + 0.22;
  float hair = pow(max(0.0, sqrt(max(0.0, 1.0 - pow(dot(T, normalize(uSun + V)), 2.0)))), 42.0);
  keep(a * (SKY * (0.35 + 0.65 * N.y) + LAWN) * mix(0.10, 1.0, deep), (a * (max(d, 0.0) + through * vec3(1.05, 1.15, 0.55)) + vec3(0.020, 0.022, 0.012) * hair) * SUN * s * mix(0.45, 1.0, deep));
}
"""
private const val SoilV = HEAD + "layout(location = 0) in vec2 aAt; out vec3 vP; void main() { vP = vec3(aAt.x * 9.0, 0.0, aAt.y * 16.0); gl_Position = uVP * vec4(vP, 1.0); }"
private const val SoilF = HEAD + KEEP + "in vec3 vP; void main() { vec3 a = mix(vec3(0.014, 0.020, 0.007), vec3(0.030, 0.042, 0.012), vnoise(vP.xz * 9.0)); keep(a * SKY * 0.4, a * SUN * 0.5 * soft(uStill, inSun(vP), 0.0145, 0.012)); }"

// ---- the book
private const val BookV = HEAD + """
layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNor; layout(location = 2) in vec3 aUV;
out vec3 vP, vN, vU;
void main() { vP = aPos; vN = aNor; vU = aUV; gl_Position = uVP * vec4(aPos, 1.0); }
"""
private const val BookShadeV = HEAD + "layout(location = 0) in vec3 aPos; void main() { gl_Position = uSunVP * vec4(aPos, 1.0); }"
/** Old paper: fibres, a few spots, darker towards the edges. */
private const val PAPER = """
const float DEEP = 1.40;
// the paper of the book: [u] from the fold to the edge, [v] from top to bottom
vec3 paper(vec2 m, vec2 at) {
  vec3 a = vec3(0.700, 0.652, 0.565) * (0.95 + 0.065 * vnoise(at * 6.0) + 0.050 * (vnoise(at * 120.0) - 0.5) + 0.030 * (vnoise(at * vec2(260.0, 60.0)) - 0.5));
  float rim = min(1.0 - m.x, min(m.y, 1.0 - m.y) * 1.6); a = mix(a, vec3(0.50, 0.37, 0.22), 0.62 * smoothstep(0.085, 0.0, rim + 0.030 * vnoise(at * 9.0)));
  a = mix(a, vec3(0.52, 0.40, 0.25), 0.30 * smoothstep(0.64, 0.86, vnoise(at * 2.7 + 11.0)) * vnoise(at * 31.0));
  return a;
}
"""
private const val BookF = HEAD + KEEP + PAPER + """
in vec3 vP, vN, vU;
void main() {
  vec3 N = normalize(vN), V = normalize(uEye - vP); vec3 a; float shut = 1.0, shine = 0.0; float kind = vU.z;
  if (kind < 1.5) {                                                        // 0 the left page, 1 the right one; u runs from the fold to the edge
    a = paper(vU.xy, vP.xz); gPaper = 1.0;
    shut = mix(0.22, 1.0, smoothstep(0.0, 0.10, vU.x));
  } else if (kind < 2.5) {                                                 // the edges of all the other pages, no two alike
    float n = vU.y * 30.0 + 0.9 * vnoise(vec2(vU.x * 5.0, vU.y * 4.0)), one = floor(n), f = fract(n), each = hash(vec2(one, 3.0)), worn = vnoise(vec2(vU.x * 26.0, one * 5.1));
    a = mix(vec3(0.30, 0.20, 0.11), vec3(0.62, 0.49, 0.32), each * 0.6 + worn * 0.4) * mix(0.38, 1.0, smoothstep(0.0, 0.30, f) * smoothstep(1.0, 0.72, f)); shut = 0.45 + 0.55 * vU.y;
  } else if (kind < 3.5) {                                                 // the board: dark cloth over a hard edge
    float g = vnoise(vP.xz * 46.0), weave = 0.5 + 0.25 * sin(vP.x * 330.0) + 0.25 * sin(vP.z * 330.0); a = mix(vec3(0.026, 0.008, 0.012), vec3(0.060, 0.019, 0.024), g * 0.6 + weave * 0.4); shine = 0.02 * g;
  } else {                                                                 // the ribbon between the pages
    float w = 0.5 + 0.5 * sin(vU.y * 900.0); a = mix(vec3(0.110, 0.006, 0.012), vec3(0.200, 0.014, 0.024), w * 0.5 + 0.5 * vnoise(vU.xy * vec2(6.0, 90.0))); shine = 0.035;
  }
  float s = soft(uStill, inSun(vP + N * 0.012), 0.017, 0.012);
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
  ivec2 p = ivec2(gl_FragCoord.xy - uFrom) * uTiles; vec3 a = vec3(0.0), b = vec3(0.0); float d = 1.0, mark = 0.0;
  for (int y = 0; y < uTiles; y++) for (int x = 0; x < uTiles; x++) { ivec2 q = p + ivec2(x, y); vec4 e = texelFetch(uA, q, 0); vec3 f = texelFetch(uB, q, 0).rgb; a += e.rgb * e.rgb; b += f * f; mark += e.a; d = min(d, texelFetch(uD, q, 0).r); }
  float n = float(uTiles * uTiles); oA = vec4(sqrt(a / n), mark / n); oB = vec4(sqrt(b / n), 1.0); gl_FragDepth = d;
}
"""
/** What is printed on a page, and the light a butterfly throws on things near it. */
private const val EXTRAS = """
uniform sampler2D uPrint; uniform float uSharp; uniform vec3 uFly[2], uGlow[2];
float ink(float side, vec2 m, float sheet) { vec2 q = vec2(side < 0.0 ? 0.5 - m.x * 0.5 : 0.5 + m.x * 0.5, (sheet + clamp(m.y, 0.002, 0.998)) / 3.0); return min(1.0, textureLod(uPrint, q, uSharp).r * 1.3) * 0.96; }
vec3 glow(vec3 p) { vec3 c = vec3(0.0); for (int i = 0; i < 2; i++) { vec3 d = p - uFly[i]; c += uGlow[i] * exp(-dot(d.xz, d.xz) * 2.1) * 0.55; } return c; }
"""
private const val JoinF = HEAD + LEAVES + EXTRAS + """
in vec2 v; out vec4 o; uniform sampler2D uA, uB, uD; uniform sampler2DShadow uMoving; uniform mat4 uBack; uniform vec4 uView, uBook; uniform vec2 uFit, uWide, uSheets;
void main() {
  vec2 s0 = v * 2.0 - 1.0, r = vec2(s0.x * uView.x, s0.y * uView.y + uView.z), at = (r * 0.5 + 0.5) * uFit; vec4 a = texture(uA, at); vec3 b = texture(uB, at).rgb; float d = texture(uD, at).r;
  vec4 w = uBack * vec4(r, d * 2.0 - 1.0, 1.0); vec3 P = w.xyz / w.w; vec3 q = inSun(P); float white = 1.0;
  if (a.a > 0.2) {
    vec2 l = P.xz - uBook.xy; l = vec2(l.x * uBook.z - l.y * uBook.w, l.x * uBook.w + l.y * uBook.z); float side = l.x < 0.0 ? -1.0 : 1.0, x = abs(l.x) / (side < 0.0 ? uWide.x : uWide.y), u = x;
    for (int i = 0; i < 3; i++) u = x + 0.035 * sin(3.14159 * u); white = 1.0 - a.a * ink(side, vec2(u, l.y / 1.40 * 0.5 + 0.5), side < 0.0 ? uSheets.x : uSheets.y);
  }
  float s = 0.5 * soft(uMoving, q, 0.016, 0.026) + 0.5 * soft(uMoving, q, 0.045, 0.036);
  float near = soft(uMoving, q - vec3(0.0, 0.0, 0.024 * uPer.z), 0.125, 0.036);                // it is darker all around a flower
  vec3 sky = a.rgb * a.rgb, sun = b * b * 4.0;
  o = vec4(film((sky * (mix(0.50, 1.0, near) + glow(P) * 5.0) + sun * dapple(P) * s) * white), 1.0); gl_FragDepth = d;
}
"""

// ---- the page which is just being turned
private const val LeafV = HEAD + """
layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNor; layout(location = 2) in vec2 aUV; out vec3 vP, vN; out vec2 vU;
void main() { vP = aPos; vN = aNor; vU = aUV; gl_Position = uVP * vec4(aPos, 1.0); }
"""
private const val LeafF = HEAD + LEAVES + EXTRAS + PAPER + """
in vec3 vP, vN; in vec2 vU; out vec4 o; uniform sampler2DShadow uMoving; uniform vec2 uSheets; uniform float uThere;
void main() {
  vec3 N = normalize(vN), V = normalize(uEye - vP); bool front = dot(N, V) > 0.0; if (!front) N = -N;       // front: the old right page, back: the new left one
  vec3 a = paper(vU, vU * vec2(1.7, 2.8) + (front ? 0.0 : 7.0)) * (1.0 - (front ? ink(1.0, vU, uSheets.x) : ink(-1.0, vU, uSheets.y)));
  float behind = front ? ink(-1.0, vU, uSheets.y) : ink(1.0, vU, uSheets.x), d = dot(N, uSun), shut = mix(0.22, 1.0, smoothstep(0.0, 0.10, vU.x));
  float s = soft(uMoving, inSun(vP + N * 0.02), 0.020, 0.030) * dapple(vP);
  vec3 sun = SUN * s * (max(d, 0.0) + max(-d, 0.0) * vec3(0.52, 0.44, 0.30) * (1.0 - 0.45 * behind));       // thin paper: the sun and the print of the other side come through
  o = vec4(film(a * (sun * mix(0.6, 1.0, shut) + (SKY * vec3(1.55, 1.25, 1.02) * (0.62 + 0.38 * N.y) + LAWN * 0.5 + glow(vP)) * shut)), uThere);
}
"""

// ---- flowers. a petal is a small sheet; where its points lie is worked out here
private const val PETALS = """
layout(location = 0) in vec4 aAt; layout(location = 1) in vec4 iPos; layout(location = 2) in vec4 iForm; layout(location = 3) in vec2 iBend;
// aAt: along, across, which one, kind (0 petal, 1 thread, 2 its tip, 3 the middle, 4 a green leaf under it). iPos: place and size. iForm: turn, lean, lean direction, own number
float own(float n) { return fract(sin(n * 91.17 + iForm.w * 437.3) * 4375.85); }
vec3 form(vec2 m) {
  float u = m.x, v = m.y, a = aAt.z;
  if (aAt.w < 0.5) {
    float open = 0.42 + 0.34 * own(7.0) + 0.16 * (own(a + 1.0) - 0.5), wide = 0.445 + 0.06 * own(a + 11.0);
    float w = wide * pow(u + 0.004, 0.62) * (1.0 - 0.30 * u * u * u), r = u * (1.0 - 0.30 * v * v * u * u) - 0.115 * exp(-v * v * 30.0) * pow(u, 8.0) + 0.018 * sin(v * 9.0 + own(a) * 6.0) * u * u;
    float h = 0.05 + open * (0.62 * u * u - 0.22 * u * u * u) + 0.17 * v * v * u * (1.0 - 0.45 * u) + (0.030 * sin(v * 5.5 + own(a + 3.0) * 6.3) + 0.012 * sin(v * 13.0 + u * 7.0 + own(a + 4.0) * 6.3)) * u * u + 0.05 * (own(a + 5.0) - 0.5) * u;
    float t = (a + 0.16 * (own(a + 9.0) - 0.5)) * 1.256637; vec2 d = vec2(cos(t), sin(t));
    vec2 f = d * r * (1.0 - 0.16 * open) + vec2(-d.y, d.x) * v * w; return vec3(f.x, h, f.y);
  }
  if (aAt.w < 2.5) {
    float t = a * 2.399963 + own(1.0) * 6.0, l = 0.27 + 0.24 * own(a + 20.0), e = aAt.w < 1.5 ? u : 1.0; vec2 d = vec2(cos(t), sin(t));
    vec3 p = vec3(d.x * l * e * 0.92, 0.06 + e * (0.17 + 0.14 * own(a + 40.0)), d.y * l * e * 0.92); vec3 s = vec3(-d.y, 0.0, d.x);
    return aAt.w < 1.5 ? p + s * v * 0.0095 : p + s * v * 0.030 + vec3(d.x, 0.15, d.y) * (u - 0.5) * 0.075;
  }
  if (aAt.w > 3.5) {                                                         // a leaf: pointed, folded along its middle, its edge a little wavy
    float t = own(a + 60.0) * 6.2832 + a * 2.2, w = 0.30 * pow(sin(3.14159 * pow(min(u, 0.995), 0.72)), 0.9), l = step(own(a + 70.0), 0.62) * (1.15 + 0.55 * own(a + 80.0)); vec2 d = vec2(cos(t), sin(t));
    vec2 f = d * u * l + vec2(-d.y, d.x) * v * w * l; return vec3(f.x, -0.30 + 0.10 * abs(v) - 0.28 * u * u + 0.022 * sin(u * 26.0) * v * v, f.y);
  }
  return vec3(cos(v * 3.14159) * u * 0.085, 0.10 + 0.05 * (1.0 - u * u), sin(v * 3.14159) * u * 0.085);
}
// how far it is bent just now: worked out on the processor, every flower is a small spring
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
  vec2 b = iBend, m = aAt.xy; vec3 c = form(m); vP = place(c, b); float e = 0.02;
  vec3 du = form(m + vec2(m.x > 0.5 ? -e : e, 0.0)) - c, dv = form(m + vec2(0.0, m.y > 0.0 ? -e : e)) - c; if (m.x > 0.5) du = -du; if (m.y > 0.0) dv = -dv;
  vec3 n = aAt.w > 0.5 ? vec3(c.x, 0.5, c.z) : cross(dv, du); vec3 o = place(vec3(0.0), b); vN = (place(normalize(n + vec3(0.0, 1e-5, 0.0)), b) - o) / iPos.w;
  vK = vec4(aAt.xy, aAt.z, aAt.w); vOwn = iForm.w; gl_Position = uVP * vec4(vP, 1.0);
}
"""
private const val FlowerShadeV = HEAD + PETALS + "void main() { gl_Position = uSunVP * vec4(place(form(aAt.xy), iBend), 1.0); }"
private const val FlowerF = HEAD + LEAVES + EXTRAS + """
in vec3 vP, vN; in vec4 vK; in float vOwn; out vec4 o; uniform sampler2DShadow uMoving;
void main() {
  vec3 N = normalize(vN), V = normalize(uEye - vP); if (dot(N, V) < 0.0) N = -N; vec3 a; float shut = 1.0, through = 0.0, gloss = 0.0; float u = vK.x, v = vK.y;
  if (vK.w < 0.5) {
    // veins fan out from the base; between them the petal is thin and a little crumpled
    float fan = v * 15.0 * (0.50 + 0.50 * u) + vOwn * 50.0 + vK.z * 9.0, veins = vnoise(vec2(fan, u * 2.0)), fine = vnoise(vec2(fan * 3.1, u * 6.0 + vOwn * 20.0)), crease = vnoise(vec2(v * 4.0 + vK.z * 3.0, u * 5.0 + vOwn * 9.0));
    N = normalize(N + 0.26 * vec3(veins - 0.5, 0.0, crease - 0.5) + 0.10 * vec3(fine - 0.5, 0.0, 0.5 - fine));
    float blush = smoothstep(0.30, 1.05, u + 0.25 * v * v) * (0.28 + 0.60 * vOwn) + 0.16 * crease;
    a = mix(vec3(0.720, 0.672, 0.655), vec3(0.740, 0.500, 0.535), blush) * (0.84 + 0.18 * veins + 0.08 * fine);
    a = mix(a, vec3(0.50, 0.15, 0.17), 0.80 * smoothstep(0.40, 0.05, u + 0.14 * abs(v) - 0.12 * veins));
    shut = mix(0.25, 1.0, smoothstep(0.02, 0.60, u)) * (1.0 - 0.22 * smoothstep(0.72, 1.0, abs(v)) * (1.0 - u)); through = 0.62; gloss = 0.05;
  } else if (vK.w < 1.5) { a = mix(vec3(0.46, 0.16, 0.17), vec3(0.78, 0.62, 0.56), u); shut = 0.5 + 0.5 * u; through = 0.35; }
  else if (vK.w < 2.5) { a = mix(vec3(0.34, 0.15, 0.040), vec3(0.72, 0.43, 0.11), fract(vK.z * 0.37 + vOwn)); }
  else if (vK.w < 3.5) { a = mix(vec3(0.30, 0.26, 0.07), vec3(0.38, 0.10, 0.09), u); shut = 0.6; }
  else {
    float rib = smoothstep(0.10, 0.0, abs(v)), side = smoothstep(0.80, 1.0, 0.5 + 0.5 * sin((u * 9.0 - abs(v) * 2.6) * 6.2832)); a = mix(vec3(0.040, 0.092, 0.018), vec3(0.120, 0.090, 0.028), vOwn * 0.55);
    a *= 0.85 + 0.5 * rib + 0.30 * side; shut = 0.35 + 0.65 * smoothstep(0.25, 0.8, u); through = 0.55; gloss = 0.16;
  }
  float s = soft(uMoving, inSun(vP + N * 0.012), 0.0145, 0.019) * dapple(vP), d = dot(N, uSun); vec3 H = normalize(uSun + V);
  vec3 sun = SUN * s * (max(d, 0.0) * 0.84 + through * (max(-d, 0.0) * vec3(1.0, 0.82, 0.68) + 0.15)) * mix(0.50, 1.0, shut);
  o = vec4(film(a * (sun + (SKY * 1.15 * (0.62 + 0.38 * N.y) + LAWN * 0.7 + glow(vP) * 1.3) * shut) + gloss * SUN * s * pow(max(dot(N, H), 0.0), 24.0)), 1.0);
}
"""

// ---- butterflies: bent sheets, worked out on the processor
private const val FlyV = HEAD + "layout(location = 0) in vec3 aPos; layout(location = 1) in vec2 aUV; out vec3 vP; out vec2 vU; void main() { vP = aPos; vU = aUV; gl_Position = uVP * vec4(aPos, 1.0); }"
private const val FlyShadeV = HEAD + "layout(location = 0) in vec3 aPos; layout(location = 1) in vec2 aUV; out vec2 vU; void main() { vU = aUV; gl_Position = uSunVP * vec4(aPos, 1.0); }"
private const val FlyShadeF = "#version 300 es\nprecision mediump float; in vec2 vU; uniform sampler2D uSkin; void main() { if (texture(uSkin, vU).a < 0.5) discard; }"
/** The skin holds no colours: red is the powder, green how far out a point lies, blue the veins. Each butterfly brings its own two tones. */
private const val FlyF = HEAD + LEAVES + """
in vec3 vP; in vec2 vU; out vec4 o; uniform sampler2D uSkin; uniform float uThere, uBody; uniform vec3 uInner, uOuter;
void main() {
  vec4 t = texture(uSkin, vU); if (t.a < 0.02) discard; vec3 N = normalize(cross(dFdx(vP), dFdy(vP))), V = normalize(uEye - vP); if (dot(N, V) < 0.0) N = -N;
  float d = dot(N, uSun), s = mix(0.35, 1.0, dapple(vP)); vec3 c;
  if (uBody > 0.5) { vec3 a = pow(t.rgb, vec3(2.2)); c = a * (SUN * s * max(d, 0.0) * 0.7 + SKY * 1.8 + mix(uInner, uOuter, 0.5) * 0.9); }
  else {
    float sheen = pow(1.0 - abs(dot(N, V)), 2.0); vec3 a = mix(uInner, uOuter, smoothstep(0.10, 0.92, t.g + 0.22 * sheen)); a = mix(a, vec3(1.0), 0.30 * smoothstep(0.35, 0.0, abs(t.g - 0.34)));
    vec3 deep = mix(uInner, uOuter, 0.35) * mix(uInner, uOuter, 0.65) * 0.20; a = mix(a, deep, t.b * 0.52) * (0.50 + 0.74 * t.r);
    // they shine by themselves a little, and the sun goes through their wings
    c = a * (0.70 + s * (max(d, 0.0) * 0.48 + max(-d, 0.0) * 0.40)) + a * 0.25 * sheen;
  }
  // their tones are meant exactly as they are: no film curve, it would wash them out
  o = vec4(uBody > 0.5 ? film(c) : pow(clamp(c, 0.0, 1.0), vec3(1.0 / 2.2)), t.a * uThere * (uBody > 0.5 ? 1.0 : 1.0 - 0.42 * t.b));   // border and veins are a little see-through
}
"""
/** Haze around them, and the dust they leave behind: soft round spots of light. */
private const val HazeV = HEAD + "layout(location = 0) in vec3 aPos; layout(location = 1) in vec2 aUV; layout(location = 2) in vec4 aTone; out vec2 vU; out vec4 vC; void main() { vU = aUV; vC = aTone; gl_Position = uVP * vec4(aPos, 1.0); }"
private const val HazeF = """#version 300 es
precision highp float; in vec2 vU; in vec4 vC; out vec4 o;
void main() { float r = length(vU), g = max(0.0, 1.0 - r); float a = vC.a < 0.0 ? pow(g, 1.6) * 0.9 + exp(-r * r * 26.0) : g * g * (3.0 - 2.0 * g) * g; o = vec4(vC.rgb * a * abs(vC.a), 1.0); }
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
    /** 0 on the cover, 1 on the whole screen: there they roam further down. */
    var room = 0f
    val at = Array(2) { FloatArray(3) }; val look = FloatArray(2); val veer = FloatArray(2)
    private val q = FloatArray(2); private val o = FloatArray(2); private var seen = -1f
    /** The session is closing: both dart off, each to its own side, like the sheep do. */
    var flee = false
    private var away = 0f; private val off = FloatArray(4)
    private val shift = FloatArray(4); private val rush = FloatArray(4)
    /** 1 just after a finger came close, then slowly calm again. */
    val scare = FloatArray(2)

    /** A finger at (x, z) is too close: number [i] shoots away from it. Later it finds its way back. */
    fun startle(i: Int, x: Float, z: Float) {
        var dx = at[i][0] - x; var dz = at[i][2] - z; var l = hypot(dx, dz)
        if (l < 0.08f) { dx = cos(look[i]); dz = sin(look[i]); l = 1f }
        dx /= l; dz /= l; if (abs(at[i][0]) > 1.5f) dx -= at[i][0] * 0.35f                       // near the edge rather along it than out
        l = hypot(dx, dz) + 1e-3f; rush[i * 2] = dx / l * 10.5f; rush[i * 2 + 1] = dz / l * 10.5f; scare[i] = 1f
    }

    private fun way(t: Float, out: FloatArray) {
        val u = t * TURN / 20f                     // a lying eight which slowly changes its shape: it never stops, and never turns on the spot
        out[0] = (2.52f + 0.38f * sin(t * 0.053f)) * sin(u) + 0.09f * sin(t * 2.1f) + 0.04f * sin(t * 4.7f + 1f)
        out[1] = gMix(-1.18f, 0.15f, room) + 0.55f * sin(t * 0.073f + 2f) + 0.9f * room * sin(t * 0.117f) + (2.38f + 0.62f * sin(t * 0.089f)) * sin(2f * u + 0.6f * sin(t * 0.11f)) + 0.10f * sin(t * 2.7f + 1f) + 0.05f * sin(t * 5.3f)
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
        if (flee) { if (away == 0f) for (i in 0..1) { val side = if (at[i][0] + 0.001f * i >= 0f) 1f else -1f; val x = side * 1.3f + cos(look[i]); val y = -0.35f + 0.6f * sin(look[i]); val l = hypot(x, y) + 0.01f; off[i * 2] = x / l; off[i * 2 + 1] = y / l }; away += min(dt, 0.05f).coerceAtLeast(0.001f) }
        for (i in 0..1) {
            val d = dt.coerceIn(0f, 0.05f); scare[i] = max(0f, scare[i] - d / 1.5f); val calm = (1f - scare[i]) * (1f - scare[i])
            for (k in i * 2..i * 2 + 1) { rush[k] += (-2.5f * calm * shift[k] - (3.7f - 0.5f * calm) * rush[k]) * d; shift[k] += rush[k] * d }
            place(i, t + 0.10f, q); val x = q[0]; val y = q[1]; place(i, t - 0.10f, q); val dx = x - q[0] + 0.2f * rush[i * 2]; val dy = y - q[1] + 0.2f * rush[i * 2 + 1]
            val to = wrap((if (flee) atan2(off[i * 2 + 1], off[i * 2]) else atan2(dy, dx)) - look[i])
            if (fresh) { look[i] += to; veer[i] = 0f } else { val s = (to * (1f - exp(-dt * (9f + 13f * scare[i]))) * gEase(0.01f, 0.08f, hypot(dx, dy))).coerceIn(-(7f + 14f * scare[i]) * dt, (7f + 14f * scare[i]) * dt); look[i] += s; veer[i] += ((if (dt > 0f) s / dt else 0f) * 0.13f - veer[i]) * (1f - exp(-dt * 6f)) }
            place(i, t, q); val own = t + i * 2.7f
            val run = 9f * away * away; at[i][0] = q[0] + off[i * 2] * run + shift[i * 2]; at[i][2] = q[1] + off[i * 2 + 1] * run + shift[i * 2 + 1]; at[i][1] = 1.15f + 0.26f * sin(own * 0.9f + 1f) + 0.20f * i + 0.050f * beat(i, t - 0.06f) * (1f - glide(i, t))
        }
    }

    /** The stroke of the wings, -1..1: down fast, up a little slower. */
    fun beat(i: Int, t: Float): Float { val a = (t + i * 2.7f) * (if (i == 0) 27f else 30f) + 1.5f * sin(t * 1.3f + i); return sin(a + 0.35f * sin(a)) }
    fun glide(i: Int, t: Float): Float { val own = t + i * 2.7f; return 0.92f * max(0f, 1f - away * 6f) * (1f - min(1f, scare[i] * 2f)) * gEase(0.70f, 0.92f, 0.5f + 0.5f * sin(own * 1.15f) * sin(own * 0.43f + 1f)) }
}

// ---------------------------------------------------------------- the garden

// ---------------------------------------------------------------- the book: its shape, and how a page turns

private const val BOOK_X = 0.36f
private const val BOOK_Z = 0.03f
private val TILT_C = cos(0.283f)
private val TILT_S = sin(0.283f)
private const val DEEP = 1.40f                              // half the height of a page
private const val FOLD = 0.13f

private fun wideOf(side: Int) = if (side < 0) 1.70f else 1.66f
/** Height of the paper: it rises out of the fold, swells and sinks slowly towards its edge; a free corner lifts a little. */
private fun paperTop(side: Int, u: Float, z: Float): Float {
    val thick = if (side < 0) 0.29f else 0.33f
    return FOLD + (thick - FOLD) * (1f - exp(-u * 26f)) + 0.060f * sin(PI.toFloat() * u.pow(0.55f)) - 0.055f * u * u + 0.050f * gEase(0.7f, 1f, u) * gEase(0.55f, 1f, z * (if (side < 0) 1f else -1f)) + 0.005f * sin(z * 5f + u * 7f) * u
}
private fun paperOut(side: Int, u: Float) = wideOf(side) * (u - 0.035f * sin(PI.toFloat() * u))

/** Now and then a breath of wind takes a page: one, at most two after each other, then the book is left alone for a long time. */
internal class Turning(start: FloatArray) {
    var sheets = start; private set          // which print lies on the left and on the right
    var old = 0f; private set                               // print on the front of the page in the air; its back shows the new left one
    var at = -1f; private set                               // 0..1 while a page is in the air
    val there get() = gEase(0f, 0.03f, at) * (1f - gEase(0.97f, 1f, at))
    var clapped = false                                     // true for one picture, when a page has come down
    private var wait = 7f; private var more = 0; private val r = Random(System.nanoTime())
    val points = FloatArray((ACROSS + 1) * (DOWN + 1) * 8)

    fun step(dt: Float) {
        clapped = false
        if (at < 0f) {
            wait -= dt; if (wait > 0f) return
            if (more == 0) more = if (r.nextFloat() < 0.35f) 2 else 1
            at = 0f; old = sheets[1]; sheets = floatArrayOf(sheets[0], (sheets[1] + 1f) % 3f)
        } else {
            val before = at; at += dt / 2.5f; if (before < 0.90f && at >= 0.90f) clapped = true
            if (at >= 1f) { at = -1f; sheets = floatArrayOf((old + 1f) % 3f, sheets[1]); more--; wait = if (more > 0) 0.7f else 38f + 30f * r.nextFloat() }
        }
        if (at >= 0f) bend()
    }
    /** A finger on the book: turn now, unless a page is in the air already. */
    fun now() { if (at < 0f && wait > 0.2f) { wait = 0f; more = 1 } }

    /** The page keeps its length. At both ends it lies exactly on the paper; between them its edge first runs ahead, lifted by the wind, and later trails behind in the air. */
    private fun bend() {
        val air = sin(PI.toFloat() * at); val pos = Array(DOWN + 1) { FloatArray((ACROSS + 1) * 3) }
        for (j in 0..DOWN) {
            val t = j / DOWN.toFloat(); val z = t * 2f - 1f; val p = pos[j]; var x = 0f; var y = FOLD + 0.004f; p[0] = x; p[1] = y; p[2] = z * DEEP; val zl = z
            for (k in 1..ACROSS) {
                val u0 = (k - 1f) / ACROSS; val u1 = k / ACROSS.toFloat(); val um = (u0 + u1) / 2f
                val rx = paperOut(1, u1) - paperOut(1, u0); val ry = paperTop(1, u1, z) - paperTop(1, u0, z); val lx = paperOut(-1, u1) - paperOut(-1, u0); val ly = paperTop(-1, u1, zl) - paperTop(-1, u0, zl)
                val corner = 0.10f * z * um * um                                                        // the lower corner goes first
                val ahead = gMix(0.17f, -0.20f, gEase(0.05f, 0.70f, at)) * um + corner; val e = gEase(0f, 1f, at + air * ahead)
                val a = gMix(atan2(ry, rx), PI.toFloat() - atan2(ly, lx), e) + air * (0.10f * sin(at * 21f - um * 4f + z * 1.3f) * um)
                val l = gMix(hypot(rx, ry), hypot(lx, ly), e); x += cos(a) * l; y += sin(a) * l
                val side = if (x < 0f) -1 else 1; val under = paperTop(side, min(1f, abs(x) / wideOf(side)), z) + 0.004f + 0.02f * air; if (y < under) y = under
                p[k * 3] = x; p[k * 3 + 1] = y; p[k * 3 + 2] = z * DEEP + 0.05f * air * sin(um * 2f) * sin(at * 5f)
            }
        }
        var n = 0
        for (j in 0..DOWN) for (k in 0..ACROSS) {
            val a = pos[j]; val l = max(0, k - 1) * 3; val m = min(ACROSS, k + 1) * 3; val up = pos[max(0, j - 1)]; val dn = pos[min(DOWN, j + 1)]; val c = k * 3
            val ax = a[m] - a[l]; val ay = a[m + 1] - a[l + 1]; val az = a[m + 2] - a[l + 2]; val bx = dn[c] - up[c]; val by = dn[c + 1] - up[c + 1]; val bz = dn[c + 2] - up[c + 2]
            var nx = by * az - bz * ay; var ny = bz * ax - bx * az; var nz = bx * ay - by * ax; val s = 1f / (sqrt(nx * nx + ny * ny + nz * nz) + 1e-9f); nx *= s; ny *= s; nz *= s
            val x = a[c]; val z = a[c + 2]
            points[n++] = x * TILT_C + z * TILT_S + BOOK_X; points[n++] = a[c + 1]; points[n++] = -x * TILT_S + z * TILT_C + BOOK_Z
            points[n++] = nx * TILT_C + nz * TILT_S; points[n++] = ny; points[n++] = -nx * TILT_S + nz * TILT_C; points[n++] = k / ACROSS.toFloat(); points[n++] = j / DOWN.toFloat()
        }
    }
    companion object { const val ACROSS = 26; const val DOWN = 10 }
}

// ---------------------------------------------------------------- the garden

/**
 * Draws the scene. All calls come from one GL thread.
 * [full]: the whole screen. It starts exactly where the cover was, whose height is [part] of the screen, and moves in softly.
 */
internal class ReadingGarden(private val art: GardenArt, private val detail: GardenDetail, private val full: Boolean = false, private val part: Float = 0.6f) {
    var target = 0                                          // framebuffer to draw into
    private var w = 0; private var h = 0; private var clock = if (full) lastClock else 4f; private var open = 0f
    // base: the picture of the cover. vp: the same picture, but as tall as the still part is. now: what is on the screen
    private val eye = FloatArray(3); private val base = FloatArray(16); private val vp = FloatArray(16); private val now = FloatArray(16); private val back = FloatArray(16); private val baseBack = FloatArray(16); private val tile = FloatArray(16)
    private var low = -1f; private var high = 1f; private val view = FloatArray(3)
    private val sun = FloatArray(3); private val sunVP = FloatArray(16); private val per = FloatArray(3); private var z0 = -5.3f; private var z1 = 5.3f
    private lateinit var grass: GardenProgram; private lateinit var soil: GardenProgram; private lateinit var book: GardenProgram; private lateinit var shrink: GardenProgram; private lateinit var join: GardenProgram
    private lateinit var flower: GardenProgram; private lateinit var fly: GardenProgram; private lateinit var air: GardenProgram; private lateinit var leaf: GardenProgram; private lateinit var haze: GardenProgram
    private lateinit var grassShade: GardenProgram; private lateinit var bookShade: GardenProgram; private lateinit var flowerShade: GardenProgram; private lateinit var flyShade: GardenProgram
    private var quad = 0; private var none = 0; private var bookVao = 0; private var bookCount = 0
    private var flowerVao = 0; private var flowerCount = 0; private var shapeVao = 0; private var shapeCount = 0; private var flowers = 0; private var bendVbo = 0
    private var dropVao = 0; private var dropVbo = 0; private var dropCount = 0
    private var flyVao = 0; private var flyVbo = 0; private var flyCount = 0; private var leafVao = 0; private var leafVbo = 0; private var leafCount = 0; private var hazeVao = 0; private var hazeVbo = 0
    private var leaves = 0; private var print = 0; private var wing = 0; private var body = 0
    private val stillTex = IntArray(1); private var stillFbo = 0; private val movingTex = IntArray(1); private var movingFbo = 0; private var stillH = 0; private var movingH = 0
    private val tileTex = IntArray(3); private var tileFbo = 0; private val keepTex = IntArray(3); private var keepFbo = 0
    private var bw = 0; private var bh = 0; private var nx = 2; private var ny = 2; private var tw = 0; private var th = 0; private var todo = 0  // tiles still to be drawn
    /** Set while the session closes. */
    var flee = false
    private val chase = Chase(); private val turning = Turning(if (full) lastSheets else floatArrayOf(0f, 0f))

    private fun gen(f: (Int, IntArray, Int) -> Unit): Int { val a = IntArray(1); f(1, a, 0); return a[0] }
    private fun array(data: ByteBuffer, use: Int = GL.GL_STATIC_DRAW): Int { val b = gen(GL::glGenBuffers); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, b); GL.glBufferData(GL.GL_ARRAY_BUFFER, data.capacity(), data, use); return b }
    private fun fill(vbo: Int, data: ByteBuffer) { GL.glBindBuffer(GL.GL_ARRAY_BUFFER, vbo); GL.glBufferData(GL.GL_ARRAY_BUFFER, data.capacity(), rewound(data), GL.GL_DYNAMIC_DRAW) }
    private fun order(list: List<Int>) { val b = room(list.size * 2); for (i in list) b.putShort(i.toShort()); GL.glBindBuffer(GL.GL_ELEMENT_ARRAY_BUFFER, gen(GL::glGenBuffers)); GL.glBufferData(GL.GL_ELEMENT_ARRAY_BUFFER, b.capacity(), rewound(b), GL.GL_STATIC_DRAW) }
    private fun attribute(i: Int, n: Int, stride: Int, from: Int, each: Int = 0) { GL.glEnableVertexAttribArray(i); GL.glVertexAttribPointer(i, n, GL.GL_FLOAT, false, stride, from); if (each > 0) GL.glVertexAttribDivisor(i, each) }

    fun create() {
        grass = GardenProgram(GrassV, GrassF); soil = GardenProgram(SoilV, SoilF); book = GardenProgram(BookV, BookF); shrink = GardenProgram(QuadV, ShrinkF); join = GardenProgram(QuadV, JoinF)
        flower = GardenProgram(FlowerV, FlowerF); fly = GardenProgram(FlyV, FlyF); air = GardenProgram(QuadV, AirF); leaf = GardenProgram(LeafV, LeafF); haze = GardenProgram(HazeV, HazeF)
        grassShade = GardenProgram(GrassShadeV, ShadeF); bookShade = GardenProgram(BookShadeV, ShadeF); flowerShade = GardenProgram(FlowerShadeV, ShadeF); flyShade = GardenProgram(FlyShadeV, FlyShadeF)
        none = gen(GL::glGenVertexArrays); quad = gen(GL::glGenVertexArrays); GL.glBindVertexArray(quad); array(floats(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f))); attribute(0, 2, 8, 0)
        makeBook(); makeFlowers(); makeDrops(); makeFlies(); makeLeaf(); makeHaze(); paintLeaves()
        print = picture(art.print, art.printW, art.printH, GL.GL_R8, GL.GL_RED); wing = picture(art.wing, art.wingW, art.wingH, GL.GL_RGBA8, GL.GL_RGBA); body = picture(art.body, art.bodyW, art.bodyH, GL.GL_RGBA8, GL.GL_RGBA)
    }

    private fun picture(data: ByteBuffer, w: Int, h: Int, inner: Int, outer: Int): Int {
        val t = gen(GL::glGenTextures); GL.glActiveTexture(GL.GL_TEXTURE0); GL.glBindTexture(GL.GL_TEXTURE_2D, t); var n = 1; while (max(w, h) shr n > 0) n++
        GL.glPixelStorei(GL.GL_UNPACK_ALIGNMENT, 1); GL.glTexStorage2D(GL.GL_TEXTURE_2D, n, inner, w, h); GL.glTexSubImage2D(GL.GL_TEXTURE_2D, 0, 0, 0, w, h, outer, GL.GL_UNSIGNED_BYTE, rewound(data.duplicate())); GL.glGenerateMipmap(GL.GL_TEXTURE_2D)
        GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MIN_FILTER, GL.GL_LINEAR_MIPMAP_LINEAR); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MAG_FILTER, GL.GL_LINEAR)
        return t
    }
    private fun depth(w: Int, h: Int, compare: Boolean): Int {
        val t = gen(GL::glGenTextures); GL.glActiveTexture(GL.GL_TEXTURE0); GL.glBindTexture(GL.GL_TEXTURE_2D, t); GL.glTexStorage2D(GL.GL_TEXTURE_2D, 1, GL.GL_DEPTH_COMPONENT24, w, h); edges(if (compare) GL.GL_LINEAR else GL.GL_NEAREST)
        if (compare) { GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_COMPARE_MODE, GL.GL_COMPARE_REF_TO_TEXTURE); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_COMPARE_FUNC, GL.GL_LEQUAL) }
        return t
    }
    private fun colour(w: Int, h: Int): Int { val t = gen(GL::glGenTextures); GL.glActiveTexture(GL.GL_TEXTURE0); GL.glBindTexture(GL.GL_TEXTURE_2D, t); GL.glTexStorage2D(GL.GL_TEXTURE_2D, 1, GL.GL_RGB10_A2, w, h); edges(GL.GL_LINEAR); return t }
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
        if (w != 0) { forget(); GL.glDeleteTextures(3, keepTex, 0); GL.glDeleteTextures(1, movingTex, 0); GL.glDeleteFramebuffers(2, intArrayOf(keepFbo, movingFbo), 0) }
        w = width; h = height; camera(); light()
        val cover = if (full) h * part else h.toFloat(); bw = (w * (if (full) 1.10f else 1f)).roundToInt(); bh = (cover * (high - low) / 2f * (if (full) 1.10f else 1f)).roundToInt()
        ny = if (full) 4 else 2; tw = (bw + nx - 1) / nx; th = (bh + ny - 1) / ny
        tileTex[0] = colour(tw * FINE, th * FINE); tileTex[1] = colour(tw * FINE, th * FINE); tileTex[2] = depth(tw * FINE, th * FINE, false); keepTex[0] = colour(tw * nx, th * ny); keepTex[1] = colour(tw * nx, th * ny); keepTex[2] = depth(tw * nx, th * ny, false)
        tileFbo = frame(intArrayOf(tileTex[0], tileTex[1]), tileTex[2]); keepFbo = frame(intArrayOf(keepTex[0], keepTex[1]), keepTex[2])
        stillH = if (full) 3584 else 2048; movingH = if (full) detail.shadow * 7 / 4 else detail.shadow
        stillTex[0] = depth(2048, stillH, true); stillFbo = frame(intArrayOf(), stillTex[0]); movingTex[0] = depth(detail.shadow, movingH, true); movingFbo = frame(intArrayOf(), movingTex[0])
        todo = nx * ny + 1
    }
    /** What is only needed while the still part is drawn. */
    private fun forget() { if (tileTex[0] == 0) return; GL.glDeleteTextures(3, tileTex, 0); GL.glDeleteTextures(1, stillTex, 0); GL.glDeleteFramebuffers(2, intArrayOf(tileFbo, stillFbo), 0); tileTex[0] = 0 }

    // ------------------------------------------------ eye and sun
    private fun mul(a: FloatArray, b: FloatArray, o: FloatArray) { for (c in 0..3) for (r in 0..3) { var s = 0f; for (k in 0..3) s += a[k * 4 + r] * b[c * 4 + k]; o[c * 4 + r] = s } }

    /** Almost straight from above. The cover shows as much of the meadow as fits, and never more than it is wide. */
    private fun camera() {
        val aspect = w / (if (full) h * part else h.toFloat()); val wide = min(7.36f, 10.47f * aspect); val half = tan(0.24f); val d = wide / 2f / half; val c = cos(PITCH); val s = sin(PITCH)
        eye[0] = 0f; eye[1] = d * s; eye[2] = d * c
        val look = FloatArray(16); look[0] = 1f; look[5] = c; look[9] = -s; look[6] = s; look[10] = c; look[15] = 1f; look[13] = -(c * eye[1] - s * eye[2]); look[14] = -(s * eye[1] + c * eye[2])
        val near = d * 0.50f; val far = d * 1.7f; val proj = FloatArray(16); proj[0] = 1f / half; proj[5] = aspect / half; proj[10] = -(far + near) / (far - near); proj[11] = -1f; proj[14] = -2f * far * near / (far - near)
        mul(proj, look, base); invert(base, baseBack)
        if (full) { low = 1f - 2f / part - 0.02f; high = (1f - REST) / (part * CLOSER) + 0.03f }
        for (i in 0..15) vp[i] = base[i]
        val k = 2f / (high - low); val m = -(high + low) / (high - low); for (i in 0..3) vp[i * 4 + 1] = base[i * 4 + 1] * k + base[i * 4 + 3] * m
        invert(vp, back); z0 = ground(high) - 0.7f; z1 = ground(low) + 0.5f
    }
    /** Which z on the ground a height of the cover's picture shows. */
    /** Where the finger at (x, y) is, [high] above the grass. */
    private fun reach(x: Float, y: Float, high: Float): FloatArray {
        val sx = x / view[0]; val sy = (y - view[2]) / view[1]; val a = FloatArray(4); val b = FloatArray(4)
        for (r in 0..3) { a[r] = baseBack[r] * sx + baseBack[4 + r] * sy - baseBack[8 + r] + baseBack[12 + r]; b[r] = baseBack[r] * sx + baseBack[4 + r] * sy + baseBack[8 + r] + baseBack[12 + r] }
        for (r in 0..2) { a[r] /= a[3]; b[r] /= b[3] }; val k = (a[1] - high) / (a[1] - b[1]); return floatArrayOf(a[0] + (b[0] - a[0]) * k, a[2] + (b[2] - a[2]) * k)
    }
    private fun ground(y: Float): Float { val p = spot(0f, y); return p[1] }
    private fun spot(x: Float, y: Float): FloatArray {
        val a = FloatArray(4); val b = FloatArray(4); for (r in 0..3) { a[r] = baseBack[r] * x + baseBack[4 + r] * y - baseBack[8 + r] + baseBack[12 + r]; b[r] = baseBack[r] * x + baseBack[4 + r] * y + baseBack[8 + r] + baseBack[12 + r] }
        for (r in 0..2) { a[r] /= a[3]; b[r] /= b[3] }; val k = a[1] / (a[1] - b[1]); return floatArrayOf(a[0] + (b[0] - a[0]) * k, a[2] + (b[2] - a[2]) * k)
    }
    private fun light() {
        sun[0] = 0.56f; sun[1] = 0.92f; sun[2] = -0.62f; val l = sqrt(sun[0] * sun[0] + sun[1] * sun[1] + sun[2] * sun[2]); for (i in 0..2) sun[i] /= l
        // right, up, back of the sun's own view; the long side of the meadow runs along its height
        val u = floatArrayOf(0f, 0f, -1f); val dot = -sun[2]; for (i in 0..2) u[i] -= dot * sun[i]; val m = sqrt(u[0] * u[0] + u[1] * u[1] + u[2] * u[2]); for (i in 0..2) u[i] /= m
        val r = floatArrayOf(u[1] * sun[2] - u[2] * sun[1], u[2] * sun[0] - u[0] * sun[2], u[0] * sun[1] - u[1] * sun[0])
        val lo = FloatArray(3) { 1e9f }; val hi = FloatArray(3) { -1e9f }
        for (sx in intArrayOf(-1, 1)) for (pz in floatArrayOf(z0, z1)) for (y in floatArrayOf(0f, 1.9f)) { val px = sx * 4.2f; val q = floatArrayOf(px * r[0] + y * r[1] + pz * r[2], px * u[0] + y * u[1] + pz * u[2], -(px * sun[0] + y * sun[1] + pz * sun[2])); for (k in 0..2) { lo[k] = min(lo[k], q[k]); hi[k] = max(hi[k], q[k]) } }
        for (k in 0..2) { val a = if (k == 0) r else if (k == 1) u else floatArrayOf(-sun[0], -sun[1], -sun[2]); val s = 2f / (hi[k] - lo[k]); for (i in 0..2) sunVP[i * 4 + k] = a[i] * s; sunVP[12 + k] = -(hi[k] + lo[k]) / (hi[k] - lo[k]); per[k] = s / 2f }
        sunVP[15] = 1f
    }
    private fun invert(m: FloatArray, o: FloatArray) {
        val a = Array(4) { r -> DoubleArray(8) { c -> if (c < 4) m[c * 4 + r].toDouble() else if (c - 4 == r) 1.0 else 0.0 } }
        for (c in 0..3) { var p = c; for (r in c..3) if (abs(a[r][c]) > abs(a[p][c])) p = r; val t = a[c]; a[c] = a[p]; a[p] = t; val k = a[c][c]; for (j in 0..7) a[c][j] /= k; for (r in 0..3) if (r != c) { val f = a[r][c]; for (j in 0..7) a[r][j] -= f * a[c][j] } }
        for (r in 0..3) for (c in 0..3) o[c * 4 + r] = a[r][c + 4].toFloat()
    }

    /** From the picture of the cover to the screen: [view] = how much wider, how much taller, how far up. */
    private fun aim(dt: Float) {
        if (full) {
            open += dt; val e = gEase(0f, 1f, gEase(0.15f, 3.4f, open)); view[0] = gMix(1f, CLOSER, e); view[1] = part * view[0]; view[2] = gMix(1f - part, REST, e); chase.room = e
        } else { view[0] = 1f; view[1] = 1f; view[2] = 0f }
        for (i in 0..3) { now[i * 4] = base[i * 4] * view[0]; now[i * 4 + 1] = base[i * 4 + 1] * view[1] + base[i * 4 + 3] * view[2]; now[i * 4 + 2] = base[i * 4 + 2]; now[i * 4 + 3] = base[i * 4 + 3] }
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
        for (side in intArrayOf(-1, 1)) {
            fun page(u: Float, t: Float): FloatArray { val z = t * 2f - 1f; return floatArrayOf(side * paperOut(side, u), paperTop(side, u, z), z * DEEP) }
            sheet(44, 14, if (side < 0) 0f else 1f, side < 0) { u, t -> page(u, t) }
            sheet(40, 10, 2f, side < 0) { t, k -> val p = page(1f, t); val out = 1f - k; floatArrayOf(p[0] + side * (0.24f * out.pow(0.8f) + 0.012f * sin(t * 9f + k * 14f) * out + 0.007f * sin(t * 31f + k * 23f) * out), gMix(0.085f, p[1], k.pow(0.85f)), p[2]) }
            for (end in intArrayOf(-1, 1)) sheet(36, 6, 2f, (side < 0) != (end > 0)) { u, k -> val p = page(u, if (end < 0) 0f else 1f); val out = 1f - k; floatArrayOf(p[0] + side * 0.24f * out.pow(0.8f) * gEase(0.6f, 1f, u), gMix(0.085f, p[1], k), p[2] + end * 0.035f * out) }
            // the board under it, with a rounded edge
            val far = 2.05f; val edge = 1.51f
            sheet(10, 8, 3f, side < 0) { u, t -> floatArrayOf(side * far * u, 0.085f - 0.05f * (1f - gEase(0f, 0.08f, u)), (t * 2f - 1f) * edge) }
            sheet(8, 5, 3f, side < 0) { t, k -> val a = k * PI.toFloat() / 2f; floatArrayOf(side * (far + 0.030f * cos(a)), 0.055f * (if (k == 0f) 0f else 1f) + 0.030f * sin(a), (t * 2f - 1f) * edge) }
            for (end in intArrayOf(-1, 1)) sheet(8, 5, 3f, (side < 0) != (end > 0)) { u, k -> val a = k * PI.toFloat() / 2f; floatArrayOf(side * far * u, 0.055f * (if (k == 0f) 0f else 1f) + 0.030f * sin(a), end * (edge + 0.030f * cos(a))) }
        }
        // a ribbon comes out of the fold at the bottom and lies down in the grass
        sheet(2, 40, 4f, false) { u, k -> val x = (u - 0.5f) * 0.085f; val z = 1.05f + k * 1.15f; val on = gEase(1.50f, 1.36f, z); val y = gMix(0.215f + 0.02f * sin(k * 15f) * (1f - on), 0.185f, on) + 0.012f * cos((u - 0.5f) * 3f); val swing = 0.16f * gEase(0.30f, 1f, k) * sin(k * 5.0f); floatArrayOf(x + swing + 0.02f, y, z + 0.10f * (u - 0.5f) * gEase(0.97f, 1f, k)) }
        bookCount = order.size; bookVao = gen(GL::glGenVertexArrays); GL.glBindVertexArray(bookVao); array(floats(v.toFloatArray())); for (i in 0..2) attribute(i, 3, 36, i * 12); order(order); GL.glBindVertexArray(0)
    }
    /** Where the book is under ([x], [z]), in its own measure. */
    private fun inBook(x: Float, z: Float, o: FloatArray) { val a = x - BOOK_X; val b = z - BOOK_Z; o[0] = a * TILT_C - b * TILT_S; o[1] = a * TILT_S + b * TILT_C }
    private val inside = FloatArray(2)
    private fun floor(x: Float, z: Float): Float { inBook(x, z, inside); val side = if (inside[0] < 0f) -1 else 1; return if (abs(inside[0]) < 2.0f && abs(inside[1]) < 1.46f) (if (abs(inside[0]) < wideOf(side) && abs(inside[1]) < DEEP) paperTop(side, abs(inside[0]) / wideOf(side), inside[1] / DEEP) + 0.012f else 0.20f) else 0.235f }

    private fun makeLeaf() {
        val a = Turning.ACROSS; val order = ArrayList<Int>(); for (j in 0 until Turning.DOWN) for (k in 0 until a) { val p = j * (a + 1) + k; val q = p + a + 1; order.add(p); order.add(q); order.add(p + 1); order.add(p + 1); order.add(q); order.add(q + 1) }
        leafCount = order.size; leafVao = gen(GL::glGenVertexArrays); GL.glBindVertexArray(leafVao); leafVbo = array(rewound(leafBytes), GL.GL_DYNAMIC_DRAW); attribute(0, 3, 32, 0); attribute(1, 3, 32, 12); attribute(2, 2, 32, 24); order(order); GL.glBindVertexArray(0)
    }
    private val leafBytes = room(turning.points.size * 4)

    // ------------------------------------------------ flowers
    private fun petals(nu: Int, nv: Int, threads: Int, green: Boolean): Pair<FloatArray, List<Int>> {
        val v = ArrayList<Float>(); val order = ArrayList<Int>()
        fun sheet(a: Int, b: Int, which: Float, kind: Float, from: Float = 0f) { val base = v.size / 4; for (j in 0..b) for (i in 0..a) { v.add(gMix(from, 1f, i / a.toFloat())); v.add(j * 2f / b - 1f); v.add(which); v.add(kind) }; for (j in 0 until b) for (i in 0 until a) { val p = base + j * (a + 1) + i; val q = p + a + 1; order.add(p); order.add(q); order.add(p + 1); order.add(p + 1); order.add(q); order.add(q + 1) } }
        if (green) for (k in 0..1) sheet(nu, 4, k.toFloat(), 4f)
        for (k in 0..4) sheet(nu, nv, k.toFloat(), 0f, 0.03f)
        if (threads > 0) sheet(2, 8, 0f, 3f); for (k in 0 until threads) { sheet(2, 1, k.toFloat(), 1f); sheet(1, 1, k.toFloat(), 2f) }
        return v.toFloatArray() to order
    }

    private var place = FloatArray(0); private var bend = FloatArray(0); private var speed = FloatArray(0); private var bendBytes = room(4)
    private fun makeFlowers() {
        val r = Random(11); val all = ArrayList<FloatArray>()
        fun tuft(x: Float, z: Float, wide: Float) {
            val n = if (wide < 0.215f) 1 else if (wide < 0.27f) 2 else if (wide < 0.33f) 3 else if (wide < 0.39f) 4 else 5; var tries = 0; var made = 0
            while (made < n && tries++ < 60) {
                val a = r.nextFloat() * TURN; val d = if (n == 1) 0f else wide * (0.35f + 0.55f * r.nextFloat()); val fx = x + cos(a) * d; val fz = z + sin(a) * d; val size = 0.172f + 0.055f * r.nextFloat() - (if (wide < 0.14f) 0.05f else 0f)
                if (all.any { hypot(it[0] - fx, it[2] - fz) < 0.74f * (size + it[3]) }) continue
                inBook(fx, fz, inside); if (abs(inside[0]) < 2.06f + size * 0.75f && abs(inside[1]) < 1.50f + size * 0.75f) continue     // nothing grows through the book
                val lean = 0.10f + 0.55f * r.nextFloat() * r.nextFloat() + (if (n > 1) 0.22f else 0f)
                all.add(floatArrayOf(fx, 0.33f + 0.15f * r.nextFloat(), fz, size, r.nextFloat() * TURN, lean, if (n > 1) a else r.nextFloat() * TURN, r.nextFloat())); made++
            }
        }
        for (s in SPOTS.split(' ')) { val (px, py, pr) = s.split(',').map { it.toFloat() }; tuft((px - 368f) / 100f, (py - 523.5f) / 100f, pr / 100f) }
        // the whole screen shows more of the meadow than the cover: it goes on above and below
        if (full) for (k in 0 until 135) { val below = k % 5 != 0; val z = if (below) 5.3f + 7.2f * r.nextFloat() else -5.3f - 3.2f * r.nextFloat(); tuft(-4.3f + 8.6f * r.nextFloat(), z, 0.12f + 0.30f * r.nextFloat()) }
        flowers = all.size; place = FloatArray(flowers * 8) { all[it / 8][it % 8] }; bend = FloatArray(flowers * 2); speed = FloatArray(flowers * 2); bendBytes = room(flowers * 8)
        val each = array(floats(place)); bendVbo = array(rewound(bendBytes), GL.GL_DYNAMIC_DRAW)
        fun model(mesh: Pair<FloatArray, List<Int>>): Int { val a = gen(GL::glGenVertexArrays); GL.glBindVertexArray(a); array(floats(mesh.first)); attribute(0, 4, 16, 0); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, each); attribute(1, 4, 32, 0, 1); attribute(2, 4, 32, 16, 1); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, bendVbo); attribute(3, 2, 8, 0, 1); order(mesh.second); GL.glBindVertexArray(0); return a }
        val fine = petals(detail.petal, detail.petal + 1, 17, true); flowerVao = model(fine); flowerCount = fine.second.size
        val rough = petals(4, 4, 0, true); shapeVao = model(rough); shapeCount = rough.second.size
    }

    private val puffs = ArrayList<FloatArray>()             // x, z, strength, age: a page coming down, or a finger
    /** Every flower stands on a small spring. The breeze leans on it, wings fan it, and it swings back. */
    private fun swing(dt: Float, t: Float) {
        val it0 = puffs.iterator(); while (it0.hasNext()) { val p = it0.next(); p[3] += dt; if (p[3] > 1.1f) it0.remove() }
        val n = max(1, (dt / 0.012f).roundToInt()); val s = dt / n
        for (i in 0 until flowers) {
            val x = place[i * 8]; val z = place[i * 8 + 2]; val own = place[i * 8 + 7]
            // gusts wander over the meadow from the left
            val gust = 0.5f + 0.5f * sin(t * 0.62f - x * 0.55f - z * 0.28f + 1.3f * sin(t * 0.23f + z * 0.4f)); val g = gust * gust
            var fx = 0.9f + 3.0f * g + 1.1f * g * sin(t * 5.1f + own * 40f); var fz = 0.5f * sin(t * 0.9f + x * 0.7f + own * 9f) + 1.2f * g * sin(t * 3.7f + own * 60f)
            for (b in 0..1) { val p = chase.at[b]; val dx = x - p[0]; val dz = z - p[2]; val d = dx * dx + dz * dz; if (d < 0.9f) { val k = (1f - d / 0.9f) * 11f * max(0f, -chase.beat(b, t) + 0.25f) * (1f - 0.7f * chase.glide(b, t)) / (sqrt(d) + 0.15f); fx += dx * k; fz += dz * k } }
            for (p in puffs) { val dx = x - p[0]; val dz = z - p[1]; val d = sqrt(dx * dx + dz * dz) + 1e-3f; val wave = exp(-((d - p[3] * 4.2f) / 0.55f).let { it * it }) * p[2] / (1f + d); fx += dx / d * wave; fz += dz / d * wave }
            if (wakes.size > 0) { breath(x, z); fx += blow[0] * 2.3f; fz += blow[1] * 2.3f }
            val stiff = 30f + 26f * own; val drag = 2.3f + 1.2f * own
            for (k in 0 until n) for (a in 0..1) { val q = i * 2 + a; speed[q] += ((if (a == 0) fx else fz) - stiff * bend[q] - drag * speed[q]) * s; bend[q] = (bend[q] + speed[q] * s).coerceIn(-0.42f, 0.42f) }
        }
        bendBytes.asFloatBuffer().put(bend); fill(bendVbo, bendBytes)
    }

    // ------------------------------------------------ loose petals: they sail down, lie for a while, and a turning page blows them off the book
    private class Drop { var x = 0f; var y = 0f; var z = 0f; var vx = 0f; var vy = 0f; var vz = 0f; var spin = 0f; var turn = 0f; var tilt = 0f; var aim = 0f; var size = 0f; var own = 0f; var lies = -1f; var wait = 0f; var big = 0f }
    private val drops = ArrayList<Drop>(); private var dropBytes = room(4); private var dropData = FloatArray(0); private val luck = Random(23)
    private fun launch(d: Drop, first: Boolean) {
        d.big = 0.115f + 0.035f * luck.nextFloat(); d.size = if (first) 1f else 0f; d.own = luck.nextFloat(); d.x = -3.6f + 7.2f * luck.nextFloat(); d.z = z0 + (z1 - z0) * luck.nextFloat(); d.turn = luck.nextFloat() * TURN; d.aim = luck.nextFloat() * TURN; d.tilt = 0.2f; d.vx = 0f; d.vy = 0f; d.vz = 0f
        if (first) { d.y = floor(d.x, d.z); d.lies = luck.nextFloat() * 14f } else { d.y = 2.6f; d.lies = -1f; d.wait = luck.nextFloat() * 9f }
    }
    private fun makeDrops() {
        repeat(if (full) 34 else 20) { drops.add(Drop()) }; dropData = FloatArray(drops.size * 10); dropBytes = room(dropData.size * 4)
        val mesh = ArrayList<Float>(); val order = ArrayList<Int>(); for (j in 0..6) for (i in 0..6) { mesh.add(0.03f + 0.97f * i / 6f); mesh.add(j / 3f - 1f); mesh.add(0f); mesh.add(0f) }; for (j in 0..5) for (i in 0..5) { val a = j * 7 + i; order.addAll(listOf(a, a + 7, a + 1, a + 1, a + 7, a + 8)) }
        dropCount = order.size; dropVao = gen(GL::glGenVertexArrays); GL.glBindVertexArray(dropVao); array(floats(mesh.toFloatArray())); attribute(0, 4, 16, 0); dropVbo = array(rewound(dropBytes), GL.GL_DYNAMIC_DRAW); attribute(1, 4, 40, 0, 1); attribute(2, 4, 40, 16, 1); attribute(3, 2, 40, 32, 1); order(order); GL.glBindVertexArray(0)
    }
    private fun sail(dt: Float, t: Float) {
        for ((i, d) in drops.withIndex()) {
            if (d.big == 0f) launch(d, i % 3 != 0)
            if (d.wait > 0f) d.wait -= dt
            else if (d.lies >= 0f) {
                d.lies += dt; inBook(d.x, d.z, inside); val on = abs(inside[0]) < 1.75f && abs(inside[1]) < 1.45f
                if (on && turning.at in 0.02f..0.30f && inside[0] > -0.2f || on && turning.at in 0.70f..0.90f && inside[0] < 0.2f) { d.lies = -1f; d.vx = (if (inside[0] > 0f) 1.0f else -1.2f) + 0.7f * luck.nextFloat(); d.vy = 1.3f + 0.7f * luck.nextFloat(); d.vz = (luck.nextFloat() - 0.5f) * 1.6f }
                if (wakes.size > 0 && d.lies >= 0f) { breath(d.x, d.z); if (hypot(blow[0], blow[1]) > 2.2f) { d.lies = -1f; d.vx = blow[0] * 0.38f; d.vz = blow[1] * 0.38f; d.vy = 0.9f + 0.6f * luck.nextFloat() } }
                if (d.lies > 26f + 10f * d.own) { d.size -= dt / 1.5f; if (d.size <= 0f) launch(d, false) }
            } else {
                // thin and light: it falls slowly, slides to where it leans, and rocks from side to side
                d.size = min(1f, d.size + dt * 1.4f); val rock = sin(t * 2.6f + d.own * 30f); val fall = 0.50f + 0.16f * rock * rock
                d.vx += ((0.28f + 0.55f * rock * cos(d.aim)) - d.vx) * min(1f, dt * 2.4f); d.vz += ((0.12f + 0.55f * rock * sin(d.aim)) - d.vz) * min(1f, dt * 2.4f); d.vy += (-fall - d.vy) * min(1f, dt * 3.2f)
                d.x += d.vx * dt; d.y += d.vy * dt; d.z += d.vz * dt; d.turn += (0.9f + d.own) * dt; d.tilt = 0.75f * rock
                val f = floor(d.x, d.z); if (d.y < f) { d.y = f; d.lies = 0f }
            }
            if (d.lies >= 0f) d.tilt += (0.10f - d.tilt) * min(1f, dt * 7f)
            val k = i * 10; dropData[k] = d.x; dropData[k + 1] = d.y; dropData[k + 2] = d.z; dropData[k + 3] = if (d.wait > 0f) 0f else d.big * gEase(0f, 1f, d.size); dropData[k + 4] = d.turn; dropData[k + 5] = d.tilt; dropData[k + 6] = d.aim; dropData[k + 7] = d.own
        }
        dropBytes.asFloatBuffer().put(dropData); fill(dropVbo, dropBytes)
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
            val own = t + i * 2.7f; val glide = chase.glide(i, t); val lean = (0.45f * chase.veer[i] + 0.10f * sin(own * 2.1f)).coerceIn(-0.5f, 0.5f); val now = chase.beat(i, t) * (1f - glide); val pitch = 0.20f + 0.10f * sin(own * 1.7f) - 0.16f * now
            val turn = chase.look[i] + 0.09f * sin(own * 2.9f); val fx = cos(turn); val fz = sin(turn); val size = if (i == 0) 0.39f else 0.35f; val p = chase.at[i]; val cp = cos(pitch); val sp = sin(pitch)
            fun put(x: Float, along: Float, y: Float, u: Float, v: Float) { val f = along * cp - y * sp; val up = along * sp + y * cp; sheet[n++] = p[0] + (fx * f - fz * x) * size; sheet[n++] = p[1] + up * size; sheet[n++] = p[2] + (fz * f + fx * x) * size; sheet[n++] = u; sheet[n++] = v }
            for (side in intArrayOf(-1, 1)) for (r in 0 until POINTS) for (k in 0 until POINTS) {
                val u = k / (POINTS - 1f); val v = r / (POINTS - 1f); val sx = (u * art.wingW - ReadingArt.ROOT_X) / ReadingArt.UNIT; val sy = (v * art.wingH - ReadingArt.ROOT_Y) / ReadingArt.UNIT
                // the sheet is soft: its tip and its rear edge follow a little later, and the front wing sweeps forward on the way down
                val late = 0.030f * max(0f, sx) + 0.026f * max(0f, sy + 0.2f); val b = chase.beat(i, t - ago - late); val up = ((0.34f + 0.92f * b) * (1f - glide) + (0.20f + 0.14f * sx + 0.06f * sin(own * 7f)) * glide + lean * side).coerceIn(-0.80f, 1.40f)
                val sweep = -0.16f * b * (1f - glide) * max(0f, sx) * gEase(0.25f, -0.25f, sy)
                put(sx * cos(up) * side, -sy + sweep, sx * sin(up) + 0.05f * sx * sx * (1f - glide) * b, u, v)
            }
            val bw = art.bodyW / 2f / ReadingArt.UNIT; val y0 = ReadingArt.ROOT_Y / ReadingArt.UNIT; val y1 = (art.bodyH - ReadingArt.ROOT_Y) / ReadingArt.UNIT
            put(-bw, y0, 0.035f, 0f, 0f); put(bw, y0, 0.035f, 1f, 0f); put(-bw, -y1, 0.035f, 0f, 1f); put(bw, -y1, 0.035f, 1f, 1f)
        }
        sheetBytes.asFloatBuffer().put(sheet); fill(flyVbo, sheetBytes)
    }

    private val mist = FloatArray((2 + 2 * TRAIL) * 4 * 9); private val mistBytes = room(mist.size * 4); private val trail = Array(2) { FloatArray(TRAIL * 4) { -99f } }; private var trailAt = 0; private var trailWait = 0f
    private fun makeHaze() {
        val order = ArrayList<Int>(); for (k in 0 until 2 + 2 * TRAIL) { val a = k * 4; order.addAll(listOf(a, a + 1, a + 2, a + 2, a + 1, a + 3)) }
        hazeVao = gen(GL::glGenVertexArrays); GL.glBindVertexArray(hazeVao); hazeVbo = array(rewound(mistBytes), GL.GL_DYNAMIC_DRAW); attribute(0, 3, 36, 0); attribute(1, 2, 36, 12); attribute(2, 4, 36, 20); order(order); GL.glBindVertexArray(0)
    }
    /** A breath of light around each of them, and a thin trail of glowing dust. */
    private fun breathe(dt: Float, t: Float) {
        trailWait -= dt; if (trailWait <= 0f) { trailWait = 0.075f; trailAt = (trailAt + 1) % TRAIL; for (i in 0..1) { val a = chase.at[i]; val k = trailAt * 4; trail[i][k] = a[0] + (luck.nextFloat() - 0.5f) * 0.34f; trail[i][k + 1] = a[1] - 0.05f; trail[i][k + 2] = a[2] + (luck.nextFloat() - 0.5f) * 0.34f; trail[i][k + 3] = t } }
        var n = 0
        fun spot(x: Float, y: Float, z: Float, r: Float, c: FloatArray, a: Float) { for (k in 0..3) { val sx = if (k and 1 == 0) -1f else 1f; val sz = if (k < 2) -1f else 1f; mist[n++] = x + sx * r; mist[n++] = y; mist[n++] = z + sz * r; mist[n++] = sx; mist[n++] = sz; mist[n++] = c[0]; mist[n++] = c[1]; mist[n++] = c[2]; mist[n++] = a } }
        for (i in 0..1) { val a = chase.at[i]; val c = FloatArray(3) { gMix(INNER[i][it], OUTER[i][it], 0.55f) }; spot(a[0], a[1] - 0.10f, a[2], 0.88f, c, 0.28f + 0.03f * sin(t * 2.3f + i)) }
        for (i in 0..1) for (k in 0 until TRAIL) { val q = trail[i]; val age = (t - q[k * 4 + 3]) / (TRAIL * 0.075f); val there = if (age in 0f..1f) (1f - age) * (1f - age) * gEase(0f, 0.08f, age) else 0f; val tone = (k * 0.618f) % 1f; val c = FloatArray(3) { gMix(INNER[i][it], OUTER[i][it], tone) }; val dust = k % 3 != 0; spot(q[k * 4], q[k * 4 + 1] - 0.35f * age, q[k * 4 + 2] + 0.10f * age, if (dust) 0.045f + 0.03f * tone else 0.34f + 0.25f * age, c, if (dust) -0.75f * there * (0.6f + 0.4f * sin(t * 9f + k)) - 1e-5f else 0.13f * there) }
        mistBytes.asFloatBuffer().put(mist); fill(hazeVbo, mistBytes)
    }

    // ------------------------------------------------ drawing
    private fun use(p: GardenProgram, m: FloatArray) {
        GL.glUseProgram(p.id); GL.glUniformMatrix4fv(p["uVP"], 1, false, m, 0); GL.glUniformMatrix4fv(p["uSunVP"], 1, false, sunVP, 0); GL.glUniform3f(p["uSun"], sun[0], sun[1], sun[2]); GL.glUniform3f(p["uEye"], eye[0], eye[1], eye[2]); GL.glUniform1f(p["uTime"], clock); GL.glUniform3f(p["uPer"], per[0], per[1], per[2])
    }
    private fun put(p: GardenProgram, name: String, unit: Int, texture: Int) { GL.glActiveTexture(GL.GL_TEXTURE0 + unit); GL.glBindTexture(GL.GL_TEXTURE_2D, texture); GL.glUniform1i(p[name], unit) }
    private val six = FloatArray(6); private val glows = FloatArray(6)
    /** Print, leaf shade, moving shadows, and the light of the butterflies. */
    private fun extras(p: GardenProgram) {
        put(p, "uMoving", 3, movingTex[0]); put(p, "uLeaves", 4, leaves); put(p, "uPrint", 5, print)
        GL.glUniform1f(p["uSharp"], max(0f, ln(768f / 1.68f / (w * view[0] / 7.36f)) / ln(2f) - 0.45f))
        for (i in 0..1) for (k in 0..2) { six[i * 3 + k] = chase.at[i][k]; glows[i * 3 + k] = gMix(INNER[i][k], OUTER[i][k], 0.6f) * 0.27f }; GL.glUniform3fv(p["uFly"], 2, six, 0); GL.glUniform3fv(p["uGlow"], 2, glows, 0)
    }
    /** The blades between [from] and [to]. In portions: some phones keep every corner of a picture in memory until it is finished. */
    private fun lawn(p: GardenProgram, from: Float, to: Float) {
        GL.glUniform4f(p["uBook"], BOOK_X, BOOK_Z, TILT_C, TILT_S); GL.glUniform1f(p["uAll"], detail.blades.toFloat()); GL.glBindVertexArray(none)
        var i = ((from + 6.5f) / 13f * detail.blades).toInt(); val end = ((to + 6.5f) / 13f * detail.blades).toInt()
        while (i < end) { val n = min(PORTION, end - i); GL.glUniform1i(p["uFrom"], i); GL.glDrawArraysInstanced(GL.GL_TRIANGLE_STRIP, 0, 14, n); GL.glFlush(); i += n }
    }
    private fun solid() { GL.glEnable(GL.GL_DEPTH_TEST); GL.glDepthFunc(GL.GL_LEQUAL); GL.glDepthMask(true); GL.glDisable(GL.GL_BLEND); GL.glDisable(GL.GL_CULL_FACE); GL.glColorMask(true, true, true, true) }

    private fun stillShadows() {
        solid(); GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, stillFbo); GL.glViewport(0, 0, 2048, stillH); GL.glClear(GL.GL_DEPTH_BUFFER_BIT)
        use(grassShade, vp); lawn(grassShade, z0 - 0.9f, z1 + 0.9f); use(bookShade, vp); GL.glBindVertexArray(bookVao); GL.glDrawElements(GL.GL_TRIANGLES, bookCount, GL.GL_UNSIGNED_SHORT, 0)
    }

    /** One tile of the still part: drawn larger than it will be, then shrunk into its place. */
    private fun still() {
        if (todo == nx * ny + 1) { stillShadows(); todo--; return }
        val k = nx * ny - todo; val tx = k % nx; val ty = k / nx; val mx = bw / tw.toFloat(); val my = bh / th.toFloat(); val ax = mx - 1f - 2f * tx; val ay = my - 1f - 2f * ty
        for (c in 0..3) { tile[c * 4] = vp[c * 4] * mx + vp[c * 4 + 3] * ax; tile[c * 4 + 1] = vp[c * 4 + 1] * my + vp[c * 4 + 3] * ay; tile[c * 4 + 2] = vp[c * 4 + 2]; tile[c * 4 + 3] = vp[c * 4 + 3] }
        solid(); GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, tileFbo); GL.glViewport(0, 0, tw * FINE, th * FINE); GL.glClearColor(0f, 0f, 0f, 0f); GL.glClear(GL.GL_COLOR_BUFFER_BIT or GL.GL_DEPTH_BUFFER_BIT)
        use(book, tile); put(book, "uStill", 0, stillTex[0]); GL.glBindVertexArray(bookVao); GL.glDrawElements(GL.GL_TRIANGLES, bookCount, GL.GL_UNSIGNED_SHORT, 0)
        use(grass, tile); put(grass, "uStill", 0, stillTex[0]); val tall = (high - low) / 2f * 2f * th / bh; val y0 = low + tall * ty; lawn(grass, ground(y0 + tall) - 0.9f, ground(y0) + 0.9f)
        use(soil, tile); put(soil, "uStill", 0, stillTex[0]); GL.glBindVertexArray(quad); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4)
        GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, keepFbo); GL.glDepthFunc(GL.GL_ALWAYS); GL.glViewport(tx * tw, ty * th, tw, th)
        GL.glUseProgram(shrink.id); put(shrink, "uA", 0, tileTex[0]); put(shrink, "uB", 1, tileTex[1]); put(shrink, "uD", 2, tileTex[2]); GL.glUniform1i(shrink["uTiles"], FINE); GL.glUniform2f(shrink["uFrom"], (tx * tw).toFloat(), (ty * th).toFloat())
        GL.glBindVertexArray(quad); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4); GL.glDepthFunc(GL.GL_LEQUAL); if (--todo == 0) forget()
    }

    private var held = false; private var fresh = false; private var chased = false; private var fingerX = 0f; private var fingerY = 0f
    private val wasAt = FloatArray(2); private val blown = FloatArray(2); private val pace = FloatArray(2); private val wakes = ArrayList<FloatArray>()   // the air behind a sliding finger: x, z, its speed, age
    /** True once after a butterfly took fright. */
    var frightened = false

    /** A finger comes down, slides or ([down] = false) leaves; both -1..1 and up is positive. */
    fun finger(x: Float, y: Float, down: Boolean) {
        if (!down) { held = false; return }
        if (!held) { fresh = true; chased = false; held = true }
        fingerX = x; fingerY = y; fright()
    }
    private fun fright() {
        for (i in 0..1) { val a = chase.at[i]; val p = reach(fingerX, fingerY, a[1]); if (hypot(a[0] - p[0], a[2] - p[1]) < 0.62f) { if (chase.scare[i] < 0.6f) frightened = true; chase.startle(i, p[0], p[1]); chased = true } }
    }
    /** The finger drags the air along, and the air runs on a little when the finger has gone. */
    private fun stroke(dt: Float) {
        val it0 = wakes.iterator(); while (it0.hasNext()) { val a = it0.next(); a[4] += dt; val k = 0.35f * dt; a[0] += a[2] * k; a[1] += a[3] * k; if (a[4] > 0.55f) it0.remove() }
        if (!held) return
        fright(); val p = reach(fingerX, fingerY, 0.25f)
        if (fresh) { fresh = false; wasAt[0] = p[0]; wasAt[1] = p[1]; blown[0] = p[0]; blown[1] = p[1]; pace[0] = 0f; pace[1] = 0f; return }
        val soft = 1f - exp(-dt * 30f)
        pace[0] += ((p[0] - wasAt[0]) / dt - pace[0]) * soft; pace[1] += ((p[1] - wasAt[1]) / dt - pace[1]) * soft; wasAt[0] = p[0]; wasAt[1] = p[1]
        val dx = p[0] - blown[0]; val dz = p[1] - blown[1]; val far = hypot(dx, dz)
        val quick = hypot(pace[0], pace[1]); val k = if (quick > 8f) 8f / quick else 1f
        if (far < 0.10f || quick < 0.3f) return                                                  // gather slow slides until they are worth a breath
        val n = (far / 0.3f).toInt().coerceIn(1, 8)
        for (i in 1..n) wakes.add(floatArrayOf(blown[0] + dx * i / n, blown[1] + dz * i / n, pace[0] * k, pace[1] * k, 0f))
        while (wakes.size > 40) wakes.removeAt(0)
        blown[0] = p[0]; blown[1] = p[1]
    }
    private val blow = FloatArray(2)
    /** How the air of the finger moves at (x, z). */
    private fun breath(x: Float, z: Float) {
        blow[0] = 0f; blow[1] = 0f; var sum = 0f
        for (a in wakes) { val dx = x - a[0]; val dz = z - a[1]; val d = dx * dx + dz * dz; if (d < 1.1f) { val w = exp(-d / 0.24f) * (1f - a[4] / 0.55f); sum += w; blow[0] += a[2] * w; blow[1] += a[3] * w } }
        if (sum > 1f) { blow[0] /= sum; blow[1] /= sum }
    }

    /** A finger on the picture, both -1..1 and up is positive. On the book it turns a page, anywhere else the flowers give way. True for the book. */
    fun touch(x: Float, y: Float): Boolean {
        if (chased) return false                                                                 // it was meant for a butterfly
        val p = spot(x / view[0], (y - view[2]) / view[1]); inBook(p[0], p[1], inside)
        if (abs(inside[0]) < 1.9f && abs(inside[1]) < 1.45f) { turning.now(); return true }
        puffs.add(floatArrayOf(p[0], p[1], 34f, 0f)); return false
    }

    /** Draws the next picture. False while the still part is being prepared: then there is nothing to show yet. */
    fun frame(dt: Float): Boolean {
        if (todo > 0) { still(); GL.glFlush(); return false }
        clock += dt; val t = clock; if (!full) { lastClock = t; lastSheets = turning.sheets }; aim(dt); stroke(dt); chase.flee = flee; chase.step(t); turning.step(dt); if (turning.clapped) puffs.add(floatArrayOf(BOOK_X - 1.5f, BOOK_Z, 13f, 0f))
        swing(dt, t); sail(dt, t); bend(t, 0f); val turns = turning.at >= 0f; if (turns) { leafBytes.asFloatBuffer().put(turning.points); fill(leafVbo, leafBytes) }
        // shadows of everything that moves
        solid(); GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, movingFbo); GL.glViewport(0, 0, detail.shadow, movingH); GL.glClear(GL.GL_DEPTH_BUFFER_BIT)
        use(flowerShade, now); GL.glBindVertexArray(shapeVao); GL.glDrawElementsInstanced(GL.GL_TRIANGLES, shapeCount, GL.GL_UNSIGNED_SHORT, 0, flowers); GL.glBindVertexArray(dropVao); GL.glDrawElementsInstanced(GL.GL_TRIANGLES, dropCount, GL.GL_UNSIGNED_SHORT, 0, drops.size)
        if (turns) { use(bookShade, now); GL.glBindVertexArray(leafVao); GL.glDrawElements(GL.GL_TRIANGLES, leafCount, GL.GL_UNSIGNED_SHORT, 0) }
        use(flyShade, now); flies(flyShade)

        GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, target); GL.glViewport(0, 0, w, h); GL.glClearColor(0f, 0f, 0f, 1f); GL.glClear(GL.GL_COLOR_BUFFER_BIT or GL.GL_DEPTH_BUFFER_BIT)
        use(join, now); GL.glUniformMatrix4fv(join["uBack"], 1, false, back, 0); put(join, "uA", 0, keepTex[0]); put(join, "uB", 1, keepTex[1]); put(join, "uD", 2, keepTex[2]); extras(join)
        // from the screen back to the picture of the cover, and from there into the still part
        val k = 2f / (high - low); val m = -(high + low) / (high - low); GL.glUniform4f(join["uView"], 1f / view[0], k / view[1], m - view[2] * k / view[1], 0f); GL.glUniform2f(join["uFit"], bw / (tw * nx).toFloat(), bh / (th * ny).toFloat())
        GL.glUniform4f(join["uBook"], BOOK_X, BOOK_Z, TILT_C, TILT_S); GL.glUniform2f(join["uWide"], wideOf(-1), wideOf(1)); GL.glUniform2f(join["uSheets"], turning.sheets[0], turning.sheets[1])
        GL.glDepthFunc(GL.GL_ALWAYS); GL.glBindVertexArray(quad); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4); GL.glDepthFunc(GL.GL_LEQUAL)
        use(flower, now); extras(flower); GL.glBindVertexArray(flowerVao); GL.glDrawElementsInstanced(GL.GL_TRIANGLES, flowerCount, GL.GL_UNSIGNED_SHORT, 0, flowers); GL.glBindVertexArray(dropVao); GL.glDrawElementsInstanced(GL.GL_TRIANGLES, dropCount, GL.GL_UNSIGNED_SHORT, 0, drops.size)

        GL.glEnable(GL.GL_BLEND); GL.glBlendFuncSeparate(GL.GL_SRC_ALPHA, GL.GL_ONE_MINUS_SRC_ALPHA, GL.GL_ZERO, GL.GL_ONE)
        if (turns) { use(leaf, now); extras(leaf); GL.glUniform2f(leaf["uSheets"], turning.old, (turning.old + 1f) % 3f); GL.glUniform1f(leaf["uThere"], turning.there); GL.glBindVertexArray(leafVao); GL.glDrawElements(GL.GL_TRIANGLES, leafCount, GL.GL_UNSIGNED_SHORT, 0) }
        GL.glDepthMask(false)
        breathe(dt, t); GL.glBlendFuncSeparate(GL.GL_ONE, GL.GL_ONE, GL.GL_ZERO, GL.GL_ONE); use(haze, now); GL.glBindVertexArray(hazeVao); GL.glDrawElements(GL.GL_TRIANGLES, (2 + 2 * TRAIL) * 6, GL.GL_UNSIGNED_SHORT, 0)
        GL.glBlendFuncSeparate(GL.GL_SRC_ALPHA, GL.GL_ONE_MINUS_SRC_ALPHA, GL.GL_ZERO, GL.GL_ONE); use(fly, now); put(fly, "uLeaves", 4, leaves)
        for (ghost in 2 downTo 0) { bend(t, 0.0050f * ghost); GL.glUniform1f(fly["uThere"], if (ghost == 0) 0.96f else 0.26f); flies(fly) }
        GL.glDisable(GL.GL_DEPTH_TEST); GL.glBlendFuncSeparate(GL.GL_ONE, GL.GL_SRC_ALPHA, GL.GL_ZERO, GL.GL_ONE)
        GL.glUseProgram(air.id); GL.glUniform1f(air["uTime"], t); GL.glBindVertexArray(quad); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4)
        GL.glDepthMask(true); GL.glDisable(GL.GL_BLEND); GL.glBindVertexArray(0)
        return true
    }
    private fun flies(p: GardenProgram) {
        GL.glBindVertexArray(flyVao)
        for (i in 1 downTo 0) {
            val from = i * (flyCount + 6) * 2; GL.glUniform3f(p["uInner"], INNER[i][0], INNER[i][1], INNER[i][2]); GL.glUniform3f(p["uOuter"], OUTER[i][0], OUTER[i][1], OUTER[i][2])
            GL.glUniform1f(p["uBody"], 1f); put(p, "uSkin", 0, body); GL.glDrawElements(GL.GL_TRIANGLES, 6, GL.GL_UNSIGNED_SHORT, from + flyCount * 2); GL.glUniform1f(p["uBody"], 0f); put(p, "uSkin", 0, wing); GL.glDrawElements(GL.GL_TRIANGLES, flyCount, GL.GL_UNSIGNED_SHORT, from)
        }
    }

    private companion object {
        // where the cover was when it was opened: the whole screen goes on from there
        @Volatile var lastClock = 4f
        @Volatile var lastSheets = floatArrayOf(0f, 0f)
        const val PITCH = 1.40f; const val PORTION = 20000; const val POINTS = 11; const val FINE = 2; const val TRAIL = 26
        const val CLOSER = 1.08f; const val REST = 0.06f    // where the whole screen comes to rest: a little closer, the book just above the middle
        private fun tone(c: Int) = FloatArray(3) { ((c shr (16 - it * 8) and 255) / 255f).pow(2.2f) }
        /** The two butterflies, from the body to the edge of the wings: E2C9FF to 8CFFDD, and D4FF9C to 9EF9FF. */
        val INNER = arrayOf(tone(0xE2C9FF), tone(0xD4FF9C)); val OUTER = arrayOf(tone(0x8CFFDD), tone(0x9EF9FF))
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
