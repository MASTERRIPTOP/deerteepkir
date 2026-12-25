// The machines in the manner of the game: pixels of one sixteenth of a block, or whole cubes of that size.
// gcc -O3 -march=native -ffast-math -shared -fPIC -o blocky.so blocky.c -lpthread -lm
#include "bake.c"
#include <stdint.h>
#include <stdio.h>
typedef struct { uint64_t k; float c[4], w, d[4], dw; } Cell;
static Cell *M; static uint32_t cap, used;
static inline uint64_t mix(uint64_t x) { x ^= x >> 33; x *= 0xff51afd7ed558ccdULL; x ^= x >> 33; x *= 0xc4ceb9fe1a85ec53ULL; return x ^ x >> 33; }
static Cell *at(uint64_t k) {
    k = k ? k : 1; uint32_t i = (uint32_t) mix(k) & (cap - 1);
    while (M[i].k && M[i].k != k) i = (i + 1) & (cap - 1);
    if (!M[i].k) { M[i].k = k; if (++used * 2 > cap) { Cell *o = M; uint32_t oc = cap; cap *= 2; used = 0; M = calloc(cap, sizeof(Cell)); for (uint32_t j = 0; j < oc; j++) if (o[j].k) *at(o[j].k) = o[j]; free(o); return at(k); } }
    return M + i;
}
static inline float rnd(uint64_t k) { return (mix(k * 0x9E3779B97F4A7C15ULL) >> 40) / 16777216.f; }
static inline uint64_t cell(int part, const float *P, const float *g, float s) {
    int a = fabsf(g[0]) > fabsf(g[1]) ? fabsf(g[0]) > fabsf(g[2]) ? 0 : 2 : fabsf(g[1]) >= fabsf(g[2]) ? 1 : 2, u = a == 0 ? 2 : 0, v = a == 1 ? 2 : 1;
    long iu = lrintf(floorf(P[u] / s + 1e-4f)) + 32768, iv = lrintf(floorf(P[v] / s + 1e-4f)) + 32768, id = lrintf(floorf(P[a] / (s * 5))) + 2048;
    return (mix((uint64_t) part << 40 ^ (uint64_t) (a * 2 + (g[a] > 0)) << 36 ^ (uint64_t) (id & 4095) << 20) ^ (uint64_t) (iu & 262143) << 18 ^ (uint64_t) (iv & 262143)) & ~(1ULL << 63);
}
/* every texel takes the colour of the pixel of the world it lies in; dark lines are kept, they are what gives a door its edge */
int pixels(const float *R, const int *part, int mt, const uint8_t *in, int S, uint8_t *out, float s, float line, float grain, int steps) {
    cap = 1 << 18; used = 0; M = calloc(cap, sizeof(Cell)); uint64_t *K = calloc((size_t) S * S, 8);
    for (int t = 0; t < mt; t++) {
        const float *r = R + t * 24; float x[3], y[3]; for (int i = 0; i < 3; i++) x[i] = r[i * 8] * S - .5f, y[i] = r[i * 8 + 1] * S - .5f;
        float area = (x[1] - x[0]) * (y[2] - y[0]) - (x[2] - x[0]) * (y[1] - y[0]); if (fabsf(area) < 1e-9f) continue; area = 1 / area; float m = 2.2f, q = fabsf(1 / area);
        int x0 = (int) floorf(fminf(x[0], fminf(x[1], x[2])) - m), x1 = (int) ceilf(fmaxf(x[0], fmaxf(x[1], x[2])) + m), y0 = (int) floorf(fminf(y[0], fminf(y[1], y[2])) - m), y1 = (int) ceilf(fmaxf(y[0], fmaxf(y[1], y[2])) + m);
        if (x0 < 0) x0 = 0; if (y0 < 0) y0 = 0; if (x1 >= S) x1 = S - 1; if (y1 >= S) y1 = S - 1;
        float l0 = hypotf(x[2] - x[1], y[2] - y[1]), l1 = hypotf(x[0] - x[2], y[0] - y[2]), l2 = hypotf(x[1] - x[0], y[1] - y[0]);
        float g[3] = {r[5] + r[13] + r[21], r[6] + r[14] + r[22], r[7] + r[15] + r[23]};
        for (int v = y0; v <= y1; v++) for (int u = x0; u <= x1; u++) {
            float a = ((u - x[0]) * (y[2] - y[0]) - (x[2] - x[0]) * (v - y[0])) * area, b = ((x[1] - x[0]) * (v - y[0]) - (u - x[0]) * (y[1] - y[0])) * area, c = 1 - a - b;
            float edge = fminf(c * q / (l0 + 1e-6f), fminf(a * q / (l1 + 1e-6f), b * q / (l2 + 1e-6f))); if (edge < -m) continue;
            uint64_t *k = K + (size_t) v * S + u; if (edge < 0 && *k) continue;
            float P[3]; for (int i = 0; i < 3; i++) P[i] = r[2 + i] * c + r[10 + i] * a + r[18 + i] * b;
            *k = cell(part[t], P, g, s) | (edge < 0 ? 0 : 1ULL << 63);
        }
    }
    const uint64_t in_ = 1ULL << 63;
    for (size_t i = 0, n = (size_t) S * S; i < n; i++) if (K[i] & in_) { Cell *c = at(K[i] & ~in_); for (int k = 0; k < 4; k++) c->c[k] += in[i * 4 + k]; c->w++; }
    for (size_t i = 0, n = (size_t) S * S; i < n; i++) if (K[i] & in_) {
        Cell *c = at(K[i] & ~in_); float ml = (c->c[0] + c->c[1] + c->c[2]) / c->w, l = in[i * 4] + in[i * 4 + 1] + in[i * 4 + 2], d = (ml - l) / (ml + 20), w = 1 + line * (d > .12f ? d : 0) + line * .35f * (d < -.25f ? -d : 0);
        for (int k = 0; k < 4; k++) c->d[k] += in[i * 4 + k] * w; c->dw += w;
    }
    for (size_t i = 0, n = (size_t) S * S; i < n; i++) {
        if (!K[i]) { memcpy(out + i * 4, in + i * 4, 4); continue; }
        Cell *c = at(K[i] & ~in_); float *d = c->d, w = c->dw; if (w <= 0) { memcpy(out + i * 4, in + i * 4, 4); continue; }
        float n_ = 1 + (rnd(c->k) - .5f) * 2 * grain;
        for (int k = 0; k < 3; k++) { float q = d[k] / w * n_; q = (floorf(q / steps) + .5f) * steps; out[i * 4 + k] = q < 0 ? 0 : q > 255 ? 255 : (uint8_t) q; }
        out[i * 4 + 3] = (uint8_t) (d[3] / w + .5f);
    }
    free(M); free(K); return (int) used;
}
/* parts as cubes on one grid: who[t] is the part of a triangle, body[p] tells which parts move together, glass[p] whether one looks through, rank[p] who wins a cube that two want.
   out: rectangles of faces (part, dir, slice, u, v, w, h) and the colours of their pixels one after the other */
