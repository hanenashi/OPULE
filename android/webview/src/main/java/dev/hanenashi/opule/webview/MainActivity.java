package dev.hanenashi.opule.webview;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowInsets;
import android.webkit.MimeTypeMap;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.webkit.WebViewAssetLoader;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends ComponentActivity {
    private static final String OPU_HOST = "opu.peklo.biz";
    private static final String HOME = "https://" + OPU_HOST + "/";
    private static final String ASSET_HOST = "appassets.androidplatform.net";
    private static final String ASSETS = "/assets/opule/";
    private WebView webView;
    private ValueCallback<Uri[]> pendingFiles;
    private final ActivityResultLauncher<Intent> picker = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), this::onPickerResult);

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        String bootstrap;
        try {
            bootstrap = readBootstrap();
        } catch (IOException error) {
            Toast.makeText(this, R.string.boot_error, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        webView = new WebView(this);
        FrameLayout root = new FrameLayout(this);
        root.addView(webView, new FrameLayout.LayoutParams(-1, -1));
        if (Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                var padding = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(padding.left, padding.top, padding.right, padding.bottom);
                return WindowInsets.CONSUMED;
            });
        } else {
            root.setFitsSystemWindows(true);
        }
        setContentView(root);

        WebSettings settings = webView.getSettings();
        // JavaScript powers the native OPU form and OPULE's bundled UI.
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        WebViewAssetLoader assets = new WebViewAssetLoader.Builder()
                .addPathHandler(ASSETS, path -> {
                    if (!isPublicAsset(path)) return null;
                    return new WebViewAssetLoader.AssetsPathHandler(this).handle("opule/" + path);
                }).build();

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (isHttpsHost(uri, OPU_HOST)) return false;
                if (!request.isForMainFrame()) return !isHttpsHost(uri, ASSET_HOST);
                if (request.hasGesture() && isWebLink(uri)) openExternal(uri);
                return true;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (!isHttpsHost(uri, ASSET_HOST)) return null;
                WebResourceResponse asset = assets.shouldInterceptRequest(uri);
                return asset != null ? asset : new WebResourceResponse("text/plain", "UTF-8",
                        404, "Not Found", Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (isHttpsHost(Uri.parse(url), OPU_HOST)) view.evaluateJavascript(bootstrap, null);
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                finishPicker(null);
                if (view.getUrl() == null || !isHttpsHost(Uri.parse(view.getUrl()), OPU_HOST)
                        || (params.getMode() != FileChooserParams.MODE_OPEN
                            && params.getMode() != FileChooserParams.MODE_OPEN_MULTIPLE)) {
                    callback.onReceiveValue(null);
                    return true;
                }
                pendingFiles = callback;
                String[] types = documentTypes(params.getAcceptTypes());
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .setType(types.length == 1 ? types[0] : "*/*")
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, params.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE);
                if (types.length > 1) intent.putExtra(Intent.EXTRA_MIME_TYPES, types);
                try {
                    picker.launch(intent);
                } catch (ActivityNotFoundException error) {
                    finishPicker(null);
                }
                return true;
            }
        });
        webView.setDownloadListener((url, agent, disposition, mime, length) ->
                Toast.makeText(this, R.string.webview_download_unavailable, Toast.LENGTH_SHORT).show());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack();
                else moveTaskToBack(true);
            }
        });
        webView.loadUrl(HOME);
    }

    private String readBootstrap() throws IOException {
        try (var input = getAssets().open("opule/content.js");
             var buffer = new ByteArrayOutputStream()) {
            byte[] bytes = new byte[8192];
            int count;
            while ((count = input.read(bytes)) != -1) buffer.write(bytes, 0, count);
            return "(() => { if (location.origin !== 'https://" + OPU_HOST
                    + "' || document.getElementById('opule-root')) return;\n"
                    + buffer.toString("UTF-8") + "\n})();";
        }
    }

    private static boolean isPublicAsset(String path) {
        return switch (path) {
            case "crop/index.html", "crop/editor.js", "crop/editor.css", "crop/cropper.min.js",
                    "icons/favicon-16.png", "icons/favicon-32.png", "icons/favicon-48.png" -> true;
            default -> false;
        };
    }

    private static boolean isWebLink(Uri uri) {
        return ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                && uri.getHost() != null && uri.getUserInfo() == null;
    }

    private static boolean isHttpsHost(Uri uri, String host) {
        return "https".equalsIgnoreCase(uri.getScheme()) && host.equalsIgnoreCase(uri.getHost())
                && uri.getUserInfo() == null && (uri.getPort() == -1 || uri.getPort() == 443);
    }

    private void openExternal(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE));
        } catch (ActivityNotFoundException error) {
            Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show();
        }
    }

    private static String[] documentTypes(String[] accept) {
        var types = new LinkedHashSet<String>();
        for (String group : accept) {
            if (group == null) continue;
            for (String value : group.split(",")) {
                String type = value.trim().toLowerCase(Locale.ROOT);
                if (type.startsWith(".")) {
                    type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(type.substring(1));
                }
                if (type != null && type.indexOf('/') > 0) types.add(type);
            }
        }
        return types.toArray(new String[0]);
    }

    private void onPickerResult(ActivityResult result) {
        List<Uri> files = new ArrayList<>();
        Intent data = result.getData();
        if (result.getResultCode() == RESULT_OK && data != null) {
            var clip = data.getClipData();
            if (clip == null) addDocument(files, data.getData());
            else {
                for (int i = 0; i < clip.getItemCount(); i++) addDocument(files, clip.getItemAt(i).getUri());
            }
        }
        finishPicker(files.isEmpty() ? null : files.toArray(new Uri[0]));
    }

    private void addDocument(List<Uri> files, Uri uri) {
        if (uri != null && "content".equals(uri.getScheme())
                && checkUriPermission(uri, android.os.Process.myPid(), android.os.Process.myUid(),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            files.add(uri);
        }
    }

    private void finishPicker(Uri[] files) {
        if (pendingFiles == null) return;
        var callback = pendingFiles;
        pendingFiles = null;
        callback.onReceiveValue(files);
    }

    @Override
    protected void onDestroy() {
        finishPicker(null);
        if (webView != null) {
            ((FrameLayout) webView.getParent()).removeView(webView);
            webView.destroy();
        }
        super.onDestroy();
    }
}
