package com.spyderrex.collider.sim

import kotlin.math.*

/** The big ring, by its real numbers. */
object Ring {
    const val LENGTH = 26658.883; const val LAPS = C / LENGTH; const val BEND = 2803.95; const val MASS = .938272
    /** Magnet strength in tesla that holds a proton of this energy (GeV) on the circle. */
    fun field(e: Double) = sqrt(e * e - MASS * MASS) / (.299792458 * BEND); fun gamma(e: Double) = e / MASS
    /** How far short of light speed, in meters a second. */
    fun behind(e: Double): Double { val g = gamma(e); return C * (1 - sqrt(1 - 1 / (g * g))).let { if (it < 1e-9) 1 / (2 * g * g) else it } }
    const val BUNCHES = 2400; const val EACH = 1.6e11; /** What is left of them, on average, through a day of collisions. */ private const val LATER = 1.2e11; private const val EMIT = 2.3e-6
    /** How thin the beam is, in meters, where the focus is beta. */
    fun size(e: Double, beta: Double) = sqrt(EMIT * beta / gamma(e)); fun stored(e: Double) = BUNCHES * EACH * e * 1.602177e-10
    /** Collisions per second per square centimeter, then per second. */
    fun lumi(e: Double, beta: Double, miss: Double): Double { val s = size(e, beta); val f = BUNCHES * LATER * LATER * LAPS / (4 * PI * s * s) * 1e-4; val cross = 1 / sqrt(1 + (.0755 * 160e-6 / s).pow(2) * 1.0); return f * cross * exp(-miss * miss / (4 * s * s)) }
    fun rate(e: Double, beta: Double, miss: Double) = lumi(e, beta, miss) * Rates.at(Rates.any, 2 * e / 1000) * 1e-36
}

/** The run: fill, climb, squeeze, collide. */
class Beam {
    enum class Stage { EMPTY, FILL, CLIMB, AIM, ON, LOST }
    @Volatile var stage = Stage.EMPTY; var t = 0.0; var e = 450.0; var goal = 6800.0; var fill = 0; var x = 0.0; var y = 0.0; private var vx = 0.0; private var vy = 0.0; private var kx = 0.0; private var ky = 0.0; private var kick = 0.0
    /** What the player's thumb says, -1 to 1. */
    @Volatile var hx = 0.0; @Volatile var hy = 0.0; @Volatile var squeeze = false
    var beta = 11.0; var ox = 0.0; var oy = 0.0; var count = 0.0; var why = ""; var runs = 0; private val rnd = java.util.Random()
    /** Called when something worth saying happens. */
    var tell: (String) -> Unit = { }; var moved: (Stage) -> Unit = { }
    val rate get() = if (stage == Stage.ON || stage == Stage.AIM) Ring.rate(e, beta, hypot(ox, oy)) else 0.0; val best get() = Ring.rate(e, beta, 0.0); val tev get() = 2 * e / 1000
    private fun to(s: Stage) { stage = s; t = 0.0; moved(s) }
    fun start(target: Double) { goal = target; e = 450.0; fill = 0; x = 0.0; y = 0.0; vx = 0.0; vy = 0.0; kx = 0.0; ky = 0.0; beta = 11.0; count = 0.0; runs++; to(Stage.FILL) }
    fun skip() { when (stage) { Stage.FILL -> { fill = Ring.BUNCHES; to(Stage.CLIMB) }; Stage.CLIMB -> { e = goal; aim() }; Stage.AIM -> { beta = .3; ox = 0.0; oy = 0.0; to(Stage.ON) }; else -> {} } }
    private fun aim() { e = goal; val a = rnd.nextDouble() * 2 * PI; ox = 190e-6 * cos(a); oy = 120e-6 * sin(a); to(Stage.AIM) }
    fun dump() { to(Stage.EMPTY) }
    /** x and y are in millimeters from the middle of a pipe 22 mm in radius. */
    fun step(dt: Double) {
        t += dt
        when (stage) {
            Stage.FILL -> { fill = min(Ring.BUNCHES, (t / 9 * Ring.BUNCHES).toInt()); if (t > 9.5) { fill = Ring.BUNCHES; to(Stage.CLIMB) } }
            Stage.CLIMB -> {
                val k = (e - 450) / max(1.0, goal - 450); val s = min(1.0, t / 4); e = min(goal, e + (goal - 450) / 34 * dt * s); kick -= dt; if (kick < 0) { kick = .9 + rnd.nextDouble() * 1.3; val a = rnd.nextDouble() * 2 * PI; val m = (5.5 + 8.5 * k) * s; kx = m * cos(a); ky = m * sin(a) * .7 }
                vx += (kx + hx * 24 + x * .35 - vx * 1.6) * dt; vy += (ky - hy * 24 + y * .35 - vy * 1.6) * dt; x += vx * dt; y += vy * dt
                if (hypot(x, y) > 21) { why = if (k < .05) "The beam touched the pipe and was thrown out." else "A magnet warmed up and quenched."; to(Stage.LOST) } else if (e >= goal) aim() }
            Stage.AIM, Stage.ON -> { if (squeeze && beta > .3) beta = max(.3, beta * exp(-dt * .62)); ox += hx * (26e-6 + 70e-6 * min(1.0, hypot(ox, oy) / 1.2e-4)) * dt; oy -= hy * (26e-6 + 70e-6 * min(1.0, hypot(ox, oy) / 1.2e-4)) * dt; count += rate * dt; if (stage == Stage.AIM && beta <= .32 && rate > .8 * best) to(Stage.ON) }
            else -> {}
        }
    }
}
