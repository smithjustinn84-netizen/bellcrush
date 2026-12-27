package dev.justinsmith.bellcrush.ui.bell

/**
 * A kettlebell with a face, solid and lit: a ball flattened where it stands, a steel handle run into it, and two dials
 * let into the iron for eyes. It is found by marching a ray through each pixel to the nearest of them, so it can turn,
 * tip and give without a picture of each. One hard light, above and to the left; what it doesn't reach is a deeper
 * hue of the same paint. The steel is bare and the only thing that shines.
 *
 * `at` is where its foot stands and `unit` the ball's radius, both in pixels; `turn` its yaw, pitch, roll and squash;
 * `brow` the handle's lift and how big it is for the ball, in its last, and `tipped` how it is turned: its tip's
 * cosine and sine, then its nod's; `eyes` each lid, 0 open to 1 shut, and their
 * slant; `gaze` where they look, and where the slice gone from them begins and how much of a turn it is; `dim` how
 * low the lights are.
 */
internal const val LIVING_BELL_SKSL = """
uniform float2 at;
uniform float unit;
uniform float4 turn;
uniform float4 brow;
uniform float4 tipped;
uniform float4 eyes;
uniform float4 gaze;
uniform float dim;
uniform float4 paint;
uniform float4 shade;
uniform float4 ink;
uniform float4 sky;

const float FOOT = -0.86;
const float HIT = 0.0015;

float3x3 aboutX(float a) { float c = cos(a), s = sin(a); return float3x3(1.0, 0.0, 0.0, 0.0, c, s, 0.0, -s, c); }
float3x3 aboutY(float a) { float c = cos(a), s = sin(a); return float3x3(c, 0.0, -s, 0.0, 1.0, 0.0, s, 0.0, c); }
float3x3 aboutZ(float a) { float c = cos(a), s = sin(a); return float3x3(c, s, 0.0, -s, c, 0.0, 0.0, 0.0, 1.0); }

float joined(float a, float b, float k) {
    float h = max(k - abs(a - b), 0.0) / k;
    return min(a, b) - h * h * k * 0.25;
}

float ball(float3 p) {
    float d = length(p * float3(1.0, 1.05, 1.0)) - 1.0;
    float foot = FOOT - p.y;
    float h = max(0.14 - abs(d - foot), 0.0) / 0.14;
    return max(d, foot) + h * h * 0.035;
}

float3 inHand(float3 p) {
    p.y -= 0.86 + brow.x * brow.w;
    p = float3(tipped.x * p.x + tipped.y * p.y, -tipped.y * p.x + tipped.x * p.y, p.z);
    p = float3(p.x, tipped.z * p.y + tipped.w * p.z, -tipped.w * p.y + tipped.z * p.z);
    return p / brow.w;
}

float handle(float3 q) {
    // Eased at both ends of its taper: steel shows any kink as a line across it.
    float w = 0.72 - 0.08 * smoothstep(-0.35, 0.75, q.y);
    float2 a = abs(float2(q.x, q.y - 0.10)) - float2(w - 0.30, 0.26);
    float d = abs(length(max(a, 0.0)) + min(max(a.x, a.y), 0.0) - 0.30);
    float r = 0.185 + 0.06 * smoothstep(0.35, -0.05, q.y);
    return (length(float2(d, q.z)) - r) * brow.w;
}

float2 bell(float3 p) {
    float b = ball(p), h = handle(inHand(p));
    return float2(joined(b, h, 0.17 * brow.w), h - b);
}

float3 facing(float3 p) {
    float2 e = float2(0.003, -0.003);
    return normalize(e.xyy * bell(p + e.xyy).x + e.yyx * bell(p + e.yyx).x
        + e.yxy * bell(p + e.yxy).x + e.xxx * bell(p + e.xxx).x);
}

float hash(float2 p) { return fract(sin(dot(p, float2(41.3, 289.1))) * 437.585); }

float noise(float2 p) {
    float2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + float2(1.0, 0.0)), f.x),
        mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), f.x), f.y);
}

half4 main(float2 xy) {
    float2 uv = (xy - at) / unit;
    uv.y = FOOT - uv.y;
    float crown = brow.w, px = 1.0 / unit;
    float3 eye = float3(uv.x * 0.88, uv.y * 0.88 + 0.05, 7.0);
    float3 ray = normalize(float3(uv.x * 0.12, uv.y * 0.12 - 0.05, -7.0));
    float3x3 body = aboutX(-turn.y) * aboutY(-turn.x) * aboutZ(-turn.z);
    float3 foot = float3(0.0, FOOT, 0.0);
    float3 give = float3(1.0 / sqrt(turn.w), turn.w, 1.0 / sqrt(turn.w));
    float3 o = (body * (eye - foot)) / give + foot;
    float3 d = normalize((body * ray) / give);
    float reach = 1.08 + 0.64 * crown;
    float3 oc = o - float3(0.0, 0.42 * crown, 0.0);
    float b = dot(oc, d), h = b * b - dot(oc, oc) + reach * reach;
    if (h < 0.0) return half4(0.0);
    float t = -b - sqrt(h), far = -b + sqrt(h), near = 9.0, at_ = t;
    // All there is in front of the ball is its handle, and that is a slab: a ray starts at whichever it meets first.
    float slab = 0.27 * crown + 0.03, s0 = (slab - o.z) / d.z, s1 = (-slab - o.z) / d.z;
    float bb = dot(o, d), hb = bb * bb - dot(o, o) + 1.07;
    float first = min(s0, s1), last = max(s0, s1);
    if (hb > 0.0) { first = min(first, -bb - sqrt(hb)); last = max(last, -bb + sqrt(hb)); }
    t = max(t, first);
    far = min(far, last);
    float2 m = float2(9.0);
    for (int i = 0; i < 34; i++) {
        m = bell(o + d * t);
        if (m.x < near) { near = m.x; at_ = t; }
        if (m.x < HIT || t > far) break;
        t += m.x;
    }
    // A pixel the ray only grazes is part bell: its edge is as smooth as a path's, a pixel wide at any size.
    float cover = smoothstep(HIT + px * 1.3, HIT, near);
    if (cover <= 0.0) return half4(0.0);
    float3 p = o + d * at_, n = facing(p);
    m = bell(p);
    float3 nb = n / give;
    float3 nw = normalize(float3(dot(body[0], nb), dot(body[1], nb), dot(body[2], nb)));
    float3 v = -ray, light = normalize(float3(-0.60, 0.66, 0.46));
    float l = dot(nw, light);
    float grain = noise(p.xy * 64.0) * 0.5 + noise(p.xy * 137.0 + 7.0) * 0.5 - 0.5;
    float day = smoothstep(-0.12, 0.36, l + grain * 0.10);
    float open = clamp(bell(p + n * 0.16 * crown).x / (0.16 * crown), 0.0, 1.0);
    // With the lights down it is its own colour still, deeper: a lamp left on, not a lamp gone out.
    float3 lit = mix(paint.rgb, mix(paint.rgb, shade.rgb, 0.55), dim);
    float3 color = mix(shade.rgb * (1.0 - 0.5 * dim), lit, day) * (0.92 + 0.14 * l) * mix(0.72, 1.0, open)
        * mix(0.80, 1.0, smoothstep(-0.92, -0.50, p.y));
    float sheen = pow(max(dot(nw, normalize(light + v)), 0.0), 14.0);
    color += paint.rgb * 0.16 * sheen + 0.05 * sheen;
    float rim = 1.0 - max(dot(nw, v), 0.0);
    color += shade.rgb * 0.55 * pow(rim, 3.0) * smoothstep(0.0, 0.8, nw.x);
    // Where it turns away it is told from what is behind it: on a wall of its own paint it goes deeper all round, and
    // black iron, or any bell with the lights down, catches a little of the room.
    float lum = dot(paint.rgb, float3(0.3, 0.6, 0.1)), catches = max(dim, step(lum, 0.15));
    color = mix(color, shade.rgb, 0.85 * smoothstep(0.42, 0.95, rim) * (1.0 - catches));
    color += (0.30 * paint.rgb + 0.16) * smoothstep(0.45, 1.0, rim) * catches * (1.0 - 0.4 * dim);
    if (p.z > 0.0) {
        float er = 0.215 * crown;
        float side = p.x < 0.0 ? -1.0 : 1.0, lid = p.x < 0.0 ? eyes.x : eyes.y;
        float2 e = float2(p.x - side * 0.262 * crown, p.y - 0.40 + 0.10 * crown) - gaze.xy * 0.05 * crown;
        float rr = length(e);
        float round_ = atan(e.x, e.y) / 6.2831853 - gaze.z;
        round_ -= floor(round_);
        float slice = round_ < gaze.w ? min(round_, gaze.w - round_) : -min(round_ - gaze.w, 1.0 - round_);
        slice = gaze.w < 0.002 ? -1.0 : slice * 6.2831853 * max(rr, 0.001);
        float shut = e.y - side * eyes.z * e.x - mix(er * 1.04, -er * 1.04, lid);
        float dial = max(max(rr - er, slice), shut);
        color = mix(color, ink.rgb * (0.85 + 0.30 * l) + 0.05 * sheen, smoothstep(px * 0.8, -px * 0.8, dial));
        // A shut eye is a line.
        float line = max(abs(shut + er * 0.35) - 0.026 * crown, abs(e.x) - er * 0.92);
        color = mix(color, ink.rgb, smoothstep(px * 0.8, -px * 0.8, line) * step(0.90, lid));
    }
    float steel = smoothstep(0.012, -0.012, m.y + 0.085 * crown);
    if (steel > 0.0) {
        float3 r = reflect(-v, nw);
        float3 s = mix(float3(0.10, 0.105, 0.12), float3(0.52, 0.54, 0.58), smoothstep(0.25, 0.95, r.y * 0.5 + 0.5));
        s += smoothstep(0.80, 0.93, dot(r, light)) * 0.95;
        s += smoothstep(0.86, 0.97, dot(r, normalize(float3(0.95, 0.05, 0.25)))) * 0.45 * sky.rgb + 0.03;
        s *= mix(0.45, 1.0, open) * mix(0.55, 1.0, smoothstep(-0.4, 0.5, l));
        color = mix(color, s * (1.0 - 0.35 * dim), steel);
    }
    color = clamp(color * (1.0 - 0.10 * dim), 0.0, 1.0) * cover;
    return half4(color.r, color.g, color.b, cover);
}
"""
