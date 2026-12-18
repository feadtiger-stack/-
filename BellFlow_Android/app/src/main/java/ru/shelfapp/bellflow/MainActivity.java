package ru.shelfapp.bellflow;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private WebView webView;
    private ValueCallback<Uri[]> filePathCallback;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(true);
        ws.setAllowFileAccessFromFileURLs(true);
        ws.setAllowUniversalAccessFromFileURLs(true);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        webView.setBackgroundColor(0xFF080C16);
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView vw, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (filePathCallback != null) filePathCallback.onReceiveValue(null);
                filePathCallback = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("image/*");
                startActivityForResult(Intent.createChooser(i, "Выберите фото расписания"), 901);
                return true;
            }
        });
        webView.addJavascriptInterface(new AndroidBridge(this), "AndroidBridge");
        setContentView(webView);
        webView.loadUrl("file:///android_asset/www/index.html");
        WidgetUpdater.updateAll(this);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 901 && filePathCallback != null) {
            Uri[] out = (res == RESULT_OK && data != null && data.getData() != null) ? new Uri[]{ data.getData() } : null;
            filePathCallback.onReceiveValue(out);
            filePathCallback = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    public static class AndroidBridge {
        private final Context ctx;
        AndroidBridge(Context c) { this.ctx = c.getApplicationContext(); }

        @JavascriptInterface
        public void syncSchedule(String json) {
            SharedPreferences sp = ctx.getSharedPreferences("bellflow_prefs", Context.MODE_PRIVATE);
            sp.edit().putString("schedule_json", json).apply();
            WidgetUpdater.updateAll(ctx);
        }

        @JavascriptInterface
        public void saveSchedule(String json) {
            syncSchedule(json);
            try {
                org.json.JSONObject o = new org.json.JSONObject(json);
                String bg = o.optString("wbg", "");
                if (!bg.isEmpty()) setWidgetTheme(bg);
            } catch (Exception ignored) {}
        }

        @JavascriptInterface
        public void setWidgetTheme(String theme) {
            SharedPreferences sp = ctx.getSharedPreferences("bellflow_prefs", Context.MODE_PRIVATE);
            sp.edit().putString("widget_bg", theme).apply();
            WidgetUpdater.updateAll(ctx);
        }
    }
}
