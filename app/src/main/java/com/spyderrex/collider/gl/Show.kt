package com.spyderrex.collider.gl

import com.spyderrex.collider.sim.*
import kotlin.math.*

enum class Place { VALLEY, TUNNEL, MAGNET, PIPE, CROSS, DETECTOR }
enum class Look { SOLID, OPEN, GLASS }

/** Going around something. The stick or a finger turns the view, a pinch moves closer or farther, and two fingers slide it. It only moves while you're moving it. */
class Eye(val up: V3, var mid: V3, var az: Double, var el: Double, var far: Double, val min: Double, val max: Double, val elMin: Double = -1.45, val elMax: Double = 1.45, private val flat: Boolean = false) {
    private var wAz = az; private var wEl = el; private var wFar = far; private var wMid = mid; var p = V3.O; var f = V3.X; private val side = if (abs(up.y) > .5) V3.X else V3.Y; private val fore = if (abs(up.y) > .5) V3.Z else V3.X; private var home = doubleArrayOf(az, el, far); private var homeMid = mid
    /** Whether the view has been slid off what it was looking at. */
    val moved get() = (wMid - homeMid).len() > wFar * .04 || abs(ln(wFar / home[2])) > .9
    private fun dir(a: Double, e: Double) = side * (cos(e) * sin(a)) + fore * (cos(e) * cos(a)) + up * sin(e)
    init { place() }
    private fun place() { f = -dir(az, el); p = mid - f * far }
    fun drag(dx: Double, dy: Double) { wAz -= dx * 3.2; wEl = (wEl + dy * 2.4).coerceIn(elMin, elMax) }
    fun pinch(k: Double) { wFar = (wFar / k).coerceIn(min, max) }
    fun slide(dx: Double, dy: Double, keep: (V3) -> V3) { val r = (f cross up).unit(); val u = if (flat) (up cross r).unit() else (r cross f).unit(); wMid = keep(wMid - r * (dx * far * .95) + u * (dy * far * .95 * (if (flat) 1.3 else 1.0))) }
    fun go(m: V3, a: Double, e: Double, d: Double, now: Boolean = false) { homeMid = m; home = doubleArrayOf(a, e, d); wMid = m; var t = a; while (t - az > PI) t -= 2 * PI; while (t - az < -PI) t += 2 * PI; wAz = t; wEl = e; wFar = d; if (now) { az = t; el = e; far = d; mid = m; place() } }
    /** As close as the view may come right now, so it never ends up inside something solid. */ var least = 0.0; val away get() = -dir(wAz, wEl) * -1.0; val aim get() = wMid
    fun reset() = go(homeMid, home[0], home[1], home[2])
    fun reach(d: Double) { wFar = d.coerceIn(min, max); home[2] = wFar }
    fun step(dt: Double, sx: Double, sy: Double, keep: (V3) -> V3) { wAz += sx * 1.5 * dt; wEl = (wEl - sy * 1.15 * dt).coerceIn(elMin, elMax); val k = 1 - exp(-dt * 9); az += (wAz - az) * k; el += (wEl - el) * k; far *= exp(ln(max(wFar, least) / far) * k); mid = mid + (wMid - mid) * k; place(); p = keep(p) }
    companion object { fun spinAbout(v: V3, a: V3, r: Double): V3 { val c = cos(r); val s = sin(r); return v * c + (a cross v) * s + a * ((a dot v) * (1 - c)) } }
}

/** One piece of the ring: what stands there and from where to where. */
class Unit(val type: Int, val s: Double, val len: Double)

