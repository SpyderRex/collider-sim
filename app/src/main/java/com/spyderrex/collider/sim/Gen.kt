package com.spyderrex.collider.sim

import java.util.Random
import kotlin.math.*

/** How often things happen. Cross sections in picobarns, rounded from CMS, ATLAS and theory papers; between the listed energies they are filled in smoothly. */
object Rates {
    private val S = doubleArrayOf(.9, 2.76, 7.0, 8.0, 13.0, 13.6)
    val any = doubleArrayOf(5.2e10, 6.2e10, 7.1e10, 7.3e10, 7.9e10, 8.0e10); val bottom = doubleArrayOf(2.5e7, 1.0e8, 2.9e8, 3.3e8, 5.2e8, 5.4e8); val w = doubleArrayOf(7.0e3, 3.6e4, 9.5e4, 1.12e5, 1.9e5, 2.0e5); val z = doubleArrayOf(1.8e3, 1.0e4, 2.9e4, 3.4e4, 5.8e4, 6.1e4); val top = doubleArrayOf(.02, 9.0, 177.0, 250.0, 834.0, 924.0); val higgs = doubleArrayOf(.1, 3.0, 17.4, 22.3, 55.0, 59.0); val two = doubleArrayOf(1e-6, 2e-4, 7e-3, 1e-2, .033, .037)
    fun at(a: DoubleArray, s: Double): Double { val x = s.coerceIn(S[0], 14.0); var i = 0; while (i < S.size - 2 && x > S[i + 1]) i++; val k = ln(x / S[i]) / ln(S[i + 1] / S[i]); return exp(ln(a[i]) + k * (ln(a[i + 1]) - ln(a[i]))) }
    /** One in how many collisions. */
    fun oneIn(a: DoubleArray, s: Double) = at(any, s) / at(a, s)
    class Row(val name: String, val a: DoubleArray, val note: String)
    val rows = listOf(Row("Bottom quarks", bottom, "the heavy cousins of the down quark"), Row("W boson", w, "carries the weak force; makes the Sun burn"), Row("Z boson", z, "the W's heavier, neutral partner"), Row("A pair of top quarks", top, "the heaviest particles known"), Row("Higgs boson", higgs, "the ripple in the field that gives things mass"), Row("Two Higgs bosons", two, "too rare to have been seen yet"))
}

/** Makes up new collisions: simple recipes with the right masses, energies and bending, not CERN's own simulation. */
class Gen(seed: Long = System.nanoTime()) {
    private val r = Random(seed); private val trk = ArrayList<Trk>(); private val hit = ArrayList<Hit>(); private val part = ArrayList<Part>(); private val vert = ArrayList<V3>(); private var lost = P4.O
    private fun u(a: Double, b: Double) = a + (b - a) * r.nextDouble(); private fun ex(m: Double) = -m * ln(1 - r.nextDouble()); private fun g(s: Double) = r.nextGaussian() * s
    private fun bw(m: Double, w: Double): Double { while (true) { val x = m + w / 2 * tan(PI * (r.nextDouble() - .5)); if (abs(x - m) < 12 * w && x > 0) return x } }
    fun two(p: P4, a: Double, b: Double): Pair<P4, P4> { val m = p.m; val k = sqrt(max(0.0, (m * m - (a + b).pow(2)) * (m * m - (a - b).pow(2)))) / (2 * m); val c = u(-1.0, 1.0); val f = u(0.0, 2 * PI); val s = sqrt(1 - c * c); val x = k * s * cos(f); val y = k * s * sin(f); val z = k * c; return P4(sqrt(k * k + a * a), x, y, z).boost(p) to P4(sqrt(k * k + b * b), -x, -y, -z).boost(p) }
    private fun born(m: Double, pt: Double, y: Double): P4 { val f = u(0.0, 2 * PI); val mt = sqrt(m * m + pt * pt); return P4(mt * cosh(y), pt * cos(f), pt * sin(f), mt * sinh(y)) }

