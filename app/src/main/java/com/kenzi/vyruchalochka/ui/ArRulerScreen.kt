package com.kenzi.vyruchalochka.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.ar.core.Anchor
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Coordinates2d
import com.google.ar.core.DepthPoint
import com.google.ar.core.Frame
import com.google.ar.core.HitResult
import com.google.ar.core.Plane
import com.google.ar.core.Point
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import com.google.ar.core.exceptions.UnavailableUserDeclinedInstallationException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.sqrt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
data class ArState(
    val tracking: Boolean,
    val points: List<Pair<Float, Float>?>,
    val total: Float?,
    val live: Float?,
    val hasHit: Boolean
)

class ArRenderer(
    private val ctx: Context,
    private val session: Session,
    private val onState: (ArState) -> Unit
) : GLSurfaceView.Renderer {
    private var texId = 0
    private var prog = 0
    private var aPos = 0
    private var aTex = 0
    private var w = 1
    private var h = 1
    private val quad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
        put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)); position(0)
    }
    private val uv = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val anchors = ArrayList<Anchor>()
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var place = false
    @Volatile private var clear = false

    fun requestPlace() { place = true }
    fun requestClear() { clear = true }

    private fun shader(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        return s
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        val t = IntArray(1)
        GLES20.glGenTextures(1, t, 0)
        texId = t[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, texId)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        session.setCameraTextureName(texId)
        val vs = shader(GLES20.GL_VERTEX_SHADER,
            "attribute vec4 a_Position;\nattribute vec2 a_TexCoord;\nvarying vec2 v_TexCoord;\n" +
            "void main() { gl_Position = a_Position; v_TexCoord = a_TexCoord; }")
        val fs = shader(GLES20.GL_FRAGMENT_SHADER,
            "#extension GL_OES_EGL_image_external : require\nprecision mediump float;\n" +
            "varying vec2 v_TexCoord;\nuniform samplerExternalOES sTexture;\n" +
            "void main() { gl_FragColor = texture2D(sTexture, v_TexCoord); }")
        prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        aPos = GLES20.glGetAttribLocation(prog, "a_Position")
        aTex = GLES20.glGetAttribLocation(prog, "a_TexCoord")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        w = width; h = height
        GLES20.glViewport(0, 0, width, height)
        @Suppress("DEPRECATION")
        val rot = (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation
        session.setDisplayGeometry(rot, width, height)
    }

    private fun dist(a: Pose, b: Pose): Float {
        val dx = a.tx() - b.tx(); val dy = a.ty() - b.ty(); val dz = a.tz() - b.tz()
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    private fun centerHit(frame: Frame): HitResult? {
        for (hr in frame.hitTest(w / 2f, h / 2f)) {
            val t = hr.trackable
            if ((t is Plane && t.isPoseInPolygon(hr.hitPose)) || t is Point || t is DepthPoint) return hr
        }
        return null
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        if (texId == 0) return
        val frame: Frame = try { session.update() } catch (e: Exception) { return }
        quad.position(0)
        if (frame.hasDisplayGeometryChanged()) {
            uv.position(0)
            frame.transformCoordinates2d(Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES, quad, Coordinates2d.TEXTURE_NORMALIZED, uv)
        }
        quad.position(0); uv.position(0)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(prog)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, texId)
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 0, quad)
        GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 0, uv)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glEnableVertexAttribArray(aTex)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aTex)

        val cam = frame.camera
        val tracking = cam.trackingState == TrackingState.TRACKING
        if (clear) {
            for (a in anchors) a.detach()
            anchors.clear(); clear = false
        }
        var live: Float? = null
        var hasHit = false
        if (tracking) {
            val hr = centerHit(frame)
            if (hr != null) {
                hasHit = true
                if (anchors.size == 1) live = dist(anchors[0].pose, hr.hitPose)
                if (place) {
                    if (anchors.size >= 2) {
                        for (a in anchors) a.detach()
                        anchors.clear()
                    }
                    anchors.add(hr.createAnchor())
                }
            }
        }
        place = false

        val view = FloatArray(16); val proj = FloatArray(16); val vp = FloatArray(16)
        cam.getViewMatrix(view, 0)
        cam.getProjectionMatrix(proj, 0, 0.05f, 50f)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)
        val pts = ArrayList<Pair<Float, Float>?>()
        for (a in anchors) {
            if (a.trackingState != TrackingState.TRACKING) { pts.add(null); continue }
            val p = a.pose
            val v = floatArrayOf(p.tx(), p.ty(), p.tz(), 1f)
            val o = FloatArray(4)
            Matrix.multiplyMV(o, 0, vp, 0, v, 0)
            if (o[3] <= 0f) pts.add(null)
            else pts.add(Pair((o[0] / o[3] * 0.5f + 0.5f) * w, (1f - (o[1] / o[3] * 0.5f + 0.5f)) * h))
        }
        val total = if (anchors.size == 2) dist(anchors[0].pose, anchors[1].pose) else null
        val st = ArState(tracking, pts, total, live, hasHit)
        main.post { onState(st) }
    }
}

private fun fmtLen(m: Float): String = if (m < 1f) "%.1f см".format(m * 100f) else "%.2f м".format(m)

