package com.lifemanager.cloud;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

public class MainActivity extends Activity {

    /** Cloudflare Worker live URL for LM (Life Manager) */
    static final String DEFAULT_URL = "https://lifemanager-cloud.nstask.workers.dev/";

    private static final int REQ_FILE = 11;
    private static final int REQ_NOTIF = 12;

    static volatile String pendingGo = "";
    private WebView printWeb;
    private WebView web;
    private ValueCallback<Uri[]> fileCb;
    private boolean errorShown = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.parseColor("#0F172A"));
        getWindow().getDecorView().setBackgroundColor(Color.parseColor("#0D1520"));
        readGo(getIntent());

        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#0D1520"));
        web.setOverScrollMode(WebView.OVER_SCROLL_NEVER);
        web.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setLoadWithOverviewMode(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);

        web.addJavascriptInterface(new Bridge(), "AndroidApp");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                String scheme = u.getScheme() == null ? "" : u.getScheme();
                String host = u.getHost() == null ? "" : u.getHost();
                boolean isWeb = scheme.equals("http") || scheme.equals("https");
                String path = u.getPath() == null ? "" : u.getPath();
                boolean isDownload = path.startsWith("/backup/download");
                boolean cloud = host.endsWith("workers.dev") || host.endsWith("pages.dev");
                String mine = "";
                try {
                    String su = getSavedUrl();
                    mine = su.isEmpty() ? "" : (Uri.parse(su).getHost() == null ? "" : Uri.parse(su).getHost());
                } catch (Exception ignored) {}
                if (isWeb && !isDownload && (cloud || (!mine.isEmpty() && host.equals(mine)))) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) {}
                return true;
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame() && !errorShown) {
                    errorShown = true;
                    showErrorDialog();
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) { errorShown = false; }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                try {
                    startActivityForResult(params.createIntent(), REQ_FILE);
                } catch (Exception e) {
                    fileCb = null;
                    return false;
                }
                return true;
            }
        });

        askNotificationPermission();

        String url = getSavedUrl();
        if (url.isEmpty()) showUrlDialog("Paste your Cloudflare app URL");
        else web.loadUrl(url);
    }

    private SharedPreferences cfg() { return getSharedPreferences("cfg", Context.MODE_PRIVATE); }

    private String getSavedUrl() {
        String u = DEFAULT_URL;
        if (u == null || u.isEmpty()) u = cfg().getString("url", "");
        return u == null ? "" : u.trim();
    }

    private void showUrlDialog(String msg) {
        final EditText et = new EditText(this);
        et.setHint("https://lifemanager-cloud.nstask.workers.dev/");
        et.setSingleLine(false);
        et.setText(getSavedUrl());
        LinearLayout box = new LinearLayout(this);
        box.setPadding(48, 24, 48, 0);
        box.addView(et, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        new AlertDialog.Builder(this)
                .setTitle("LM App URL")
                .setMessage(msg)
                .setView(box)
                .setCancelable(false)
                .setPositiveButton("Open", (d, w) -> {
                    String u = et.getText().toString().trim();
                    if (!u.startsWith("http")) {
                        Toast.makeText(this, "URL must start with https://", Toast.LENGTH_LONG).show();
                        showUrlDialog(msg);
                        return;
                    }
                    cfg().edit().putString("url", u).apply();
                    web.loadUrl(u);
                })
                .show();
    }

    private void showErrorDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Connection Error")
                .setMessage("Unable to load LM. Check your internet connection or try again.")
                .setPositiveButton("Retry", (d, w) -> {
                    errorShown = false;
                    String u = getSavedUrl();
                    if (!u.isEmpty()) web.loadUrl(u);
                })
                .setNeutralButton("Change URL", (d, w) -> showUrlDialog("Paste the correct Cloudflare URL"))
                .setNegativeButton("Close", (d, w) -> errorShown = false)
                .show();
    }

    private void askNotificationPermission() {
        java.util.ArrayList<String> need = new java.util.ArrayList<>();
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            need.add(Manifest.permission.POST_NOTIFICATIONS);
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)
            need.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        if (!need.isEmpty()) requestPermissions(need.toArray(new String[0]), REQ_NOTIF);
    }

    private void updateLocation() {
        TaskWidget.refreshLocation(this);
        TaskWidget.refreshAll(this);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        updateLocation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateLocation();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        readGo(intent);
    }

    private void readGo(Intent intent) {
        try {
            String g = intent == null ? null : intent.getStringExtra("go");
            if (g != null && !g.isEmpty()) {
                pendingGo = g;
                intent.removeExtra("go");
            }
        } catch (Throwable ignored) {}
    }

    private void printHtml(final String html, final String title) {
        runOnUiThread(() -> {
            try {
                printWeb = new WebView(MainActivity.this);
                printWeb.getSettings().setJavaScriptEnabled(false);
                printWeb.setWebViewClient(new WebViewClient() {
                    @Override
                    public void onPageFinished(WebView view, String url) {
                        try {
                            android.print.PrintManager pm = (android.print.PrintManager) getSystemService(Context.PRINT_SERVICE);
                            String name = (title == null || title.isEmpty()) ? "LM Report" : title;
                            pm.print(name, view.createPrintDocumentAdapter(name), new android.print.PrintAttributes.Builder()
                                    .setMediaSize(android.print.PrintAttributes.MediaSize.ISO_A4)
                                    .setMinMargins(new android.print.PrintAttributes.Margins(450, 450, 450, 450))
                                    .setColorMode(android.print.PrintAttributes.COLOR_MODE_COLOR).build());
                        } catch (Throwable t) {
                            Toast.makeText(MainActivity.this, "Could not start printing", Toast.LENGTH_LONG).show();
                        }
                    }
                });
                printWeb.loadDataWithBaseURL("https://localhost/", html, "text/html", "UTF-8", null);
            } catch (Throwable t) {
                Toast.makeText(MainActivity.this, "Could not start printing", Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_FILE) {
            if (fileCb != null) {
                fileCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
                fileCb = null;
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onBackPressed() { moveTaskToBack(true); }

    @Override
    protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
    }

    public class Bridge {
        @JavascriptInterface public boolean isNative() { return true; }
        @JavascriptInterface public void setReminders(String json) { Reminders.save(MainActivity.this, json); Reminders.schedule(MainActivity.this); }
        @JavascriptInterface public void setWidget(String json) { TaskWidget.save(MainActivity.this, json); TaskWidget.refreshAll(MainActivity.this); }
        @JavascriptInterface public void setSession(String url, String token) { TaskWidget.setSession(MainActivity.this, url, token); }
        @JavascriptInterface public void setHj(int v) { TaskWidget.setHj(MainActivity.this, v); TaskWidget.refreshAll(MainActivity.this); }
        @JavascriptInterface public int getHj() { TaskWidget.loadHj(MainActivity.this); return Islamic.hijriAdj; }
        @JavascriptInterface public void setAsr(int f) { TaskWidget.setAsr(MainActivity.this, f); TaskWidget.refreshAll(MainActivity.this); }
        @JavascriptInterface public int getAsr() { TaskWidget.loadAsr(MainActivity.this); return Islamic.asrFactor; }
        @JavascriptInterface public void setPlace(String json) { TaskWidget.setPlace(MainActivity.this, json); TaskWidget.refreshAll(MainActivity.this); }
        @JavascriptInterface public String takeAction() { String g = pendingGo; pendingGo = ""; return g == null ? "" : g; }
        @JavascriptInterface public void printHtml(String html, String title) { MainActivity.this.printHtml(html, title); }
        @JavascriptInterface public void clearReminders() { Reminders.cancelAll(MainActivity.this); }
    }
}
