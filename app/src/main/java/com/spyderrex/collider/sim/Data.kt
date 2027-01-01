package com.spyderrex.collider.sim

import java.io.*
import kotlin.math.*

const val C = 299792458.0

/** What kind of collision it is. */
enum class Kind(val title: String, val short: String) {
    H4L("Higgs candidate, four leptons", "Higgs to four leptons"), HGG("Higgs candidate, two photons", "Higgs to two photons"), Z4L("A Z boson turned into four leptons", "One Z, four leptons"), ZZ("Two Z bosons at once", "Two Z bosons"), ZMM("A Z boson turned into two muons", "Z to two muons"), ZEE("A Z boson turned into two electrons", "Z to two electrons"), W("A W boson turned into an electron and a neutrino", "W to an electron"), JPSI("A J/psi turned into two muons", "J/psi to two muons"),
    TOP("What a pair of top quarks looks like", "Top quark candidates"), JETS("Sprays from quarks and gluons", "Jets"), MET("Something seems to be missing", "Missing energy"), MINB("An ordinary collision", "Ordinary collisions"), COSMIC("A muon from outer space", "Cosmic rays"), GG("Two photons", "Two photons"),
    UPS("An upsilon turned into two muons", "Upsilon"), TT("A pair of top quarks", "Top quarks"), HBB("A Higgs turned into two bottom quarks", "Higgs to bottom quarks")
}
enum class P(val one: String, val many: String, val mass: Double) { MU("Muon", "muons", .10566), E("Electron", "electrons", .000511), G("Photon", "photons", 0.0), JET("Jet", "jets", 0.0) }

/** Energy and direction together. GeV. */
class P4(val e: Double, val x: Double, val y: Double, val z: Double) {
    operator fun plus(o: P4) = P4(e + o.e, x + o.x, y + o.y, z + o.z)
    val m get() = sqrt(max(0.0, e * e - x * x - y * y - z * z)); val pt get() = hypot(x, y); val phi get() = atan2(y, x); val eta get() = if (pt < 1e-9) 10.0 * sign(z) else asinh(z / pt)
    /** The same thing seen by someone the particle q is flying past. */
    fun boost(q: P4): P4 { val bx = q.x / q.e; val by = q.y / q.e; val bz = q.z / q.e; val b2 = bx * bx + by * by + bz * bz; if (b2 < 1e-14) return this; val g = 1 / sqrt(1 - b2); val bp = bx * x + by * y + bz * z; val k = (g - 1) * bp / b2 + g * e; return P4(g * (e + bp), x + k * bx, y + k * by, z + k * bz) }
    companion object { fun of(pt: Double, eta: Double, phi: Double, m: Double): P4 { val z = pt * sinh(eta); return P4(sqrt(pt * pt + z * z + m * m), pt * cos(phi), pt * sin(phi), z) }; val O = P4(0.0, 0.0, 0.0, 0.0) }
}

class Part(val type: P, val hero: Boolean, val pt: Double, val eta: Double, val phi: Double, val q: Int, val at: V3, val tag: Int = 0) { val p4 get() = P4.of(pt, eta, phi, type.mass); val e get() = p4.e; var path: Path? = null
    val name get() = when (type) { P.MU -> if (q > 0) "Antimuon" else "Muon"; P.E -> if (q > 0) "Positron" else "Electron"; else -> type.one }; val sign get() = if (type == P.MU) (if (q > 0) "μ⁺" else "μ⁻") else if (type == P.E) (if (q > 0) "e⁺" else "e⁻") else if (type == P.G) "γ" else "jet" }
