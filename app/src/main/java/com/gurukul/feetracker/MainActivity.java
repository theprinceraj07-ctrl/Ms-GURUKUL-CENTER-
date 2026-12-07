package com.gurukul.feetracker;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Everything the app does lives in assets/www/index.html, running inside this
 * WebView. All student data is saved on the phone itself (IndexedDB, inside
 * the WebView's local storage for this app) -- nothing is sent anywhere, and
 * no internet connection is needed.
 *
 * This class only does native-side jobs the web page cannot do by itself:
 * open the local HTML file, hand the system's photo/file picker back to the
 * page (used both for a student's photo and for picking a backup file to
 * restore), and hand a backup file to the system's "Share" sheet so the
 * page's "Backup Now" button can save it somewhere safe (Drive, email,
 * WhatsApp, Files, etc.).
 */
public class MainActivity extends AppCompatActivity {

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

        webView.addJavascriptInterface(new WebAppBridge(), "Android");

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

        webView.loadUrl("file:///android_asset/www/index.html");
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && webView.canGoBack()) {
            webView.goBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    /** Exposed to the page's JavaScript as window.Android.* */
    private class WebAppBridge {
        @JavascriptInterface
        public void shareBackup(String json, String filename) {
            runOnUiThread(() -> {
                try {
                    File dir = new File(getCacheDir(), "backups");
                    //noinspection ResultOfMethodCallIgnored
                    dir.mkdirs();
                    File file = new File(dir, filename);
                    try (FileOutputStream fos = new FileOutputStream(file)) {
                        fos.write(json.getBytes(StandardCharsets.UTF_8));
                    }
                    Uri uri = FileProvider.getUriForFile(
                            MainActivity.this, getPackageName() + ".fileprovider", file);
                    Intent send = new Intent(Intent.ACTION_SEND);
                    send.setType("application/json");
                    send.putExtra(Intent.EXTRA_STREAM, uri);
                    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(send, "Save backup"));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this,
                            "Couldn't prepare the backup file.", Toast.LENGTH_LONG).show();
                }
            });
        }
    }
}