    private fun cell(det: Int, e: Double, eta: Double, phi: Double) { if (e < .3) return; val barrel = if (det < 3) 1.479 else 1.35; val a = abs(eta); if (a < barrel) { val R = if (det < 3) 1.30 else 1.82; hit.add(Hit(if (det < 3) 0 else 3, e.toFloat(), (R * cos(phi)).toFloat(), (R * sin(phi)).toFloat(), (R * sinh(eta)).toFloat())) } else if (a < 3.0) { val z = if (det < 3) 3.2 else 4.1; val R = z / sinh(a); hit.add(Hit(if (det < 3) 1 else 4, e.toFloat(), (R * cos(phi)).toFloat(), (R * sin(phi)).toFloat(), (z * sign(eta)).toFloat())) } else if (a < 5) { val R = 11.15 / sinh(a); hit.add(Hit(6, e.toFloat(), (R * cos(phi)).toFloat(), (R * sin(phi)).toFloat(), (11.15 * sign(eta)).toFloat())) } }
    /** Energy lands in a small patch of crystals or brass. */
    private fun shower(det: Int, e: Double, eta: Double, phi: Double, n: Int) { val st = if (det < 3) .0174 else .087; val e0 = (eta / st).roundToInt(); val f0 = (phi / st).roundToInt(); for (i in -n..n) for (j in -n..n) { val k = (if (i == 0 && j == 0) .74 else .2 / (1.0 + i * i + j * j) / (if (n > 1) 2 else 1)) * u(.6, 1.2); cell(det, e * k, (e0 + i) * st, (f0 + j) * st) } }
    private fun soft(v: V3, n: Int) { repeat(n) { val pt = .35 + ex(.45) + (if (r.nextInt(12) == 0) ex(1.5) else 0.0); val eta = u(-2.5, 2.5); val phi = u(-PI, PI); charged(v, pt, eta, phi) }; repeat(n / 2) { val e = ex(.8); shower(0, e, u(-3.0, 3.0), u(-PI, PI), 0) }; repeat(n / 5) { cell(6, 6 + ex(25.0), (if (r.nextBoolean()) 1 else -1) * u(3.0, 4.8), u(-PI, PI)) } }
    private fun charged(v: V3, pt: Double, eta: Double, phi: Double) { val q = if (r.nextBoolean()) 1 else -1; if (abs(eta) < 2.5) trk.add(Trk(pt.toFloat(), eta.toFloat(), phi.toFloat(), q, v, if (pt > .75) 1.08f else min(1.05f, (pt / .57 * .96).toFloat()), if (abs(eta) > 1.6) 2.7f else 0f)); if (pt > 1.2) { val R = pt / 1.14; val f = phi - q * asin(min(1.0, .65 / R)); val e = pt * cosh(eta); if (r.nextInt(3) == 0) shower(0, e * .4, eta, f, 0); shower(3, e * .7, eta, f, 0) } }
    fun lepton(p: P4, t: P, q: Int, v: V3) { if (abs(p.eta) > 2.45) { if (t != P.MU) shower(0, p.e, p.eta, p.phi, 1); return }; val k = 1 + g(if (t == P.MU) .012 + p.pt * 5e-5 else .016); val x = Part(t, true, p.pt * k, p.eta, p.phi, q, v, 1); x.path = Track.of(x); part.add(x); if (t != P.G) trk.add(Trk(x.pt.toFloat(), x.eta.toFloat(), x.phi.toFloat(), q, v, 1.08f, if (abs(p.eta) > 1.6) 2.7f else 0f)); val e = x.path!!.let { it.at(it.n - 1) }; if (t != P.MU) shower(0, x.e, asinh(e.z / hypot(e.x, e.y)), atan2(e.y, e.x), 2) else { val R = x.pt / 1.14; cell(3, 2.2, x.eta, x.phi - q * asin(min(1.0, .9 / R))) } }
    private fun jet(p: P4, v: V3, b: Boolean = false) { if (p.pt < 8) return; val n = (4 + 1.15 * sqrt(p.pt) + g(1.5)).roundToInt().coerceIn(3, 40); val w = DoubleArray(n) { ex(1.0).pow(1.6) + .02 }; val s = w.sum(); val at = if (b) v + V3(p.x, p.y, p.z) * (1 / max(1.0, p.e) * ex(.003)) else v; for (x in w) { val pt = p.pt * x / s; val d = .32 / sqrt(1 + pt * .8); val eta = p.eta + g(d); val f = p.phi + g(d); if (r.nextInt(100) < 64) { if (pt > .4) charged(at, pt, eta, f) } else { val e = pt * cosh(eta); if (r.nextInt(3) > 0) shower(0, e, eta, f, 1) else shower(3, e, eta, f, 1) } }; if (p.pt > 25 && abs(p.eta) < 4.7) part.add(Part(P.JET, false, p.pt * (1 + g(.09)), p.eta, p.phi, 0, v)) }
    private fun wDecay(w: P4, q: Int, v: V3, lep: Boolean) { if (lep) { val t = if (r.nextBoolean()) P.MU else P.E; val (a, b) = two(w, t.mass, 0.0); lepton(a, t, q, v); lost += b } else { val (a, b) = two(w, .3, .3); jet(a, v); jet(b, v) } }
    private fun pair(p: P4, t: P, v: V3) { val (a, b) = two(p, t.mass, t.mass); lepton(a, t, 1, v); lepton(b, t, -1, v) }

