package com.spyderrex.collider

import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.spyderrex.collider.ui.GameVM
import com.spyderrex.collider.ui.Screen
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class MainActivity : ComponentActivity() {
    private val vm: GameVM by viewModels(); private var view: GLSurfaceView? = null
    override fun onCreate(b: Bundle?) { super.onCreate(b); window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); WindowCompat.setDecorFitsSystemWindows(window, false); hide(); setContent { Screen(vm) { c -> GLSurfaceView(c).apply { setEGLContextClientVersion(3); setEGLConfigChooser(8, 8, 8, 0, 24, 0); preserveEGLContextOnPause = true; setRenderer(Painter(vm)); view = this; val g = this; fun fit(k: Float) { val m = c.resources.displayMetrics; val w = maxOf(m.widthPixels, m.heightPixels); val h = minOf(m.widthPixels, m.heightPixels); val s = k * minOf(1f, 1080f / h); if (s < .99f) g.holder.setFixedSize((w * s).toInt(), (h * s).toInt()) }; fit(vm.share); vm.resize = { k -> g.post { fit(k) } } } } } }
    private fun hide() { WindowInsetsControllerCompat(window, window.decorView).apply { hide(WindowInsetsCompat.Type.systemBars()); systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE } }
    override fun onWindowFocusChanged(f: Boolean) { super.onWindowFocusChanged(f); if (f) hide() }
    private fun two(x0: Float, y0: Float, x1: Float, y1: Float, a0: Float, b0: Float, a1: Float, b1: Float) { val v = window.decorView; val t = android.os.SystemClock.uptimeMillis(); val pp = Array(2) { i -> android.view.MotionEvent.PointerProperties().apply { id = i; toolType = 1 } }
        fun ev(act: Int, n: Int, k: Float, dt: Long) { val c = Array(2) { i -> android.view.MotionEvent.PointerCoords().apply { pressure = 1f; size = 1f; x = if (i == 0) x0 + (a0 - x0) * k else x1 + (a1 - x1) * k; y = if (i == 0) y0 + (b0 - y0) * k else y1 + (b1 - y1) * k } }; val e = android.view.MotionEvent.obtain(t, t + dt, act, n, pp, c, 0, 0, 1f, 1f, 0, 0, 4098, 0); dispatchTouchEvent(e); e.recycle() }
        ev(0, 1, 0f, 0); ev(5 or (1 shl 8), 2, 0f, 10); for (i in 1..20) v.postDelayed({ ev(2, 2, i / 20f, 10 + i * 16L) }, i * 30L); v.postDelayed({ ev(6 or (1 shl 8), 2, 1f, 400); ev(1, 1, 1f, 410) }, 700) }
    override fun onNewIntent(i: android.content.Intent) { super.onNewIntent(i); when (i.getStringExtra("do")) { "a" -> vm.go(com.spyderrex.collider.gl.Place.DETECTOR); "v" -> vm.go(com.spyderrex.collider.gl.Place.VALLEY); "b" -> vm.show(vm.d.of(com.spyderrex.collider.sim.Kind.ZMM)[0]); "in" -> two(900f, 500f, 1000f, 560f, 700f, 400f, 1200f, 660f); "out" -> two(650f, 380f, 1250f, 680f, 900f, 510f, 1000f, 550f); "slide" -> two(900f, 500f, 1000f, 500f, 1150f, 400f, 1250f, 400f) } }
    override fun onResume() { super.onResume(); view?.onResume(); vm.sound.play() }
    override fun onPause() { super.onPause(); view?.onPause(); vm.sound.pause() }
}

private class Painter(val vm: GameVM) : GLSurfaceView.Renderer {
    private var last = 0L; private var bad = 0
    override fun onSurfaceCreated(g: GL10?, c: EGLConfig?) { try { vm.r.created() } catch (e: Throwable) { vm.failed = "This phone's graphics chip couldn't start the game. ${e.message}" } }
    override fun onSurfaceChanged(g: GL10?, w: Int, h: Int) = vm.r.size(w, h)
    override fun onDrawFrame(g: GL10?) { val n = System.nanoTime(); val dt = if (last == 0L) .016 else ((n - last) / 1e9).coerceIn(.001, .1); last = n; try { vm.r.draw(dt); vm.after(dt) } catch (e: Exception) { if (bad++ == 5) vm.failed = e.stackTraceToString().take(700) } }
}
