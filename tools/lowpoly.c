// Fewer faces for the same shape, and the colour of the old surface for every new pixel.
// gcc -O3 -march=native -ffast-math -shared -fPIC -o lowpoly.so lowpoly.c -lm
#include <math.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
// ------------------------------------------------------------------ edges fold up, the cheapest first (quadric error of Garland and Heckbert)
typedef struct { double x[3]; double q[10]; int *f, n, cap; unsigned stamp; int dead; int *old, on, oc; } Vert;       // old: the places it stands for now
typedef struct { double c, p[3]; int a, b; unsigned sa, sb; } Edge;
static Edge *H; static int hn, hc;
static void push(Edge e) { if (hn == hc) H = realloc(H, sizeof(Edge) * (hc = hc ? hc * 2 : 4096)); int i = hn++; while (i && H[(i - 1) / 2].c > e.c) { H[i] = H[(i - 1) / 2]; i = (i - 1) / 2; } H[i] = e; }
static Edge pop(void) { Edge r = H[0], e = H[--hn]; int i = 0; for (;;) { int c = 2 * i + 1; if (c >= hn) break; if (c + 1 < hn && H[c + 1].c < H[c].c) c++; if (H[c].c >= e.c) break; H[i] = H[c]; i = c; } if (hn) H[i] = e; return r; }
static void add(double *q, const double *n, double d, double w) {        // plane n x + d = 0
    q[0] += w * n[0] * n[0]; q[1] += w * n[0] * n[1]; q[2] += w * n[0] * n[2]; q[3] += w * n[0] * d; q[4] += w * n[1] * n[1]; q[5] += w * n[1] * n[2]; q[6] += w * n[1] * d; q[7] += w * n[2] * n[2]; q[8] += w * n[2] * d; q[9] += w * d * d;
}
static double err(const double *q, const double *p) {
    double x = p[0], y = p[1], z = p[2];
    double e = q[0] * x * x + 2 * q[1] * x * y + 2 * q[2] * x * z + 2 * q[3] * x + q[4] * y * y + 2 * q[5] * y * z + 2 * q[6] * y + q[7] * z * z + 2 * q[8] * z + q[9]; return e > 0 ? e : 0;
}
static void cross(const double *a, const double *b, double *r) { r[0] = a[1] * b[2] - a[2] * b[1]; r[1] = a[2] * b[0] - a[0] * b[2]; r[2] = a[0] * b[1] - a[1] * b[0]; }
static double dot(const double *a, const double *b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
static void normal(const double *a, const double *b, const double *c, double *n) { double u[3], v[3]; for (int k = 0; k < 3; k++) u[k] = b[k] - a[k], v[k] = c[k] - a[k]; cross(u, v, n); }
static void hang(Vert *v, int f) { if (v->n == v->cap) v->f = realloc(v->f, sizeof(int) * (v->cap = v->cap ? v->cap * 2 : 8)); v->f[v->n++] = f; }
static Edge price(Vert *V, int a, int b) {
    Edge e; e.a = a; e.b = b; e.sa = V[a].stamp; e.sb = V[b].stamp; double q[10]; for (int k = 0; k < 10; k++) q[k] = V[a].q[k] + V[b].q[k];
    double *A = V[a].x, *B = V[b].x, m[3], l = 0; for (int k = 0; k < 3; k++) m[k] = (A[k] + B[k]) / 2, l += (A[k] - B[k]) * (A[k] - B[k]);
    double ea = err(q, A), eb = err(q, B), best = ea <= eb ? ea : eb; memcpy(e.p, ea <= eb ? A : B, 24);
    double small = best * .75 - 1e-12, em = err(q, m); if (em < small) { best = em; small = em * .9; memcpy(e.p, m, 24); }
    // where the planes meet
    double a00 = q[0], a01 = q[1], a02 = q[2], a11 = q[4], a12 = q[5], a22 = q[7], c00 = a11 * a22 - a12 * a12, c01 = a02 * a12 - a01 * a22, c02 = a01 * a12 - a02 * a11, det = a00 * c00 + a01 * c01 + a02 * c02, tr = a00 + a11 + a22;
    if (fabs(det) > 1e-7 * tr * tr * tr) {
        double c11 = a00 * a22 - a02 * a02, c12 = a01 * a02 - a00 * a12, c22 = a00 * a11 - a01 * a01, r[3] = {-q[3], -q[6], -q[8]}, o[3] = {(c00 * r[0] + c01 * r[1] + c02 * r[2]) / det, (c01 * r[0] + c11 * r[1] + c12 * r[2]) / det, (c02 * r[0] + c12 * r[1] + c22 * r[2]) / det};
        double far = 0; for (int k = 0; k < 3; k++) far += (o[k] - m[k]) * (o[k] - m[k]); if (far < 1.5 * l + 1e-6) { double eo = err(q, o); if (eo < small) { best = eo; memcpy(e.p, o, 24); } }
    }
    e.c = best + 1e-9 * l; return e;
}
static double off2(const double *a, const double *b, const double *c, const double *p) {      // how far a place lies from a triangle, squared
    double ab[3], ac[3], ap[3], bp[3], cp[3]; for (int k = 0; k < 3; k++) ab[k] = b[k] - a[k], ac[k] = c[k] - a[k], ap[k] = p[k] - a[k], bp[k] = p[k] - b[k], cp[k] = p[k] - c[k];
    double d1 = dot(ab, ap), d2 = dot(ac, ap), d3 = dot(ab, bp), d4 = dot(ac, bp), d5 = dot(ab, cp), d6 = dot(ac, cp), v = 0, u = 0, vc = d1 * d4 - d3 * d2, vb = d5 * d2 - d1 * d6, va = d3 * d6 - d5 * d4;
    if (d1 <= 0 && d2 <= 0) ; else if (d3 >= 0 && d4 <= d3) v = 1; else if (vc <= 0 && d1 >= 0 && d3 <= 0) v = d1 / (d1 - d3 + 1e-300); else if (d6 >= 0 && d5 <= d6) u = 1; else if (vb <= 0 && d2 >= 0 && d6 <= 0) u = d2 / (d2 - d6 + 1e-300);
    else if (va <= 0 && d4 - d3 >= 0 && d5 - d6 >= 0) { u = (d4 - d3) / (d4 - d3 + d5 - d6 + 1e-300); v = 1 - u; } else { double n = 1 / (va + vb + vc + 1e-300); v = vb * n; u = vc * n; }
    double r = 0; for (int k = 0; k < 3; k++) { double e = a[k] + ab[k] * v + ac[k] * u - p[k]; r += e * e; } return r;
}
static void stands(Vert *v, int i) { if (v->on == v->oc) v->old = realloc(v->old, sizeof(int) * (v->oc = v->oc ? v->oc * 2 : 4)); v->old[v->on++] = i; }
/* V: nv places, F: nf triangles, all looking outwards; both are changed. cost: how much of (square metres times metres squared) a fold may spoil; most: how far from the new surface each old corner may be left lying.
   Returns how many triangles are left; the dead ones are gone from F */
int fold(double *Vx, int nv, int *F, int nf, double cost, const double *most, double rim, double turn, int *from) {
    Vert *V = calloc(nv, sizeof(Vert)); char *alive = malloc(nf); hn = 0; int left = 0;
    double *X0 = malloc(sizeof(double) * 3 * (nv + 1)); memcpy(X0, Vx, sizeof(double) * 3 * nv);
    for (int i = 0; i < nv; i++) memcpy(V[i].x, Vx + i * 3, 24), stands(V + i, i);
    for (int f = 0; f < nf; f++) {
        int *v = F + f * 3; alive[f] = v[0] != v[1] && v[1] != v[2] && v[0] != v[2]; if (!alive[f]) continue; left++;
        double n[3]; normal(V[v[0]].x, V[v[1]].x, V[v[2]].x, n); double l = sqrt(dot(n, n)); for (int k = 0; k < 3; k++) hang(V + v[k], f); if (l < 1e-14) continue;
        for (int k = 0; k < 3; k++) n[k] /= l; double d = -dot(n, V[v[0]].x); for (int k = 0; k < 3; k++) add(V[v[k]].q, n, d, l / 6);
    }
    // rims: an edge with one face, or with more than two, holds its line
    for (int f = 0; f < nf; f++) if (alive[f]) for (int k = 0; k < 3; k++) {
        int a = F[f * 3 + k], b = F[f * 3 + (k + 1) % 3], c = 0; for (int i = 0; i < V[a].n; i++) { int *w = F + V[a].f[i] * 3; c += w[0] == b || w[1] == b || w[2] == b; }
        if (c == 2) continue; int *v = F + f * 3; double n[3], e[3], r[3]; normal(V[v[0]].x, V[v[1]].x, V[v[2]].x, n); for (int j = 0; j < 3; j++) e[j] = V[b].x[j] - V[a].x[j]; cross(e, n, r); double l = sqrt(dot(r, r)), L = dot(e, e); if (l < 1e-14) continue;
        for (int j = 0; j < 3; j++) r[j] /= l; double d = -dot(r, V[a].x); add(V[a].q, r, d, rim * L); add(V[b].q, r, d, rim * L);
    }
    for (int f = 0; f < nf; f++) if (alive[f]) for (int k = 0; k < 3; k++) { int a = F[f * 3 + k], b = F[f * 3 + (k + 1) % 3]; if (a < b) push(price(V, a, b)); else { int two = 0; for (int i = 0; i < V[a].n; i++) { int *w = F + V[a].f[i] * 3; for (int j = 0; j < 3; j++) two += w[j] == b && w[(j + 1) % 3] == a; } if (!two) push(price(V, b, a)); } }
    int *na = malloc(sizeof(int) * 4096 * 2), ca = 4096;
    while (hn) {
        Edge e = pop(); if (e.c > cost) break; int a = e.a, b = e.b; if (V[a].dead || V[b].dead || V[a].stamp != e.sa || V[b].stamp != e.sb) continue;
        // the two ends may have no neighbours in common but those of the faces that go
        int shared = 0, ok = 1, n0 = 0; for (int i = 0; i < V[a].n; i++) { int *w = F + V[a].f[i] * 3; int has = w[0] == b || w[1] == b || w[2] == b; shared += has; for (int j = 0; j < 3; j++) if (w[j] != a && w[j] != b) { int seen = 0; for (int q = 0; q < n0; q++) seen |= na[q] == w[j]; if (!seen) { if (n0 == ca) na = realloc(na, sizeof(int) * (ca *= 2)); na[n0++] = w[j]; } } }
        if (!shared) continue; int common = 0; for (int q = 0; q < n0; q++) { int c = na[q], hit = 0; for (int i = 0; i < V[b].n && !hit; i++) { int *w = F + V[b].f[i] * 3; hit = w[0] == c || w[1] == c || w[2] == c; } common += hit; }
        if (common > shared) continue; if (left - shared < 4 && shared == 2 && V[a].n + V[b].n < 8) { }
        for (int s = 0; s < 2 && ok; s++) { Vert *v = V + (s ? b : a); int me = s ? b : a, he = s ? a : b;
            for (int i = 0; i < v->n && ok; i++) { int *w = F + v->f[i] * 3; if (w[0] == he || w[1] == he || w[2] == he) continue; double n0_[3], n1[3]; normal(V[w[0]].x, V[w[1]].x, V[w[2]].x, n0_); normal(w[0] == me ? e.p : V[w[0]].x, w[1] == me ? e.p : V[w[1]].x, w[2] == me ? e.p : V[w[2]].x, n1);
                double l0 = sqrt(dot(n0_, n0_)), l1 = sqrt(dot(n1, n1)); if (l0 < 1e-12) continue; if (l1 < 1e-9 || dot(n0_, n1) < turn * l0 * l1) ok = 0; } }
        for (int o = 0; o < 2 && ok; o++) for (int i = 0; i < V[o ? b : a].on && ok; i++) { int id = V[o ? b : a].old[i], near = 0; const double *q = X0 + id * 3, lim = most[id] * most[id];
            for (int z = 0; z < 2 && !near; z++) { int me = z ? b : a, he = z ? a : b; for (int j = 0; j < V[me].n && !near; j++) { int *w = F + V[me].f[j] * 3; if (w[0] == he || w[1] == he || w[2] == he) continue; near = off2(w[0] == me ? e.p : V[w[0]].x, w[1] == me ? e.p : V[w[1]].x, w[2] == me ? e.p : V[w[2]].x, q) <= lim; } } ok = near; }
        if (!ok) continue;
        for (int i = 0; i < V[a].n; i++) { int f = V[a].f[i], *w = F + f * 3; if (w[0] == b || w[1] == b || w[2] == b) { alive[f] = 0; left--; } }
        for (int i = 0; i < V[b].n; i++) { int f = V[b].f[i], *w = F + f * 3; if (!alive[f]) continue; for (int j = 0; j < 3; j++) if (w[j] == b) w[j] = a; hang(V + a, f); }
        for (int k = 0; k < 10; k++) V[a].q[k] += V[b].q[k]; memcpy(V[a].x, e.p, 24); for (int i = 0; i < V[b].on; i++) stands(V + a, V[b].old[i]); V[b].on = 0; V[b].dead = 1; V[a].stamp++;
        int m = 0; for (int i = 0; i < V[a].n; i++) if (alive[V[a].f[i]]) V[a].f[m++] = V[a].f[i]; V[a].n = m;
        n0 = 0; for (int i = 0; i < V[a].n; i++) { int *w = F + V[a].f[i] * 3; for (int j = 0; j < 3; j++) if (w[j] != a) { int seen = 0; for (int q = 0; q < n0; q++) seen |= na[q] == w[j]; if (!seen) { if (n0 == ca) na = realloc(na, sizeof(int) * (ca *= 2)); na[n0++] = w[j]; } } }
        for (int q = 0; q < n0; q++) { Vert *v = V + na[q]; int k = 0; for (int i = 0; i < v->n; i++) if (alive[v->f[i]]) v->f[k++] = v->f[i]; v->n = k; push(price(V, a, na[q])); }
    }
    int o = 0; for (int f = 0; f < nf; f++) if (alive[f]) { memmove(F + o * 3, F + f * 3, 12); from[o++] = f; }
    for (int i = 0; i < nv; i++) { memcpy(Vx + i * 3, V[i].x, 24); free(V[i].f); free(V[i].old); } free(X0); free(V); free(alive); free(na); return o;
}
// ------------------------------------------------------------------ pieces of the new sheet: faces that hang together and look the same way, laid flat along that way
/* ax: 0..5 the way each triangle looks (x- x+ y- y+ z- z+); s: size of a pixel. No two layers in one piece. out: number of the piece */
typedef struct { uint64_t k; int f; } Key;
static int bykey(const void *a, const void *b) { uint64_t x = ((Key *) a)->k, y = ((Key *) b)->k; return x < y ? -1 : x > y; }
int charts(const double *V, const int *F, int nf, const int *ax, double s, int most, int *out) {
    Key *E = malloc(sizeof(Key) * 3 * nf); for (int f = 0; f < nf; f++) for (int k = 0; k < 3; k++) { uint64_t a = F[f * 3 + k], b = F[f * 3 + (k + 1) % 3]; E[f * 3 + k].k = a < b ? a << 32 | b : b << 32 | a; E[f * 3 + k].f = f * 3 + k; }
    qsort(E, 3 * nf, sizeof(Key), bykey); int *next = malloc(sizeof(int) * 3 * nf); for (int i = 0; i < 3 * nf;) { int j = i; while (j < 3 * nf && E[j].k == E[i].k) j++; for (int k = i; k < j; k++) next[E[k].f] = E[k + 1 < j ? k + 1 : i].f; i = j; }
    for (int f = 0; f < nf; f++) out[f] = -1; int c = 0, *st = malloc(sizeof(int) * (3 * nf + 1)); int W = 0, Hh = 0; float *Z = 0; size_t cap = 0;
    double *lo = malloc(sizeof(double) * 4 * nf); for (int f = 0; f < nf; f++) { int a = ax[f] / 2, u = a == 0 ? 2 : 0, v = a == 1 ? 2 : 1; double *b = lo + f * 4; b[0] = b[1] = 1e30; b[2] = b[3] = -1e30; for (int k = 0; k < 3; k++) { const double *p = V + F[f * 3 + k] * 3; b[0] = fmin(b[0], p[u]); b[1] = fmin(b[1], p[v]); b[2] = fmax(b[2], p[u]); b[3] = fmax(b[3], p[v]); } }
    for (int seed = 0; seed < nf; seed++) {
        if (out[seed] >= 0) continue; int a = ax[seed] / 2, u = a == 0 ? 2 : 0, v = a == 1 ? 2 : 1;
        // everything that could belong to it, for the size of the map
        double L[4] = {lo[seed * 4], lo[seed * 4 + 1], lo[seed * 4 + 2], lo[seed * 4 + 3]}; int n = 0; st[n++] = seed; out[seed] = -2; for (int i = 0; i < n; i++) { int f = st[i]; for (int k = 0; k < 2; k++) L[k] = fmin(L[k], lo[f * 4 + k]), L[k + 2] = fmax(L[k + 2], lo[f * 4 + k + 2]); for (int k = 0; k < 3; k++) for (int g = next[f * 3 + k]; g != f * 3 + k; g = next[g]) { int h = g / 3; if (out[h] == -1 && ax[h] == ax[seed]) { out[h] = -2; st[n++] = h; } } }
        for (int i = 0; i < n; i++) out[st[i]] = -1; double u0 = floor(L[0] / s), v0 = floor(L[1] / s); W = (int) (ceil(L[2] / s) - u0) + 1; Hh = (int) (ceil(L[3] / s) - v0) + 1; size_t need = (size_t) W * Hh; if (need > cap) Z = realloc(Z, sizeof(float) * (cap = need)); for (size_t i = 0; i < need; i++) Z[i] = NAN;
        int m0 = 1 << 30, m1 = -1, w0 = 1 << 30, w1 = -1; n = 0; st[n++] = seed; out[seed] = c;
        for (int i = 0; i < n; i++) {
            int f = st[i]; const double *A = V + F[f * 3] * 3, *B = V + F[f * 3 + 1] * 3, *C = V + F[f * 3 + 2] * 3; double x0 = A[u] / s - u0, y0 = A[v] / s - v0, x1 = B[u] / s - u0, y1 = B[v] / s - v0, x2 = C[u] / s - u0, y2 = C[v] / s - v0, d = (x1 - x0) * (y2 - y0) - (y1 - y0) * (x2 - x0); int bad = 0;
            int i0 = (int) floor(fmin(x0, fmin(x1, x2))), i1 = (int) ceil(fmax(x0, fmax(x1, x2))), j0 = (int) floor(fmin(y0, fmin(y1, y2))), j1 = (int) ceil(fmax(y0, fmax(y1, y2)));
            if (i > 0 && (fmax(i1, m1) - fmin(i0, m0) > most || fmax(j1, w1) - fmin(j0, w0) > most)) { out[f] = -1; continue; }
            if (fabs(d) > 1e-9) for (int pass = 0; pass < 2 && !bad; pass++) for (int y = j0; y < j1 && !bad; y++) for (int x = i0; x < i1; x++) {
                double p = ((x + .5 - x0) * (y2 - y0) - (y + .5 - y0) * (x2 - x0)) / d, q = ((x1 - x0) * (y + .5 - y0) - (y1 - y0) * (x + .5 - x0)) / d; if (p < 0 || q < 0 || p + q > 1) continue; float z = (float) (A[a] + (B[a] - A[a]) * p + (C[a] - A[a]) * q), *t = Z + (size_t) y * W + x;
                if (!pass) { if (!isnan(*t) && fabsf(*t - z) > .03f && i > 0) { bad = 1; break; } } else *t = z;
            }
            if (bad) { out[f] = -1; st[i] = -1; continue; }
            if (i0 < m0) m0 = i0; if (i1 > m1) m1 = i1; if (j0 < w0) w0 = j0; if (j1 > w1) w1 = j1;
            for (int k = 0; k < 3; k++) for (int g = next[f * 3 + k]; g != f * 3 + k; g = next[g]) { int h = g / 3; if (out[h] == -1 && ax[h] == ax[seed]) { int twice = 0; for (int q = 0; q < n && n < 0; q++) twice |= st[q] == h; if (!twice) { out[h] = c; st[n++] = h; } } }
        }
        c++;
    }
    free(E); free(next); free(st); free(Z); free(lo); return c;
}
/* two triangles make a quad where they share an edge and all of `same`; the edge becomes its diagonal. q: four corners a face; a lone one gets its last corner twice. Returns the number of quads, of: one of the triangles it came from */
int pairs(const int *F, int nf, const int *same, int *q, int *of) {
    Key *E = malloc(sizeof(Key) * 3 * nf); for (int f = 0; f < nf; f++) for (int k = 0; k < 3; k++) { uint64_t a = F[f * 3 + k], b = F[f * 3 + (k + 1) % 3]; E[f * 3 + k].k = a < b ? a << 32 | b : b << 32 | a; E[f * 3 + k].f = f * 3 + k; }
    qsort(E, 3 * nf, sizeof(Key), bykey); int *mate = malloc(sizeof(int) * 3 * nf); for (int i = 0; i < 3 * nf; i++) mate[i] = -1;
    for (int i = 0; i + 1 < 3 * nf; i++) if (E[i].k == E[i + 1].k && (i + 2 >= 3 * nf || E[i + 2].k != E[i].k) && (!i || E[i - 1].k != E[i].k)) { int a = E[i].f, b = E[i + 1].f; if (same[a / 3] == same[b / 3] && a / 3 != b / 3 && F[a] != F[b]) mate[a] = b, mate[b] = a; }
    int *deg = calloc(nf, 4), *st = malloc(sizeof(int) * (nf * 4 + 4)), o = 0; char *done = calloc(nf, 1); for (int i = 0; i < 3 * nf; i++) deg[i / 3] += mate[i] >= 0;
    for (int want = 1; want <= 3; want++) for (int s = 0; s < nf; s++) { int n = 0; if (!done[s] && deg[s] && deg[s] <= want) st[n++] = s;           // whoever has only one neighbour left chooses first
        while (n) { int f = st[--n]; if (done[f] || !deg[f]) continue; int best = -1, bd = 9; for (int k = 0; k < 3; k++) { int m = mate[f * 3 + k]; if (m < 0 || done[m / 3]) continue; if (deg[m / 3] < bd) bd = deg[m / 3], best = k; } if (best < 0) { deg[f] = 0; continue; }
            int m = mate[f * 3 + best], g = m / 3; done[f] = done[g] = 1; int a = F[f * 3 + best], b = F[f * 3 + (best + 1) % 3], c = F[f * 3 + (best + 2) % 3], d = F[g * 3 + (m % 3 + 2) % 3]; q[o * 4] = b; q[o * 4 + 1] = c; q[o * 4 + 2] = a; q[o * 4 + 3] = d; of[o++] = f;
            for (int z = 0; z < 2; z++) { int h = z ? g : f; for (int k = 0; k < 3; k++) { int w = mate[h * 3 + k]; if (w < 0 || done[w / 3]) continue; if (--deg[w / 3] == 1) st[n++] = w / 3; } } } }
    for (int f = 0; f < nf; f++) if (!done[f]) { for (int k = 0; k < 3; k++) q[o * 4 + k] = F[f * 3 + k]; q[o * 4 + 3] = F[f * 3 + 2]; of[o++] = f; }
    free(E); free(mate); free(deg); free(st); free(done); return o;
}
// ------------------------------------------------------------------ the old surface
typedef struct { float lo[3], hi[3]; int a, n; } Node;
static float *T, *C; static int *I, nn; static Node *N;
static void build(int me, int a, int n) {
    Node *b = N + me; float cl[3] = {1e30f, 1e30f, 1e30f}, ch[3] = {-1e30f, -1e30f, -1e30f}; for (int k = 0; k < 3; k++) b->lo[k] = 1e30f, b->hi[k] = -1e30f;
    for (int i = a; i < a + n; i++) for (int k = 0; k < 3; k++) { float *t = T + I[i] * 9, c = C[I[i] * 3 + k]; for (int v = 0; v < 3; v++) { if (t[v * 3 + k] < b->lo[k]) b->lo[k] = t[v * 3 + k]; if (t[v * 3 + k] > b->hi[k]) b->hi[k] = t[v * 3 + k]; } if (c < cl[k]) cl[k] = c; if (c > ch[k]) ch[k] = c; }
    b->a = a; b->n = n; if (n <= 4) return; int x = 0; for (int k = 1; k < 3; k++) if (ch[k] - cl[k] > ch[x] - cl[x]) x = k; if (ch[x] - cl[x] < 1e-9f) return;
    float m = (cl[x] + ch[x]) / 2; int i = a, j = a + n - 1; while (i <= j) if (C[I[i] * 3 + x] < m) i++; else { int t = I[i]; I[i] = I[j]; I[j--] = t; } int l = i - a; if (!l || l == n) return;
    int c = nn; nn += 2; b->a = c; b->n = 0; build(c, a, l); build(c + 1, a + l, n - l);
}
static float near2(const Node *b, const float *p) { float d = 0; for (int k = 0; k < 3; k++) { float e = p[k] < b->lo[k] ? b->lo[k] - p[k] : p[k] > b->hi[k] ? p[k] - b->hi[k] : 0; d += e * e; } return d; }
static float on(const float *t, const float *p, float *w) {              // nearest place of a triangle
    const float *a = t, *b = t + 3, *c = t + 6; float ab[3], ac[3], ap[3]; for (int k = 0; k < 3; k++) ab[k] = b[k] - a[k], ac[k] = c[k] - a[k], ap[k] = p[k] - a[k];
#define D(x, y) (x[0] * y[0] + x[1] * y[1] + x[2] * y[2])
    float d1 = D(ab, ap), d2 = D(ac, ap); float v = 0, u = 0; if (d1 <= 0 && d2 <= 0) goto e;
    { float bp[3]; for (int k = 0; k < 3; k++) bp[k] = p[k] - b[k]; float d3 = D(ab, bp), d4 = D(ac, bp); if (d3 >= 0 && d4 <= d3) { v = 1; goto e; } float vc = d1 * d4 - d3 * d2; if (vc <= 0 && d1 >= 0 && d3 <= 0) { v = d1 / (d1 - d3 + 1e-30f); goto e; }
        float cp[3]; for (int k = 0; k < 3; k++) cp[k] = p[k] - c[k]; float d5 = D(ab, cp), d6 = D(ac, cp); if (d6 >= 0 && d5 <= d6) { u = 1; goto e; } float vb = d5 * d2 - d1 * d6; if (vb <= 0 && d2 >= 0 && d6 <= 0) { u = d2 / (d2 - d6 + 1e-30f); goto e; }
        float va = d3 * d6 - d5 * d4; if (va <= 0 && d4 - d3 >= 0 && d5 - d6 >= 0) { u = (d4 - d3) / (d4 - d3 + d5 - d6 + 1e-30f); v = 1 - u; goto e; } float dn = 1 / (va + vb + vc + 1e-30f); v = vb * dn; u = vc * dn; }
    e: w[0] = 1 - v - u; w[1] = v; w[2] = u; float r = 0; for (int k = 0; k < 3; k++) { float e = a[k] + ab[k] * v + ac[k] * u - p[k]; r += e * e; } return r;
}
/* occ: triangles x y z, G: the way each looks (unit), uv: 2 a corner. P, D: places and the way the new surface looks there. over: how far above it something flat may lie that is painted on now.
   uvo: where on the old sheet */
void colours(const float *occ, const float *G, const float *uv, int nt, const float *P, const float *Dn, int np, float over, float *uvo, int *who) {
    T = (float *) occ; C = malloc(nt * 12 + 12); I = malloc(nt * 4 + 4); N = malloc((nt * 2 + 2) * sizeof(Node)); nn = 1;
    for (int t = 0; t < nt; t++) { I[t] = t; for (int k = 0; k < 3; k++) C[t * 3 + k] = (T[t * 9 + k] + T[t * 9 + 3 + k] + T[t * 9 + 6 + k]) / 3; } build(0, 0, nt);
    for (int i = 0; i < np; i++) {
        const float *p = P + i * 3, *d = Dn + i * 3; float best = 1e30f, w[3] = {1, 0, 0}, bw[3] = {1, 0, 0}; int bt = -1, st[128], n;
        // from above: the first thing that looks the same way
        float O[3], dir[3], inv[3]; for (int k = 0; k < 3; k++) O[k] = p[k] + d[k] * over, dir[k] = -d[k], inv[k] = 1 / (fabsf(dir[k]) < 1e-9f ? 1e-9f : dir[k]); float tm = over * 2; n = 0; st[n++] = 0;
        while (n) { Node *b = N + st[--n]; float a0 = 0, a1 = tm; for (int k = 0; k < 3; k++) { float x = (b->lo[k] - 1e-5f - O[k]) * inv[k], y = (b->hi[k] + 1e-5f - O[k]) * inv[k]; if (x > y) { float z = x; x = y; y = z; } if (x > a0) a0 = x; if (y < a1) a1 = y; } if (a0 > a1) continue;
            if (!b->n) { st[n++] = b->a; st[n++] = b->a + 1; continue; }
            for (int j = b->a; j < b->a + b->n; j++) { int t = I[j]; const float *g = G + t * 3; if (D(g, d) < .35f) continue; const float *q = T + t * 9; float e1[3], e2[3], h[3], s[3], c[3]; for (int k = 0; k < 3; k++) e1[k] = q[3 + k] - q[k], e2[k] = q[6 + k] - q[k], s[k] = O[k] - q[k];
                h[0] = dir[1] * e2[2] - dir[2] * e2[1]; h[1] = dir[2] * e2[0] - dir[0] * e2[2]; h[2] = dir[0] * e2[1] - dir[1] * e2[0]; float a = D(e1, h); if (fabsf(a) < 1e-14f) continue; a = 1 / a; float v = D(s, h) * a; if (v < -1e-4f || v > 1.0001f) continue;
                c[0] = s[1] * e1[2] - s[2] * e1[1]; c[1] = s[2] * e1[0] - s[0] * e1[2]; c[2] = s[0] * e1[1] - s[1] * e1[0]; float u = D(dir, c) * a; if (u < -1e-4f || v + u > 1.0001f) continue; float z = D(e2, c) * a; if (z < 0 || z >= tm) continue; tm = z; bt = t; bw[0] = 1 - v - u; bw[1] = v; bw[2] = u; } }
        // or whatever is nearest
        for (int pass = 0; pass < 2 && bt < 0; pass++) { best = 1e30f; n = 0; st[n++] = 0; while (n) { Node *b = N + st[--n]; if (near2(b, p) >= best) continue; if (!b->n) { int l = b->a, r = l + 1; if (near2(N + l, p) < near2(N + r, p)) { int z = l; l = r; r = z; } st[n++] = l; st[n++] = r; continue; }
            for (int j = b->a; j < b->a + b->n; j++) { int t = I[j]; if (!pass && D((G + t * 3), d) < .2f) continue; float e = on(T + t * 9, p, w); if (e < best) best = e, bt = t, memcpy(bw, w, 12); } } if (!pass && best > .09f) bt = -1; }
        const float *q = uv + (bt < 0 ? 0 : bt) * 6; who[i] = bt; for (int k = 0; k < 2; k++) uvo[i * 2 + k] = q[k] * bw[0] + q[2 + k] * bw[1] + q[4 + k] * bw[2];
    }
    free(C); free(I); free(N);
}
/* the places in the world of all the little points of all the tiles. tile: u0 v0 w h of every piece, off: where its points begin; s: size of a pixel, S: points along a pixel.
   flag: 2 on a face, 1 beside one (the nearest place of it), 0 nothing near */
void points(const double *V, const int *F, const int *chart, const int *ax, int nf, const int *tile, const int64_t *off, double s, int S, float *pos, int *tri, uint8_t *flag, float *dist) {
    for (int f = 0; f < nf; f++) {
        int a = ax[f] / 2, u = a == 0 ? 2 : 0, v = a == 1 ? 2 : 1; const int *t = tile + chart[f] * 4; int W = t[2] * S, Hh = t[3] * S; float *P0 = pos + off[chart[f]] * 3, *D0 = dist + off[chart[f]]; uint8_t *f0 = flag + off[chart[f]]; int *t0 = tri + off[chart[f]];
        const double *c[3]; double x[3], y[3]; for (int k = 0; k < 3; k++) c[k] = V + F[f * 3 + k] * 3, x[k] = (c[k][u] / s - t[0]) * S - .5, y[k] = (c[k][v] / s - t[1]) * S - .5;
        double d = (x[1] - x[0]) * (y[2] - y[0]) - (y[1] - y[0]) * (x[2] - x[0]); int m = S; int i0 = (int) floor(fmin(x[0], fmin(x[1], x[2]))) - m, i1 = (int) ceil(fmax(x[0], fmax(x[1], x[2]))) + m, j0 = (int) floor(fmin(y[0], fmin(y[1], y[2]))) - m, j1 = (int) ceil(fmax(y[0], fmax(y[1], y[2]))) + m;
        if (i0 < 0) i0 = 0; if (j0 < 0) j0 = 0; if (i1 >= W) i1 = W - 1; if (j1 >= Hh) j1 = Hh - 1;
        for (int j = j0; j <= j1; j++) for (int i = i0; i <= i1; i++) {
            size_t o = (size_t) j * W + i; if (f0[o] == 2) continue; double w[3]; int in = 0;
            if (fabs(d) > 1e-9) { w[1] = ((i - x[0]) * (y[2] - y[0]) - (j - y[0]) * (x[2] - x[0])) / d; w[2] = ((x[1] - x[0]) * (j - y[0]) - (y[1] - y[0]) * (i - x[0])) / d; w[0] = 1 - w[1] - w[2]; in = w[0] >= -1e-6 && w[1] >= -1e-6 && w[2] >= -1e-6; }
            double far = 0; if (!in) { far = 1e30; for (int k = 0; k < 3; k++) { int q = (k + 1) % 3; double ex = x[q] - x[k], ey = y[q] - y[k], l = ex * ex + ey * ey, z = l > 1e-12 ? ((i - x[k]) * ex + (j - y[k]) * ey) / l : 0; z = z < 0 ? 0 : z > 1 ? 1 : z; double rx = x[k] + ex * z - i, ry = y[k] + ey * z - j, r = rx * rx + ry * ry; if (r < far) { far = r; w[k] = 1 - z; w[q] = z; w[(k + 2) % 3] = 0; } } if (far > m * m || f0[o] == 1 && D0[o] <= far) continue; }
            f0[o] = in ? 2 : 1; D0[o] = (float) far; t0[o] = f; for (int k = 0; k < 3; k++) P0[o * 3 + k] = (float) (c[0][k] * w[0] + c[1][k] * w[1] + c[2][k] * w[2]);
        }
    }
}
/* how thick the thing is under every place: along -n to the other side; 9 where there is none */
void thick(const float *occ, int nt, const float *P, const float *n_, int np, float *out) {
    T = (float *) occ; C = malloc(nt * 12 + 12); I = malloc(nt * 4 + 4); N = malloc((nt * 2 + 2) * sizeof(Node)); nn = 1;
    for (int t = 0; t < nt; t++) { I[t] = t; for (int k = 0; k < 3; k++) C[t * 3 + k] = (T[t * 9 + k] + T[t * 9 + 3 + k] + T[t * 9 + 6 + k]) / 3; } build(0, 0, nt);
    for (int i = 0; i < np; i++) { float O[3], dir[3], inv[3], tm = 9; for (int k = 0; k < 3; k++) dir[k] = -n_[i * 3 + k] + (k == 1 ? .0131f : .0077f), O[k] = P[i * 3 + k] + dir[k] * .0004f, inv[k] = 1 / (fabsf(dir[k]) < 1e-9f ? 1e-9f : dir[k]);
        int st[128], m = 0; st[m++] = 0;
        while (m) { Node *e = N + st[--m]; float a0 = 0, a1 = tm; for (int k = 0; k < 3; k++) { float p = (e->lo[k] - 1e-5f - O[k]) * inv[k], s = (e->hi[k] + 1e-5f - O[k]) * inv[k]; if (p > s) { float zz = p; p = s; s = zz; } if (p > a0) a0 = p; if (s < a1) a1 = s; } if (a0 > a1) continue; if (!e->n) { st[m++] = e->a; st[m++] = e->a + 1; continue; }
            for (int j = e->a; j < e->a + e->n; j++) { const float *t = T + I[j] * 9; float e1[3], e2[3], h[3], s[3], cc[3]; for (int k = 0; k < 3; k++) e1[k] = t[3 + k] - t[k], e2[k] = t[6 + k] - t[k], s[k] = O[k] - t[k]; h[0] = dir[1] * e2[2] - dir[2] * e2[1]; h[1] = dir[2] * e2[0] - dir[0] * e2[2]; h[2] = dir[0] * e2[1] - dir[1] * e2[0]; float aa = D(e1, h); if (fabsf(aa) < 1e-14f) continue; aa = 1 / aa; float v = D(s, h) * aa; if (v < 0 || v > 1) continue;
                cc[0] = s[1] * e1[2] - s[2] * e1[1]; cc[1] = s[2] * e1[0] - s[0] * e1[2]; cc[2] = s[0] * e1[1] - s[1] * e1[0]; float u = D(dir, cc) * aa; if (u < 0 || v + u > 1) continue; float z = D(e2, cc) * aa; if (z > 3e-4f && z < tm) tm = z; } }
        out[i] = tm; }
    free(C); free(I); free(N);
}
/* which quads nobody sees from the side they look to: everything in front of them is shut. a place every `step` metres, `rays` rays from each; n: the way they look */
void buried(const float *occ, int nt, const float *q, const float *n_, int nq, int rays, float step, uint8_t *out) {
    T = (float *) occ; C = malloc(nt * 12 + 12); I = malloc(nt * 4 + 4); N = malloc((nt * 2 + 2) * sizeof(Node)); nn = 1;
    for (int t = 0; t < nt; t++) { I[t] = t; for (int k = 0; k < 3; k++) C[t * 3 + k] = (T[t * 9 + k] + T[t * 9 + 3 + k] + T[t * 9 + 6 + k]) / 3; } build(0, 0, nt);
    for (int i = 0; i < nq; i++) {
        const float *a = q + i * 12, *b = a + 3, *c = a + 6, *d = a + 9; float g[3] = {n_[i * 3], n_[i * 3 + 1], n_[i * 3 + 2]}, t1[3], t2[3], L; out[i] = 1; if (fabsf(g[0]) < .8f) { t1[0] = 0; t1[1] = g[2]; t1[2] = -g[1]; } else { t1[0] = -g[2]; t1[1] = 0; t1[2] = g[0]; }
        L = 1 / sqrtf(D(t1, t1) + 1e-20f); for (int k = 0; k < 3; k++) t1[k] *= L; t2[0] = g[1] * t1[2] - g[2] * t1[1]; t2[1] = g[2] * t1[0] - g[0] * t1[2]; t2[2] = g[0] * t1[1] - g[1] * t1[0];
        float l1 = 0, l2 = 0; for (int k = 0; k < 3; k++) { float x = b[k] - a[k], y = d[k] - a[k], z = c[k] - b[k], w = c[k] - d[k]; l1 += fmaxf(x * x, w * w); l2 += fmaxf(y * y, z * z); } int nx = (int) ceilf(sqrtf(l1) / step), ny = (int) ceilf(sqrtf(l2) / step); nx = nx < 2 ? 2 : nx > 24 ? 24 : nx; ny = ny < 2 ? 2 : ny > 24 ? 24 : ny;
        for (int sx = 0; sx < nx && out[i]; sx++) for (int sy = 0; sy < ny && out[i]; sy++) { float x = nx < 3 ? .12f + .76f * sx / (nx - 1) : .04f + .92f * sx / (nx - 1), y = ny < 3 ? .12f + .76f * sy / (ny - 1) : .04f + .92f * sy / (ny - 1), O[3]; for (int k = 0; k < 3; k++) O[k] = (a[k] * (1 - x) + b[k] * x) * (1 - y) + (d[k] * (1 - x) + c[k] * x) * y + g[k] * .0015f; float ph = (sx * 7 + sy * 13 + i) * .37f;
            for (int r = 0; r < rays && out[i]; r++) { float z = (r + .5f) / rays * .97f + .02f, f = 6.2831853f * (r * .61803399f + ph), w = sqrtf(1 - z * z), cx = cosf(f) * w, cy = sinf(f) * w, dir[3], inv[3]; for (int k = 0; k < 3; k++) dir[k] = t1[k] * cx + t2[k] * cy + g[k] * z, inv[k] = 1 / (fabsf(dir[k]) < 1e-9f ? 1e-9f : dir[k]);
                int st[128], m = 0, hit = 0; st[m++] = 0;
                while (m && !hit) { Node *e = N + st[--m]; float a0 = 0, a1 = 1e30f; for (int k = 0; k < 3; k++) { float p = (e->lo[k] - 1e-5f - O[k]) * inv[k], s = (e->hi[k] + 1e-5f - O[k]) * inv[k]; if (p > s) { float zz = p; p = s; s = zz; } if (p > a0) a0 = p; if (s < a1) a1 = s; } if (a0 > a1) continue; if (!e->n) { st[m++] = e->a; st[m++] = e->a + 1; continue; }
                    for (int j = e->a; j < e->a + e->n && !hit; j++) { const float *t = T + I[j] * 9; float e1[3], e2[3], h[3], s[3], cc[3]; for (int k = 0; k < 3; k++) e1[k] = t[3 + k] - t[k], e2[k] = t[6 + k] - t[k], s[k] = O[k] - t[k]; h[0] = dir[1] * e2[2] - dir[2] * e2[1]; h[1] = dir[2] * e2[0] - dir[0] * e2[2]; h[2] = dir[0] * e2[1] - dir[1] * e2[0]; float aa = D(e1, h); if (fabsf(aa) < 1e-14f) continue; aa = 1 / aa; float v = D(s, h) * aa; if (v < 0 || v > 1) continue;
                        cc[0] = s[1] * e1[2] - s[2] * e1[1]; cc[1] = s[2] * e1[0] - s[0] * e1[2]; cc[2] = s[0] * e1[1] - s[1] * e1[0]; float u = D(dir, cc) * aa; if (u < 0 || v + u > 1) continue; hit = D(e2, cc) * aa > 1e-4f; } }
                if (!hit) out[i] = 0; } } }
    free(C); free(I); free(N);
}