class Trk(val pt: Float, val eta: Float, val phi: Float, val q: Int, val at: V3, val endR: Float, val endZ: Float)
class Hit(val det: Int, val e: Float, val x: Float, val y: Float, val z: Float)
class Ev(val kind: Kind, val run: Int, val number: Long, val time: String, val met: Double, val metPhi: Double, val verts: List<V3>, val tracks: List<Trk>, val hits: List<Hit>, val parts: List<Part>, val chambers: IntArray, val real: Boolean, val tev: Double) {
    val heroes get() = parts.filter { it.hero }; val adds get() = heroes.size > 1 && kind != Kind.COSMIC && kind != Kind.TOP && kind != Kind.TT && kind != Kind.W; val mass get() = if (adds) heroes.fold(P4.O) { a, b -> a + b.p4 }.m else 0.0
    val id get() = "$run/$number"
    val day get() = date.substringBeforeLast(',')
    /** "August 18, 2012, 2:12 pm" in the data's own clock (GMT). */
    val date: String get() { if (time.length < 17) return ""; val s = time.trim().split(' '); val d = s[0].split('-'); val M = mapOf("Jan" to "January", "Feb" to "February", "Mar" to "March", "Apr" to "April", "May" to "May", "Jun" to "June", "Jul" to "July", "Aug" to "August", "Sep" to "September", "Oct" to "October", "Nov" to "November", "Dec" to "December"); val h = s[1].substring(0, 2).toInt(); return "${M[d[1]]} ${d[2].toInt()}, ${d[0]}, ${if (h % 12 == 0) 12 else h % 12}:${s[1].substring(3, 5)} ${if (h < 12) "am" else "pm"} GMT" }
}

class Data(open: (String) -> InputStream) {
    val events = ArrayList<Ev>(); val corners: FloatArray; val silicon: FloatArray; val muPairs: FloatArray; val ePairs: FloatArray; val four: List<Triple<Int, Float, Int>>
    init {
        DataInputStream(BufferedInputStream(open("modules.bin"), 65536)).use { d -> corners = FloatArray(d.readInt() * 24) { d.readShort() / 2500f }; silicon = FloatArray(d.readInt() * 12) { d.readShort() / 10000f } }
        DataInputStream(BufferedInputStream(open("events.bin"), 65536)).use { d -> repeat(d.readInt()) { fun s(k: Double) = d.readShort() / k
            val kind = Kind.entries[d.readByte().toInt()]; val run = d.readInt(); val n = d.readLong(); val t = ByteArray(d.readUnsignedByte()).also { d.readFully(it) }.toString(Charsets.US_ASCII); val met = d.readFloat().toDouble(); val mp = d.readFloat().toDouble()
            val v = List(d.readShort().toInt()) { V3(s(20000.0), s(20000.0), s(20000.0)) }
            val tr = List(d.readShort().toInt()) { val pt = d.readFloat(); val eta = s(5000.0).toFloat(); val phi = s(10000.0).toFloat(); val q = d.readByte().toInt(); Trk(pt, eta, phi, q, V3(s(20000.0), s(20000.0), s(20000.0)), s(10000.0).toFloat(), s(5000.0).toFloat()) }
            val h = List(d.readShort().toInt()) { Hit(d.readByte().toInt(), d.readFloat(), s(2500.0).toFloat(), s(2500.0).toFloat(), s(2500.0).toFloat()) }
            val p = List(d.readByte().toInt()) { val ty = P.entries[d.readByte().toInt()]; val hr = d.readByte().toInt(); Part(ty, hr >= 1, d.readFloat().toDouble(), d.readFloat().toDouble(), d.readFloat().toDouble(), d.readByte().toInt(), V3(d.readFloat().toDouble(), d.readFloat().toDouble(), d.readFloat().toDouble()), hr) }
            events.add(Ev(kind, run, n, t, met, mp, v, tr, h, p, IntArray(d.readShort().toInt()) { d.readShort().toInt() }, true, if (run < 190000) 7.0 else 8.0)) } }
        DataInputStream(BufferedInputStream(open("mass.bin"), 65536)).use { d -> muPairs = FloatArray(d.readInt()) { (.2 * 10.0.pow(d.readUnsignedShort() / 19000.0)).toFloat() }; ePairs = FloatArray(d.readInt()) { d.readUnsignedShort() / 100f }; four = List(d.readInt()) { Triple(d.readInt(), d.readFloat(), d.readByte().toInt()) } }
        for (e in events) for (x in e.parts) x.path = Track.of(x, e.kind == Kind.COSMIC)
    }
    fun of(k: Kind) = events.filter { it.kind == k }
}

/** A line through the detector: x, y, z, and the time it gets there in billionths of a second. */
class Path(val p: FloatArray) { val n get() = p.size / 4; fun at(i: Int) = V3(p[i * 4].toDouble(), p[i * 4 + 1].toDouble(), p[i * 4 + 2].toDouble()) }

