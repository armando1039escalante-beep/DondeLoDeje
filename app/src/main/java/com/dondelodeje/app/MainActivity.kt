package com.dondelodeje.app

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.util.Base64
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.View
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.exifinterface.media.ExifInterface
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.min

/**
 * ¿Dónde lo dejé? / Where Did I Put It?
 *
 * Native shell: hosts the app interface (assets/www/index.html) in a WebView and
 * gives it native powers through the `window.Android` bridge:
 * speech recognition, text-to-speech, camera, photo picker, backup files and sharing.
 * Everything stays on the device. The app needs no runtime permissions.
 */
class MainActivity : ComponentActivity() {

    private lateinit var root: FrameLayout
    private lateinit var webView: WebView
    private val io = Executors.newSingleThreadExecutor()

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeech: Pair<String, String>? = null

    /** Callback id of the request waiting for an activity result. */
    private var pendingId: String? = null
    private var cameraUri: Uri? = null
    private var pendingExport: String? = null
    private var appDark = false
    private lateinit var pro: ProManager

    // ---------- Activity result launchers ----------

    private val voiceLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            val id = takePending() ?: return@registerForActivityResult
            val text = if (res.resultCode == RESULT_OK) {
                res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            } else null
            if (text.isNullOrBlank()) callback(id, false, "cancelled") else callback(id, true, text)
        }

    private val cameraLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
            val id = takePending() ?: return@registerForActivityResult
            val uri = cameraUri
            if (ok && uri != null) deliverImage(id, uri) else callback(id, false, "cancelled")
        }

    private val pickLauncher =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            val id = takePending() ?: return@registerForActivityResult
            if (uri != null) deliverImage(id, uri) else callback(id, false, "cancelled")
        }

    private val exportLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            val id = takePending() ?: return@registerForActivityResult
            val json = pendingExport
            pendingExport = null
            if (uri == null || json == null) {
                callback(id, false, "cancelled"); return@registerForActivityResult
            }
            io.execute {
                val ok = try {
                    contentResolver.openOutputStream(uri, "wt")?.use { it.write(json.toByteArray(Charsets.UTF_8)) } != null
                } catch (e: Exception) {
                    Log.e(TAG, "export failed", e); false
                }
                callback(id, ok, null)
            }
        }

    private val importLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            val id = takePending() ?: return@registerForActivityResult
            if (uri == null) {
                callback(id, false, "cancelled"); return@registerForActivityResult
            }
            io.execute {
                val text = try {
                    contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                } catch (e: Exception) {
                    Log.e(TAG, "import failed", e); null
                }
                callback(id, text != null, text)
            }
        }

    // ---------- Lifecycle ----------

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appDark = isSystemDark()

        pro = ProManager(this) { isPro ->
            if (::webView.isInitialized) {
                webView.evaluateJavascript("window.__onProChanged && window.__onProChanged($isPro)", null)
            }
        }
        pro.start()

        root = FrameLayout(this)
        webView = WebView(this)
        root.addView(webView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        setContentView(root)
        applyBackground()

        // Keep the interface clear of the status bar, navigation bar and keyboard.
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, max(bars.bottom, ime.bottom))
            WindowInsetsCompat.CONSUMED
        }

        // Serve the bundled interface from a secure https origin (IndexedDB + localStorage work reliably).
        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            textZoom = 100
            setSupportZoom(false)
        }
        webView.overScrollMode = View.OVER_SCROLL_NEVER
        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                assetLoader.shouldInterceptRequest(request.url)

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url
                if (url.host == APP_HOST) return false
                // Any external link opens in the user's browser.
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, url))
                } catch (_: ActivityNotFoundException) {
                }
                return true
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                if (BuildConfig.DEBUG) Log.d(TAG, "${msg.message()} @${msg.lineNumber()}")
                return true
            }
        }
        webView.addJavascriptInterface(WebBridge(), "Android")

        // Back button: let the web app close sheets/dialogs first.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                webView.evaluateJavascript("(window.__onBack && window.__onBack()) ? 'yes' : 'no'") { result ->
                    if (result == null || !result.contains("yes")) {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                        isEnabled = true
                    }
                }
            }
        })

        if (savedInstanceState != null) webView.restoreState(savedInstanceState)
        else webView.loadUrl("https://$APP_HOST/assets/www/index.html")
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // System light/dark mode changed: let the interface follow it (when set to "Auto").
        webView.evaluateJavascript("window.__onSystemTheme && window.__onSystemTheme(${isSystemDark()})", null)
    }

    override fun onResume() {
        super.onResume()
        // Picks up purchases completed outside the app (pending payments, other devices).
        if (::pro.isInitialized) pro.refresh(null)
    }

    override fun onDestroy() {
        pro.end()
        tts?.shutdown()
        tts = null
        io.shutdown()
        webView.destroy()
        super.onDestroy()
    }

    // ---------- Helpers ----------

    private fun isSystemDark(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private fun applyBackground() {
        val bg = if (appDark) Color.parseColor("#0E0C16") else Color.parseColor("#F5F3FB")
        root.setBackgroundColor(bg)
        webView.setBackgroundColor(bg)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !appDark
            isAppearanceLightNavigationBars = !appDark
        }
    }

    private fun takePending(): String? {
        val id = pendingId
        pendingId = null
        return id
    }

    /** Sends a result back to JavaScript: window.__nativeCallback(id, ok, payload). */
    private fun callback(id: String, ok: Boolean, payload: String?) {
        val js = "window.__nativeCallback(${JSONObject.quote(id)}, $ok, ${if (payload == null) "null" else JSONObject.quote(payload)})"
        runOnUiThread { if (!isDestroyed) webView.evaluateJavascript(js, null) }
    }

    private fun startForResult(id: String, launch: () -> Unit) {
        runOnUiThread {
            // A previous request that never returned is answered as cancelled.
            takePending()?.let { callback(it, false, "cancelled") }
            pendingId = id
            try {
                launch()
            } catch (_: ActivityNotFoundException) {
                pendingId = null
                callback(id, false, "unsupported")
            } catch (e: Exception) {
                Log.e(TAG, "launch failed", e)
                pendingId = null
                callback(id, false, "error")
            }
        }
    }

    private fun deliverImage(id: String, uri: Uri) {
        io.execute {
            val data = try {
                loadScaledJpeg(uri, 1280)
            } catch (e: Throwable) {
                Log.e(TAG, "image failed", e); null
            }
            callback(id, data != null, data)
        }
    }

    /** Decodes an image, fixes its rotation, scales it to [maxSide] and returns a JPEG data URL. */
    private fun loadScaledJpeg(uri: Uri, maxSide: Int): String? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null

        val orientation = try {
            contentResolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.postRotate(90f); matrix.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.postRotate(270f); matrix.postScale(-1f, 1f) }
        }
        val scale = min(1f, maxSide.toFloat() / max(decoded.width, decoded.height))
        if (scale < 1f) matrix.postScale(scale, scale)

        val finalBmp = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        val bos = ByteArrayOutputStream()
        finalBmp.compress(Bitmap.CompressFormat.JPEG, 82, bos)
        if (finalBmp !== decoded) finalBmp.recycle()
        decoded.recycle()
        return "data:image/jpeg;base64," + Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
    }

    private fun speakNow(text: String, locale: String) {
        val engine = tts ?: return
        engine.language = Locale.forLanguageTag(locale)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "dld")
    }

    // ---------- JavaScript bridge (window.Android) ----------

    inner class WebBridge {

        @JavascriptInterface
        fun ready() { /* interface loaded */ }

        @JavascriptInterface
        fun isSystemDark(): Boolean = this@MainActivity.isSystemDark()

        @JavascriptInterface
        fun setDarkTheme(dark: Boolean) {
            runOnUiThread {
                appDark = dark
                applyBackground()
            }
        }

        @JavascriptInterface
        fun haptic() {
            runOnUiThread { webView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }
        }

        @JavascriptInterface
        fun startVoice(id: String, locale: String) {
            startForResult(id) {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, locale)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(
                        RecognizerIntent.EXTRA_PROMPT,
                        if (locale.startsWith("es")) "¿Qué guardaste o qué buscas?" else "What did you put away, or what are you looking for?"
                    )
                }
                voiceLauncher.launch(intent)
            }
        }

        @JavascriptInterface
        fun speak(text: String, locale: String) {
            runOnUiThread {
                if (tts == null) {
                    pendingSpeech = text to locale
                    tts = TextToSpeech(this@MainActivity) { status ->
                        ttsReady = status == TextToSpeech.SUCCESS
                        pendingSpeech?.let { (t, l) -> if (ttsReady) speakNow(t, l) }
                        pendingSpeech = null
                    }
                } else if (ttsReady) {
                    speakNow(text, locale)
                } else {
                    pendingSpeech = text to locale
                }
            }
        }

        @JavascriptInterface
        fun takePhoto(id: String) {
            startForResult(id) {
                val dir = File(cacheDir, "photos").apply { mkdirs() }
                val file = File(dir, "capture.jpg")
                val uri = FileProvider.getUriForFile(this@MainActivity, "$packageName.fileprovider", file)
                cameraUri = uri
                cameraLauncher.launch(uri)
            }
        }

        @JavascriptInterface
        fun pickPhoto(id: String) {
            startForResult(id) {
                pickLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }

        @JavascriptInterface
        fun exportBackup(id: String, fileName: String, json: String) {
            startForResult(id) {
                pendingExport = json
                exportLauncher.launch(fileName)
            }
        }

        @JavascriptInterface
        fun importBackup(id: String) {
            startForResult(id) {
                importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            }
        }

        @JavascriptInterface
        fun isPro(): Boolean = pro.isPro

        @JavascriptInterface
        fun getProPrice(): String = pro.price()

        @JavascriptInterface
        fun buyPro(id: String) {
            runOnUiThread { pro.buy { ok, reason -> callback(id, ok, reason) } }
        }

        @JavascriptInterface
        fun restorePro(id: String) {
            runOnUiThread { pro.refresh { ok -> callback(id, ok, null) } }
        }

        @JavascriptInterface
        fun shareText(text: String) {
            runOnUiThread {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                try {
                    startActivity(Intent.createChooser(send, null))
                } catch (_: ActivityNotFoundException) {
                }
            }
        }
    }

    companion object {
        private const val TAG = "DondeLoDeje"
        private const val APP_HOST = "appassets.androidplatform.net"
    }
}
