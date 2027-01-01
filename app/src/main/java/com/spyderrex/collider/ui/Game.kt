package com.spyderrex.collider.ui

import android.app.Application
import android.graphics.BitmapFactory
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import com.spyderrex.collider.R
import com.spyderrex.collider.gl.*
import com.spyderrex.collider.sim.*
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import kotlin.concurrent.thread
import kotlin.math.*

/** What the glass shows, copied out of the game a dozen times a second. */
class Hud(val place: Place = Place.VALLEY, val stage: Beam.Stage = Beam.Stage.EMPTY, val e: Double = 450.0, val goal: Double = 6800.0, val fill: Int = 0, val x: Double = 0.0, val y: Double = 0.0, val beta: Double = 11.0, val miss: Double = 0.0, val rate: Double = 0.0, val best: Double = 1.0, val count: Double = 0.0, val why: String = "", val t: Double = 0.0, val play: Boolean = false, val s: Double = 0.0, val v: Double = 0.0, val ev: Ev? = null, val picked: List<Part> = emptyList(), val look: Look = Look.SOLID, val apart: Boolean = false, val moved: Boolean = false, val fps: Int = 0)
enum class Page { NONE, REAL, MAKE, HUNT, LEARN, LAYERS, SETTINGS }
class Lesson(val name: String, val text: String, val kind: Kind, val n: Int, val want: P?, val yes: String)
class Found(val id: String, val name: String, val mass: Double, val year: String, val text: String)

