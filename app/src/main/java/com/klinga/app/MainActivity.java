package com.klinga.app;

import android.app.WallpaperManager;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends AppCompatActivity {
    private WebView webView;
    private ValueCallback<Uri[]> filePathCallback;

    private final ActivityResultLauncher<Intent> fileChooserLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (filePathCallback == null) return;
                Uri[] results = null;
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri dataUri = result.getData().getData();
                    if (dataUri != null) results = new Uri[]{dataUri};
                }
                filePathCallback.onReceiveValue(results);
                filePathCallback = null;
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);

        webView.addJavascriptInterface(new KlingaBridge(), "AndroidBridge");
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                filePathCallback = callback;
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("image/*");
                fileChooserLauncher.launch(Intent.createChooser(intent, "Select Wallpaper"));
                return true;
            }
        });

        webView.loadUrl("file:///android_asset/index.html");
    }

    public class KlingaBridge {
        @JavascriptInterface
        public void setWallpaper(String imageSource) {
            new Thread(() -> {
                try {
                    Bitmap bitmap;
                    if (imageSource.startsWith("data:image")) {
                        String base64Data = imageSource.substring(imageSource.indexOf(",") + 1);
                        byte[] decoded = Base64.decode(base64Data, Base64.DEFAULT);
                        bitmap = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
                    } else {
                        HttpURLConnection conn = (HttpURLConnection) new URL(imageSource).openConnection();
                        conn.connect();
                        InputStream input = conn.getInputStream();
                        bitmap = BitmapFactory.decodeStream(input);
                    }
                    WallpaperManager wm = WallpaperManager.getInstance(MainActivity.this);
                    wm.setBitmap(bitmap);
                    runOnUiThread(() -> Toast.makeText(MainActivity.this, "Wallpaper Set Successfully!", Toast.LENGTH_SHORT).show());
                } catch (Exception e) {
                    runOnUiThread(() -> Toast.makeText(MainActivity.this, "Failed to set wallpaper", Toast.LENGTH_SHORT).show());
                }
            }).start();
        }
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
