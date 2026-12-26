// Light that does not reach the corners, and edges that everything rubs against: rays from every texel of a skin against the machine itself.
// gcc -O3 -march=native -ffast-math -shared -fPIC -o bake.so bake.c -lpthread -lm
#include <math.h>
#include <stdlib.h>
#include <string.h>
#include <pthread.h>
typedef struct { float lo[3], hi[3]; int a, n; } Node;            // n > 0: leaf with n triangles from a; else children a, a + 1
static Node *N; static int nn; static float *T; static int *I; static float *C;
static void box(Node *d, int a, int b) { for (int k = 0; k < 3; k++) d->lo[k] = 1e30f, d->hi[k] = -1e30f; for (int i = a; i < b; i++) for (int v = 0; v < 3; v++) for (int k = 0; k < 3; k++) { float q = T[I[i] * 9 + v * 3 + k]; if (q < d->lo[k]) d->lo[k] = q; if (q > d->hi[k]) d->hi[k] = q; } }
static void build(int at, int a, int b) {
    Node *d = N + at; box(d, a, b);
    if (b - a <= 4) { d->a = a; d->n = b - a; return; }
    float lo[3] = {1e30f, 1e30f, 1e30f}, hi[3] = {-1e30f, -1e30f, -1e30f};
    for (int i = a; i < b; i++) for (int k = 0; k < 3; k++) { float q = C[I[i] * 3 + k]; if (q < lo[k]) lo[k] = q; if (q > hi[k]) hi[k] = q; }
    int ax = 0; for (int k = 1; k < 3; k++) if (hi[k] - lo[k] > hi[ax] - lo[ax]) ax = k;
    int m = -1; float w = hi[ax] - lo[ax];
    if (w > 1e-7f) {
        enum { B = 12 }; int c[B] = {0}; float bl[B][3], bh[B][3]; for (int i = 0; i < B; i++) for (int k = 0; k < 3; k++) bl[i][k] = 1e30f, bh[i][k] = -1e30f;
        for (int i = a; i < b; i++) { int s = (int) ((C[I[i] * 3 + ax] - lo[ax]) / w * B * 0.9999f); c[s]++; for (int v = 0; v < 3; v++) for (int k = 0; k < 3; k++) { float q = T[I[i] * 9 + v * 3 + k]; if (q < bl[s][k]) bl[s][k] = q; if (q > bh[s][k]) bh[s][k] = q; } }
        float best = 1e30f; int cut = -1;
        for (int s = 1; s < B; s++) { float l0[3] = {1e30f, 1e30f, 1e30f}, h0[3] = {-1e30f, -1e30f, -1e30f}, l1[3] = {1e30f, 1e30f, 1e30f}, h1[3] = {-1e30f, -1e30f, -1e30f}; int n0 = 0, n1 = 0;
            for (int i = 0; i < B; i++) if (c[i]) { float *l = i < s ? l0 : l1, *h = i < s ? h0 : h1; if (i < s) n0 += c[i]; else n1 += c[i]; for (int k = 0; k < 3; k++) { if (bl[i][k] < l[k]) l[k] = bl[i][k]; if (bh[i][k] > h[k]) h[k] = bh[i][k]; } }
            if (!n0 || !n1) continue;
            float x = h0[0] - l0[0], y = h0[1] - l0[1], z = h0[2] - l0[2], X = h1[0] - l1[0], Y = h1[1] - l1[1], Z = h1[2] - l1[2], q = n0 * (x * y + y * z + z * x) + n1 * (X * Y + Y * Z + Z * X); if (q < best) best = q, cut = s; }
        if (cut > 0) { int i = a, j = b - 1; while (i <= j) { int s = (int) ((C[I[i] * 3 + ax] - lo[ax]) / w * B * 0.9999f); if (s < cut) i++; else { int t = I[i]; I[i] = I[j]; I[j] = t; j--; } } m = i; }
    }
    if (m <= a || m >= b) m = (a + b) / 2;
    int l = nn; nn += 2; N[at].a = l; N[at].n = 0; build(l, a, m); build(l + 1, m, b);
}
/* nearest hit closer than far, or far */
static inline float shot(const float *o, const float *d, float far) {
    float iv[3] = {1 / (fabsf(d[0]) < 1e-9f ? 1e-9f : d[0]), 1 / (fabsf(d[1]) < 1e-9f ? 1e-9f : d[1]), 1 / (fabsf(d[2]) < 1e-9f ? 1e-9f : d[2])}; int st[64], sp = 0; st[sp++] = 0;
    while (sp) {
        Node *q = N + st[--sp]; float t0 = 0, t1 = far;
        for (int k = 0; k < 3; k++) { float a = (q->lo[k] - o[k]) * iv[k], b = (q->hi[k] - o[k]) * iv[k]; if (a > b) { float t = a; a = b; b = t; } if (a > t0) t0 = a; if (b < t1) t1 = b; }
        if (t0 > t1) continue;
        if (!q->n) { st[sp++] = q->a; st[sp++] = q->a + 1; continue; }
        for (int i = q->a; i < q->a + q->n; i++) {
            const float *v = T + I[i] * 9; float e1[3], e2[3], p[3], s[3], c[3]; for (int k = 0; k < 3; k++) e1[k] = v[3 + k] - v[k], e2[k] = v[6 + k] - v[k];
            p[0] = d[1] * e2[2] - d[2] * e2[1]; p[1] = d[2] * e2[0] - d[0] * e2[2]; p[2] = d[0] * e2[1] - d[1] * e2[0]; float det = e1[0] * p[0] + e1[1] * p[1] + e1[2] * p[2]; if (fabsf(det) < 1e-12f) continue; det = 1 / det;
            for (int k = 0; k < 3; k++) s[k] = o[k] - v[k]; float u = (s[0] * p[0] + s[1] * p[1] + s[2] * p[2]) * det; if (u < 0 || u > 1) continue;
            c[0] = s[1] * e1[2] - s[2] * e1[1]; c[1] = s[2] * e1[0] - s[0] * e1[2]; c[2] = s[0] * e1[1] - s[1] * e1[0]; float w = (d[0] * c[0] + d[1] * c[1] + d[2] * c[2]) * det; if (w < 0 || u + w > 1) continue;
            float t = (e2[0] * c[0] + e2[1] * c[1] + e2[2] * c[2]) * det; if (t > 1e-5f && t < far) far = t;
        }
    }
    return far;
}
typedef struct { const float *R; int mt, W, H, rays, th, of; float D, E; float *out; } Job;
static inline unsigned hash(unsigned x) { x ^= x >> 16; x *= 0x7feb352d; x ^= x >> 15; x *= 0x846ca68b; return x ^ x >> 16; }
static void *run(void *p) {
    Job *j = p; int W = j->W, H = j->H;
    for (int t = 0; t < j->mt; t++) {
        if ((t / 8) % j->of != j->th) continue;
        const float *r = j->R + t * 24; float x[3], y[3]; for (int i = 0; i < 3; i++) x[i] = r[i * 8] * W - .5f, y[i] = r[i * 8 + 1] * H - .5f;
        float area = (x[1] - x[0]) * (y[2] - y[0]) - (x[2] - x[0]) * (y[1] - y[0]); if (fabsf(area) < 1e-9f) continue; area = 1 / area; float m = .75f;
        int x0 = (int) floorf(fminf(x[0], fminf(x[1], x[2])) - m), x1 = (int) ceilf(fmaxf(x[0], fmaxf(x[1], x[2])) + m), y0 = (int) floorf(fminf(y[0], fminf(y[1], y[2])) - m), y1 = (int) ceilf(fmaxf(y[0], fmaxf(y[1], y[2])) + m);
        if (x0 < 0) x0 = 0; if (y0 < 0) y0 = 0; if (x1 >= W) x1 = W - 1; if (y1 >= H) y1 = H - 1;
        float l0 = hypotf(x[2] - x[1], y[2] - y[1]), l1 = hypotf(x[0] - x[2], y[0] - y[2]), l2 = hypotf(x[1] - x[0], y[1] - y[0]);
        for (int v = y0; v <= y1; v++) for (int u = x0; u <= x1; u++) {
            float w1 = ((u - x[0]) * (y[2] - y[0]) - (x[2] - x[0]) * (v - y[0])) * area, w2 = ((x[1] - x[0]) * (v - y[0]) - (u - x[0]) * (y[1] - y[0])) * area, w0 = 1 - w1 - w2; float s = fabsf(1 / area);
            float edge = fminf(w0 * s / (l0 + 1e-6f), fminf(w1 * s / (l1 + 1e-6f), w2 * s / (l2 + 1e-6f))); if (edge < -m) continue;
            float *o = j->out + (v * W + u) * 7; float have = o[6]; if (have >= 1 || have > 0 && edge < 0) continue;
            float a = fmaxf(0, w0), b = fmaxf(0, w1), c = fmaxf(0, w2), q = 1 / (a + b + c); a *= q; b *= q; c *= q; float P[3], n[3], L = 0;
            for (int k = 0; k < 3; k++) { P[k] = r[2 + k] * a + r[10 + k] * b + r[18 + k] * c; n[k] = r[5 + k] * a + r[13 + k] * b + r[21 + k] * c; L += n[k] * n[k]; } L = 1 / sqrtf(L + 1e-12f); for (int k = 0; k < 3; k++) n[k] *= L;
            float g[3] = {(r[11] - r[3]) * (r[20] - r[4]) - (r[12] - r[4]) * (r[19] - r[3]), (r[12] - r[4]) * (r[18] - r[2]) - (r[10] - r[2]) * (r[20] - r[4]), (r[10] - r[2]) * (r[19] - r[3]) - (r[11] - r[3]) * (r[18] - r[2])};
            L = 1 / sqrtf(g[0] * g[0] + g[1] * g[1] + g[2] * g[2] + 1e-20f); if (g[0] * n[0] + g[1] * n[1] + g[2] * n[2] < 0) L = -L; for (int k = 0; k < 3; k++) g[k] *= L;
            float t1[3], t2[3]; if (fabsf(g[0]) < .8f) { t1[0] = 0; t1[1] = g[2]; t1[2] = -g[1]; } else { t1[0] = -g[2]; t1[1] = 0; t1[2] = g[0]; } L = 1 / sqrtf(t1[0] * t1[0] + t1[1] * t1[1] + t1[2] * t1[2]); for (int k = 0; k < 3; k++) t1[k] *= L;
            t2[0] = g[1] * t1[2] - g[2] * t1[1]; t2[1] = g[2] * t1[0] - g[0] * t1[2]; t2[2] = g[0] * t1[1] - g[1] * t1[0];
            unsigned h = hash(u * 73856093u ^ v * 19349663u); float ph = (h & 1023) / 1024.f, O[3], sum = 0; for (int k = 0; k < 3; k++) O[k] = P[k] + g[k] * .004f;
            for (int i = 0; i < j->rays; i++) {
                float e = (i + .5f) / j->rays, f = 6.2831853f * (i * .61803399f + ph), rr = sqrtf(e), z = sqrtf(1 - e), cx = cosf(f) * rr, cy = sinf(f) * rr, d[3]; for (int k = 0; k < 3; k++) d[k] = t1[k] * cx + t2[k] * cy + g[k] * z;
                float far = j->D * (.35f + .65f * (((h >> 10) + i * 37) & 63) / 63.f), hit = shot(O, d, far); if (hit < far) { float w = 1 - hit / j->D; sum += w * w * .35f + w * .65f; }
            }
            // almost along the surface: flat ground stops the ray, a sharp edge lets it go
            int gone = 0; float E = j->E; for (int k = 0; k < 3; k++) O[k] = P[k] + g[k] * E * .16f;
            for (int i = 0; i < 10; i++) { float f = .62831853f * (i + ph), cx = cosf(f) * .972f, cy = sinf(f) * .972f, d[3]; for (int k = 0; k < 3; k++) d[k] = t1[k] * cx + t2[k] * cy - g[k] * .235f; if (shot(O, d, E) >= E) gone++; }
            o[0] = 1 - sum / j->rays; o[1] = gone / 10.f; o[2] = P[0]; o[3] = P[1]; o[4] = P[2]; o[5] = n[1]; o[6] = edge < 0 ? .5f : 1;
        }
    }
    return 0;
}
void bake(int nt, float *tri, int mt, const float *R, int W, int H, int rays, float D, float E, float *out) {
    T = tri; I = malloc(nt * sizeof(int)); C = malloc(nt * 3 * sizeof(float)); N = malloc((size_t) (2 * nt + 2) * sizeof(Node)); nn = 1;
    for (int i = 0; i < nt; i++) { I[i] = i; for (int k = 0; k < 3; k++) C[i * 3 + k] = (tri[i * 9 + k] + tri[i * 9 + 3 + k] + tri[i * 9 + 6 + k]) / 3; }
    build(0, 0, nt); enum { TH = 2 }; pthread_t th[TH]; Job j[TH]; for (int i = 0; i < TH; i++) { j[i] = (Job) {R, mt, W, H, rays, i, TH, D, E, out}; pthread_create(th + i, 0, run, j + i); } for (int i = 0; i < TH; i++) pthread_join(th[i], 0);
    free(I); free(C); free(N);
}
