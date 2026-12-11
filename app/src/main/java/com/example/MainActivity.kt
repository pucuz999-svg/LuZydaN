package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.webkit.WebViewAssetLoader
import com.example.ui.theme.BgObsidian
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeSoft
import com.example.ui.theme.SurfacePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PUBLIC_WEB_APP_URL = "https://pucuz999-svg.github.io/LuZydaN/"
private const val PUBLIC_ADMIN_URL = "https://pucuz999-svg.github.io/LuZydaN/admin"
private const val BUNDLED_WEB_URL = "https://appassets.androidplatform.net/assets/www/index.html"

private enum class WrapperScreenMode {
  SPLASH_LOADING,
  CUSTOM_TAB_HUB,
  EMBEDDED_WEBVIEW,
  OFFLINE_ERROR,
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#0B0E14")),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#0B0E14")),
    )
    setContent {
      MyApplicationTheme {
        LuZydaNWrapperApp()
      }
    }
  }
}

private fun checkInternetConnected(context: Context): Boolean {
  val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
  val network = cm.activeNetwork ?: return false
  val caps = cm.getNetworkCapabilities(network) ?: return false
  return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

private suspend fun isPublicUrlReachable(targetUrl: String): Boolean = withContext(Dispatchers.IO) {
  var conn: HttpURLConnection? = null
  try {
    conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
      requestMethod = "HEAD"
      connectTimeout = 3500
      readTimeout = 3500
      instanceFollowRedirects = true
    }
    val code = conn.responseCode
    code in 200..399
  } catch (_: Exception) {
    false
  } finally {
    conn?.disconnect()
  }
}

private fun launchChromeCustomTab(context: Context, url: String) {
  val darkColors = CustomTabColorSchemeParams.Builder()
    .setToolbarColor(AndroidColor.parseColor("#0B0E14"))
    .setNavigationBarColor(AndroidColor.parseColor("#0B0E14"))
    .setSecondaryToolbarColor(AndroidColor.parseColor("#111622"))
    .build()

  val customTabsIntent = CustomTabsIntent.Builder()
    .setDefaultColorSchemeParams(darkColors)
    .setColorScheme(CustomTabsIntent.COLOR_SCHEME_DARK)
    .setUrlBarHidingEnabled(true)
    .setShowTitle(false)
    .setShareState(CustomTabsIntent.SHARE_STATE_OFF)
    .build()

  try {
    customTabsIntent.launchUrl(context, Uri.parse(url))
  } catch (_: Exception) {
    val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(fallback)
  }
}

private fun saveTextExportToDownloads(
  context: Context,
  filename: String,
  content: String,
  mimeType: String,
): Boolean {
  val safeName = filename.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "fftune-export.json" }
  return try {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val values = ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, safeName)
        put(MediaStore.Downloads.MIME_TYPE, mimeType)
        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
      }
      val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        ?: return false
      context.contentResolver.openOutputStream(uri)?.use { out ->
        out.write(content.toByteArray(Charsets.UTF_8))
      } ?: return false
      true
    } else {
      @Suppress("DEPRECATION")
      val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
      if (!dir.exists()) dir.mkdirs()
      val file = File(dir, safeName)
      FileOutputStream(file).use { out ->
        out.write(content.toByteArray(Charsets.UTF_8))
      }
      true
    }
  } catch (_: Exception) {
    false
  }
}

