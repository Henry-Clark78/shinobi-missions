#version 150

in vec2 uv;
out vec4 fragColor;
uniform vec4 Effect; // ticks, aspect, sequence, accessibility scale

const vec3 INK = vec3(0.088, 0.019, 0.045);
const vec3 OXBLOOD = vec3(0.237, 0.029, 0.069);
const vec3 RED = vec3(0.524, 0.042, 0.079);
const vec3 LIGHT = vec3(0.786, 0.095, 0.108);
const vec3 GLINT = vec3(1.0, 0.321, 0.235);

float hash(vec2 p) {
    vec3 r = fract(vec3(p.xyx) * vec3(0.1031,0.1030,0.0973));
    r += dot(r,r.yzx + 33.33);
    return fract((r.x + r.y) * r.z);
}

float chip(vec2 p) {
    return hash(floor(p / 6.0)) * 0.52 + hash(floor(p / 2.0)) * 0.32 + hash(p) * 0.16;
}

float pulse(float t, float start, float peak, float end) {
    return smoothstep(start, peak, t) * (1.0 - smoothstep(peak, end, t));
}

// All contours are built on the same square grid. The lighter ramp is one texel wide.
vec4 pigment(float depth, float noise) {
    if (depth > 9.0) return vec4(INK, 0.96);
    if (depth > 4.0) return vec4(OXBLOOD, 0.92);
    if (depth > 1.0) return vec4(RED, 0.90);
    if (depth > 0.0) return vec4(noise > 0.66 ? GLINT : LIGHT, 0.84);
    return vec4(0.0);
}

// A tear collects, runs in a narrow stepped channel, then separates from the trail.
vec4 runnel(vec2 p, float at, float t, float reach, float width, float lean) {
    if (t < 0.0 || abs(p.x - at) > 10.0) return vec4(0.0);
    float grow = smoothstep(0.0, 7.2, t);
    float fall = max(0.0, t - 7.2);
    float neck = 3.0 + reach * grow - min(3.0,fall);
    float tip = neck + floor(fall * fall * 0.92);
    float bend = lean * smoothstep(5.0, reach, min(p.y,neck)) + 0.54 * sin(min(p.y,neck) * 0.28 + at);
    float dx = p.x - at - round(bend);
    float stem = width - 0.75 + max(0.0,5.0 - p.y * 0.43);
    float bulb = width + 0.9 - max(0.0,abs(p.y - tip) - 1.0) * 0.62;
    float edge = max(p.y < neck ? stem : -5.0, bulb) - abs(dx);
    if (edge < 0.0) return vec4(0.0);
    if (edge < 0.85) return vec4(OXBLOOD, 0.98);
    if (dx < 0.0 && abs(p.y - tip) <= 1.0) return vec4(GLINT, 0.96);
    if (dx < 0.0 || p.y > tip + 0.5) return vec4(LIGHT, 0.96);
    return vec4(RED, 0.96);
}

vec4 strongest(vec4 base, vec4 extra) {
    return extra.a > base.a ? extra : base;
}

// Separate pixel clusters rather than a solid border.
vec4 beads(vec2 p, float t) {
    float fall = max(0.0, t - 6.0);
    vec2 q = p - vec2(0.0, floor(fall * fall * 0.16));
    vec2 cell = floor(q / 10.0);
    float n = hash(cell + 7.2);
    if (n < 0.70 || t < 2.0 + 4.5*n) return vec4(0.0);
    vec2 pos = round(vec2(hash(cell+8.0), hash(cell+0.9)) * 6.0 + 2.0);
    vec2 d = mod(q,10.0) - pos;
    float r = n < 0.88 ? 0.0 : n < 0.98 ? 1.0 : 2.0;
    if (max(abs(d.x), abs(d.y)) > r || abs(d.x)+abs(d.y) > r+1.0) return vec4(0.0);
    return vec4(d.x < 0.0 && d.y < 0.0 ? LIGHT : RED, 0.85);
}

