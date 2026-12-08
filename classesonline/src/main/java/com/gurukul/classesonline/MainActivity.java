package com.gurukul.classesonline;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

/**
 * This app is a thin, named shortcut to the real M.S. Classes Online page,
 * which lives on claude.ai and keeps running and updating there. Unlike the
 * fee tracker app, nothing is stored on the phone itself: every screen,
 * save, and AI answer needs an internet connection, the same as opening the
 * link in a browser would.
 *
 * Opening a link to somewhere other than claude.ai (a YouTube video, a
 * Google Meet call, a Drive note, a WhatsApp share) hands it to the
 * matching app on the phone instead of trying to show it inside this
 * WebView, and the system Back button returns here afterwards.
 */
public class MainActivity extends AppCompatActivity {

    /** The published M.S. Classes Online page. */
    private static final String APP_URL = "https://claude.ai/artifact/8Gk11ZUyhjJq5LBZu482ZL";
    private static final String APP_HOST = "claude.ai";

    private WebView webView;
    private ValueCallback<Uri[]> pendingFileCallback;
    private ActivityResultLauncher<String> pickFileLauncher;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        pickFileLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (pendingFileCallback != null) {
                        pendingFileCallback.onReceiveValue(uri == null ? null : new Uri[]{uri});
                        pendingFileCallback = null;
                    }
                });

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setMediaPlaybackRequiresUserGesture(false);
        // A standard mobile Chrome identity, rather than Android's default
        // WebView label, so the page's own sign-in works the same way it
        // would in a normal phone browser.
        settings.setUserAgentString(
                "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 "
                        + "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36");

        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String host = uri.getHost();
                if (host != null && (host.equals(APP_HOST) || host.endsWith("." + APP_HOST))) {
                    return false; // keep claude.ai itself inside the app
                }
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this,
                            "Couldn't find an app to open that link.", Toast.LENGTH_SHORT).show();
                }
                return true;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> filePathCallback,
                                              FileChooserParams fileChooserParams) {
                if (pendingFileCallback != null) {
                    pendingFileCallback.onReceiveValue(null);
                }
                pendingFileCallback = filePathCallback;
                String[] acceptTypes = fileChooserParams.getAcceptTypes();
                String mime = (acceptTypes != null && acceptTypes.length > 0 && acceptTypes[0] != null
                        && !acceptTypes[0].isEmpty()) ? acceptTypes[0] : "*/*";
                try {
                    pickFileLauncher.launch(mime);
                } catch (Exception e) {
                    pendingFileCallback = null;
                    return false;
                }
                return true;
            }
        });

        webView.loadUrl(APP_URL);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && webView.canGoBack()) {
            webView.goBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