int cubes(const float *R, const int *who, int mt, const int *body, const int *glass, const int *rank, const uint8_t *tex, int S, float s, const float *org, float grain, int steps, int maxr, int *rect, int maxp, uint8_t *pix, int *np) {
    T = malloc(mt * 36 + 36); C = malloc(mt * 12 + 12); I = malloc(mt * 4 + 4); N = malloc((mt * 2 + 2) * sizeof(Node)); nn = 1;
    float lo[3] = {1e30f, 1e30f, 1e30f}, hi[3] = {-1e30f, -1e30f, -1e30f};
    for (int t = 0; t < mt; t++) { I[t] = t; for (int k = 0; k < 3; k++) { float m = 0; for (int v = 0; v < 3; v++) { float q = R[t * 24 + v * 8 + 2 + k]; T[t * 9 + v * 3 + k] = q; m += q / 3; if (q < lo[k]) lo[k] = q; if (q > hi[k]) hi[k] = q; } C[t * 3 + k] = m; } }
    build(0, 0, mt);
    int b0[3], n[3]; for (int k = 0; k < 3; k++) { b0[k] = (int) floorf((lo[k] - org[k]) / s) - 2; n[k] = (int) ceilf((hi[k] - org[k]) / s) + 2 - b0[k] + 1; }
    size_t all = (size_t) n[0] * n[1] * n[2]; if (all > 700000000ULL) return -1; uint8_t *o = calloc(all, 1); cap = 1 << 16; used = 0; M = calloc(cap, sizeof(Cell)); size_t st[3] = {(size_t) n[1] * n[2], (size_t) n[2], 1};
#define V(i, j, k) ((size_t) (i) * st[0] + (size_t) (j) * st[1] + (k))
    /* o: 0 nothing yet, 1 air one can see, else part + 2 */
    for (int pass = 0; pass < 2; pass++) for (int t = 0; t < mt; t++) {
        const float *r = R + t * 24; float e1[3], e2[3], g[3]; for (int k = 0; k < 3; k++) e1[k] = r[10 + k] - r[2 + k], e2[k] = r[18 + k] - r[2 + k];
        float a = sqrtf(e1[0] * e1[0] + e1[1] * e1[1] + e1[2] * e1[2]), b = sqrtf(e2[0] * e2[0] + e2[1] * e2[1] + e2[2] * e2[2]), c = sqrtf((e1[0] - e2[0]) * (e1[0] - e2[0]) + (e1[1] - e2[1]) * (e1[1] - e2[1]) + (e1[2] - e2[2]) * (e1[2] - e2[2])), e = fmaxf(a, fmaxf(b, c));
        g[0] = e1[1] * e2[2] - e1[2] * e2[1]; g[1] = e1[2] * e2[0] - e1[0] * e2[2]; g[2] = e1[0] * e2[1] - e1[1] * e2[0]; float L = sqrtf(g[0] * g[0] + g[1] * g[1] + g[2] * g[2]); if (L < 1e-12f) continue; float A = L / 2;
        float m[3] = {r[5] + r[13] + r[21], r[6] + r[14] + r[22], r[7] + r[15] + r[23]}; if (g[0] * m[0] + g[1] * m[1] + g[2] * m[2] < 0) L = -L; for (int k = 0; k < 3; k++) g[k] /= L;
        int f = (int) ceilf(e / (s * .30f)); if (f < 1) f = 1; float w = A / (f * f) / (s * s); int ax = fabsf(g[0]) > fabsf(g[1]) ? fabsf(g[0]) > fabsf(g[2]) ? 0 : 2 : fabsf(g[1]) >= fabsf(g[2]) ? 1 : 2, dir = ax * 2 + (g[ax] > 0), me = who[t];
        for (int i = 0; i < f; i++) for (int j = 0; j < 2 * (f - i) - 1; j++) {
            float p = (i + (j & 1 ? .667f : .333f)) / f, q = ((j >> 1) + (j & 1 ? .667f : .333f)) / f, u = 1 - p - q, P[3], uv[2], d[3], O[3]; for (int k = 0; k < 3; k++) P[k] = r[2 + k] * u + r[10 + k] * p + r[18 + k] * q; for (int k = 0; k < 2; k++) uv[k] = r[k] * u + r[8 + k] * p + r[16 + k] * q;
            for (int k = 0; k < 3; k++) d[k] = -g[k], O[k] = P[k] - g[k] * 1e-4f; float th = glass[me] ? s : shot(O, d, s), sh = fminf(s, th) * .5f; int id[3]; for (int k = 0; k < 3; k++) id[k] = (int) floorf((P[k] - g[k] * sh - org[k]) / s) - b0[k];
            size_t z = V(id[0], id[1], id[2]);
            if (!pass) { int was = o[z] - 2; if (was < 0 || was != me && rank[me] > rank[was]) o[z] = (uint8_t) (me + 2); continue; }
            if (o[z] != me + 2) continue;
            int x = (int) (uv[0] * S), y = (int) (uv[1] * S); x = x < 0 ? 0 : x >= S ? S - 1 : x; y = y < 0 ? 0 : y >= S ? S - 1 : y; const uint8_t *tx = tex + ((size_t) y * S + x) * 4;
            Cell *cl = at((uint64_t) z * 8 + dir + 1); for (int k = 0; k < 4; k++) cl->c[k] += tx[k] * w; cl->w += w; cl = at((uint64_t) z * 8 + 7 + 1); for (int k = 0; k < 4; k++) cl->c[k] += tx[k] * w; cl->w += w;
        }
    }
    // air that is shut in is not seen by anybody; one sees through glass
    { size_t *q = malloc(sizeof(size_t) * 1024), qc = 1024, qn = 0; uint8_t *seen = calloc(all / 8 + 1, 1); q[qn++] = 0; seen[0] = 1; o[0] = 1;
        while (qn) { size_t z = q[--qn]; int i = (int) (z / st[0]), j = (int) (z % st[0] / st[1]), k = (int) (z % st[1]);
            for (int d = 0; d < 6; d++) { int a = i + (d == 1) - (d == 0), b = j + (d == 3) - (d == 2), c = k + (d == 5) - (d == 4); if (a < 0 || b < 0 || c < 0 || a >= n[0] || b >= n[1] || c >= n[2]) continue; size_t y = V(a, b, c); if (seen[y >> 3] >> (y & 7) & 1 || o[y] > 1 && !glass[o[y] - 2]) continue; seen[y >> 3] |= (uint8_t) (1 << (y & 7)); if (!o[y]) o[y] = 1; if (qn == qc) q = realloc(q, sizeof(size_t) * (qc *= 2)); q[qn++] = y; } }
        free(q); free(seen); }
    int nr = 0, px = 0;
    for (int d = 0; d < 6; d++) {
        int a = d / 2, u = a == 0 ? 2 : 0, v = a == 1 ? 2 : 1, up = d & 1; uint8_t *m = malloc((size_t) n[u] * n[v]);
        for (int l = 0; l < n[a]; l++) {
            int any = 0, id[3]; id[a] = l; for (int j = 0; j < n[v]; j++) for (int i = 0; i < n[u]; i++) { id[u] = i; id[v] = j; size_t z = V(id[0], id[1], id[2]); int f = 0; if (o[z] > 1) { int t = l + (up ? 1 : -1), me = o[z] - 2, he = t < 0 || t >= n[a] ? 1 : o[up ? z + st[a] : z - st[a]]; f = he == 1 || he > 1 && (glass[me] ? body[he - 2] != body[me] && !glass[he - 2] : glass[he - 2] || body[he - 2] != body[me]) ? me + 1 : 0; } m[(size_t) j * n[u] + i] = (uint8_t) f; any |= f; }
            if (!any) continue;
            for (int j = 0; j < n[v]; j++) for (int i = 0; i < n[u];) {
                int f = m[(size_t) j * n[u] + i]; if (!f) { i++; continue; }
                int w = 1, h = 1; while (i + w < n[u] && w < 128 && m[(size_t) j * n[u] + i + w] == f) w++;
                for (; j + h < n[v] && h < 128; h++) { int ok = 1; for (int x = 0; x < w && ok; x++) ok = m[(size_t) (j + h) * n[u] + i + x] == f; if (!ok) break; }
                if (nr >= maxr || px + w * h > maxp) { free(m); free(o); free(M); free(T); free(C); free(I); free(N); return -2; }
                int *q = rect + nr++ * 7; q[0] = f - 1; q[1] = d; q[2] = l + b0[a] + up; q[3] = i + b0[u]; q[4] = j + b0[v]; q[5] = w; q[6] = h;
                for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                    m[(size_t) (j + y) * n[u] + i + x] = 0; id[u] = i + x; id[v] = j + y; size_t z = V(id[0], id[1], id[2]); Cell *c = at((uint64_t) z * 8 + d + 1), *e = at((uint64_t) z * 8 + 7 + 1); if (c->w < .10f) c = e;
                    float g = 1 + (rnd(z * 8 + d + 77) - .5f) * 2 * grain; for (int k = 0; k < 3; k++) { float t = c->w > 0 ? c->c[k] / c->w * g : 100; t = (floorf(t / steps) + .5f) * steps; pix[px * 4 + k] = t < 0 ? 0 : t > 255 ? 255 : (uint8_t) t; } pix[px * 4 + 3] = c->w > 0 ? (uint8_t) (c->c[3] / c->w + .5f) : 255; px++;
                }
                i += w;
            }
        }
        free(m);
    }
    free(o); free(M); free(T); free(C); free(I); free(N); *np = px; return nr;
}
/* which triangles hang together, by the places of their corners */
static int root(int *p, int i) { while (p[i] != i) i = p[i] = p[p[i]]; return i; }
void shells(const float *R, const int *part, int mt, int *out) {
    int *p = malloc(mt * 4); for (int i = 0; i < mt; i++) p[i] = i; cap = 1 << 18; used = 0; M = calloc(cap, sizeof(Cell));
    for (int t = 0; t < mt; t++) for (int v = 0; v < 3; v++) { const float *q = R + t * 24 + v * 8 + 2; uint64_t k = (uint64_t) (lrintf(q[0] * 2000) + 1048576) << 42 ^ (uint64_t) (lrintf(q[1] * 2000) + 1048576) << 21 ^ (uint64_t) (lrintf(q[2] * 2000) + 1048576); k = mix(k ^ (uint64_t) part[t] << 55); Cell *c = at(k); if (c->w == 0) { c->w = 1; memcpy(c->c, &t, 4); } else { int o; memcpy(&o, c->c, 4); p[root(p, t)] = root(p, o); } }
    for (int i = 0; i < mt; i++) out[i] = root(p, i); free(p); free(M);
}
/* which quads can be seen at all: from outside (a ray gets away) or from one of the eyes. Both sides count, the game draws both. occ: triangles that stand in the way */
void seen(const float *occ, int nt, const float *q, int nq, const float *eye, int ne, int rays, uint8_t *out) {
    T = malloc(nt * 36 + 36); C = malloc(nt * 12 + 12); I = malloc(nt * 4 + 4); N = malloc((nt * 2 + 2) * sizeof(Node)); nn = 1; memcpy(T, occ, nt * 36);
    for (int t = 0; t < nt; t++) { I[t] = t; for (int k = 0; k < 3; k++) C[t * 3 + k] = (T[t * 9 + k] + T[t * 9 + 3 + k] + T[t * 9 + 6 + k]) / 3; }
    if (nt) build(0, 0, nt);
    static const float S5[9][2] = {{.5f, .5f}, {.08f, .08f}, {.92f, .92f}, {.08f, .92f}, {.92f, .08f}, {.5f, .08f}, {.08f, .5f}, {.92f, .5f}, {.5f, .92f}};
    for (int i = 0; i < nq; i++) {
        const float *a = q + i * 12, *b = a + 3, *c = a + 6, *d = a + 9; float g[3], u[3], v[3]; for (int k = 0; k < 3; k++) u[k] = c[k] - a[k], v[k] = d[k] - b[k];
        g[0] = u[1] * v[2] - u[2] * v[1]; g[1] = u[2] * v[0] - u[0] * v[2]; g[2] = u[0] * v[1] - u[1] * v[0]; float L = sqrtf(g[0] * g[0] + g[1] * g[1] + g[2] * g[2]); out[i] = 0; if (L < 1e-10f) continue; for (int k = 0; k < 3; k++) g[k] /= L;
        if (!nt) { out[i] = 1; continue; }
        float t1[3], t2[3]; if (fabsf(g[0]) < .8f) { t1[0] = 0; t1[1] = g[2]; t1[2] = -g[1]; } else { t1[0] = -g[2]; t1[1] = 0; t1[2] = g[0]; } L = 1 / sqrtf(t1[0] * t1[0] + t1[1] * t1[1] + t1[2] * t1[2]); for (int k = 0; k < 3; k++) t1[k] *= L;
        t2[0] = g[1] * t1[2] - g[2] * t1[1]; t2[1] = g[2] * t1[0] - g[0] * t1[2]; t2[2] = g[0] * t1[1] - g[1] * t1[0];
        for (int s = 0; s < 9 && !out[i]; s++) for (int side = -1; side <= 1 && !out[i]; side += 2) {
            float x = S5[s][0], y = S5[s][1], O[3]; for (int k = 0; k < 3; k++) O[k] = (a[k] * (1 - x) + b[k] * x) * (1 - y) + (d[k] * (1 - x) + c[k] * x) * y + g[k] * side * .0015f;
            for (int e = 0; e < ne && !out[i]; e++) { float D[3], l = 0; for (int k = 0; k < 3; k++) D[k] = eye[e * 3 + k] - O[k], l += D[k] * D[k]; l = sqrtf(l); if ((D[0] * g[0] + D[1] * g[1] + D[2] * g[2]) * side <= 0) continue; for (int k = 0; k < 3; k++) D[k] /= l; if (shot(O, D, l) >= l) out[i] = 2; }
            float ph = rnd(i * 9 + s);
            for (int r = 0; r < rays && !out[i]; r++) { float z = (r + .5f) / rays * .995f + .004f, f = 6.2831853f * (r * .61803399f + ph), w = sqrtf(1 - z * z), cx = cosf(f) * w, cy = sinf(f) * w, D[3]; for (int k = 0; k < 3; k++) D[k] = t1[k] * cx + t2[k] * cy + g[k] * z * side; if (shot(O, D, 1e4f) >= 1e4f) out[i] = 1; }
        }
    }
    free(T); free(C); free(I); free(N);
}
/* which quads are never seen from behind: the room behind them is shut on all sides. occ: triangles in the way; n: the way every quad looks (3 a quad) */
void shut(const float *occ, int nt, const float *q, const float *n, int nq, int rays, uint8_t *out) {
    T = malloc(nt * 36 + 36); C = malloc(nt * 12 + 12); I = malloc(nt * 4 + 4); N = malloc((nt * 2 + 2) * sizeof(Node)); nn = 1; memcpy(T, occ, nt * 36);
    for (int t = 0; t < nt; t++) { I[t] = t; for (int k = 0; k < 3; k++) C[t * 3 + k] = (T[t * 9 + k] + T[t * 9 + 3 + k] + T[t * 9 + 6 + k]) / 3; }
    build(0, 0, nt);
    static const float S5[5][2] = {{.5f, .5f}, {.1f, .1f}, {.9f, .9f}, {.1f, .9f}, {.9f, .1f}};
    for (int i = 0; i < nq; i++) {
        const float *a = q + i * 12, *b = a + 3, *c = a + 6, *d = a + 9; float g[3] = {-n[i * 3], -n[i * 3 + 1], -n[i * 3 + 2]}, L; out[i] = 1;
        float t1[3], t2[3]; if (fabsf(g[0]) < .8f) { t1[0] = 0; t1[1] = g[2]; t1[2] = -g[1]; } else { t1[0] = -g[2]; t1[1] = 0; t1[2] = g[0]; } L = 1 / sqrtf(t1[0] * t1[0] + t1[1] * t1[1] + t1[2] * t1[2] + 1e-20f); for (int k = 0; k < 3; k++) t1[k] *= L;
        t2[0] = g[1] * t1[2] - g[2] * t1[1]; t2[1] = g[2] * t1[0] - g[0] * t1[2]; t2[2] = g[0] * t1[1] - g[1] * t1[0];
        for (int s = 0; s < 5 && out[i]; s++) {
            float x = S5[s][0], y = S5[s][1], O[3]; for (int k = 0; k < 3; k++) O[k] = (a[k] * (1 - x) + b[k] * x) * (1 - y) + (d[k] * (1 - x) + c[k] * x) * y + g[k] * .0008f; float ph = rnd(i * 9 + s);
            for (int r = 0; r < rays && out[i]; r++) { float z = (r + .5f) / rays * .985f + .012f, f = 6.2831853f * (r * .61803399f + ph), w = sqrtf(1 - z * z), cx = cosf(f) * w, cy = sinf(f) * w, D[3]; for (int k = 0; k < 3; k++) D[k] = t1[k] * cx + t2[k] * cy + g[k] * z; if (shot(O, D, 1e4f) >= 1e4f) out[i] = 0; }
        }
    }
    free(T); free(C); free(I); free(N);
}