/** How charged particles bend: 3.8 tesla inside the coil, about 1 tesla the other way in the iron outside it. Checked against CMS's own measured points. */
object Track {
    const val INSIDE = 3.8; const val IRON = -1.0
    fun field(r: Double, z: Double) = if (r < 3.0 && abs(z) < 6.5) INSIDE else if (r in 3.0..7.5 && abs(z) < 6.6) IRON else 0.0
    fun run(at: V3, pt: Double, eta: Double, phi: Double, q: Int, stop: (Double, Double) -> Boolean, fine: Double = 1.0, back: Boolean = false, maxLen: Double = 40.0): Path {
        val o = ArrayList<Float>(256); var x = at.x; var y = at.y; var z = at.z; var dx = cos(phi); var dy = sin(phi); var dz = sinh(eta); val g = cosh(eta); var s = 0.0; val sg = if (back) -1 else 1
        fun put() { o.add(x.toFloat()); o.add(y.toFloat()); o.add(z.toFloat()); o.add((s * g / C * 1e9 * sg).toFloat()) }; put(); var i = 0
        while (i++ < 400 && s * g < maxLen) { val r = hypot(x, y); val B = if (q == 0) 0.0 else field(r, z); val turn = abs(.3 * B / pt); var st = min(.35 / g.pow(.6), if (turn > 1e-9) .09 * fine / turn else 1.0); if (r < 3 && q != 0 && turn > .02) st = min(st, .12); st = max(st, .004); val a = -q * .3 * B / pt * st * sg; val cx = cos(a / 2); val sx = sin(a / 2); val mx = cx * dx - sx * dy; val my = sx * dx + cx * dy; x += sg * mx * st; y += sg * my * st; z += sg * dz * st; dx = cx * mx - sx * my; dy = sx * mx + cx * my; s += st; put(); if (stop(hypot(x, y), abs(z))) break }
        return Path(o.toFloatArray())
    }
    fun of(t: Trk): Path { val er = t.endR.toDouble(); val ez = abs(t.endZ.toDouble()); return run(t.at, t.pt.toDouble(), t.eta.toDouble(), t.phi.toDouble(), t.q, { r, z -> r >= er - .02 && z >= ez - .05 || r > 1.28 || z > 3.0 }, maxLen = 6.0) }
    fun of(p: Part, cosmic: Boolean = false): Path? = when (p.type) {
        P.MU -> if (cosmic) { val a = run(p.at, p.pt, p.eta, p.phi, p.q, { r, z -> r > 9 || z > 13 }); val b = run(p.at, p.pt, p.eta, p.phi, p.q, { r, z -> r > 9 || z > 13 }, back = true); val o = FloatArray(a.p.size + b.p.size - 4); for (i in 0 until b.n) for (k in 0..3) o[i * 4 + k] = b.p[(b.n - 1 - i) * 4 + k]; for (i in 1 until a.n) for (k in 0..3) o[(b.n + i - 1) * 4 + k] = a.p[i * 4 + k]; val t0 = o[3]; for (i in 0 until o.size / 4) o[i * 4 + 3] -= t0; Path(if (o[1] < o[o.size - 3]) flip(o) else o) } else run(p.at, p.pt, p.eta, p.phi, p.q, { r, z -> r > 7.6 || z > 10.6 })
        P.E -> run(p.at, p.pt, p.eta, p.phi, p.q, { r, z -> r > 1.33 || z > 3.2 })
        P.G -> { val k = min(1.33, 3.2 / max(1e-6, abs(sinh(p.eta)))); val L = k * cosh(p.eta); Path(FloatArray(8) { i -> if (i < 4) listOf(p.at.x, p.at.y, p.at.z, 0.0)[i].toFloat() else listOf(p.at.x + k * cos(p.phi), p.at.y + k * sin(p.phi), p.at.z + k * sinh(p.eta), L / C * 1e9)[i - 4].toFloat() }) }
        P.JET -> null
    }
    /** Cosmic rays come from above, so time runs downward. */
    private fun flip(o: FloatArray): FloatArray { val n = o.size / 4; val t = o[o.size - 1]; return FloatArray(o.size) { val i = it / 4; val k = it % 4; if (k < 3) o[(n - 1 - i) * 4 + k] else t - o[(n - 1 - i) * 4 + 3] } }
}
