package id.akuisal.ultimatewebview;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Icon;
import android.graphics.pdf.PdfDocument;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.biometrics.BiometricPrompt;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.net.http.SslCertificate;
import android.net.http.SslError;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.StatFs;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.CalendarContract;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.view.inputmethod.InputMethodManager;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.HapticFeedbackConstants;

import android.view.View;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.view.ViewGroup.LayoutParams;
import android.webkit.ConsoleMessage;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.SafeBrowsingResponse;
import android.webkit.SslErrorHandler;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.widget.FrameLayout;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.google.appinventor.components.annotations.*;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.runtime.AndroidViewComponent;
import com.google.appinventor.components.runtime.ComponentContainer;
import com.google.appinventor.components.runtime.ActivityResultListener;
import com.google.appinventor.components.runtime.EventDispatcher;
import com.google.appinventor.components.runtime.Form;
import com.google.appinventor.components.runtime.OnPauseListener;
import com.google.appinventor.components.runtime.OnResumeListener;
import com.google.appinventor.components.runtime.util.OnInitializeListener;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * UltimateWebView - The most powerful WebView extension for App Inventor.
 * Optimized for Hybrid Applications with full support for PWA, Hardware APIs,
 * and advanced JS. Bridge name: "app" for JavaScript communication.
 * 
 * @author Akuisal
 */
@DesignerComponent(version = 5, description = "Ultimate WebView v5.0 - The most powerful WebView for Hybrid Apps development in AI2.", category = ComponentCategory.EXTENSION, nonVisible = true, iconName = "images/extension.png")
@SimpleObject(external = true)
@UsesPermissions(permissionNames = "android.permission.INTERNET, android.permission.ACCESS_NETWORK_STATE, android.permission.READ_EXTERNAL_STORAGE, android.permission.WRITE_EXTERNAL_STORAGE, android.permission.CAMERA, android.permission.RECORD_AUDIO, android.permission.ACCESS_FINE_LOCATION, android.permission.VIBRATE, android.permission.POST_NOTIFICATIONS, android.permission.USE_BIOMETRIC")