/** Everything the player is looking at, in any of the places. */
class Show(val data: Data, open: (String) -> java.io.InputStream) {
    @Volatile var place = Place.VALLEY; val beam = Beam(); val gen = Gen()
    val rail: DoubleArray; val rings = ArrayList<Pair<String, FloatArray>>(); val grid: Int; val x0: Float; val y0: Float; val x1: Float; val y1: Float; val high: FloatArray; val units = ArrayList<Unit>()
    init {
        java.io.DataInputStream(java.io.BufferedInputStream(open("rail.bin"))).use { d -> rail = DoubleArray(d.readInt() * 3) { d.readFloat().toDouble() } }
        java.io.DataInputStream(java.io.BufferedInputStream(open("rings.bin"))).use { d -> repeat(d.readInt()) { val n = ByteArray(d.readByte().toInt()).also { d.readFully(it) }.toString(Charsets.US_ASCII); rings.add(n to FloatArray(d.readInt() * 3) { d.readFloat() }) } }
        java.io.DataInputStream(java.io.BufferedInputStream(open("land.bin"), 65536)).use { d -> grid = d.readInt(); x0 = d.readFloat(); y0 = d.readFloat(); x1 = d.readFloat(); y1 = d.readFloat(); high = FloatArray(grid * grid) { d.readShort() / 10f } }
        val oct = Ring.LENGTH / 8; val st = 706.0; for (o in 0 until 8) { var s = o * oct - st / 2; val e1 = s + st; while (s < e1 - 1) { val l = min(15.66, e1 - s); units.add(Unit(2, s, l)); s += l }; val e2 = o * oct + oct - st / 2; var i = 0; while (s < e2 - .5) { val l = min(if (i % 4 == 0) 6.47 else 15.66, e2 - s); units.add(Unit(if (i % 4 == 0) 1 else 0, s, l)); s += l; i++ } }
    }
    fun ground(x: Double, y: Double): Double { val u = ((x - x0) / (x1 - x0) * (grid - 1)).coerceIn(0.0, grid - 1.001); val v = ((y1 - y) / (y1 - y0) * (grid - 1)).coerceIn(0.0, grid - 1.001); val i = u.toInt(); val j = v.toInt(); val a = u - i; val b = v - j; fun h(p: Int, q: Int) = high[q * grid + p].toDouble()
        return (h(i, j) * (1 - a) + h(i + 1, j) * a) * (1 - b) + (h(i, j + 1) * (1 - a) + h(i + 1, j + 1) * a) * b }
    fun wrap(s: Double): Double { val x = s % Ring.LENGTH; return if (x < 0) x + Ring.LENGTH else x }
    fun at(s: Double): V3 { val n = rail.size / 3; val u = wrap(s) / Ring.LENGTH * n; val i = u.toInt() % n; val j = (i + 1) % n; val k = u - floor(u); return V3(rail[i * 3] + (rail[j * 3] - rail[i * 3]) * k, rail[i * 3 + 1] + (rail[j * 3 + 1] - rail[i * 3 + 1]) * k, rail[i * 3 + 2] + (rail[j * 3 + 2] - rail[i * 3 + 2]) * k) }
    /** The path between its points is smoothed over a few meters, so the view never jerks. */
    fun ahead(s: Double): V3 = (at(s + 14) - at(s - 14)).unit()
    fun spot(n: Int) = at(Ring.LENGTH / 8 * (n - 1))

    // the valley
    val sky = Eye(V3.Z, at(0.0) * .0 + V3(200.0, 0.0, 420.0), -2.2, .62, 15500.0, 700.0, 30000.0, .05, 1.5, true); var card: Card? = null
    // the tunnel
    var s = 420.0; var lookA = 0.0; var lookE = -.06; var v = 0.0; var want = 2.0; var side = -.62
    // the magnet, the crossing
    val mag = Eye(V3.Y, V3(0.0, 0.0, 1.2), .55, .28, 2.0, .35, 4.5); val cross = Eye(V3.Y, V3.O, .6, .2, 30.0, 7.0, 80.0); val bang = ArrayList<FloatArray>()
    // the detector
    val det = Eye(V3.Y, V3.O, .85, .22, 24.0, .12, 27.0); @Volatile var look = Look.SOLID; var apart = 0.0; var apartNow = 0.0; var openNow = 0.0; @Volatile var ev: Ev? = null; var evTick = 0; var T = 60.0; var play = true; var pace = 7.0; var names = true; var hall = true
    val picked = ArrayList<Part>(); var pickTick = 0; val on = BooleanArray(8) { true } // silicon, crystals, brass, magnet, iron, muon chambers, forward
    @Volatile var sx = 0.0; @Volatile var sy = 0.0; @Volatile var boost = false; @Volatile var slow = false; var clock = 0.0
    val eye get() = when (place) { Place.VALLEY -> sky; Place.DETECTOR -> det; Place.MAGNET -> mag; Place.CROSS -> cross; else -> null }