class GameVM(private val app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("collider", 0); private val bg = Executors.newSingleThreadExecutor()
    var ready by mutableStateOf(false); private set; var failed by mutableStateOf<String?>(null); lateinit var w: Show; lateinit var r: Renderer; lateinit var d: Data; val sound = Sound(app)
    var hud by mutableStateOf(Hud()); var page by mutableStateOf(Page.NONE); var card by mutableStateOf<Card?>(null); var clean by mutableStateOf(false); var note by mutableStateOf<String?>(null); private var noteAt = 0L
    val found = mutableStateListOf<String>(); val mine = mutableStateListOf<String>(); var lesson by mutableStateOf(-1); var right by mutableStateOf(false); var opts by mutableStateOf(0); var bar by mutableStateOf(true); var massOff by mutableStateOf(false); var named by mutableStateOf(true)

    init { sound.on = prefs.getBoolean("sound", true); found.addAll(prefs.getStringSet("found", emptySet())!!); mine.addAll(prefs.getStringSet("mine", emptySet())!!)
        thread(name = "load", priority = 7) { try { val a = app.assets; d = Data { a.open(it) }; w = Show(d) { a.open(it) }; named = prefs.getBoolean("names", true); w.names = named; w.hall = prefs.getBoolean("hall", true); r = Renderer(w, { a.open(it) }, ::load, bg); w.beam.moved = ::moved; ready = true; if (!prefs.getBoolean("been", false)) say("This is the real valley, with the real ring 300 feet under it. Drag to go around, pinch to get closer, slide with two fingers. Tap CMS to go down.") } catch (e: Throwable) { failed = e.stackTraceToString().take(600) } } }
    private fun load(n: String): Pix { val b = app.assets.open(n).use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inPremultiplied = false }) }!!; val k = ByteBuffer.allocateDirect(b.byteCount); b.copyPixelsToBuffer(k); k.position(0); return Pix(b.width, b.height, k).also { b.recycle() } }
    fun run(k: () -> Unit) { if (ready) r.post.add(k) }
    fun say(s: String) { note = s; noteAt = System.currentTimeMillis() }

    private var frame = 0; private var fps = 60.0; private var lastT = 0.0
    fun after(dt: Double) {
        fps += (1 / max(dt, .001) - fps) * .05; if (w.T >= 0 && lastT < 0 && w.ev != null) sound.boom(w.ev!!.kind != Kind.COSMIC); lastT = w.T; if (frame++ % 4 != 0) return; tune(); r.covered = page == Page.HUNT; val b = w.beam
        hud = Hud(w.place, b.stage, b.e, b.goal, b.fill, b.x, b.y, b.beta, hypot(b.ox, b.oy), b.rate, b.best, b.count, b.why, w.T, w.play, w.s, w.v, w.ev, w.picked.toList(), w.look, w.apart > .5, (w.place == Place.VALLEY || w.place == Place.DETECTOR) && w.eye?.moved == true, fps.roundToInt())
        if (note != null && System.currentTimeMillis() - noteAt > 11000) note = null
    }
    @Volatile var share = 1f; var resize: ((Float) -> Unit)? = null; private var slow = 0; private var calm = 40
    private fun tune() { if (calm > 0) { calm--; return }; if (fps < 36) slow++ else slow = max(0, slow - 2); if (slow > 24 && share > .5f) { slow = 0; calm = 36; share = (share * .82f).coerceAtLeast(.5f); resize?.invoke(share) } }
    private fun moved(s: Beam.Stage) { when (s) { Beam.Stage.ON -> { sound.boom(true); say("Collisions. Go to the detector and make some of your own.") }; Beam.Stage.LOST -> sound.boom(false); else -> {} } }

    fun go(p: Place) { page = Page.NONE; lesson = -1; card = null; bar = true; prefs.edit().putBoolean("been", true).apply(); run { w.card = null; w.sx = 0.0; w.sy = 0.0; if (p == Place.DETECTOR && w.ev != null && w.place != Place.DETECTOR) { w.T = -6.0; w.play = true }; w.place = p } }
    fun beams() { val b = w.beam; go(if (b.stage == Beam.Stage.AIM || b.stage == Beam.Stage.ON) Place.CROSS else Place.PIPE) }
    fun start(e: Double) { run { w.beam.start(e); w.place = Place.PIPE } }
    fun pick(c: Card?) { card = c; run { w.card = c; if (c != null && w.place == Place.VALLEY) { val n = when (c.id) { "ATLAS" -> 1; "ALICE" -> 2; "CMS" -> 5; "LHCb" -> 8; else -> 0 }; if (n > 0) { val p = w.spot(n); w.sky.go(V3(p.x, p.y, w.ground(p.x, p.y)), atan2(p.y, p.x) - .5, .5, 3800.0) } } } }
    fun down(c: Card) { val n = when (c.id) { "ATLAS" -> 1; "ALICE" -> 2; "CMS" -> 5; else -> 8 }; go(Place.TUNNEL); run { w.s = w.wrap(Ring.LENGTH / 8 * (n - 1) + 420); w.lookA = 0.0; w.lookE = -.06 } }

    fun show(e: Ev?, teach: Boolean = false) { page = Page.NONE; card = null; bar = true; massOff = false; if (!teach) lesson = -1; run { w.place = Place.DETECTOR; w.card = null; w.names = if (teach) false else named; w.show(e); if (e != null) { val far = when (e.kind) { Kind.ZMM, Kind.H4L, Kind.Z4L, Kind.ZZ, Kind.COSMIC, Kind.JPSI, Kind.UPS -> 15.0; else -> 8.5 }; w.det.go(V3.O, .8, .25, far) } else w.look = Look.SOLID } }
    fun next(k: Int) { val e = hud.ev ?: return; if (!e.real) { make(e.kind); return }; val l = d.of(e.kind); show(l[((l.indexOf(e) + k) % l.size + l.size) % l.size]) }
    val tev get() = if (hud.stage == Beam.Stage.ON) hud.e * 2 / 1000 else 13.6
    fun make(k: Kind) { val t = tev; val on = hud.stage == Beam.Stage.ON; run { val e = w.gen.make(k, t, if (on) 30 else 12); show(e) } }
    fun tap(p: Any) { when (p) { is Card -> pick(p); is Part, "met" -> { val l = LESSONS.getOrNull(lesson); if (l != null && !right) { val ok = if (p is Part) p.type == l.want else l.want == null; if (ok) { right = true; get("school${lesson}"); run { w.names = true } } else { val n = if (p is Part) p.type.one.lowercase() else "missing energy"; say("That one is ${if (n == "electron") "an" else if (n == "missing energy") "the" else "a"} $n. Try another.") } }; if (p is Part && p.type != P.JET) { massOff = false; run { if (!w.picked.remove(p)) w.picked.add(p); w.pickTick++ } } } } }
    fun addUp() { massOff = false; run { val e = w.ev ?: return@run; w.picked.clear(); w.picked.addAll(e.heroes); w.pickTick++; w.T = w.end } }
    fun keep(e: Ev) { if (e.id !in mine) { mine.add(e.id); prefs.edit().putStringSet("mine", mine.toSet()).apply() }; say("Added ${Fmt.n(e.mass, 1)} GeV to your chart. That makes ${mine.size}."); if (e.kind == Kind.H4L && mine.count { m -> d.events.any { it.id == m && (it.kind == Kind.H4L || it.kind == Kind.HGG) } } >= 8) get("higgs") }
    /** Write it in the log. True the first time. */
    fun get(id: String): Boolean { if (id in found) return false; found.add(id); prefs.edit().putStringSet("found", found.toSet()).apply(); return true }
    fun teach(i: Int) { lesson = i; right = false; val l = LESSONS[i]; show(d.of(l.kind)[l.n], true) }
    fun save(k: String, v: Boolean) { prefs.edit().putBoolean(k, v).apply(); opts++ }
    override fun onCleared() { sound.stop(); bg.shutdownNow() }

    companion object {
        val LESSONS = listOf(
            Lesson("Electron", "An electron has a charge, so it leaves a curved track. It stops in the crystals, which light up green. This collision made two. Tap one.", Kind.ZEE, 1, P.E, "That's it. A track, then a green block at the end of it."),
            Lesson("Photon", "A photon is light. It has no charge, so the silicon never sees it. All you get is a green flash with no track leading to it. The game draws the line for you. Tap one.", Kind.HGG, 4, P.G, "Right. It looks like an electron with the track missing."),
            Lesson("Muon", "A muon goes through everything, even the iron. It lights up the red chambers on the outside, where nothing else gets. Tap one.", Kind.ZMM, 5, P.MU, "Yes. If it reaches the outside, it's a muon."),
            Lesson("Jet", "You never see a quark by itself. It turns into a whole spray of particles, all going the same way. That's a jet, drawn as an orange cone. Tap the word at the end of one.", Kind.JETS, 15, P.JET, "Good. Each of those sprays started as one quark or gluon."),
            Lesson("Missing energy", "A neutrino leaves nothing at all. But everything flying out sideways has to balance, and here it doesn't. The purple arrow shows what's missing. Tap it.", Kind.W, 3, null, "That's how you catch a neutrino. The electron and this arrow came from one W boson."),
            Lesson("Adding them up", "Two muons came out of this one. Were they once a single particle? Tap both, and the game adds their energies and directions into one mass.", Kind.ZMM, 2, P.MU, "Tap the other one too. If they add up to about 91, they came from a Z boson."))
        val FOUND = listOf(
            Found("jpsi", "J/psi", 3.097, "1974", "A charm quark and its antiquark, circling each other. Two teams found it the same month, one in New York and one in California, which is why it has two names. It proved that quarks are real."),
            Found("psi2", "Psi prime", 3.686, "1974", "The same pair as the J/psi with a little more energy, like an atom that's been excited. It turned up ten days later."),
            Found("ups", "Upsilon", 9.460, "1977", "A bottom quark and its antiquark. The two smaller bumps to its right are the same pair with more energy."),
            Found("z", "Z boson", 91.188, "1983", "It carries the weak force. Found at CERN in 1983. The bump always lands at 91.19 GeV, so physicists use it to check their detectors."),
            Found("higgs", "Higgs boson", 125.2, "2012", "The little bump near 125 is the one they built the whole machine for. These collisions alone aren't proof. CMS put them together with the photon pairs and others to be sure."))
    }
}

class Sound(private val app: Application) {
    private var hum: android.media.MediaPlayer? = null; private val pool = android.media.SoundPool.Builder().setMaxStreams(3).build(); private val hit = pool.load(app, R.raw.hit, 1); private val low = pool.load(app, R.raw.low, 1); @Volatile var on = true; private var playing = false
    fun play() { if (!on || playing) return; try { if (hum == null) hum = android.media.MediaPlayer.create(app, R.raw.hum)?.apply { isLooping = true; setVolume(.45f, .45f) }; hum?.start(); playing = true } catch (_: Exception) { } }
    fun pause() { playing = false; try { hum?.pause() } catch (_: Exception) { } }
    fun boom(high: Boolean) { if (on) pool.play(if (high) hit else low, .55f, .55f, 1, 0, 1f) }
    fun stop() { playing = false; hum?.release(); hum = null; pool.release() }
}