@Composable
fun ArRulerScreen() {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var camOk by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { camOk = it }
    var session by remember { mutableStateOf<Session?>(null) }
    var renderer by remember { mutableStateOf<ArRenderer?>(null) }
    var msg by remember { mutableStateOf("") }
    var st by remember { mutableStateOf(ArState(false, emptyList(), null, null, false)) }
    val glRef = remember { arrayOfNulls<GLSurfaceView>(1) }

    fun tryCreate() {
        if (session != null || !camOk) return
        val act = ctx as? Activity
        if (act == null) { msg = "Не удалось получить окно приложения"; return }
        try {
            val av = ArCoreApk.getInstance().checkAvailability(ctx)
            if (av == ArCoreApk.Availability.UNSUPPORTED_DEVICE_NOT_CAPABLE) {
                msg = "Этот телефон не поддерживает ARCore"; return
            }
            val ins = ArCoreApk.getInstance().requestInstall(act, true)
            if (ins == ArCoreApk.InstallStatus.INSTALL_REQUESTED) {
                msg = "Нужно установить «Службы Google Play для AR». После установки вернитесь в приложение."; return
            }
            val s = Session(ctx)
            val cfg = Config(s)
            cfg.updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
            cfg.planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
            if (s.isDepthModeSupported(Config.DepthMode.AUTOMATIC)) cfg.depthMode = Config.DepthMode.AUTOMATIC
            s.configure(cfg)
            renderer = ArRenderer(ctx, s) { st = it }
            session = s
            msg = ""
        } catch (e: UnavailableUserDeclinedInstallationException) {
            msg = "Установка ARCore отклонена"
        } catch (e: Exception) {
            msg = "ARCore: " + (e.message ?: e.javaClass.simpleName)
        }
    }

    LaunchedEffect(Unit) { if (!camOk) launcher.launch(Manifest.permission.CAMERA) }
    LaunchedEffect(camOk) { tryCreate() }

    DisposableEffect(owner, session) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> {
                    val s = session
                    if (s == null) tryCreate()
                    else try { s.resume(); glRef[0]?.onResume() } catch (ex: Exception) { msg = "Камера недоступна: " + (ex.message ?: "") }
                }
                Lifecycle.Event.ON_PAUSE -> { glRef[0]?.onPause(); session?.pause() }
                else -> {}
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    DisposableEffect(Unit) {
        onDispose { try { session?.close() } catch (e: Exception) { } }
    }

    val s0 = session
    val r0 = renderer
    Box(Modifier.fillMaxSize()) {
        if (s0 != null && r0 != null) {
            AndroidView(modifier = Modifier.fillMaxSize(), factory = { c ->
                GLSurfaceView(c).apply {
                    preserveEGLContextOnPause = true
                    setEGLContextClientVersion(2)
                    setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                    setRenderer(r0)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glRef[0] = this
                }
            })
            Canvas(Modifier.fillMaxSize()) {
                val c = center
                drawLine(Color.White, Offset(c.x - 40f, c.y), Offset(c.x + 40f, c.y), 3f)
                drawLine(Color.White, Offset(c.x, c.y - 40f), Offset(c.x, c.y + 40f), 3f)
                drawCircle(Color.White, 18f, c, style = Stroke(3f))
                val p = st.points
                if (p.size == 2 && p[0] != null && p[1] != null) {
                    drawLine(Color(0xFFFFEB3B), Offset(p[0]!!.first, p[0]!!.second), Offset(p[1]!!.first, p[1]!!.second), 6f)
                } else if (p.size == 1 && p[0] != null && st.live != null) {
                    drawLine(Color(0xFFFFEB3B), Offset(p[0]!!.first, p[0]!!.second), c, 4f)
                }
                for (q in p) if (q != null) drawCircle(Color(0xFFFFEB3B), 14f, Offset(q.first, q.second))
            }
            Column(Modifier.align(Alignment.BottomCenter).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val total = st.total
                val live = st.live
                val text = when {
                    total != null -> "Расстояние: " + fmtLen(total)
                    live != null -> "До центра: " + fmtLen(live)
                    !st.tracking -> "Медленно двигайте телефон, ищу поверхность…"
                    !st.hasHit -> "Наведите на текстурную поверхность (не на глянец и не на однотонную стену)"
                    st.points.isEmpty() -> "Наведите крест на первую точку и нажмите «Точка»"
                    else -> "Наведите на вторую точку и нажмите «Точка»"
                }
                Text(text, color = Color.White, style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { r0.requestPlace() }) { Text("Точка") }
                    OutlinedButton(onClick = { r0.requestClear() }) { Text("Сброс", color = Color.White) }
                    if (total != null) OutlinedButton(onClick = { Journal.add(ctx, "AR-линейка", fmtLen(total)) }) {
                        Text("В журнал", color = Color.White)
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text("AR-линейка", style = MaterialTheme.typography.titleLarge)
                Text(if (!camOk) "Для работы нужна камера." else if (msg.isEmpty()) "Запуск ARCore…" else msg,
                    style = MaterialTheme.typography.bodyMedium)
                if (!camOk) Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) { Text("Разрешить камеру") }
                else if (msg.isNotEmpty()) Button(onClick = { tryCreate() }) { Text("Повторить") }
            }
        }
    }
}