vec4 tear(vec2 p, vec2 size, float t, float n) {
    float collect = smoothstep(0.0,4.8,t);
    float ache = pulse(t, 3.2, 6.7, 10.4);
    float right = size.x - 1.0 - p.x;
    float bottom = size.y - 1.0 - p.y;
    float side = min(p.x, right);
    float topCorner = min(0.52*p.x + 0.86*p.y, 0.40*right + 0.80*p.y);
    float lowCorner = min(0.50*p.x, 0.70*right) + bottom;
    float cover = collect * (1.0 + 0.16*ache);
    float dist = min(topCorner,lowCorner * 1.36);
    float vignette = max(1.0 - dist/88.0, 0.72 - side / 58.0);
    vignette = max(vignette, 0.50 - min(p.y, bottom)/66.0);
    float shade = floor(clamp(vignette * 10.0 + 0.52*n, 0.0, 10.0)) * 0.1;
    vec4 result = vec4(mix(RED,INK,shade), shade * (0.49 + ache * 0.18) * collect);
    float stain = max(27.0*cover - topCorner, 15.0*cover - lowCorner);
    stain = max(stain, 16.0*cover - 0.18*abs(39.0-right) - p.y);
    stain = max(stain, 10.0*cover - 0.27*abs(19.0-p.x) - p.y);
    stain = max(stain, 6.0*cover - side - 0.36*abs(p.y-(p.x<right ? 119.0 : 134.0)));
    float broken = stain + (n - 0.53) * 14.0;
    result = strongest(result, pigment(broken, n));
    if (stain < -0.5 && stain > -22.0) result = strongest(result, beads(p,t));
    vec2 mirror = vec2(right,p.y);
    result = strongest(result, runnel(mirror, 28.0, t-0.8, 49.0, 2.4, -3.0));
    result = strongest(result, runnel(mirror, 13.0, t-2.0, 29.0, 1.35, 1.0));
    result = strongest(result, runnel(mirror, 53.0, t-2.5, 18.0, 1.5, -1.0));
    result = strongest(result, runnel(p, 16.0, t-2.3, 27.0, 1.65, 2.0));
    return result;
}

// A few fractured capillaries fan in from the corners in the direction of the gaze.
vec4 vessel(vec2 p, float base, float slope, float reach, float k, float flip) {
    float x = p.x;
    if (x > reach*k) return vec4(0.0);
    float path = base + slope*x + 1.8*sin(x*0.32+base) + 0.90*sin(x*0.68);
    float taper = smoothstep(0.0, 0.25, k - x / reach);
    float split = x - reach*0.42;
    float branch = path + flip*(split*0.63 + 1.4*sin(split*0.44));
    float d = abs(p.y - round(path));
    if (split > 0.0 && x < reach*0.75 && abs(p.y-round(branch)) < 0.5) return vec4(RED,0.75*taper);
    if (d > 1.0 || (d > 0.0 && x > reach*0.52)) return vec4(0.0);
    return vec4(d > 0.0 ? OXBLOOD : LIGHT, 0.88*taper);
}

vec4 pressure(vec2 p, vec2 size, float t, float n) {
    float first = pulse(t,0.0,3.0,6.5);
    float snap = pulse(t,4.8,8.1,10.75);
    float build = smoothstep(0.0, 6.0, t);
    float squeeze = 0.43*first + snap;
    float side = min(p.x, size.x - 1.0 - p.x);
    float dy = min(p.y, size.y - 1.0 - p.y);
    float q = abs(2.0*p.x / size.x - 1.0);
    float slope = q*q*(25.0 + 9.0*q);
    float lid = dy - slope - (p.y < 90.0 ? 18.0 : 13.0)*squeeze;
    float edge = min(lid,side*1.72);
    float soft = clamp(0.85 - edge/58.0,0.0,1.0);
    float shade = floor(soft*10.0 + n*0.5)*0.1;
    vec4 c = vec4(mix(vec3(0.40,0.017,0.032), INK, shade), shade * (0.50*build + 0.34*squeeze));
    float band = edge + (n-0.5)*7.0 - 3.0*build;
    if (band < 0.0) c = pigment(-band, n);
    float k = smoothstep(0.0,6.8,t) * (0.88 + 0.12*squeeze);
    if (side < 56.0) {
        bool left = p.x < size.x*0.5;
        vec2 a = left ? vec2(side,p.y) : vec2(side,179.0-p.y);
        if (!left) a.y += 4.0 + 4.0*sin(side*0.12);
        c = strongest(c,vessel(a,45.0,0.57,left?49.0:35.0,k,1.0));
        c = strongest(c,vessel(a,78.0,0.42,left?21.0:27.0,k,-1.0));
        c = strongest(c,vessel(a,123.0,-0.46,left?30.0:48.0,k,-1.0));
        if (side < 23.0 && edge > 2.0) c = strongest(c,beads(p,t+1.3));
    }
    if (band > -3.0 && p.y < 70.0) {
        // A small bead under the lid catches the light as the lids recoil.
        vec2 rim = vec2(size.x - 1.0 - p.x, floor(lid) - 2.0);
        c = strongest(c, runnel(rim, 33.0, t-2.6, 8.0, 1.5, 1.0));
        if (band > 1.0 && band < 12.0 && side < 85.0)
            c = strongest(c, beads(p, t));
    }
    return c;
}

void main() {
    vec2 size = vec2(round(Effect.y * 180.0), 180.0);
    vec2 p = floor(uv * size);
    if (abs(uv.x - 0.5) < 0.21 && abs(uv.y - 0.5) < 0.12) discard;
    float t = Effect.x;
    float n = chip(p);
    bool A = Effect.z < 0.5;
    vec4 c = A ? tear(p,size,t,n) : pressure(p,size,t,n);
    float release = A ? smoothstep(8.95,16.6,t) : smoothstep(8.55,12.8,t);
    c.a *= (1.0 - release) * smoothstep(0.0,2.8,t) * Effect.w;
    fragColor = c;
}