public class UltimateWebView extends AndroidViewComponent
        implements OnInitializeListener, OnPauseListener, OnResumeListener, ActivityResultListener {

    private final Activity activity;
    private final Context context;
    private final Form form;
    private static final String LOG_TAG = "UltimateWebView";

    // Core UI
    private FrameLayout rootLayout;
    private SwipeRefreshLayout swipeLayout;
    private WebView webView;
    private FrameLayout customViewContainer;
    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;

    // Web Settings
    private WebSettings settings;

    // File & Media Request Codes
    private static final int FILE_CHOOSER_REQUEST_CODE = 18901;
    private static final int PHOTO_CAPTURE_REQUEST_CODE = 18902;
    private static final int VIDEO_CAPTURE_REQUEST_CODE = 18903;
    private static final int GALLERY_PICK_REQUEST_CODE = 18904;
    private ValueCallback<Uri[]> uploadMessageArray;

    // AdBlock & Security
    private boolean ignoreSslErrors = false;

    // State Management
    private final Map<String, Boolean> pendingJsRequests = new HashMap<>();
    private String scriptToInjectAtStart = "";
    private boolean contextMenuEnabled = true;
    private boolean pullToRefreshEnabled = true;
    private boolean isKeyboardVisible = false;

    // Phase 1: State Tracking
    private boolean isLoading = false;
    private String lastUrl = "";
    private String lastTitle = "";
    private boolean geolocationEnabled = true;

    // Phase 4: Lifecycle & Network
    private boolean isAppPaused = false;
    private boolean isNetworkOnline = true;
    private BroadcastReceiver networkReceiver;

    // Sensor Management
    private SensorManager sensorManager;
    private Sensor accelerometerSensor;
    private SensorEventListener sensorEventListener;

    // Phase 4: Mode & Security
    public static final String MODE_WEB_STANDARD = "WEB_STANDARD";
    public static final String MODE_PWA_LOCALHOST = "PWA_LOCALHOST";
    public static final String MODE_TRUSTED_DEV = "TRUSTED_DEV";
    private String currentWebViewMode = MODE_WEB_STANDARD;
    private boolean strictBridgeValidation = true;

    private String customErrorPage = "";
    private boolean backgroundMediaEnabled = true;
    private String cspHeader = "";
    private BroadcastReceiver downloadReceiver;
    private Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean bridgeAttached = false;

    // Modular Architecture Components (v6)
    // Modular Architecture Components (v6)
    private AssetLoaderHelper assetLoaderHelper;
    private BridgeProtocol bridgeProtocol;
    private CommandRouter commandRouter;
    private OriginWhitelist originWhitelist;
    private DeepLinkRouter deepLinkRouter;
    private PerformanceMonitor performanceMonitor;

    public UltimateWebView(ComponentContainer container) {
        super(container);
        this.activity = (Activity) container.$context();
        this.context = container.$context();
        this.form = container.$form();

        initializeViews();
        initializeModules();
        container.$add(this);

        form.registerForOnPause(this);
        form.registerForOnResume(this);
        form.registerForActivityResult(this);

        registerNetworkReceiver();

        if (container instanceof com.google.appinventor.components.runtime.Form) {
            ((com.google.appinventor.components.runtime.Form) container).registerForOnInitialize(this);
        }
    }

    private void initializeModules() {
        assetLoaderHelper = new AssetLoaderHelper(context);
        originWhitelist = new OriginWhitelist();
        deepLinkRouter = new DeepLinkRouter(context);

        commandRouter = new CommandRouter(context);
        commandRouter.setCallback(createRouterCallback());

        bridgeProtocol = new BridgeProtocol(createBridgeCallback());
        bridgeProtocol.setStrictOriginValidation(true); // Default to true for PWA/Security

        // After WebView exists (order fixed)
        bridgeProtocol.setWebView(webView);
        performanceMonitor = new PerformanceMonitor(webView);
    }

    private CommandRouterCallback createRouterCallback() {
        return new CommandRouterCallback() {
            @Override
            public void onCommandExecuted(String module, String action, JSONObject result, String requestId) {
                if (bridgeProtocol != null && requestId != null && !requestId.isEmpty()) {
                    bridgeProtocol.sendResponse(requestId, "success", result);
                }
            }

            @Override
            public void onCommandError(String module, String action, String error, String requestId) {
                Log.w(LOG_TAG, "Command error: " + module + "." + action + " - " + error);
                if (bridgeProtocol != null && requestId != null && !requestId.isEmpty()) {
                    bridgeProtocol.sendResponse(requestId, "error", error);
                }
            }

            @Override
            public void onEventFired(String eventName, JSONObject data) {
                if (bridgeProtocol != null) {
                    bridgeProtocol.emitEvent(eventName, data);
                }
            }
        };
    }

    private BridgeCallback createBridgeCallback() {
        return new BridgeCallback() {
            @Override
            public void onMessageReceived(String module, String action, JSONObject params, String requestId) {
                commandRouter.route(module, action, params, requestId);
            }

            @Override
            public void onResponseReady(String requestId, JSONObject result) {
                OnJavaScriptResult(requestId, result.toString());
            }

            @Override
            public void onBridgeError(String message) {
                Log.e(LOG_TAG, "Bridge error: " + message);
            }
        };
    }

    private void initializeViews() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            WebView.enableSlowWholeDocumentDraw();
        }

        rootLayout = new FrameLayout(context);
        rootLayout.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        webView = new WebView(context) {
            @Override
            protected void onScrollChanged(int l, int t, int oldl, int oldt) {
                super.onScrollChanged(l, t, oldl, oldt);
                OnScrollChanged(l, t, oldl, oldt);
            }
        };

        webView.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        setupWebViewSettings(webView);

        // Set up WebViewAssetLoader for API 21+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            // Placeholder for asset loader logic if needed
        }

        swipeLayout = new SwipeRefreshLayout(context);
        swipeLayout.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        swipeLayout.addView(webView);
        rootLayout.addView(swipeLayout);

        // Custom View for Fullscreen
        customViewContainer = new FrameLayout(context);
        customViewContainer.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        customViewContainer.setVisibility(View.GONE);
        rootLayout.addView(customViewContainer);
        rootLayout.bringChildToFront(customViewContainer);

        webView.setWebViewClient(new UltimateWebViewClient());
        webView.setWebChromeClient(new UltimateChromeClient());
        webView.setDownloadListener(new UltimateDownloadListener());

        // Conditional JSBridge attachment follows modern origin discipline
        // It is NO LONGER auto-attached here. It is attached in onPageFinished or via
        // explicit API.

        webView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                WebView.HitTestResult result = webView.getHitTestResult();
                OnLongClick(result.getType(), result.getExtra());
                return !contextMenuEnabled;
            }
        });

        registerDownloadReceiver();

        // Enable remote debugging for development
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            WebView.setWebContentsDebuggingEnabled(true);
        }
    }

    private void setupWebViewSettings(WebView targetWebView) {
        WebSettings s = targetWebView.getSettings();
        this.settings = s;

        // Force Secure Defaults (Deny by Default)
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        s.setAllowContentAccess(false);
        s.setGeolocationEnabled(false);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        }

        // UX Defaults
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setMediaPlaybackRequiresUserGesture(true);

        // Geolocation Persistence
        String filesPath = context.getFilesDir().getAbsolutePath();
        s.setGeolocationDatabasePath(filesPath);

        // Safe Browsing (API 27+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            s.setSafeBrowsingEnabled(true);
        }

        // Apply Default Mode
        SetWebViewMode(MODE_WEB_STANDARD);
    }

    @SimpleFunction(description = "Set the WebView operation mode: WEB_STANDARD, PWA_LOCALHOST, or TRUSTED_DEV.")
    public void SetWebViewMode(String mode) {
        if (settings == null)
            return;
        this.currentWebViewMode = mode;

        if (mode.equalsIgnoreCase(MODE_WEB_STANDARD)) {
            // Chrome-like standard
            settings.setAllowFileAccess(false);
            settings.setAllowFileAccessFromFileURLs(false);
            settings.setAllowUniversalAccessFromFileURLs(false);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
            }
            if (bridgeProtocol != null) {
                bridgeProtocol.setStrictOriginValidation(true);
            }
        } else if (mode.equalsIgnoreCase(MODE_PWA_LOCALHOST)) {
            // Hybrid/PWA optimized
            settings.setAllowFileAccess(false);
            settings.setAllowFileAccessFromFileURLs(false);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
            }
            if (bridgeProtocol != null) {
                bridgeProtocol.setStrictOriginValidation(true);
                // Note: Whitelist is pre-populated with localhost in its constructor
            }
        } else if (mode.equalsIgnoreCase(MODE_TRUSTED_DEV)) {
            // Development/Power user mode
            settings.setAllowFileAccess(true);
            settings.setAllowFileAccessFromFileURLs(true);
            settings.setAllowUniversalAccessFromFileURLs(true);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
            }
            if (bridgeProtocol != null) {
                bridgeProtocol.setStrictOriginValidation(false);
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                WebView.setWebContentsDebuggingEnabled(true);
            }
        }

        Log.i(LOG_TAG, "WebView Mode changed to: " + mode);
    }

    @SimpleFunction(description = "Explicitly enable or disable file scheme (file://) access.")
    public void EnableFileSchemeAccess(boolean enabled) {
        if (settings != null) {
            settings.setAllowFileAccess(enabled);
            settings.setAllowContentAccess(enabled);
        }
    }

    @SimpleFunction(description = "Explicitly enable or disable mixed content (HTTP in HTTPS).")
    public void EnableMixedContent(boolean enabled) {
        if (settings != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            settings.setMixedContentMode(
                    enabled ? WebSettings.MIXED_CONTENT_ALWAYS_ALLOW : WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        }
    }

    @SimpleFunction(description = "Enable or disable strict origin validation for the JS Bridge.")
    public void EnableBridgeStrictOriginValidation(boolean enabled) {
        this.strictBridgeValidation = enabled;
        if (bridgeProtocol != null) {
            bridgeProtocol.setStrictOriginValidation(enabled);
        }
    }

    @SimpleFunction(description = "Explicitly enable the JS Bridge (if not already enabled by current mode/origin).")
    public void EnableJsBridge(boolean enable) {
        if (enable && !bridgeAttached && webView != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    webView.addJavascriptInterface(new JSBridge(), "app");
                    bridgeAttached = true;
                    Log.i(LOG_TAG, "JSBridge attached.");
                }
            });
        }
    }

    @SimpleFunction(description = "Add a trusted origin for the JS Bridge (e.g., 'example.com' or 'localhost').")
    public void AddTrustedOrigin(String origin) {
        if (originWhitelist != null) {
            originWhitelist.addOrigin(origin);
        }
    }

    @SimpleFunction(description = "Enable or disable JavaScript.")
    public void EnableJavaScript(boolean enabled) {
        if (settings != null) {
            settings.setJavaScriptEnabled(enabled);
        }
    }

    @SimpleFunction(description = "Ignore or respect SSL errors. Use with caution!")
    public void IgnoreSSLErrors(boolean ignore) {
        this.ignoreSslErrors = ignore;
    }

    @Override
    public View getView() {
        return rootLayout;
    }

    @Override
    public void onInitialize() {
        // Initialization logic if needed
    }

    /**
     * Helper to determine if the app is running in the MIT AI2 Companion.
     */
    private boolean isCompanion() {
        String pkg = context.getPackageName().toLowerCase();
        return pkg.contains("companion") || pkg.contains("kompanion") || pkg.startsWith("edu.mit.appinventor");
    }

    /**
     * Resolves the correct path for assets whether in APK or Companion.
     * 
     * @param fileName The name of the asset file.
     * @return The full path to the asset.
     */
    @SimpleFunction(description = "Returns the correct path for an asset file, handling both APK and Companion environments automatically.")
    public String GetAssetPath(String fileName) {
        if (fileName == null || fileName.isEmpty())
            return "";

        // Strategy 1: Attempt to load from APK Assets (Native AssetManager)
        // This works for compiled APKs and some Companions that map assets correctly.
        try {
            java.io.InputStream stream = context.getAssets().open(fileName);
            stream.close();
            return "file:///android_asset/" + fileName;
        } catch (IOException e) {
            // Not found in APK assets, continue probing
        }

        // Strategy 2: Probe File System (Companion / Emulators)

        // 2a. App Specific Directory (Scoped Storage / Modern Companion)
        // Path:
        // /storage/emulated/0/Android/data/<package_name>/files/AppInventor/assets/
        File asdPath = new File(context.getExternalFilesDir(null), "AppInventor/assets/" + fileName);
        if (asdPath.exists())
            return "file://" + asdPath.getAbsolutePath();

        // 2b. Legacy External Storage (Old Companion)
        // Path: /storage/emulated/0/AppInventor/assets/
        File legacyPath = new File(Environment.getExternalStorageDirectory(), "AppInventor/assets/" + fileName);
        if (legacyPath.exists())
            return "file://" + legacyPath.getAbsolutePath();

        // 2c. Direct Files Dir (Rare but possible)
        File filesPath = new File(context.getFilesDir(), fileName);
        if (filesPath.exists())
            return "file://" + filesPath.getAbsolutePath();

        // Fallback: If nothing found, return a safe default that WebView handles
        // (usually 404 or empty)
        // Returning android_asset is safer as a final fallback for release builds
        return "file:///android_asset/" + fileName;
    }

    // ---------- Properties ----------

    @DesignerProperty(editorType = "boolean", defaultValue = "False")
    @SimpleProperty(description = "If enabled, SSL errors will be ignored. USE WITH CAUTION.", category = PropertyCategory.BEHAVIOR)
    public void IgnoreSslErrors(boolean ignore) {
        this.ignoreSslErrors = ignore;
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Enable or disable Google Safe Browsing.", category = PropertyCategory.BEHAVIOR)
    public void SafeBrowsingEnabled(boolean enabled) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            settings.setSafeBrowsingEnabled(enabled);
        }
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean SafeBrowsingEnabled() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            return settings.getSafeBrowsingEnabled();
        }
        return false;
    }

    @DesignerProperty(editorType = "string", defaultValue = "")
    @SimpleProperty(description = "JavaScript code to be injected automatically every time a new page starts loading.", category = PropertyCategory.BEHAVIOR)
    public void InjectScriptAtStart(String script) {
        this.scriptToInjectAtStart = script;
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public String InjectScriptAtStart() {
        return this.scriptToInjectAtStart;
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "False")
    @SimpleProperty(description = "Enable pull-to-refresh functionality.", category = PropertyCategory.BEHAVIOR)
    public void PullToRefreshEnabled(boolean enabled) {
        this.pullToRefreshEnabled = enabled;
        if (swipeLayout != null) {
            swipeLayout.setEnabled(enabled);
        }
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean PullToRefreshEnabled() {
        return this.pullToRefreshEnabled;
    }

    @DesignerProperty(editorType = "string", defaultValue = "")
    @SimpleProperty(description = "The HTML content to show when a page fails to load.", category = PropertyCategory.BEHAVIOR)
    public void CustomErrorPage(String html) {
        this.customErrorPage = html;
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public String CustomErrorPage() {
        return this.customErrorPage;
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Enable or disable the long-click context menu (copy, paste, etc.).", category = PropertyCategory.BEHAVIOR)
    public void ContextMenuEnabled(boolean enabled) {
        this.contextMenuEnabled = enabled;
        webView.setLongClickable(enabled);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean ContextMenuEnabled() {
        return this.contextMenuEnabled;
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Enable media playback without user gesture (Background/Autoplay support).", category = PropertyCategory.BEHAVIOR)
    public void BackgroundMediaEnabled(boolean enabled) {
        this.backgroundMediaEnabled = enabled;
        settings.setMediaPlaybackRequiresUserGesture(!enabled);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean BackgroundMediaEnabled() {
        return this.backgroundMediaEnabled;
    }

    @DesignerProperty(editorType = "string", defaultValue = "")
    @SimpleProperty(description = "Set a custom User-Agent string for the WebView.", category = PropertyCategory.BEHAVIOR)
    public void UserAgent(String ua) {
        if (ua != null && !ua.isEmpty()) {
            settings.setUserAgentString(ua);
        }
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public String UserAgent() {
        return settings.getUserAgentString();
    }

    // ---------- Phase 1: Essential WebSettings----------

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Enable or disable JavaScript execution.", category = PropertyCategory.BEHAVIOR)
    public void JavaScriptEnabled(boolean enabled) {
        settings.setJavaScriptEnabled(enabled);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean JavaScriptEnabled() {
        return settings.getJavaScriptEnabled();
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Enable or disable DOM storage (LocalStorage, SessionStorage).", category = PropertyCategory.BEHAVIOR)
    public void DomStorageEnabled(boolean enabled) {
        settings.setDomStorageEnabled(enabled);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean DomStorageEnabled() {
        return settings.getDomStorageEnabled();
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Enable or disable Web SQL Database.", category = PropertyCategory.BEHAVIOR)
    public void DatabaseEnabled(boolean enabled) {
        settings.setDatabaseEnabled(enabled);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean DatabaseEnabled() {
        return settings.getDatabaseEnabled();
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Enable or disable Geolocation API.", category = PropertyCategory.BEHAVIOR)
    public void GeolocationEnabled(boolean enabled) {
        this.geolocationEnabled = enabled;
        settings.setGeolocationEnabled(enabled);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean GeolocationEnabled() {
        return this.geolocationEnabled;
    }

    @DesignerProperty(editorType = "integer", defaultValue = "100")
    @SimpleProperty(description = "Set text zoom level (percentage, default 100).", category = PropertyCategory.BEHAVIOR)
    public void TextZoom(int percent) {
        settings.setTextZoom(percent);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public int TextZoom() {
        return settings.getTextZoom();
    }

    @DesignerProperty(editorType = "choice", defaultValue = "LOAD_DEFAULT", editorArgs = { "LOAD_DEFAULT",
            "LOAD_CACHE_ELSE_NETWORK", "LOAD_NO_CACHE", "LOAD_CACHE_ONLY" })
    @SimpleProperty(description = "Set cache mode for offline PWA support.", category = PropertyCategory.BEHAVIOR)
    public void CacheMode(String mode) {
        int cacheMode = WebSettings.LOAD_DEFAULT;
        switch (mode) {
            case "LOAD_CACHE_ELSE_NETWORK":
                cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK;
                break;
            case "LOAD_NO_CACHE":
                cacheMode = WebSettings.LOAD_NO_CACHE;
                break;
            case "LOAD_CACHE_ONLY":
                cacheMode = WebSettings.LOAD_CACHE_ONLY;
                break;
        }
        settings.setCacheMode(cacheMode);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public String CacheMode() {
        int mode = settings.getCacheMode();
        switch (mode) {
            case WebSettings.LOAD_CACHE_ELSE_NETWORK:
                return "LOAD_CACHE_ELSE_NETWORK";
            case WebSettings.LOAD_NO_CACHE:
                return "LOAD_NO_CACHE";
            case WebSettings.LOAD_CACHE_ONLY:
                return "LOAD_CACHE_ONLY";
            default:
                return "LOAD_DEFAULT";
        }
    }

    @DesignerProperty(editorType = "choice", defaultValue = "ALWAYS_ALLOW", editorArgs = { "ALWAYS_ALLOW",
            "NEVER_ALLOW", "COMPATIBILITY_MODE" })
    @SimpleProperty(description = "Set mixed content mode (HTTP content in HTTPS pages).", category = PropertyCategory.BEHAVIOR)
    public void MixedContentMode(String mode) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            int mixedMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW;
            switch (mode) {
                case "NEVER_ALLOW":
                    mixedMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW;
                    break;
                case "COMPATIBILITY_MODE":
                    mixedMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE;
                    break;
            }
            settings.setMixedContentMode(mixedMode);
        }
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public String MixedContentMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            int mode = settings.getMixedContentMode();
            switch (mode) {
                case WebSettings.MIXED_CONTENT_NEVER_ALLOW:
                    return "NEVER_ALLOW";
                case WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE:
                    return "COMPATIBILITY_MODE";
                default:
                    return "ALWAYS_ALLOW";
            }
        }
        return "ALWAYS_ALLOW";
    }

    // ---------- Phase 2: Layout & Viewport Settings ----------

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Enable wide viewport for better desktop site rendering.", category = PropertyCategory.BEHAVIOR)
    public void UseWideViewPort(boolean use) {
        settings.setUseWideViewPort(use);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean UseWideViewPort() {
        return settings.getUseWideViewPort();
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Load page with overview mode (zoomed out to fit screen).", category = PropertyCategory.BEHAVIOR)
    public void LoadWithOverviewMode(boolean load) {
        settings.setLoadWithOverviewMode(load);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean LoadWithOverviewMode() {
        return settings.getLoadWithOverviewMode();
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Enable pinch-to-zoom functionality.", category = PropertyCategory.BEHAVIOR)
    public void SupportZoom(boolean support) {
        settings.setSupportZoom(support);
        settings.setBuiltInZoomControls(support);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean SupportZoom() {
        return settings.supportZoom();
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "False")
    @SimpleProperty(description = "Show on-screen zoom controls.", category = PropertyCategory.BEHAVIOR)
    public void DisplayZoomControls(boolean display) {
        settings.setDisplayZoomControls(display);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean DisplayZoomControls() {
        return settings.getDisplayZoomControls();
    }

    @DesignerProperty(editorType = "choice", defaultValue = "NORMAL", editorArgs = { "NORMAL", "SINGLE_COLUMN",
            "NARROW_COLUMNS" })
    @SimpleProperty(description = "Set layout algorithm for text wrapping.", category = PropertyCategory.BEHAVIOR)
    public void LayoutAlgorithm(String algorithm) {
        WebSettings.LayoutAlgorithm algo = WebSettings.LayoutAlgorithm.NORMAL;
        switch (algorithm) {
            case "SINGLE_COLUMN":
                algo = WebSettings.LayoutAlgorithm.SINGLE_COLUMN;
                break;
            case "NARROW_COLUMNS":
                algo = WebSettings.LayoutAlgorithm.NARROW_COLUMNS;
                break;
        }
        settings.setLayoutAlgorithm(algo);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public String LayoutAlgorithm() {
        WebSettings.LayoutAlgorithm algo = settings.getLayoutAlgorithm();
        if (algo == WebSettings.LayoutAlgorithm.SINGLE_COLUMN)
            return "SINGLE_COLUMN";
        if (algo == WebSettings.LayoutAlgorithm.NARROW_COLUMNS)
            return "NARROW_COLUMNS";
        return "NORMAL";
    }

    @DesignerProperty(editorType = "integer", defaultValue = "0")
    @SimpleProperty(description = "Set initial zoom scale (0 = default, 100 = 100%).", category = PropertyCategory.BEHAVIOR)
    public void InitialScale(int scale) {
        webView.setInitialScale(scale);
    }

    // ---------- Phase 2: Font & Text Settings ----------

    @DesignerProperty(editorType = "choice", defaultValue = "NORMAL", editorArgs = { "SMALLEST", "SMALLER", "NORMAL",
            "LARGER", "LARGEST" })
    @SimpleProperty(description = "Set default font size category.", category = PropertyCategory.BEHAVIOR)
    public void FontSize(String size) {
        WebSettings.TextSize textSize = WebSettings.TextSize.NORMAL;
        switch (size) {
            case "SMALLEST":
                textSize = WebSettings.TextSize.SMALLEST;
                break;
            case "SMALLER":
                textSize = WebSettings.TextSize.SMALLER;
                break;
            case "LARGER":
                textSize = WebSettings.TextSize.LARGER;
                break;
            case "LARGEST":
                textSize = WebSettings.TextSize.LARGEST;
                break;
        }
        settings.setTextSize(textSize);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public String FontSize() {
        WebSettings.TextSize size = settings.getTextSize();
        if (size == WebSettings.TextSize.SMALLEST)
            return "SMALLEST";
        if (size == WebSettings.TextSize.SMALLER)
            return "SMALLER";
        if (size == WebSettings.TextSize.LARGER)
            return "LARGER";
        if (size == WebSettings.TextSize.LARGEST)
            return "LARGEST";
        return "NORMAL";
    }

    @DesignerProperty(editorType = "string", defaultValue = "sans-serif")
    @SimpleProperty(description = "Set standard font family.", category = PropertyCategory.BEHAVIOR)
    public void StandardFontFamily(String font) {
        settings.setStandardFontFamily(font);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public String StandardFontFamily() {
        return settings.getStandardFontFamily();
    }

    @DesignerProperty(editorType = "string", defaultValue = "serif")
    @SimpleProperty(description = "Set serif font family.", category = PropertyCategory.BEHAVIOR)
    public void SerifFontFamily(String font) {
        settings.setSerifFontFamily(font);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public String SerifFontFamily() {
        return settings.getSerifFontFamily();
    }

    @DesignerProperty(editorType = "string", defaultValue = "sans-serif")
    @SimpleProperty(description = "Set sans-serif font family.", category = PropertyCategory.BEHAVIOR)
    public void SansSerifFontFamily(String font) {
        settings.setSansSerifFontFamily(font);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public String SansSerifFontFamily() {
        return settings.getSansSerifFontFamily();
    }

    @DesignerProperty(editorType = "string", defaultValue = "monospace")
    @SimpleProperty(description = "Set monospace (fixed-width) font family.", category = PropertyCategory.BEHAVIOR)
    public void FixedFontFamily(String font) {
        settings.setFixedFontFamily(font);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public String FixedFontFamily() {
        return settings.getFixedFontFamily();
    }

    @DesignerProperty(editorType = "integer", defaultValue = "16")
    @SimpleProperty(description = "Set default font size in pixels.", category = PropertyCategory.BEHAVIOR)
    public void DefaultFontSize(int size) {
        settings.setDefaultFontSize(size);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public int DefaultFontSize() {
        return settings.getDefaultFontSize();
    }

    @DesignerProperty(editorType = "integer", defaultValue = "13")
    @SimpleProperty(description = "Set default fixed font size in pixels.", category = PropertyCategory.BEHAVIOR)
    public void DefaultFixedFontSize(int size) {
        settings.setDefaultFixedFontSize(size);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public int DefaultFixedFontSize() {
        return settings.getDefaultFixedFontSize();
    }

    @DesignerProperty(editorType = "integer", defaultValue = "8")
    @SimpleProperty(description = "Set minimum font size in pixels.", category = PropertyCategory.BEHAVIOR)
    public void MinimumFontSize(int size) {
        settings.setMinimumFontSize(size);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public int MinimumFontSize() {
        return settings.getMinimumFontSize();
    }

    // ---------- Phase 2: Content & Media Settings ----------

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Automatically load images from network.", category = PropertyCategory.BEHAVIOR)
    public void LoadImagesAutomatically(boolean load) {
        settings.setLoadsImagesAutomatically(load);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean LoadImagesAutomatically() {
        return settings.getLoadsImagesAutomatically();
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "False")
    @SimpleProperty(description = "Block loading of images from network (offline mode).", category = PropertyCategory.BEHAVIOR)
    public void BlockNetworkImage(boolean block) {
        settings.setBlockNetworkImage(block);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean BlockNetworkImage() {
        return settings.getBlockNetworkImage();
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "False")
    @SimpleProperty(description = "Block all network loads (complete offline mode).", category = PropertyCategory.BEHAVIOR)
    public void BlockNetworkLoads(boolean block) {
        settings.setBlockNetworkLoads(block);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean BlockNetworkLoads() {
        return settings.getBlockNetworkLoads();
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Allow JavaScript to open new windows automatically.", category = PropertyCategory.BEHAVIOR)
    public void JavaScriptCanOpenWindowsAutomatically(boolean can) {
        settings.setJavaScriptCanOpenWindowsAutomatically(can);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean JavaScriptCanOpenWindowsAutomatically() {
        return settings.getJavaScriptCanOpenWindowsAutomatically();
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Support multiple windows and tabs.", category = PropertyCategory.BEHAVIOR)
    public void SupportMultipleWindows(boolean support) {
        settings.setSupportMultipleWindows(support);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean SupportMultipleWindows() {
        return settings.supportMultipleWindows();
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Allow access to file:// URLs.", category = PropertyCategory.BEHAVIOR)
    public void AllowFileAccess(boolean allow) {
        settings.setAllowFileAccess(allow);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean AllowFileAccess() {
        return settings.getAllowFileAccess();
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Allow access to content:// URLs.", category = PropertyCategory.BEHAVIOR)
    public void AllowContentAccess(boolean allow) {
        settings.setAllowContentAccess(allow);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean AllowContentAccess() {
        return settings.getAllowContentAccess();
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Allow file access from file URLs (required for local HTML apps).", category = PropertyCategory.BEHAVIOR)
    public void AllowFileAccessFromFileURLs(boolean allow) {
        settings.setAllowFileAccessFromFileURLs(allow);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean AllowFileAccessFromFileURLs() {
        return settings.getAllowFileAccessFromFileURLs();
    }

    // ---------- Phase 2: Storage & Data Settings ----------

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Save form data for autofill.", category = PropertyCategory.BEHAVIOR)
    public void SaveFormData(boolean save) {
        settings.setSaveFormData(save);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean SaveFormData() {
        return settings.getSaveFormData();
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "False")
    @SimpleProperty(description = "Save passwords (deprecated, use with caution).", category = PropertyCategory.BEHAVIOR)
    public void SavePassword(boolean save) {
        settings.setSavePassword(save);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean SavePassword() {
        return settings.getSavePassword();
    }

    @DesignerProperty(editorType = "string", defaultValue = "UTF-8")
    @SimpleProperty(description = "Set default text encoding.", category = PropertyCategory.BEHAVIOR)
    public void DefaultTextEncoding(String encoding) {
        settings.setDefaultTextEncodingName(encoding);
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public String DefaultTextEncoding() {
        return settings.getDefaultTextEncodingName();
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "WebView needs initial focus.", category = PropertyCategory.BEHAVIOR)
    public void NeedInitialFocus(boolean need) {
        settings.setNeedInitialFocus(need);
    }

    @DesignerProperty(editorType = "integer", defaultValue = "0")
    @SimpleProperty(description = "Force dark mode (0=off, 1=on, 2=auto). API 29+.", category = PropertyCategory.BEHAVIOR)
    public void ForceDark(int mode) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            settings.setForceDark(mode);
        }
    }

    // ---------- Phase 2: Rendering & Performance Settings ----------

    @DesignerProperty(editorType = "boolean", defaultValue = "False")
    @SimpleProperty(description = "Enable smooth transition between pages.", category = PropertyCategory.BEHAVIOR)
    public void EnableSmoothTransition(boolean enable) {
        settings.setEnableSmoothTransition(enable);
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Use hardware acceleration for rendering.", category = PropertyCategory.BEHAVIOR)
    public void HardwareAccelerated(boolean enabled) {
        if (enabled) {
            webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        } else {
            webView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }
    }

    @SimpleProperty(category = PropertyCategory.BEHAVIOR)
    public boolean HardwareAccelerated() {
        return webView.getLayerType() == View.LAYER_TYPE_HARDWARE;
    }

    @SimpleFunction(description = "Sends a success response back to the JavaScript bridge.")
    public void JsBridgeSendResponse(String requestId, String dataJson) {
        if (bridgeProtocol != null) {
            try {
                JSONObject data = new JSONObject(dataJson);
                bridgeProtocol.sendResponse(requestId, "success", data);
            } catch (JSONException e) {
                Log.e(LOG_TAG, "SendSuccessResponse: JSON Error", e);
                // Optionally send an error response if dataJson is invalid
            }
        }
    }

    @SimpleFunction(description = "Sends an error response back to the JavaScript bridge.")
    public void JsBridgeSendError(String requestId, String errorCode, String errorMessage) {
        if (bridgeProtocol != null) {
            try {
                JSONObject errorData = new JSONObject();
                errorData.put("code", errorCode);
                errorData.put("message", errorMessage);
                bridgeProtocol.sendResponse(requestId, "error", errorData);
            } catch (JSONException e) {
                Log.e(LOG_TAG, "SendErrorResponse: JSON Error", e);
            }
        }
    }

    @SimpleFunction(description = "Load a URL into the WebView.")
    public void LoadUrl(String url) {
        if (url == null || url.isEmpty())
            return;
        webView.loadUrl(url);
    }

    @SimpleFunction(description = "Load HTML content directly.")
    public void LoadHtml(String html, String baseUrl) {
        webView.loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", null);
    }

    @SimpleFunction(description = "Evaluate JavaScript code in the current page.")
    public void RunJavaScript(final String script) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                    webView.evaluateJavascript(script, null);
                } else {
                    webView.loadUrl("javascript:" + script);
                }
            }
        });
    }

    @SimpleFunction(description = "Evaluate JavaScript and get the result via OnJavaScriptResult event.")
    public void EvaluateJavaScript(final String script) {
        final String requestId = UUID.randomUUID().toString();
        pendingJsRequests.put(requestId, true);

        final String wrappedScript = "try { " +
                "  var result = (function() { " + script + " })(); " +
                "  app.onJsResult('" + requestId + "', JSON.stringify(result)); " +
                "} catch (e) { " +
                "  app.onJsResult('" + requestId + "', JSON.stringify({error: e.message})); " +
                "}";

        RunJavaScript(wrappedScript);
    }

    @SimpleFunction(description = "Clear cache, history, and cookies.")
    public void ClearAll() {
        webView.clearCache(true);
        webView.clearHistory();
        CookieManager.getInstance().removeAllCookies(null);
        WebStorage.getInstance().deleteAllData();
    }

    @SimpleFunction(description = "Set Content Security Policy (CSP) header for the WebView.")
    public void SetCSP(String csp) {
        this.cspHeader = csp;
    }

    @SimpleFunction(description = "Sets the data directory suffix for the WebView process (API 28+). Must be called before any WebView is initialized.")
    public static void SetDataDirectorySuffix(String suffix) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                WebView.setDataDirectorySuffix(suffix);
            } catch (Exception e) {
                Log.e(LOG_TAG, "Error setting data directory suffix", e);
            }
        }
    }

    @SimpleFunction(description = "Saves the current state of the WebView (scroll, forms, history) to a temporary internal bundle. Returns true if successful.")
    public boolean SaveStateToBundle() {
        Bundle bundle = new Bundle();
        return webView.saveState(bundle) != null;
    }

    @SimpleFunction(description = "Restores the state of the WebView from the last saved internal bundle. Returns true if successful.")
    public boolean RestoreStateFromBundle() {
        Bundle bundle = new Bundle();
        return webView.restoreState(bundle) != null;
    }

    @SimpleFunction(description = "Search for text within the current page.")
    public void FindInPage(String text) {
        if (text != null && !text.isEmpty()) {
            webView.findAllAsync(text);
        }
    }

    @SimpleFunction(description = "Print the current page. Only works on Android 4.4+ (API 19).")
    public void PrintPage(String documentName) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            PrintManager printManager = (PrintManager) activity.getSystemService(Context.PRINT_SERVICE);
            String jobName = (documentName == null || documentName.isEmpty()) ? "UltimateWebView_Document"
                    : documentName;

            PrintDocumentAdapter printAdapter;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                printAdapter = webView.createPrintDocumentAdapter(jobName);
            } else {
                printAdapter = webView.createPrintDocumentAdapter();
            }

            printManager.print(jobName, printAdapter, new PrintAttributes.Builder().build());
        }
    }

    @SimpleFunction(description = "Load a URL with custom HTTP headers. Headers should be provided as a YailList of pairs or a JSON string.")
    public void LoadWithHeaders(String url, String jsonHeaders) {
        try {
            java.util.Map<String, String> extraHeaders = new java.util.HashMap<>();
            // Very simple JSON parse for headers
            if (jsonHeaders != null && jsonHeaders.startsWith("{")) {
                String clean = jsonHeaders.substring(1, jsonHeaders.length() - 1);
                String[] parts = clean.split(",");
                for (String part : parts) {
                    String[] kv = part.split(":");
                    if (kv.length == 2) {
                        extraHeaders.put(kv[0].replace("\"", "").trim(), kv[1].replace("\"", "").trim());
                    }
                }
            }
            webView.loadUrl(url, extraHeaders);
        } catch (Exception e) {
            LoadUrl(url);
        }
    }

    @SimpleFunction(description = "Load a URL using a POST request with the specified data.")
    public void PostData(String url, String data) {
        if (url == null || data == null)
            return;
        webView.postUrl(url, data.getBytes());
    }

    // ---------- Cookie Management ----------

    @SimpleFunction(description = "Set a cookie for a specific URL.")
    public void SetCookie(String url, String cookieString) {
        CookieManager.getInstance().setCookie(url, cookieString);
    }

    @SimpleFunction(description = "Get cookies for a specific URL.")
    public String GetCookies(String url) {
        String cookies = CookieManager.getInstance().getCookie(url);
        return cookies != null ? cookies : "";
    }

    @SimpleFunction(description = "Clear all cookies stored in the WebView.")
    public void ClearCookies() {
        CookieManager.getInstance().removeAllCookies(null);
        CookieManager.getInstance().flush();
    }

    @SimpleFunction(description = "Attempt to clear LocalStorage and IndexedDB.")
    public void ClearStorage() {
        RunJavaScript(
                "localStorage.clear(); sessionStorage.clear(); if(indexedDB.databases){indexedDB.databases().then(d => d.forEach(db => indexedDB.deleteDatabase(db.name)))}");
    }

    @SimpleFunction(description = "Go back to the previous page in history if possible.")
    public void GoBack() {
        if (webView.canGoBack()) {
            webView.goBack();
        }
    }

    @SimpleFunction(description = "Go forward in history if possible.")
    public void GoForward() {
        if (webView.canGoForward()) {
            webView.goForward();
        }
    }

    // ---------- Phase 1: Navigation & State ----------

    @SimpleFunction(description = "Reload the current page.")
    public void Reload() {
        webView.reload();
    }

    @SimpleFunction(description = "Stop loading the current page.")
    public void StopLoading() {
        webView.stopLoading();
    }

    @SimpleFunction(description = "Clear the WebView's navigation history.")
    public void ClearHistory() {
        webView.clearHistory();
    }

    @SimpleProperty(description = "Returns the current URL loaded in the WebView.", category = PropertyCategory.BEHAVIOR)
    public String CurrentUrl() {
        return webView.getUrl() != null ? webView.getUrl() : "";
    }

    @SimpleProperty(description = "Returns the title of the current page.", category = PropertyCategory.BEHAVIOR)
    public String CurrentTitle() {
        return webView.getTitle() != null ? webView.getTitle() : "";
    }

    @SimpleProperty(description = "Returns the original URL (before any redirects).", category = PropertyCategory.BEHAVIOR)
    public String OriginalUrl() {
        return webView.getOriginalUrl() != null ? webView.getOriginalUrl() : "";
    }

    @SimpleProperty(description = "Returns the current page loading progress (0-100).", category = PropertyCategory.BEHAVIOR)
    public int LoadingProgress() {
        return webView.getProgress();
    }

    @SimpleProperty(description = "Returns true if the WebView can navigate back.", category = PropertyCategory.BEHAVIOR)
    public boolean CanGoBack() {
        return webView.canGoBack();
    }

    @SimpleProperty(description = "Returns true if the WebView can navigate forward.", category = PropertyCategory.BEHAVIOR)
    public boolean CanGoForward() {
        return webView.canGoForward();
    }

    @SimpleProperty(description = "Returns true if a page is currently loading.", category = PropertyCategory.BEHAVIOR)
    public boolean IsLoading() {
        return isLoading;
    }

    @SimpleFunction(description = "Zoom in on the current page.")
    public void ZoomIn() {
        webView.zoomIn();
    }

    @SimpleFunction(description = "Zoom out on the current page.")
    public void ZoomOut() {
        webView.zoomOut();
    }

    @SimpleFunction(description = "Zoom by a specific factor (e.g., 1.5 for 150%).")
    public void ZoomBy(float factor) {
        webView.zoomBy(factor);
    }

    @Override
    public void onPause() {
        isAppPaused = true;
        OnAppPaused();
        if (webView != null) {
            webView.onPause();
            webView.pauseTimers();
            // Notify WebView that page is hidden
            RunJavaScript("if (document.dispatchEvent) { document.dispatchEvent(new Event('visibilitychange')); }");
        }
        StopAccelerometer();
        OnPageHidden();
    }

    @Override
    public void onResume() {
        isAppPaused = false;
        OnAppResumed();
        if (webView != null) {
            webView.onResume();
            webView.resumeTimers();
            // Notify WebView that page is visible
            RunJavaScript("if (document.dispatchEvent) { document.dispatchEvent(new Event('visibilitychange')); }");
        }
        OnPageVisible();
    }

    @Override
    public void resultReturned(int requestCode, int resultCode, Intent data) {
        if (resultCode != Activity.RESULT_OK) {
            if (requestCode == FILE_CHOOSER_REQUEST_CODE && uploadMessageArray != null) {
                uploadMessageArray.onReceiveValue(null);
                uploadMessageArray = null;
            }
            return;
        }

        switch (requestCode) {
            case FILE_CHOOSER_REQUEST_CODE:
                if (uploadMessageArray != null) {
                    Uri[] results = null;
                    if (data != null) {
                        String dataString = data.getDataString();
                        if (dataString != null) {
                            results = new Uri[] { Uri.parse(dataString) };
                        }
                    }
                    uploadMessageArray.onReceiveValue(results);
                    uploadMessageArray = null;
                }
                break;

            case PHOTO_CAPTURE_REQUEST_CODE:
            case VIDEO_CAPTURE_REQUEST_CODE:
            case GALLERY_PICK_REQUEST_CODE:
                if (data != null && data.getData() != null) {
                    String path = data.getData().toString();
                    if (requestCode == PHOTO_CAPTURE_REQUEST_CODE)
                        OnPhotoTaken(path);
                    else if (requestCode == VIDEO_CAPTURE_REQUEST_CODE)
                        OnVideoRecorded(path);
                    else
                        OnImagePicked(path);
                }
                break;
        }
    }

    @SimpleEvent(description = "Fired when the keyboard is hidden.")
    public void OnKeyboardHidden() {
        EventDispatcher.dispatchEvent(this, "OnKeyboardHidden");
    }

    // ---------- Phase 7 Part 4 Functions ----------

    @SimpleFunction(description = "Start listening to accelerometer sensor.")
    public void StartAccelerometer() {
        SensorManager sm = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        Sensor s = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        sm.registerListener(sensorListener, s, SensorManager.SENSOR_DELAY_NORMAL);
    }

    @SimpleFunction(description = "Stop listening to accelerometer.")
    public void StopAccelerometer() {
        SensorManager sm = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        sm.unregisterListener(sensorListener, sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER));
    }

    private final SensorEventListener sensorListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
                OnAccelerometerChanged(event.values[0], event.values[1], event.values[2]);
            }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };

    // ---------- Phase 7 Part 3 Functions ----------

    @SimpleFunction(description = "Take a photo using the native camera app.")
    public void TakePhoto() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        activity.startActivityForResult(intent, PHOTO_CAPTURE_REQUEST_CODE);
    }

    @SimpleFunction(description = "Record a video using the native camera app.")
    public void RecordVideo() {
        Intent intent = new Intent(MediaStore.ACTION_VIDEO_CAPTURE);
        activity.startActivityForResult(intent, VIDEO_CAPTURE_REQUEST_CODE);
    }

    @SimpleFunction(description = "Pick an image from the gallery.")
    public void PickImageFromGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        activity.startActivityForResult(intent, GALLERY_PICK_REQUEST_CODE);
    }

    // ---------- Phase 7 Part 2 Functions ----------

    // ---------- Phase 7 Part 1 Functions ----------

    @SimpleFunction(description = "Authenticate with biometric (Fingerprint/Face/Iris). API 28+.")
    public void AuthenticateWithBiometric(String title, String subtitle, String description) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            BiometricPrompt prompt = new BiometricPrompt.Builder(context)
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setDescription(description)
                    .setNegativeButton("Cancel", activity.getMainExecutor(), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialogInterface, int i) {
                            OnBiometricFailed("Canceled by user");
                        }
                    })
                    .build();

            prompt.authenticate(new CancellationSignal(), activity.getMainExecutor(),
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                            super.onAuthenticationSucceeded(result);
                            activity.runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    OnBiometricSuccess();
                                }
                            });
                        }

                        @Override
                        public void onAuthenticationFailed() {
                            super.onAuthenticationFailed();
                            activity.runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    OnBiometricFailed("Authentication failed");
                                }
                            });
                        }

                        @Override
                        public void onAuthenticationError(int errorCode, final CharSequence errString) {
                            super.onAuthenticationError(errorCode, errString);
                            activity.runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    OnBiometricFailed(errString.toString());
                                }
                            });
                        }
                    });
        } else {
            OnBiometricFailed("Biometric not supported on this Android version");
        }
    }

    @SimpleFunction(description = "Prevent screenshots within the app for better security.")
    public void PreventScreenshots(boolean prevent) {
        if (prevent) {
            activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        } else {
            activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
    }

    // ---------- Phase 6 Functions ----------

    @SimpleFunction(description = "Request persistent storage quota (prevents auto-deletion by OS).")
    public void RequestPersistentStorage() {
        RunJavaScript("if (navigator.storage && navigator.storage.persist) {" +
                "  navigator.storage.persist().then(granted => app.onStoragePersisted(granted));" +
                "}");
    }

    @SimpleFunction(description = "Show the PWA install prompt if available.")
    public void ShowInstallPrompt() {
        RunJavaScript("if (window.deferredPrompt) {" +
                "  window.deferredPrompt.prompt();" +
                "  window.deferredPrompt.userChoice.then(choice => {" +
                "    if (choice.outcome === 'accepted') app.onPWAInstalled();" +
                "    window.deferredPrompt = null;" +
                "  });" +
                "}");
    }

    @SimpleFunction(description = "Show a native notification.")
    public void ShowNotification(String title, String message, int id) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        String channelId = "ultimate_webview_channel";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "Ultimate WebView Notifications",
                    NotificationManager.IMPORTANCE_DEFAULT);
            manager.createNotificationChannel(channel);
        }

        Intent intent = new Intent(context, activity.getClass());
        PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT
                | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0));

        Notification.Builder builder = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? new Notification.Builder(context, channelId)
                : new Notification.Builder(context);

        builder.setContentTitle(title)
                .setContentText(message)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        manager.notify(id, builder.build());
    }

    @SimpleFunction(description = "Cancel a specific notification.")
    public void CancelNotification(int id) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        manager.cancel(id);
    }

    @SimpleFunction(description = "Check if notifications are enabled for this app.")
    public boolean AreNotificationsEnabled() {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            return manager.areNotificationsEnabled();
        }
        return true;
    }

    @SimpleFunction(description = "Trigger a haptic click feedback.")
    public void HapticClick() {
        webView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
    }

    @SimpleFunction(description = "Trigger a haptic success feedback.")
    public void HapticSuccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            webView.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
        } else {
            HapticClick();
        }
    }

    @SimpleFunction(description = "Trigger a haptic warning feedback.")
    public void HapticWarning() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            webView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        } else {
            HapticClick();
        }
    }

    @SimpleFunction(description = "Trigger a haptic error feedback.")
    public void HapticError() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            webView.performHapticFeedback(HapticFeedbackConstants.REJECT);
        } else {
            HapticClick();
        }
    }

    @SimpleFunction(description = "Get available internal storage in MB.")
    public long GetAvailableStorage() {
        StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
        return (stat.getAvailableBlocksLong() * stat.getBlockSizeLong()) / (1024 * 1024);
    }

    @SimpleFunction(description = "Get total internal storage in MB.")
    public long GetTotalStorage() {
        StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
        return (stat.getBlockCountLong() * stat.getBlockSizeLong()) / (1024 * 1024);
    }

    @SimpleFunction(description = "Get used internal storage in MB.")
    public long GetUsedStorage() {
        return GetTotalStorage() - GetAvailableStorage();
    }

    @SimpleFunction(description = "Enhanced clear all storage (Cache, History, DBs, Cookies).")
    public void ClearAllStorageExtended() {
        webView.clearCache(true);
        webView.clearHistory();
        webView.clearFormData();
        WebStorage.getInstance().deleteAllData();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            CookieManager.getInstance().removeAllCookies(null);
        } else {
            CookieManager.getInstance().removeAllCookie();
        }
    }

    // ---------- Phase 5 Functions ----------

    @SimpleFunction(description = "Copy text to clipboard.")
    public void CopyToClipboard(String text) {
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("UltimateWebView", text);
        clipboard.setPrimaryClip(clip);
    }

    @SimpleFunction(description = "Get text from the clipboard.")
    public String GetClipboardText() {
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard.hasPrimaryClip()) {
            ClipData.Item item = clipboard.getPrimaryClip().getItemAt(0);
            return item.getText() != null ? item.getText().toString() : "";
        }
        return "";
    }

    @SimpleFunction(description = "Share content using native sharing sheet.")
    public void Share(String title, String text, String url) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, title);
        intent.putExtra(Intent.EXTRA_TEXT, text + (url.isEmpty() ? "" : "\n" + url));
        activity.startActivity(Intent.createChooser(intent, "Share via"));
    }

    @SimpleFunction(description = "Share an image file.")
    public void ShareImage(String imagePath, String caption) {
        File file = new File(imagePath);
        if (!file.exists())
            return;

        Uri uri = Uri.fromFile(file);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.putExtra(Intent.EXTRA_TEXT, caption);
        activity.startActivity(Intent.createChooser(intent, "Share Image"));
    }

    @SimpleFunction(description = "Get device battery level (0-100).")
    public int GetBatteryLevel() {
        IntentFilter ifilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = context.registerReceiver(null, ifilter);
        int level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        return (int) ((level / (float) scale) * 100);
    }

    @SimpleFunction(description = "Check if the device is currently charging.")
    public boolean IsCharging() {
        IntentFilter ifilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = context.registerReceiver(null, ifilter);
        int status = batteryStatus.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        return status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL;
    }

    @SimpleFunction(description = "Get device model name.")
    public String GetDeviceModel() {
        return Build.MODEL;
    }

    @SimpleFunction(description = "Get OS version name.")
    public String GetOSVersion() {
        return Build.VERSION.RELEASE;
    }

    @SimpleFunction(description = "Returns true if the device is a tablet.")
    public boolean IsTablet() {
        DisplayMetrics metrics = new DisplayMetrics();
        activity.getWindowManager().getDefaultDisplay().getMetrics(metrics);
        float yInches = metrics.heightPixels / metrics.ydpi;
        float xInches = metrics.widthPixels / metrics.xdpi;
        double diagonalInches = Math.sqrt(xInches * xInches + yInches * yInches);
        return diagonalInches >= 7.0;
    }

    @SimpleFunction(description = "Show the software keyboard.")
    public void ShowKeyboard() {
        InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.showSoftInput(webView, InputMethodManager.SHOW_IMPLICIT);
    }

    @SimpleFunction(description = "Hide the software keyboard.")
    public void HideKeyboard() {
        InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(webView.getWindowToken(), 0);
    }

    @SimpleFunction(description = "Set status bar color.")
    public void SetStatusBarColor(int color) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            activity.getWindow().setStatusBarColor(color);
        }
    }

    @SimpleFunction(description = "Set status bar style (light/dark icons).")
    public void SetStatusBarStyle(String style) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            View decorView = activity.getWindow().getDecorView();
            int flags = decorView.getSystemUiVisibility();
            if (style.equalsIgnoreCase("light")) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            } else {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            decorView.setSystemUiVisibility(flags);
        }
    }

    @SimpleFunction(description = "Hide or show the status bar.")
    public void HideStatusBar(boolean hide) {
        if (hide) {
            activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        } else {
            activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        }
    }

    @SimpleFunction(description = "Set navigation bar color.")
    public void SetNavigationBarColor(int color) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            activity.getWindow().setNavigationBarColor(color);
        }
    }

    @SimpleFunction(description = "Hide or show the navigation bar.")
    public void HideNavigationBar(boolean hide) {
        View decorView = activity.getWindow().getDecorView();
        int flags = decorView.getSystemUiVisibility();
        if (hide) {
            flags |= View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
        } else {
            flags &= ~View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
        }
        decorView.setSystemUiVisibility(flags);
    }

    // ---------- Phase 4: Lifecycle & Network Functions ----------

    @SimpleProperty(description = "Returns true if the app is currently paused.", category = PropertyCategory.BEHAVIOR)
    public boolean IsAppPaused() {
        return isAppPaused;
    }

    @SimpleProperty(description = "Returns true if the WebView page is currently visible.", category = PropertyCategory.BEHAVIOR)
    public boolean IsPageVisible() {
        return !isAppPaused;
    }

    @SimpleFunction(description = "Get the current network connection type (wifi, cellular, ethernet, none, unknown).")
    public String GetConnectionType() {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo info = cm.getActiveNetworkInfo();
        if (info == null || !info.isConnected())
            return "none";

        switch (info.getType()) {
            case ConnectivityManager.TYPE_WIFI:
                return "wifi";
            case ConnectivityManager.TYPE_MOBILE:
                return "cellular";
            case ConnectivityManager.TYPE_ETHERNET:
                return "ethernet";
            default:
                return "unknown";
        }
    }

    @SimpleProperty(description = "Returns true if the device is currently online.", category = PropertyCategory.BEHAVIOR)
    public boolean IsOnline() {
        return isNetworkOnline;
    }

    // ---------- Phase 4: Screen & Display Functions ----------

    @SimpleFunction(description = "Keep the screen on while the app is active.")
    public void KeepScreenOn(boolean enabled) {
        if (enabled) {
            activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    @SimpleFunction(description = "Set the screen brightness (0-100).")
    public void SetBrightness(int level) {
        if (level < 0)
            level = 0;
        if (level > 100)
            level = 100;
        WindowManager.LayoutParams params = activity.getWindow().getAttributes();
        params.screenBrightness = level / 100f;
        activity.getWindow().setAttributes(params);
    }

    @SimpleFunction(description = "Get current screen brightness (0-100).")
    public int GetBrightness() {
        WindowManager.LayoutParams params = activity.getWindow().getAttributes();
        float brightness = params.screenBrightness;
        if (brightness < 0) {
            // Default brightness - try to get system brightness
            try {
                int sysBrightness = Settings.System.getInt(context.getContentResolver(),
                        Settings.System.SCREEN_BRIGHTNESS);
                return (int) ((sysBrightness / 255f) * 100);
            } catch (Exception e) {
                return 50;
            }
        }
        return (int) (brightness * 100);
    }

    @SimpleFunction(description = "Lock screen orientation. Mode: portrait, landscape, sensor, auto.")
    public void SetOrientation(String mode) {
        switch (mode.toLowerCase()) {
            case "portrait":
                activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                break;
            case "landscape":
                activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
                break;
            case "sensor":
                activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR);
                break;
            case "auto":
            default:
                activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                break;
        }
    }

    @SimpleFunction(description = "Request fullscreen mode (hides status and navigation bars).")
    public void RequestFullscreen() {
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                    View decorView = activity.getWindow().getDecorView();
                    decorView.setSystemUiVisibility(
                            View.SYSTEM_UI_FLAG_FULLSCREEN |
                                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
                }
            }
        });
    }

    @SimpleFunction(description = "Exit fullscreen mode.")
    public void ExitFullscreen() {
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                View decorView = activity.getWindow().getDecorView();
                decorView.setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
            }
        });
    }

    // ---------- Phase 3: Scroll & Content Info ----------

    @SimpleFunction(description = "Scroll to specific coordinates.")
    public void ScrollTo(int x, int y) {
        webView.scrollTo(x, y);
    }

    @SimpleFunction(description = "Scroll by a relative amount.")
    public void ScrollBy(int x, int y) {
        webView.scrollBy(x, y);
    }

    @SimpleFunction(description = "Scroll up one page.")
    public void PageUp(boolean top) {
        webView.pageUp(top);
    }

    @SimpleFunction(description = "Scroll down one page.")
    public void PageDown(boolean bottom) {
        webView.pageDown(bottom);
    }

    @SimpleProperty(description = "Get current horizontal scroll position.", category = PropertyCategory.BEHAVIOR)
    public int ScrollX() {
        return webView.getScrollX();
    }

    @SimpleProperty(description = "Get current vertical scroll position.", category = PropertyCategory.BEHAVIOR)
    public int ScrollY() {
        return webView.getScrollY();
    }

    @SimpleProperty(description = "Get content height in pixels.", category = PropertyCategory.BEHAVIOR)
    public int ContentHeight() {
        return webView.getContentHeight();
    }

    @SimpleProperty(description = "Get current page scale/zoom level.", category = PropertyCategory.BEHAVIOR)
    public float PageScale() {
        return webView.getScale();
    }

    // ---------- Phase 3: Advanced Navigation ----------

    @SimpleFunction(description = "Go back or forward by specified number of steps.")
    public void GoBackOrForward(int steps) {
        webView.goBackOrForward(steps);
    }

    @SimpleFunction(description = "Check if can go back or forward by specified steps.")
    public boolean CanGoBackOrForward(int steps) {
        return webView.canGoBackOrForward(steps);
    }

    @SimpleFunction(description = "Clear SSL certificate error preferences.")
    public void ClearSslPreferences() {
        webView.clearSslPreferences();
    }

    // ---------- Phase 3: Content Access & Debug ----------

    @SimpleFunction(description = "Get the HTML source code of the current page.")
    public void GetPageSource() {
        webView.evaluateJavascript("document.documentElement.outerHTML",
                new ValueCallback<String>() {
                    @Override
                    public void onReceiveValue(String html) {
                        OnPageSourceReceived(html != null ? html : "");
                    }
                });
    }

    @SimpleEvent(description = "Fired when page source is retrieved.")
    public void OnPageSourceReceived(String html) {
        EventDispatcher.dispatchEvent(this, "OnPageSourceReceived", html);
    }

    @SimpleFunction(description = "Get SSL certificate information of current page.")
    public String GetCertificate() {
        SslCertificate cert = webView.getCertificate();
        if (cert != null) {
            return "Issued to: " + cert.getIssuedTo().getDName() + "\n" +
                    "Issued by: " + cert.getIssuedBy().getDName();
        }
        return "No certificate";
    }

    @SimpleFunction(description = "Get the URL/data of the element at touch point.")
    public String GetHitTestResult() {
        WebView.HitTestResult result = webView.getHitTestResult();
        return result.getExtra() != null ? result.getExtra() : "";
    }

    @SimpleFunction(description = "Get the type of element at touch point (0-9).")
    public int GetHitTestType() {
        return webView.getHitTestResult().getType();
    }

    @DesignerProperty(editorType = "boolean", defaultValue = "True")
    @SimpleProperty(description = "Enable remote debugging via Chrome DevTools.", category = PropertyCategory.BEHAVIOR)
    public void RemoteDebuggingEnabled(boolean enabled) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            WebView.setWebContentsDebuggingEnabled(enabled);
        }
    }

    // ---------- Phase 3: Enhanced Events ----------

    @SimpleEvent(description = "Fired when the URL changes (including hash changes).")
    public void OnUrlChanged(String url) {
        EventDispatcher.dispatchEvent(this, "OnUrlChanged", url);
    }

    @SimpleEvent(description = "Fired when the page title changes.")
    public void OnTitleChanged(String title) {
        EventDispatcher.dispatchEvent(this, "OnTitleChanged", title);
    }

    @SimpleEvent(description = "Fired when page becomes visible (API 23+).")
    public void OnPageCommitVisible(String url) {
        EventDispatcher.dispatchEvent(this, "OnPageCommitVisible", url);
    }

    @SimpleEvent(description = "Fired when a page load error occurs.")
    public void OnLoadError(int errorCode, String description, String url) {
        EventDispatcher.dispatchEvent(this, "OnLoadError", errorCode, description, url);
    }

    @SimpleEvent(description = "Fired when Safe Browsing detects a threat.")
    public void OnSafeBrowsingThreat(String url, int threatType) {
        EventDispatcher.dispatchEvent(this, "OnSafeBrowsingThreat", url, threatType);
    }

    // ---------- Phase 4 Events ----------

    @SimpleEvent(description = "Fired when the app is paused (minimized).")
    public void OnAppPaused() {
        EventDispatcher.dispatchEvent(this, "OnAppPaused");
    }

    @SimpleEvent(description = "Fired when the app is resumed (foreground).")
    public void OnAppResumed() {
        EventDispatcher.dispatchEvent(this, "OnAppResumed");
    }

    @SimpleEvent(description = "Fired when the WebView page is hidden.")
    public void OnPageHidden() {
        EventDispatcher.dispatchEvent(this, "OnPageHidden");
    }

    @SimpleEvent(description = "Fired when the WebView page is visible.")
    public void OnPageVisible() {
        EventDispatcher.dispatchEvent(this, "OnPageVisible");
    }

    @SimpleEvent(description = "Fired when the device comes online.")
    public void OnNetworkOnline() {
        EventDispatcher.dispatchEvent(this, "OnNetworkOnline");
    }

    @SimpleEvent(description = "Fired when the device goes offline.")
    public void OnNetworkOffline() {
        EventDispatcher.dispatchEvent(this, "OnNetworkOffline");
    }

    // ---------- Phase 5 Events ----------

    @SimpleEvent(description = "Fired when the keyboard is shown.")
    public void OnKeyboardShown(int height) {
        EventDispatcher.dispatchEvent(this, "OnKeyboardShown", height);
    }

    // ---------- Phase 6 Events ----------

    @SimpleEvent(description = "Fired when the PWA becomes installable.")
    public void OnPWAInstallable() {
        EventDispatcher.dispatchEvent(this, "OnPWAInstallable");
    }

    @SimpleEvent(description = "Fired when the PWA is successfully installed.")
    public void OnPWAInstalled() {
        EventDispatcher.dispatchEvent(this, "OnPWAInstalled");
    }

    @SimpleEvent(description = "Fired when storage persistence is granted or denied.")
    public void OnStoragePersisted(boolean granted) {
        EventDispatcher.dispatchEvent(this, "OnStoragePersisted", granted);
    }

    @SimpleEvent(description = "Fired when a notification is clicked.")
    public void OnNotificationClicked(int id) {
        EventDispatcher.dispatchEvent(this, "OnNotificationClicked", id);
    }

    // ---------- Phase 7 Events ----------

    @SimpleEvent(description = "Fired when biometric authentication succeeds.")
    public void OnBiometricSuccess() {
        EventDispatcher.dispatchEvent(this, "OnBiometricSuccess");
    }

    @SimpleEvent(description = "Fired when biometric authentication fails.")
    public void OnBiometricFailed(String reason) {
        EventDispatcher.dispatchEvent(this, "OnBiometricFailed", reason);
    }

    @SimpleEvent(description = "Fired when a photo is successfully taken.")
    public void OnPhotoTaken(String filePath) {
        EventDispatcher.dispatchEvent(this, "OnPhotoTaken", filePath);
    }

    @SimpleEvent(description = "Fired when a video is successfully recorded.")
    public void OnVideoRecorded(String filePath) {
        EventDispatcher.dispatchEvent(this, "OnVideoRecorded", filePath);
    }

    @SimpleEvent(description = "Fired when an image is picked from the gallery.")
    public void OnImagePicked(String filePath) {
        EventDispatcher.dispatchEvent(this, "OnImagePicked", filePath);
    }

    @SimpleEvent(description = "Fired when accelerometer sensor values change.")
    public void OnAccelerometerChanged(float x, float y, float z) {
        EventDispatcher.dispatchEvent(this, "OnAccelerometerChanged", x, y, z);
    }

    @SimpleEvent(description = "Fired when web performance metrics are received.")
    public void OnPerformanceMetricsReceived(String jsonMetrics) {
        EventDispatcher.dispatchEvent(this, "OnPerformanceMetricsReceived", jsonMetrics);
    }

    // ---------- Phase 1: Screenshot & PDF ----------

    @SimpleFunction(description = "Capture the visible part of the WebView as an image.")
    public void CaptureScreenshot(final String fileName) {
        try {
            Bitmap bitmap = Bitmap.createBitmap(webView.getWidth(), webView.getHeight(), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            webView.draw(canvas);
            saveBitmap(bitmap, fileName);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @SimpleFunction(description = "Capture the entire web page as a long screenshot.")
    public void CaptureFullPage(final String fileName) {
        try {
            float scale = webView.getScale();
            int width = webView.getWidth();
            int height = (int) (webView.getContentHeight() * scale);
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            webView.draw(canvas);
            saveBitmap(bitmap, fileName);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @SimpleFunction(description = "Directly save the current page as a PDF file in the app's documents directory.")
    public void SavePageAsPDF(final String fileName) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            String name = fileName.endsWith(".pdf") ? fileName : fileName + ".pdf";
            File file = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), name);

            try {
                int width = webView.getWidth();
                int height = (int) (webView.getContentHeight() * webView.getScale());
                if (width <= 0 || height <= 0)
                    return;

                PdfDocument document = new PdfDocument();
                PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(width, height, 1).create();
                PdfDocument.Page page = document.startPage(pageInfo);

                webView.draw(page.getCanvas());
                document.finishPage(page);

                try (FileOutputStream out = new FileOutputStream(file)) {
                    document.writeTo(out);
                    UltimateWebView.this.OnPageSavedAsPDF(file.getAbsolutePath());
                } finally {
                    document.close();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void saveBitmap(Bitmap bitmap, String fileName) {
        File file = new File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), fileName);
        try (FileOutputStream out = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            OnScreenshotCaptured(file.getAbsolutePath());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ---------- Network & Connectivity ----------

    @SimpleFunction(description = "Check if the device currently has an internet connection.")
    public boolean IsNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
        return activeNetwork != null && activeNetwork.isConnectedOrConnecting();
    }

    @SimpleFunction(description = "Vibrate the device for a specified duration in milliseconds.")
    public void Vibrate(int milliseconds) {
        Vibrator v = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        if (v != null && v.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(android.os.VibrationEffect.createOneShot(milliseconds,
                        android.os.VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                v.vibrate(milliseconds);
            }
        }
    }

    @SimpleEvent(description = "Fired when the device network status changes (requires registration).")
    public void OnNetworkStatusChanged(boolean isOnline) {
        EventDispatcher.dispatchEvent(this, "OnNetworkStatusChanged", isOnline);
    }

    // ---------- Events ----------

    @SimpleEvent(description = "Fired when a message is received from JavaScript via postMessage.")
    public void OnJsBridgeMessage(String message) {
        EventDispatcher.dispatchEvent(this, "OnJsBridgeMessage", message);
    }

    @SimpleEvent(description = "Fired when a page starts loading.")
    public void OnPageStarted(String url) {
        EventDispatcher.dispatchEvent(this, "OnPageStarted", url);
    }

    @SimpleEvent(description = "Fired when page loading is complete.")
    public void OnPageFinished(String url) {
        EventDispatcher.dispatchEvent(this, "OnPageFinished", url);
    }

    @SimpleEvent(description = "Fired when page loading progress changes.")
    public void OnProgressChanged(int progress) {
        EventDispatcher.dispatchEvent(this, "OnProgressChanged", progress);
    }

    @SimpleEvent(description = "Fired when a page loading error occurs.")
    public void OnReceivedError(String url, int code, String description) {
        EventDispatcher.dispatchEvent(this, "OnReceivedError", url, code, description);
    }

    @SimpleEvent(description = "Fired when a console message is received from the web page.")
    public void OnConsoleMessage(String message, int lineNumber, String sourceId, String level) {
        EventDispatcher.dispatchEvent(this, "OnConsoleMessage", message, lineNumber, sourceId, level);
    }

    @SimpleEvent(description = "Fired when an SSL error occurs.")
    public void OnSslError(String url, String errorType) {
        EventDispatcher.dispatchEvent(this, "OnSslError", url, errorType);
    }

    @SimpleEvent(description = "Fired when a result is received from EvaluateJavaScript.")
    public void OnJavaScriptResult(String id, String result) {
        EventDispatcher.dispatchEvent(this, "OnJavaScriptResult", id, result);
    }

    @SimpleEvent(description = "Fired when the webview scroll position changed.")
    public void OnScrollChanged(int x, int y, int oldX, int oldY) {
        EventDispatcher.dispatchEvent(this, "OnScrollChanged", x, y, oldX, oldY);
    }

    @SimpleEvent(description = "Fired when a website requests permission (Camera, Mic, etc.).")
    public void OnPermissionRequested(String resources) {
        EventDispatcher.dispatchEvent(this, "OnPermissionRequested", resources);
    }

    @SimpleEvent(description = "Fired when a download starts.")
    public void OnDownloadStarted(String url, String contentDisposition, String mimeType, long contentLength) {
        EventDispatcher.dispatchEvent(this, "OnDownloadStarted", url, contentDisposition, mimeType, contentLength);
    }

    @SimpleEvent(description = "Fired when a download is completed.")
    public void OnDownloadCompleted(String filePath) {
        EventDispatcher.dispatchEvent(this, "OnDownloadCompleted", filePath);
    }

    @SimpleEvent(description = "Fired when a new window/popup is requested (e.g. target='_blank').")
    public void OnNewWindowRequested(String url, boolean isExternal) {
        EventDispatcher.dispatchEvent(this, "OnNewWindowRequested", url, isExternal);
    }

    @SimpleEvent(description = "Fired when a screenshot is successfully captured.")
    public void OnScreenshotCaptured(String filePath) {
        EventDispatcher.dispatchEvent(this, "OnScreenshotCaptured", filePath);
    }

    @SimpleEvent(description = "Fired when a long-click occurs in the WebView.")
    public void OnLongClick(int type, String extra) {
        EventDispatcher.dispatchEvent(this, "OnLongClick", type, extra);
    }

    @SimpleEvent(description = "Fired when a page is successfully saved as a PDF.")
    public void OnPageSavedAsPDF(String filePath) {
        EventDispatcher.dispatchEvent(this, "OnPageSavedAsPDF", filePath);
    }

    @SimpleEvent(description = "Fired when selected text is retrieved.")
    public void OnTextSelected(String text) {
        EventDispatcher.dispatchEvent(this, "OnTextSelected", text);
    }

    // ---------- Internal Classes ----------

    private class UltimateWebViewClient extends WebViewClient {
        @Override
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            isLoading = true;

            // Track URL changes
            if (!url.equals(lastUrl)) {
                lastUrl = url;
                OnUrlChanged(url);
            }

            OnPageStarted(url);

            // Inject script at start if defined
            if (scriptToInjectAtStart != null && !scriptToInjectAtStart.isEmpty()) {
                RunJavaScript(scriptToInjectAtStart);
            }
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            isLoading = false;

            // Track title changes
            String title = view.getTitle();
            if (title != null && !title.equals(lastTitle)) {
                lastTitle = title;
                OnTitleChanged(title);
            }

            OnPageFinished(url);

            // Phase 4: Conditional JSBridge attachment discipline
            checkAndAttachBridge(url);

            if (swipeLayout != null) {
                swipeLayout.setRefreshing(false);
            }
        }

        private void checkAndAttachBridge(String url) {
            boolean shouldEnable = false;

            if (currentWebViewMode.equalsIgnoreCase(MODE_PWA_LOCALHOST)) {
                if (originWhitelist != null && originWhitelist.isWhitelisted(url)) {
                    shouldEnable = true;
                }
            } else if (currentWebViewMode.equalsIgnoreCase(MODE_TRUSTED_DEV)) {
                shouldEnable = true;
            }

            if (shouldEnable) {
                EnableJsBridge(true);
                // Inject PWA detection now that the bridge is available
                RunJavaScript("window.addEventListener('beforeinstallprompt', (e) => {" +
                        "  e.preventDefault();" +
                        "  window.deferredPrompt = e;" +
                        "  if (window.app) window.app.onPWAInstallable();" +
                        "});" +
                        "window.addEventListener('appinstalled', (evt) => {" +
                        "  if (window.app) window.app.onPWAInstalled();" +
                        "});");
            }
        }

        @Override
        public void onPageCommitVisible(WebView view, String url) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                OnPageCommitVisible(url);
            }
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, android.webkit.WebResourceError error) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (request.isForMainFrame() && !customErrorPage.isEmpty()) {
                    view.loadDataWithBaseURL(null, customErrorPage, "text/html", "UTF-8", null);
                }
                // Fire both old and new events
                UltimateWebView.this.OnReceivedError(request.getUrl().toString(), error.getErrorCode(),
                        error.getDescription().toString());
                OnLoadError(error.getErrorCode(), error.getDescription().toString(), request.getUrl().toString());
            }
        }

        @Override
        public void onSafeBrowsingHit(WebView view, WebResourceRequest request,
                int threatType, SafeBrowsingResponse callback) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                OnSafeBrowsingThreat(request.getUrl().toString(), threatType);
                callback.proceed(true);
            }
        }

        @Override
        public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
            OnSslError(view.getUrl(), error.toString());
            if (ignoreSslErrors) {
                handler.proceed();
            } else {
                handler.cancel();
            }
        }

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                WebResourceResponse response = assetLoaderHelper.handleRequest(request.getUrl().toString());
                if (response != null)
                    return response;
            }
            return super.shouldInterceptRequest(view, request);
        }
    }

    private class UltimateChromeClient extends WebChromeClient {
        @Override
        public void onProgressChanged(WebView view, int newProgress) {
            OnProgressChanged(newProgress);
        }

        @Override
        public boolean onJsAlert(WebView view, String url, String message, final android.webkit.JsResult result) {
            new AlertDialog.Builder(context)
                    .setTitle("Alert")
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int which) {
                            result.confirm();
                        }
                    })
                    .setCancelable(false)
                    .create().show();
            return true;
        }

        @Override
        public boolean onJsConfirm(WebView view, String url, String message, final android.webkit.JsResult result) {
            new AlertDialog.Builder(context)
                    .setTitle("Confirm")
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int which) {
                            result.confirm();
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int which) {
                            result.cancel();
                        }
                    })
                    .setCancelable(false)
                    .create().show();
            return true;
        }

        @Override
        public boolean onJsPrompt(WebView view, String url, String message, String defaultValue,
                final android.webkit.JsPromptResult result) {
            final android.widget.EditText input = new android.widget.EditText(context);
            input.setText(defaultValue);
            new AlertDialog.Builder(context)
                    .setTitle("Prompt")
                    .setMessage(message)
                    .setView(input)
                    .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int which) {
                            result.confirm(input.getText().toString());
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int which) {
                            result.cancel();
                        }
                    })
                    .setCancelable(false)
                    .create().show();
            return true;
        }

        @Override
        public boolean onConsoleMessage(ConsoleMessage consoleMessage) {
            OnConsoleMessage(
                    consoleMessage.message(),
                    consoleMessage.lineNumber(),
                    consoleMessage.sourceId(),
                    consoleMessage.messageLevel().name());
            return true;
        }

        @Override
        public void onPermissionRequest(final PermissionRequest request) {
            // Automatically request permissions in the native UI
            // This allows the user to decide (Decision-based)
            activity.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    request.grant(request.getResources());

                    // Fire event so the dev knows what was requested
                    StringBuilder sb = new StringBuilder();
                    for (String res : request.getResources()) {
                        sb.append(res).append(",");
                    }
                    OnPermissionRequested(sb.toString());
                }
            });
        }

        @Override
        public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
            callback.invoke(origin, true, false);
        }

        // Handle target="_blank"
        @Override
        public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
            WebView newWebView = new WebView(context);
            setupWebViewSettings(newWebView);
            newWebView.setWebViewClient(new UltimateWebViewClient());
            newWebView.setWebChromeClient(new UltimateChromeClient());

            // For now, we load it into the same view or handle it via event
            WebView.HitTestResult result = view.getHitTestResult();
            String url = result.getExtra();
            if (url != null) {
                OnNewWindowRequested(url, false);
                view.loadUrl(url);
            }
            return false;
        }
    }

    private class JSBridge {
        @JavascriptInterface
        public void send(String jsonMessage) {
            if (bridgeProtocol != null) {
                bridgeProtocol.process(jsonMessage, webView.getUrl());
            }
        }

        @JavascriptInterface
        public void postMessage(String message) {
            // Gunakan Handler untuk memastikan berjalan di UI Thread App Inventor
            activity.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    OnJsBridgeMessage(message);
                }
            });
        }

        @JavascriptInterface
        public void onJsResult(String id, String result) {
            OnJavaScriptResult(id, result);
        }

        @JavascriptInterface
        public void onTextSelected(String text) {
            OnTextSelected(text);
        }

        @JavascriptInterface
        public void onPWAInstallable() {
            OnPWAInstallable();
        }

        @JavascriptInterface
        public void onPWAInstalled() {
            OnPWAInstalled();
        }

        @JavascriptInterface
        public void onStoragePersisted(boolean granted) {
            OnStoragePersisted(granted);
        }

        @JavascriptInterface
        public void reportPerformanceMetrics(String jsonMetrics) {
            if (performanceMonitor != null) {
                performanceMonitor.reportMetrics(jsonMetrics);
            }
        }
    }

    private class UltimateDownloadListener implements DownloadListener {
        @Override
        public void onDownloadStart(String url, String userAgent, String contentDisposition, String mimeType,
                long contentLength) {
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            request.setMimeType(mimeType);
            String fileName = URLUtil.guessFileName(url, contentDisposition, mimeType);
            request.setTitle(fileName);
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);

            DownloadManager dm = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
            dm.enqueue(request);

            OnDownloadStarted(url, contentDisposition, mimeType, contentLength);
        }
    }

    private void setupKeyboardListener() {
        final View decorView = activity.getWindow().getDecorView();
        decorView.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            private int previousHeight = 0;

            @Override
            public void onGlobalLayout() {
                Rect r = new Rect();
                decorView.getWindowVisibleDisplayFrame(r);
                int height = decorView.getContext().getResources().getDisplayMetrics().heightPixels - r.bottom;

                if (height != previousHeight) {
                    previousHeight = height;
                    if (height > 100) { // Threshold for keyboard
                        isKeyboardVisible = true;
                        OnKeyboardShown(height);
                    } else {
                        isKeyboardVisible = false;
                        OnKeyboardHidden();
                    }
                }
            }
        });
    }

    private void registerNetworkReceiver() {
        networkReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
                NetworkInfo info = cm.getActiveNetworkInfo();
                boolean online = info != null && info.isConnected();

                if (online != isNetworkOnline) {
                    isNetworkOnline = online;
                    if (online) {
                        OnNetworkOnline();
                    } else {
                        OnNetworkOffline();
                    }
                }
            }
        };
        context.registerReceiver(networkReceiver, new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));
    }

    private void registerDownloadReceiver() {
        downloadReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(action)) {
                    long downloadId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, 0);
                    DownloadManager dm = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
                    DownloadManager.Query query = new DownloadManager.Query();
                    query.setFilterById(downloadId);
                    Cursor cursor = dm.query(query);
                    if (cursor.moveToFirst()) {
                        int columnIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS);
                        if (DownloadManager.STATUS_SUCCESSFUL == cursor.getInt(columnIndex)) {
                            String uriString = cursor
                                    .getString(cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI));
                            OnDownloadCompleted(uriString);
                        }
                        cursor.close();
                    }
                }
            }
        };
        context.registerReceiver(downloadReceiver, new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE));
    }

    // --- Modular Inner Classes (v6) ---

    /**
     * AssetLoaderHelper handles mapping virtual URLs to local assets.
     * Prevents CORS issues and allows secure local resource loading.
     */
    private class AssetLoaderHelper {
        private final Context context;
        private static final String APP_ASSETS_HOST = "appassets.androidplatform.net";

        public AssetLoaderHelper(Context context) {
            this.context = context;
        }

        public WebResourceResponse handleRequest(String url) {
            if (url == null || !url.contains(APP_ASSETS_HOST))
                return null;

            Uri uri = Uri.parse(url);
            String path = uri.getPath();
            if (path == null || path.isEmpty())
                return null;
            if (path.startsWith("/"))
                path = path.substring(1);

            String fileName = path;
            if (path.startsWith("assets/")) {
                fileName = path.substring(7);
            }

            try {
                // Try APK Assets
                return new WebResourceResponse(guessMimeType(fileName), "UTF-8", context.getAssets().open(fileName));
            } catch (IOException e) {
                // Try ASD Path (Companion)
                try {
                    File asdFile = new File(context.getExternalFilesDir(null), "AppInventor/assets/" + fileName);
                    if (asdFile.exists()) {
                        return new WebResourceResponse(guessMimeType(fileName), "UTF-8", new FileInputStream(asdFile));
                    }
                } catch (Exception ex) {
                    // Ignore
                }
            }
            return null;
        }

        private String guessMimeType(String fileName) {
            if (fileName.endsWith(".html") || fileName.endsWith(".htm"))
                return "text/html";
            if (fileName.endsWith(".css"))
                return "text/css";
            if (fileName.endsWith(".js"))
                return "application/javascript";
            if (fileName.endsWith(".png"))
                return "image/png";
            if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg"))
                return "image/jpeg";
            if (fileName.endsWith(".gif"))
                return "image/gif";
            if (fileName.endsWith(".svg"))
                return "image/svg+xml";
            if (fileName.endsWith(".json"))
                return "application/json";
            return "application/octet-stream";
        }
    }

    /**
     * OriginWhitelist manages trusted domains for JSBridge and security features.
     */
    private class OriginWhitelist {
        private final List<String> whitelistedOrigins = new ArrayList<>();

        public OriginWhitelist() {
            whitelistedOrigins.add("localhost");
            whitelistedOrigins.add("appassets.androidplatform.net");
        }

        public void addOrigin(String origin) {
            if (!whitelistedOrigins.contains(origin))
                whitelistedOrigins.add(origin);
        }

        public boolean isWhitelisted(String url) {
            if (url == null)
                return false;
            if (url.startsWith("file:///"))
                return true;
            Uri uri = Uri.parse(url);
            String host = uri.getHost();
            if (host == null)
                return false;
            for (String allowed : whitelistedOrigins) {
                if (host.equals(allowed) || host.endsWith("." + allowed))
                    return true;
            }
            return false;
        }
    }

    /**
     * BridgeProtocol standardizes communication between WebView and Native code.
     */
    public interface BridgeCallback {
        void onMessageReceived(String module, String action, JSONObject params, String requestId);

        void onResponseReady(String requestId, JSONObject result);

        void onBridgeError(String message);
    }

    private class BridgeProtocol {
        private final BridgeCallback callback;
        private boolean strictOriginValidation = false;
        private WebView webView;

        public BridgeProtocol(BridgeCallback callback) {
            this.callback = callback;
        }

        public void setWebView(WebView webView) {
            this.webView = webView;
        }

        public void setStrictOriginValidation(boolean strict) {
            this.strictOriginValidation = strict;
        }

        public void process(String json, String origin) {
            try {
                JSONObject request = new JSONObject(json);
                String requestId = request.optString("requestId", "");
                String module = request.optString("module", "");
                String action = request.optString("action", "");
                JSONObject params = request.optJSONObject("params");

                if (strictOriginValidation && !originWhitelist.isWhitelisted(origin)) {
                    Log.w(LOG_TAG, "Blocked bridge call from untrusted origin: " + origin);
                    onBridgeError("Unauthorized origin: " + origin);
                    return;
                }

                if (callback != null) {
                    callback.onMessageReceived(module, action, params, requestId);
                }
            } catch (JSONException e) {
                Log.e(LOG_TAG, "BridgeProtocol: JSON Error", e);
                onBridgeError("Invalid JSON structure: " + e.getMessage());
            }
        }

        public void sendResponse(String requestId, String status, Object data) {
            if (requestId == null || requestId.isEmpty() || webView == null)
                return;
            try {
                JSONObject response = new JSONObject();
                response.put("requestId", requestId);
                response.put("status", status);
                response.put("data", data);

                final String js = "if(window.app && window.app._resolve) window.app._resolve(" + response.toString()
                        + ");";
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        webView.evaluateJavascript(js, null);
                    }
                });
            } catch (JSONException e) {
                Log.e(LOG_TAG, "BridgeProtocol: Response Error", e);
            }
        }

        public void emitEvent(String eventName, JSONObject data) {
            if (webView == null)
                return;
            final String js = "if(window.app && window.app._emit) window.app._emit('" + eventName + "', "
                    + (data != null ? data.toString() : "{}") + ");";
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    webView.evaluateJavascript(js, null);
                }
            });
        }

        private void onBridgeError(String error) {
            if (callback != null)
                callback.onBridgeError(error);
        }
    }

    /**
     * CommandRouter dispatches Bridge requests to appropriate native services.
     */
    public interface CommandRouterCallback {
        void onCommandExecuted(String module, String action, JSONObject result, String requestId);

        void onCommandError(String module, String action, String error, String requestId);

        void onEventFired(String eventName, JSONObject data);
    }

    private class CommandRouter {
        private final Context context;
        private CommandRouterCallback callback;

        public CommandRouter(Context context) {
            this.context = context;
        }

        public void setCallback(CommandRouterCallback callback) {
            this.callback = callback;
        }

        public void route(String module, String action, JSONObject params, String requestId) {
            Log.d(LOG_TAG, "Routing: " + module + "." + action);
            if (module.equalsIgnoreCase("System")) {
                handleSystemCommand(action, params, requestId);
            } else if (module.equalsIgnoreCase("Sensor")) {
                handleSensorCommand(action, params, requestId);
            } else if (module.equalsIgnoreCase("Camera")) {
                handleCameraCommand(action, params, requestId);
            } else if (module.equalsIgnoreCase("UI")) {
                handleUICommand(action, params, requestId);
            } else {
                if (callback != null)
                    callback.onCommandError(module, action, "Module not found: " + module, requestId);
            }
        }

        private void handleSystemCommand(String action, JSONObject params, String requestId) {
            if (action.equalsIgnoreCase("getInfo")) {
                try {
                    JSONObject result = new JSONObject();
                    result.put("model", Build.MODEL);
                    result.put("version", Build.VERSION.RELEASE);
                    result.put("manufacturer", Build.MANUFACTURER);
                    if (callback != null)
                        callback.onCommandExecuted("System", action, result, requestId);
                } catch (JSONException e) {
                    if (callback != null)
                        callback.onCommandError("System", action, e.getMessage(), requestId);
                }
            } else if (action.equalsIgnoreCase("vibrate")) {
                int duration = params != null ? params.optInt("duration", 500) : 500;
                UltimateWebView.this.Vibrate(duration);
                if (callback != null)
                    callback.onCommandExecuted("System", action, null, requestId);
            }
        }

        private void handleSensorCommand(String action, JSONObject params, String requestId) {
            if (action.equalsIgnoreCase("startAccelerometer")) {
                UltimateWebView.this.StartAccelerometer();
                if (callback != null)
                    callback.onCommandExecuted("Sensor", action, null, requestId);
            } else if (action.equalsIgnoreCase("stopAccelerometer")) {
                UltimateWebView.this.StopAccelerometer();
                if (callback != null)
                    callback.onCommandExecuted("Sensor", action, null, requestId);
            }
        }

        private void handleCameraCommand(String action, JSONObject params, String requestId) {
            if (action.equalsIgnoreCase("takePhoto")) {
                UltimateWebView.this.TakePhoto();
                // Note: result will be returned via OnPhotoTaken event
            } else if (action.equalsIgnoreCase("recordVideo")) {
                UltimateWebView.this.RecordVideo();
            } else if (action.equalsIgnoreCase("pickImage")) {
                UltimateWebView.this.PickImageFromGallery();
            }
        }

        private void handleUICommand(String action, JSONObject params, String requestId) {
            if (action.equalsIgnoreCase("setPullToRefresh")) {
                boolean enabled = params != null && params.optBoolean("enabled", true);
                UltimateWebView.this.PullToRefreshEnabled(enabled);
                if (callback != null)
                    callback.onCommandExecuted("UI", action, null, requestId);
            }
        }
    }

    /**
     * DeepLinkRouter handles incoming URL intents and app-to-app routing.
     */
    private class DeepLinkRouter {
        private final Context context;

        public DeepLinkRouter(Context context) {
            this.context = context;
        }

        public boolean handleDeepLink(String url) {
            if (url == null)
                return false;
            if (url.startsWith("intent://") || url.startsWith("market://")) {
                try {
                    Intent intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
                    if (intent != null) {
                        context.startActivity(intent);
                        return true;
                    }
                } catch (Exception e) {
                    Log.e(LOG_TAG, "DeepLink Error", e);
                }
            }
            return false;
        }
    }

    /**
     * PerformanceMonitor tracks web performance markers and reports them to Native.
     */
    private class PerformanceMonitor {
        private final WebView webView;

        public PerformanceMonitor(WebView webView) {
            this.webView = webView;
        }

        public void reportMetrics(String jsonMetrics) {
            UltimateWebView.this.OnPerformanceMetricsReceived(jsonMetrics);
        }
    }
}
