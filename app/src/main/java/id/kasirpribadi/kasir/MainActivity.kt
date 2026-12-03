package id.kasirpribadi.kasir

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.InputType
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.JsResult
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var errorOverlay: LinearLayout
    private lateinit var errorDesc: TextView

    private var fileUploadCallback: ValueCallback<Array<Uri>>? = null

    private val prefs by lazy { getSharedPreferences("kasir_prefs", Context.MODE_PRIVATE) }

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = fileUploadCallback ?: return@registerForActivityResult
        fileUploadCallback = null
        val uris = if (result.resultCode == Activity.RESULT_OK) {
            WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        } else {
            null
        }
        callback.onReceiveValue(uris)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        errorOverlay = findViewById(R.id.errorOverlay)
        errorDesc = findViewById(R.id.errorDesc)

        findViewById<Button>(R.id.btnRetry).setOnClickListener {
            loadSavedServer()
        }
        findViewById<Button>(R.id.btnChangeServer).setOnClickListener {
            showServerDialog(cancelable = true)
        }

        swipeRefresh.setColorSchemeColors(Color.parseColor("#3B82F6"))
        swipeRefresh.setProgressBackgroundColorSchemeColor(Color.parseColor("#0C1833"))
        swipeRefresh.setOnRefreshListener {
            webView.reload()
        }
        swipeRefresh.setOnChildScrollUpCallback { _, _ ->
            webView.scrollY > 0
        }

        webView.setBackgroundColor(Color.parseColor("#050B18"))
        val ws = webView.settings
        ws.javaScriptEnabled = true
        ws.domStorageEnabled = true
        ws.databaseEnabled = true
        ws.allowFileAccess = true
        ws.allowContentAccess = true
        ws.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        ws.cacheMode = WebSettings.LOAD_DEFAULT
        ws.useWideViewPort = true
        ws.loadWithOverviewMode = true

        webView.addJavascriptInterface(AndroidBridge(), "AndroidBridge")

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                swipeRefresh.isRefreshing = false
                injectNativeBridges()
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    swipeRefresh.isRefreshing = false
                    val detail = error?.description?.toString() ?: "Server tidak dapat dijangkau."
                    errorDesc.text = "Alamat: ${getServerUrl()}\n$detail"
                    errorOverlay.visibility = View.VISIBLE
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                fileUploadCallback?.onReceiveValue(null)
                fileUploadCallback = filePathCallback
                return try {
                    val intent = fileChooserParams?.createIntent()
                        ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "*/*"
                        }
                    fileChooserLauncher.launch(intent)
                    true
                } catch (e: Exception) {
                    fileUploadCallback = null
                    Toast.makeText(this@MainActivity, "Gagal membuka pemilih file.", Toast.LENGTH_SHORT).show()
                    false
                }
            }

            override fun onJsConfirm(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?
            ): Boolean {
                AlertDialog.Builder(this@MainActivity)
                    .setMessage(message ?: "")
                    .setPositiveButton("Ya") { _, _ -> result?.confirm() }
                    .setNegativeButton("Batal") { _, _ -> result?.cancel() }
                    .setOnCancelListener { result?.cancel() }
                    .show()
                return true
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (errorOverlay.visibility != View.VISIBLE && webView.canGoBack()) {
                    webView.goBack()
                } else {
                    showExitOrServerDialog()
                }
            }
        })

        val savedUrl = getServerUrl()
        if (savedUrl.isBlank()) {
            showServerDialog(cancelable = false)
        } else {
            loadSavedServer()
        }
    }

    private fun getServerUrl(): String = prefs.getString("server_url", "")?.trim() ?: ""

    private fun saveServerUrl(raw: String): String {
        var url = raw.trim()
        if (url.isNotEmpty() && !url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://$url"
        }
        prefs.edit().putString("server_url", url).apply()
        return url
    }

    private fun loadSavedServer() {
        val url = getServerUrl()
        if (url.isBlank()) {
            showServerDialog(cancelable = false)
            return
        }
        errorOverlay.visibility = View.GONE
        swipeRefresh.isRefreshing = true
        webView.loadUrl(url)
    }

    private fun showServerDialog(cancelable: Boolean) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            hint = "https://nama-server.ts.net"
            setText(getServerUrl())
            setSingleLine(true)
        }
        val pad = (20 * resources.displayMetrics.density).toInt()
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, 0)
            addView(input)
        }

        val builder = AlertDialog.Builder(this)
            .setTitle("Alamat Server Kasir")
            .setMessage("Masukkan alamat server kasir Anda (contoh: https://neo.tail5bf676.ts.net atau http://100.x.x.x:3000).")
            .setView(box)
            .setCancelable(cancelable)
            .setPositiveButton("Simpan & Buka") { _, _ ->
                val saved = saveServerUrl(input.text.toString())
                if (saved.isBlank()) {
                    Toast.makeText(this, "Alamat server tidak boleh kosong.", Toast.LENGTH_SHORT).show()
                    showServerDialog(cancelable)
                } else {
                    loadSavedServer()
                }
            }

        if (cancelable) {
            builder.setNegativeButton("Batal", null)
        }
        builder.show()
    }

    private fun showExitOrServerDialog() {
        AlertDialog.Builder(this)
            .setTitle("Kasir")
            .setMessage("Keluar dari aplikasi atau ubah alamat server?")
            .setPositiveButton("Keluar") { _, _ -> finish() }
            .setNeutralButton("Ganti Server") { _, _ -> showServerDialog(cancelable = true) }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun injectNativeBridges() {
        val script = """
            (function() {
              if (window.__kasirAndroidBridge) return;
              window.__kasirAndroidBridge = true;
              window.print = function() {
                if (window.AndroidBridge && window.AndroidBridge.printPage) {
                  window.AndroidBridge.printPage();
                }
              };
              navigator.share = function(data) {
                return new Promise(function(resolve, reject) {
                  try {
                    if (window.AndroidBridge && window.AndroidBridge.shareText) {
                      window.AndroidBridge.shareText(
                        String((data && data.title) || 'Nota Kasir'),
                        String((data && data.text) || '')
                      );
                      resolve();
                    } else {
                      reject(new Error('Share tidak tersedia'));
                    }
                  } catch (e) {
                    reject(e);
                  }
                });
              };
            })();
        """.trimIndent()
        webView.evaluateJavascript(script, null)
    }

    inner class AndroidBridge {
        @JavascriptInterface
        fun printPage() {
            runOnUiThread {
                val printManager = getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager == null) {
                    Toast.makeText(this@MainActivity, "Layanan cetak tidak tersedia.", Toast.LENGTH_SHORT).show()
                    return@runOnUiThread
                }
                val jobName = "Nota-Kasir-${System.currentTimeMillis()}"
                val adapter = webView.createPrintDocumentAdapter(jobName)
                val attrs = PrintAttributes.Builder()
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()
                printManager.print(jobName, adapter, attrs)
            }
        }

        @JavascriptInterface
        fun shareText(title: String, text: String) {
            runOnUiThread {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, title)
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                startActivity(Intent.createChooser(intent, title.ifBlank { "Bagikan Nota" }))
            }
        }
    }
}
