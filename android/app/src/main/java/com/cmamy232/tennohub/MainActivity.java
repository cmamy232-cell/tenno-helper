package com.cmamy232.tennohub;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.SslErrorHandler;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.SslError;
import android.widget.Toast;

import androidx.webkit.WebViewAssetLoader;
import androidx.webkit.WebViewClientCompat;

public final class MainActivity extends Activity {
    private static final String REMOTE_APP_URL = "https://cmamy232-cell.github.io/tenno-helper/";
    private static final String LOCAL_APP_URL = "https://appassets.androidplatform.net/assets/index.html";
    private static final String APP_HOST = "cmamy232-cell.github.io";
    private static final String APP_PATH = "/tenno-helper";
    private static final String ASSET_HOST = "appassets.androidplatform.net";
    private static final String APP_VERSION = "\"2026-12-02\"";
    private WebView webView;
    private boolean checkedRemoteVersion;
    private boolean loadedLocalFallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WebViewAssetLoader assetLoader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();
        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        webView.setWebViewClient(new WebViewClientCompat() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if(isAppUrl(uri)) return false;
                if("https".equals(uri.getScheme()) || "http".equals(uri.getScheme())) {
                    openExternal(uri);
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if(!checkedRemoteVersion && isRemoteAppUrl(Uri.parse(url))) {
                    checkedRemoteVersion = true;
                    view.evaluateJavascript(
                            "(function(){var e=document.querySelector('meta[name=\"tenno-hub-version\"]');return e?e.content:''})()",
                            version -> {
                                if(!APP_VERSION.equals(version)) loadBundledApp();
                            }
                    );
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, android.webkit.WebResourceError error) {
                super.onReceivedError(view, request, error);
                if(request.isForMainFrame() && isRemoteAppUrl(request.getUrl())) loadBundledApp();
            }

            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                handler.cancel();
                if(isRemoteAppUrl(error.getUrl())) loadBundledApp();
            }
        });
        setContentView(webView);
        webView.loadUrl(REMOTE_APP_URL);
    }

    private void loadBundledApp() {
        if(loadedLocalFallback || webView == null) return;
        loadedLocalFallback = true;
        webView.loadUrl(LOCAL_APP_URL);
    }

    private boolean isAppUrl(Uri uri) {
        String path = uri.getPath();
        return isRemoteAppUrl(uri)
                || ("https".equals(uri.getScheme()) && ASSET_HOST.equals(uri.getHost())
                && path != null && path.startsWith("/assets/"));
    }

    private boolean isRemoteAppUrl(Uri uri) {
        String path = uri.getPath();
        return "https".equals(uri.getScheme())
                && APP_HOST.equals(uri.getHost())
                && (APP_PATH.equals(path) || (path != null && path.startsWith(APP_PATH + "/")));
    }

    private void openExternal(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (android.content.ActivityNotFoundException error) {
            Toast.makeText(this, "No app can open this link.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onBackPressed() {
        if(webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if(webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