private class LuZydaNJsBridge(
  private val context: Context,
  private val onOpenCustomTab: (String) -> Unit,
) {
  @JavascriptInterface
  fun isNativeWrapper(): Boolean = true

  @JavascriptInterface
  fun openGoogleLoginInCustomTab(url: String?) {
    val target = url?.takeIf { it.startsWith("https://") } ?: PUBLIC_WEB_APP_URL
    onOpenCustomTab(target)
  }

  @JavascriptInterface
  fun openExternalUrl(url: String?) {
    if (!url.isNullOrBlank()) {
      onOpenCustomTab(url)
    }
  }

  @JavascriptInterface
  fun saveTextFile(filename: String, content: String, mimeType: String?) {
    val ok = saveTextExportToDownloads(
      context,
      filename,
      content,
      mimeType ?: "application/json",
    )
    android.os.Handler(android.os.Looper.getMainLooper()).post {
      Toast.makeText(
        context,
        if (ok) "Saved $filename to Downloads" else "Could not save file to Downloads",
        Toast.LENGTH_SHORT,
      ).show()
    }
  }

  @JavascriptInterface
  fun copyText(text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("FF TUNE", text))
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LuZydaNWrapperApp() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var isOnline by remember { mutableStateOf(checkInternetConnected(context)) }
  var screenMode by remember { mutableStateOf(WrapperScreenMode.SPLASH_LOADING) }
  var webTargetUrl by remember { mutableStateOf(BUNDLED_WEB_URL) }
  var publicSiteLive by remember { mutableStateOf(false) }
  var hasLaunchedInitialCustomTab by remember { mutableStateOf(false) }
  var webLoadingProgress by remember { mutableIntStateOf(0) }
  var webErrorMessage by remember { mutableStateOf<String?>(null) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  // File chooser & camera capture state for WebChromeClient.onShowFileChooser
  var pendingFilePathCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
  var pendingCameraImageUri by remember { mutableStateOf<Uri?>(null) }

  val filePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) { result ->
    val callback = pendingFilePathCallback
    pendingFilePathCallback = null
    if (callback == null) return@rememberLauncherForActivityResult

    if (result.resultCode == Activity.RESULT_OK) {
      val data = result.data
      val uris: Array<Uri>? = when {
        data?.clipData != null -> {
          val clip = data.clipData!!
          Array(clip.itemCount) { idx -> clip.getItemAt(idx).uri }
        }
        data?.data != null -> arrayOf(data.data!!)
        pendingCameraImageUri != null -> arrayOf(pendingCameraImageUri!!)
        else -> null
      }
      callback.onReceiveValue(uris)
    } else {
      callback.onReceiveValue(null)
    }
    pendingCameraImageUri = null
  }

  fun openFileChooserWithOptionalCamera() {
    val captureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
    var cameraUri: Uri? = null
    val hasCameraPermission = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.CAMERA,
    ) == PackageManager.PERMISSION_GRANTED

    if (hasCameraPermission && captureIntent.resolveActivity(context.packageManager) != null) {
      val photoFile = File(context.cacheDir, "fftune_capture_${System.currentTimeMillis()}.jpg")
      cameraUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        photoFile,
      )
      captureIntent.putExtra(MediaStore.EXTRA_OUTPUT, cameraUri)
      captureIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
    }
    pendingCameraImageUri = cameraUri

    val contentIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
      addCategory(Intent.CATEGORY_OPENABLE)
      type = "*/*"
      putExtra(Intent.EXTRA_ALLOW_MULTIPLE, false)
    }

    val chooser = Intent.createChooser(contentIntent, "Select File or Camera").apply {
      if (cameraUri != null) {
        putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(captureIntent))
      }
    }
    filePickerLauncher.launch(chooser)
  }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { _ ->
    openFileChooserWithOptionalCamera()
  }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { _ -> }

  // Request runtime notification permission on Android 13+ when appropriate
  LaunchedEffect(Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }

  // Real-time ConnectivityManager listener
  DisposableEffect(context) {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val callback = object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        isOnline = checkInternetConnected(context)
      }

      override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
        isOnline = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
          caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
      }

      override fun onLost(network: Network) {
        isOnline = checkInternetConnected(context)
      }
    }
    val req = NetworkRequest.Builder()
      .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
      .build()
    try {
      cm?.registerNetworkCallback(req, callback)
    } catch (_: Exception) {
    }
    onDispose {
      try {
        cm?.unregisterNetworkCallback(callback)
      } catch (_: Exception) {
      }
    }
  }

  suspend fun runStartupProbe(autoLaunchCustomTab: Boolean) {
    screenMode = WrapperScreenMode.SPLASH_LOADING
    webErrorMessage = null
    val connected = checkInternetConnected(context)
    isOnline = connected

    delay(550)

    if (!connected) {
      publicSiteLive = false
      screenMode = WrapperScreenMode.OFFLINE_ERROR
      return
    }

    val live = isPublicUrlReachable(PUBLIC_WEB_APP_URL)
    publicSiteLive = live
    if (live) {
      webTargetUrl = PUBLIC_WEB_APP_URL
      screenMode = WrapperScreenMode.CUSTOM_TAB_HUB
      if (autoLaunchCustomTab && !hasLaunchedInitialCustomTab) {
        hasLaunchedInitialCustomTab = true
        launchChromeCustomTab(context, PUBLIC_WEB_APP_URL)
      }
    } else {
      webTargetUrl = BUNDLED_WEB_URL
      screenMode = WrapperScreenMode.EMBEDDED_WEBVIEW
    }
  }

  LaunchedEffect(Unit) {
    runStartupProbe(autoLaunchCustomTab = true)
  }

  BackHandler(enabled = screenMode == WrapperScreenMode.EMBEDDED_WEBVIEW) {
    val wv = webViewRef
    if (wv != null && wv.canGoBack()) {
      wv.goBack()
    } else if (publicSiteLive) {
      screenMode = WrapperScreenMode.CUSTOM_TAB_HUB
    } else {
      (context as? Activity)?.finish()
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(BgObsidian)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding(),
  ) {
    when (screenMode) {
      WrapperScreenMode.SPLASH_LOADING -> {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          BrandLogoMark(large = true)
          Spacer(Modifier.height(10.dp))
          Text(
            text = "Free Fire Sensitivity, FPS & Drag Studio",
            color = TextMuted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(28.dp))
          CircularProgressIndicator(
            color = OrangeAccent,
            trackColor = SurfacePanel,
            modifier = Modifier.size(34.dp),
          )
          Spacer(Modifier.height(14.dp))
          Text(
            text = "Connecting to FF TUNE Studio...",
            color = TextMuted,
            fontSize = 12.sp,
          )
        }
      }

      WrapperScreenMode.OFFLINE_ERROR -> {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Surface(
            color = SurfacePanel,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = OrangeAccent,
                modifier = Modifier.size(44.dp),
              )
              Spacer(Modifier.height(14.dp))
              Text(
                text = "You Are Offline",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
              )
              Spacer(Modifier.height(8.dp))
              Text(
                text = webErrorMessage
                  ?: "An active internet connection is required for Firebase Google login and live Admin sync. You can retry or launch the bundled offline web app.",
                color = TextMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp,
              )
              Spacer(Modifier.height(22.dp))
              Button(
                onClick = {
                  scope.launch { runStartupProbe(autoLaunchCustomTab = true) }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                  containerColor = OrangeAccent,
                  contentColor = BgObsidian,
                ),
                contentPadding = PaddingValues(vertical = 13.dp),
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Retry Connection", fontWeight = FontWeight.SemiBold)
              }
              Spacer(Modifier.height(10.dp))
              OutlinedButton(
                onClick = {
                  webErrorMessage = null
                  webTargetUrl = BUNDLED_WEB_URL
                  screenMode = WrapperScreenMode.EMBEDDED_WEBVIEW
                },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, BorderSlate),
                contentPadding = PaddingValues(vertical = 12.dp),
              ) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = OrangeSoft, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open Bundled Offline App", color = TextPrimary)
              }
            }
          }
        }
      }

      WrapperScreenMode.CUSTOM_TAB_HUB -> {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          BrandLogoMark(large = true)
          Spacer(Modifier.height(8.dp))
          Text(
            text = "Chrome Custom Tabs Web Wrapper",
            color = EmeraldAccent,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(Modifier.height(20.dp))
          Surface(
            color = SurfacePanel,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text = "Google Sign-In & Live Web App",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Your web app runs in full-screen Chrome Custom Tabs so Firebase Google login, real-time Firestore approvals, file uploads, and camera/gallery work cleanly without WebView auth restrictions.",
                color = TextMuted,
                fontSize = 12.sp,
                lineHeight = 18.sp,
              )
              Button(
                onClick = { launchChromeCustomTab(context, PUBLIC_WEB_APP_URL) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                  containerColor = OrangeAccent,
                  contentColor = BgObsidian,
                ),
                contentPadding = PaddingValues(vertical = 13.dp),
              ) {
                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open FF TUNE Studio", fontWeight = FontWeight.Bold)
              }
              OutlinedButton(
                onClick = { launchChromeCustomTab(context, PUBLIC_ADMIN_URL) },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, BorderSlate),
                contentPadding = PaddingValues(vertical = 11.dp),
              ) {
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = OrangeSoft, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open Admin Panel (/admin)", color = TextPrimary)
              }
              OutlinedButton(
                onClick = {
                  webTargetUrl = if (isOnline) PUBLIC_WEB_APP_URL else BUNDLED_WEB_URL
                  screenMode = WrapperScreenMode.EMBEDDED_WEBVIEW
                },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, BorderSlate),
                contentPadding = PaddingValues(vertical = 11.dp),
              ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Use Embedded WebView Mode", color = TextMuted)
              }
            }
          }
        }
      }

      WrapperScreenMode.EMBEDDED_WEBVIEW -> {
        Column(modifier = Modifier.fillMaxSize()) {
          if (!isOnline) {
            Surface(
              color = Color(0xFF3F1D1D),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Offline mode — Firebase sync paused",
                  color = Color(0xFFFCA5A5),
                  fontSize = 11.sp,
                  modifier = Modifier.weight(1f),
                )
                Text(
                  text = "Retry",
                  color = OrangeSoft,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier
                    .clickable { scope.launch { runStartupProbe(autoLaunchCustomTab = true) } }
                    .padding(start = 10.dp, top = 2.dp, bottom = 2.dp),
                )
              }
            }
          }

          if (webLoadingProgress in 1..99) {
            LinearProgressIndicator(
              progress = { webLoadingProgress / 100f },
              color = OrangeAccent,
              trackColor = SurfacePanel,
              modifier = Modifier
                .fillMaxWidth()
                .height(3.dp),
            )
          }

          val assetLoader = remember(context) {
            WebViewAssetLoader.Builder()
              .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
              .build()
          }

          AndroidView(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
            factory = { ctx ->
              WebView(ctx).apply {
                setBackgroundColor(AndroidColor.parseColor("#0B0E14"))
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                settings.apply {
                  javaScriptEnabled = true
                  domStorageEnabled = true
                  databaseEnabled = true
                  allowFileAccess = true
                  allowContentAccess = true
                  loadWithOverviewMode = true
                  useWideViewPort = true
                  setSupportZoom(false)
                  builtInZoomControls = false
                  displayZoomControls = false
                  mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                  mediaPlaybackRequiresUserGesture = false
                }

                addJavascriptInterface(
                  LuZydaNJsBridge(
                    context = ctx,
                    onOpenCustomTab = { targetUrl ->
                      android.os.Handler(android.os.Looper.getMainLooper()).post {
                        launchChromeCustomTab(ctx, targetUrl)
                      }
                    },
                  ),
                  "LuZydaNAndroid",
                )

                webChromeClient = object : WebChromeClient() {
                  override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    webLoadingProgress = newProgress
                  }

                  override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?,
                  ): Boolean {
                    pendingFilePathCallback?.onReceiveValue(null)
                    pendingFilePathCallback = filePathCallback
                    val hasCamera = ContextCompat.checkSelfPermission(
                      ctx,
                      Manifest.permission.CAMERA,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasCamera) {
                      openFileChooserWithOptionalCamera()
                    } else {
                      cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                    return true
                  }
                }

                setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                  if (url.startsWith("http://") || url.startsWith("https://")) {
                    try {
                      val req = DownloadManager.Request(Uri.parse(url)).apply {
                        setMimeType(mimeType)
                        addRequestHeader("User-Agent", userAgent)
                        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                        setTitle(fileName)
                        setDescription("Downloading $fileName")
                        setNotificationVisibility(
                          DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED,
                        )
                        setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                      }
                      val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                      dm?.enqueue(req)
                      Toast.makeText(ctx, "Downloading file...", Toast.LENGTH_SHORT).show()
                    } catch (_: Exception) {
                      launchChromeCustomTab(ctx, url)
                    }
                  }
                }

                webViewClient = object : WebViewClient() {
                  override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?,
                  ): WebResourceResponse? {
                    val uri = request?.url ?: return null
                    if (uri.host == "appassets.androidplatform.net") {
                      return assetLoader.shouldInterceptRequest(uri)
                    }
                    return null
                  }

                  override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                  ): Boolean {
                    val url = request?.url?.toString() ?: return false
                    if (url.startsWith("intent://")) {
                      return try {
                        val intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME).apply {
                          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        if (intent.resolveActivity(ctx.packageManager) != null) {
                          ctx.startActivity(intent)
                        } else {
                          val fallbackUrl = intent.getStringExtra("browser_fallback_url")
                          val pkg = intent.`package`
                          when {
                            !fallbackUrl.isNullOrBlank() -> launchChromeCustomTab(ctx, fallbackUrl)
                            !pkg.isNullOrBlank() -> {
                              val market = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("market://details?id=$pkg"),
                              ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                              ctx.startActivity(market)
                            }
                          }
                        }
                        true
                      } catch (_: Exception) {
                        true
                      }
                    }

                    if (
                      url.startsWith("freefire://") ||
                      url.startsWith("freefiremax://") ||
                      url.startsWith("market://") ||
                      url.startsWith("mailto:") ||
                      url.startsWith("tel:")
                    ) {
                      try {
                        val ext = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        ctx.startActivity(ext)
                      } catch (_: Exception) {
                        Toast.makeText(ctx, "App not installed on this device.", Toast.LENGTH_SHORT).show()
                      }
                      return true
                    }

                    val host = request.url?.host.orEmpty()
                    val isInternal = host == "appassets.androidplatform.net" ||
                      host == "pucuz999-svg.github.io"
                    val isOAuth = url.contains("accounts.google.com") ||
                      url.contains("__/auth/handler")

                    if (isOAuth || !isInternal) {
                      launchChromeCustomTab(ctx, url)
                      return true
                    }
                    return false
                  }

                  override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                  ) {
                    if (request?.isForMainFrame == true && webTargetUrl.startsWith("https://pucuz999-svg.github.io")) {
                      webErrorMessage = error?.description?.toString()
                        ?: "Could not reach FF TUNE web server."
                      screenMode = WrapperScreenMode.OFFLINE_ERROR
                    }
                  }
                }

                loadUrl(webTargetUrl)
                webViewRef = this
              }
            },
            update = { wv ->
              if (wv.url != webTargetUrl && webTargetUrl == BUNDLED_WEB_URL && wv.url?.startsWith("https://appassets.androidplatform.net") != true) {
                wv.loadUrl(webTargetUrl)
              }
            },
          )
        }
      }
    }
  }
}