    fun show(e: Ev?) { ev = e; evTick++; picked.clear(); pickTick++; T = -9.0; play = true; if (e != null) { if (look == Look.SOLID) look = Look.GLASS; apart = 0.0 } }
    val end get() = 42.0
    fun drag(dx: Double, dy: Double) { if (place == Place.TUNNEL) { lookA += dx * 2.0; lookE = (lookE + dy * 1.6).coerceIn(-1.3, 1.3) } else eye?.drag(dx, dy) }
    fun pinch(k: Double) { eye?.pinch(k) }
    fun slide(dx: Double, dy: Double) { when (place) { Place.VALLEY -> sky.slide(dx, dy) { m -> val x = m.x.coerceIn(x0 + 1500.0, x1 - 1500.0); val y = m.y.coerceIn(y0 + 1500.0, y1 - 1500.0); V3(x, y, ground(x, y)) }; Place.DETECTOR -> det.slide(dx, dy) { m -> V3(m.x.coerceIn(-9.0, 9.0), m.y.coerceIn(-8.0, 9.0), m.z.coerceIn(-22.0, 22.0)) }; else -> {} } }

    /** How far back from the middle of the view you have to stand to be outside the detector, or inside the piece that's cut away. */
    private fun clear(): Double { if (look == Look.GLASS) return 0.0; val d = det.away; val m = det.aim; val a = Math.toDegrees(atan2(m.y + d.y * 6, m.x + d.x * 6)); val cut = look == Look.OPEN && a > -11 && a < 71 && hypot(d.x, d.y) > .45; val R = if (cut) 1.5 else 8.3; val Z = 11.4 + apartNow * 9.5; val q = d.x * d.x + d.y * d.y; val b = m.x * d.x + m.y * d.y; val c = m.x * m.x + m.y * m.y - R * R; val t = if (q < 1e-6) 1e9 else { val e = b * b - q * c; if (e < 0) return 0.0; (-b + sqrt(e)) / q }; val z = if (abs(d.z) < 1e-6) 1e9 else (if (d.z > 0) Z - m.z else -Z - m.z) / d.z; return max(0.0, min(t, max(0.0, z)) + (if (cut) .4 else 2.4)) }

    fun step(dt: Double) {
        clock += dt; if (place == Place.PIPE || place == Place.CROSS) { beam.hx = sx; beam.hy = sy }; beam.step(dt); if (place == Place.PIPE && beam.stage == Beam.Stage.AIM) { place = Place.CROSS; cross.go(V3.O, .6, .2, 30.0, true) }
        apartNow += (apart - apartNow) * (1 - exp(-dt * 2.2)); val w = if (look == Look.OPEN) 1.0 else 0.0; openNow += (w - openNow) * (1 - exp(-dt * 3.0)); if (abs(openNow - w) < .004) openNow = w
        when (place) {
            Place.VALLEY -> sky.step(dt, sx, sy) { p -> val g = ground(p.x, p.y) + 60; if (p.z < g) V3(p.x, p.y, g) else p }
            Place.TUNNEL -> { val go = want * (1 - sy.coerceIn(-1.0, 1.0) * (if (sy < 0) 2.0 else 1.9)) * (if (boost) 12 else 1) * (if (slow) 0.0 else 1.0); v += (go - v) * (1 - exp(-dt * 2.5)); s = wrap(s + v * dt); lookA -= sx * 1.5 * dt; if (abs(sx) < .05 && abs(lookA) < .5) lookA *= exp(-dt * .6) }
            Place.MAGNET -> mag.step(dt, sx, sy) { it }
            Place.CROSS -> { cross.reach(17 + (Ring.size(beam.e, beam.beta) * 3.2 + hypot(beam.ox, beam.oy) * 1.3) * 1e5); cross.step(dt, 0.0, 0.0) { it } }
            Place.DETECTOR -> { det.least = clear(); det.step(dt, sx, sy) { p -> if (p.y < -8.3) V3(p.x, -8.3, p.z) else p }; if (play && ev != null) { T = min(end, T + dt * pace); if (T >= end) play = false } }
            else -> {}
        }
    }
}