    /** One crossing of the beams: one collision worth looking at, and the ordinary ones that happen with it. */
    fun make(k: Kind, tev: Double, pile: Int): Ev {
        trk.clear(); hit.clear(); part.clear(); vert.clear(); lost = P4.O; val v = V3(g(1.2e-5) + .0007, g(1.2e-5) + .0006, g(.045)); vert.add(v); val dens = (4.0 + 2.2 * ln(tev / .9)).coerceAtLeast(3.0)
        repeat(pile) { val w = V3(.0007 + g(1.2e-5), .0006 + g(1.2e-5), g(.045)); vert.add(w); soft(w, (dens * (.4 + ex(.8))).roundToInt()) }
        soft(v, (dens * 2.6 * u(.6, 1.5)).roundToInt()); val yMax = (ln(tev * 1000 / 125) * .55).coerceIn(.3, 2.4); val y = g(yMax * .5)
        fun recoil(p: P4) { if (p.pt > 12) { val f = p.phi + PI + g(.15); jet(P4.of(p.pt * u(.8, 1.0), g(1.3), f, 0.0), v) } }
        when (k) {
            Kind.ZMM, Kind.ZEE -> { val z = born(bw(91.188, 2.495), ex(11.0), y); pair(z, if (k == Kind.ZMM) P.MU else P.E, v); recoil(z) }
            Kind.W -> { val w = born(bw(80.37, 2.09), ex(11.0), y); wDecay(w, if (r.nextInt(10) < 6) 1 else -1, v, true); recoil(w) }
            Kind.JPSI -> pair(born(3.0969, 7 + ex(4.0), y), P.MU, v); Kind.UPS -> pair(born(9.4604, 6 + ex(5.0), y), P.MU, v)
            Kind.HGG -> { val h = born(125.2, ex(18.0), y); val (a, b) = two(h, 0.0, 0.0); lepton(a, P.G, 0, v); lepton(b, P.G, 0, v); recoil(h) }
            Kind.H4L -> { val h = born(125.2, ex(18.0), y); var a: Double; var b: Double; do { a = bw(91.188, 2.495); b = u(12.0, 60.0) } while (a + b > 124 || r.nextDouble() > exp(-(b - 28).pow(2) / 400)); val (z1, z2) = two(h, a, b); pair(z1, if (r.nextBoolean()) P.MU else P.E, v); pair(z2, if (r.nextBoolean()) P.MU else P.E, v); recoil(h) }
            Kind.HBB -> { val h = born(125.2, 15 + ex(30.0), y); val (a, b) = two(h, 4.2, 4.2); jet(a, v, true); jet(b, v, true); recoil(h) }
            Kind.ZZ -> { pair(born(bw(91.188, 2.495), 10 + ex(20.0), y), P.MU, v); pair(born(bw(91.188, 2.495), 10 + ex(20.0), y + g(.5)), P.E, v) }
            Kind.TT, Kind.TOP -> { val pt = ex(90.0); val a = born(172.6, pt, y); val f = a.phi + PI; val mt = hypot(172.6, pt); val y2 = y + g(.7); val b = P4(mt * cosh(y2), pt * cos(f), pt * sin(f), mt * sinh(y2)); val m = r.nextInt(3); for ((i, t) in listOf(a, b).withIndex()) { val (w, q) = two(t, 80.37, 4.2); jet(q, v, true); wDecay(w, if (i == 0) 1 else -1, v, m == 0 || m == i + 1) } }
            Kind.JETS -> { val pt = 40 * (1 - r.nextDouble()).pow(-.28) * (.6 + tev / 20); val f = u(-PI, PI); val e1 = y + g(.9); val e2 = y + g(.9); val s = if (r.nextInt(3) == 0) u(.15, .4) else 0.0; jet(P4.of(pt, e1, f, 0.0), v); jet(P4.of(pt * (1 - s * .7), e2, f + PI + s * .5, 0.0), v); if (s > 0) jet(P4.of(pt * s, g(1.5), f + PI - 1.1, 0.0), v) }
            else -> {}
        }
        val mx = lost.x + g(5.0 + pile * .25); val my = lost.y + g(5.0 + pile * .25); trk.sortByDescending { it.pt }; hit.sortByDescending { it.e }
        return Ev(k, 0, r.nextInt(1 shl 30).toLong(), "", hypot(mx, my), atan2(my, mx), vert.toList(), trk.take(420), hit.take(1100), part.sortedBy { !it.hero }.take(14), IntArray(0), false, tev)
    }
}
