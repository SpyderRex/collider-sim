package com.spyderrex.collider.gl

import com.spyderrex.collider.sim.*
import kotlin.math.*

enum class Place { VALLEY, TUNNEL, MAGNET, PIPE, CROSS, DETECTOR }
enum class Look { SOLID, OPEN, GLASS }

/** Going around something, or gliding on your own. Up is y in the detector and z in the valley. */
class Eye(val up: V3, var mid: V3, var az: Double, var el: Double, var far: Double, val min: Double, val max: Double, val elMin: Double = -1.45, val elMax: Double = 1.45) {
    private var wAz = az; private var wEl = el; private var wFar = far; private var wMid = mid; var free = false; var p = V3.O; var f = V3.X; private var v = 0.0; var spin = 0.0; private val side = if (abs(up.y) > .5) V3.X else V3.Y; private val fore = if (abs(up.y) > .5) V3.Z else V3.X
    private fun dir(a: Double, e: Double) = side * (cos(e) * sin(a)) + fore * (cos(e) * cos(a)) + up * sin(e)
    init { place() }
    private fun place() { f = -dir(az, el); p = mid - f * far }
    fun drag(dx: Double, dy: Double) { spin = 0.0; if (free) turn(dx * 1.6, dy * 1.6) else { wAz -= dx * 3.2; wEl = (wEl + dy * 2.4).coerceIn(elMin, elMax) } }
    fun pinch(k: Double) { if (free) p = p + f * ((k - 1) * far * .8) else wFar = (wFar / k).coerceIn(min, max) }
    fun reach(d: Double) { wFar = d.coerceIn(min, max) }
    fun go(m: V3, a: Double, e: Double, d: Double, now: Boolean = false) { if (free) { free = false; val u = -f; el = asin((u dot up).coerceIn(-1.0, 1.0)); az = atan2(u dot side, u dot fore); far = (p - m).len().coerceIn(min, max); mid = p + f * far; v = 0.0 }; wMid = m; var t = a; while (t - az > PI) t -= 2 * PI; while (t - az < -PI) t += 2 * PI; wAz = t; wEl = e; wFar = d; if (now) { az = t; el = e; far = d; mid = m; place() } }
    private fun turn(yaw: Double, pitch: Double) { var n = spinAbout(f, up, yaw); val r = (n cross up).unit(); val q = spinAbout(n, r, pitch); if (abs(q dot up) < .985) n = q; f = n.unit() }
    /** The same hands as the rocket in Sigilwild: always gliding, the stick turns it, Boost is fast. */
    fun step(dt: Double, sx: Double, sy: Double, boost: Boolean, slow: Boolean, base: Double, keep: (V3) -> V3) {
        if (!free && (abs(sx) + abs(sy) > .08 || boost)) { free = true; v = base * .4 }
        if (free) { turn(-sx * 1.5 * dt, -sy * 1.15 * dt); val want = base * (if (boost) 6.0 else if (slow) .0 else 1.0); v += (want - v) * (1 - exp(-dt * 2.6)); p = keep(p + f * (v * dt)) }
        else { wAz += spin * dt; val k = 1 - exp(-dt * 7); az += (wAz - az) * k; el += (wEl - el) * k; far *= exp(ln(wFar / far) * k); mid = mid + (wMid - mid) * k; place() }
    }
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
    val sky = Eye(V3.Z, at(0.0) * .0 + V3(200.0, 0.0, 420.0), -2.2, .62, 15500.0, 700.0, 30000.0, .05, 1.5); var card: Card? = null
    // the tunnel
    var s = 420.0; var lookA = 0.0; var lookE = -.06; var v = 0.0; var want = 2.0; var side = -.62
    // the magnet, the crossing
    val mag = Eye(V3.Y, V3(0.0, 0.0, 1.2), .55, .28, 2.0, .35, 4.5); val cross = Eye(V3.Y, V3.O, 1.15, .22, 30.0, 7.0, 80.0); val bang = ArrayList<FloatArray>()
    // the detector
    val det = Eye(V3.Y, V3.O, .85, .22, 24.0, .12, 27.0); @Volatile var look = Look.SOLID; var apart = 0.0; var apartNow = 0.0; var openNow = 0.0; @Volatile var ev: Ev? = null; var evTick = 0; var T = 60.0; var play = true; var pace = 7.0; var names = true; var hall = true
    val picked = ArrayList<Part>(); var pickTick = 0; val on = BooleanArray(8) { true } // silicon, crystals, brass, magnet, iron, muon chambers, forward
    @Volatile var sx = 0.0; @Volatile var sy = 0.0; @Volatile var boost = false; @Volatile var slow = false; var clock = 0.0
    val eye get() = when (place) { Place.VALLEY -> sky; Place.DETECTOR -> det; Place.MAGNET -> mag; Place.CROSS -> cross; else -> null }

    fun show(e: Ev?) { ev = e; evTick++; picked.clear(); pickTick++; T = -9.0; play = true; if (e != null) { if (look == Look.SOLID) look = Look.GLASS; apart = 0.0 } }
    val end get() = 42.0
    fun drag(dx: Double, dy: Double) { if (place == Place.TUNNEL) { lookA += dx * 2.0; lookE = (lookE + dy * 1.6).coerceIn(-1.3, 1.3) } else eye?.drag(dx, dy) }
    fun pinch(k: Double) { eye?.pinch(k) }

    fun step(dt: Double) {
        clock += dt; if (place == Place.PIPE || place == Place.CROSS) { beam.hx = sx; beam.hy = sy }; beam.step(dt); if (place == Place.PIPE && beam.stage == Beam.Stage.AIM) { place = Place.CROSS; cross.go(V3.O, 1.15, .22, 30.0, true) }
        apartNow += (apart - apartNow) * (1 - exp(-dt * 2.2)); val w = if (look == Look.OPEN) 1.0 else 0.0; openNow += (w - openNow) * (1 - exp(-dt * 3.0)); if (abs(openNow - w) < .004) openNow = w
        when (place) {
            Place.VALLEY -> sky.step(dt, sx, sy, boost, slow, 420.0) { p -> val x = p.x.coerceIn(x0 + 900.0, x1 - 900.0); val y = p.y.coerceIn(y0 + 900.0, y1 - 900.0); V3(x, y, p.z.coerceIn(ground(x, y) + 60, 14000.0)) }
            Place.TUNNEL -> { val go = want * (1 - sy.coerceIn(-1.0, 1.0) * (if (sy < 0) 2.0 else 1.9)) * (if (boost) 12 else 1) * (if (slow) 0.0 else 1.0); v += (go - v) * (1 - exp(-dt * 2.5)); s = wrap(s + v * dt); lookA -= sx * 1.5 * dt; if (abs(sx) < .05 && abs(lookA) < .5) lookA *= exp(-dt * .6) }
            Place.MAGNET -> mag.step(dt, 0.0, 0.0, false, false, .5) { it }
            Place.CROSS -> { cross.reach(15 + (Ring.size(beam.e, beam.beta) * 3.2 + hypot(beam.ox, beam.oy) * 1.3) * 1e5); cross.step(dt, 0.0, 0.0, false, false, 8.0) { it } }
            Place.DETECTOR -> { det.step(dt, sx, sy, boost, slow, 2.6) { p -> val r = 60.0; V3(p.x.coerceIn(-12.6, 12.6), p.y.coerceIn(-7.9, 14.8), p.z.coerceIn(-25.9, 25.9)).let { if (r > 0) it else p } }; if (play && ev != null) { T = min(end, T + dt * pace); if (T >= end) play = false } }
            else -> {}
        }
    }
}
