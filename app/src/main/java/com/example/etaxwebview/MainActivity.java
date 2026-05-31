package com.example.etaxwebview;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.JsResult;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final String LOGIN_URL = "https://tpass.beijing.chinatax.gov.cn:8443/#/login"
            + "?redirect_uri=https%3A%2F%2Fetax.beijing.chinatax.gov.cn%3A8443%2Fmhzx%2Fapi%2Fmh%2Ftpass%2Fcode"
            + "&client_id=se8dc9bba4s9466a93bb2qaab2b8c9ca"
            + "&response_type=code"
            + "&state=d5f2fffe65c04d5398f8363d3808d69b"
            + "&client_pid=se8dc9bba4s9466a93bb2qaab2b8c9ca";

    private static final int FILE_CHOOSER_REQUEST_CODE = 1001;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1002;

    private WebView webView;
    private ProgressBar progressBar;
    private TextView logView;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<String> testLogs = new ArrayList<>();
    private ValueCallback<Uri[]> filePathCallback;
    private GeolocationPermissions.Callback geolocationCallback;
    private String geolocationOrigin;
    private boolean testRunning;
    private int testStep;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setVisibility(View.GONE);

        webView = new WebView(this);

        RelativeLayout root = new RelativeLayout(this);
        LinearLayout toolbar = createToolbar();
        logView = createLogView();

        RelativeLayout.LayoutParams toolbarParams = new RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.WRAP_CONTENT
        );
        root.addView(toolbar, toolbarParams);

        RelativeLayout.LayoutParams logParams = new RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.WRAP_CONTENT
        );
        logParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
        root.addView(logView, logParams);

        RelativeLayout.LayoutParams webViewParams = new RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.MATCH_PARENT
        );
        webViewParams.addRule(RelativeLayout.BELOW, toolbar.getId());
        webViewParams.addRule(RelativeLayout.ABOVE, logView.getId());
        root.addView(webView, webViewParams);

        RelativeLayout.LayoutParams progressParams = new RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                dpToPx(3)
        );
        progressParams.addRule(RelativeLayout.BELOW, toolbar.getId());
        root.addView(progressBar, progressParams);

        setContentView(root);

        configureCookies();
        configureWebView();
        webView.addJavascriptInterface(new TestBridge(), "TestBridge");

        if (savedInstanceState == null) {
            webView.loadUrl(LOGIN_URL);
        } else {
            webView.restoreState(savedInstanceState);
        }
    }

    private LinearLayout createToolbar() {
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setId(View.generateViewId());
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setPadding(dpToPx(8), dpToPx(4), dpToPx(8), dpToPx(4));
        toolbar.setBackgroundColor(0xFFFFFFFF);

        toolbar.addView(createToolbarButton("Refresh", v -> webView.reload()));
        toolbar.addView(createToolbarButton("Test", v -> runReminderNoticeTest()));

        return toolbar;
    }

    private Button createToolbarButton(String text, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setOnClickListener(listener);
        button.setSingleLine(true);
        button.setTextSize(13);
        button.setPadding(0, 0, 0, 0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setLayoutParams(new LinearLayout.LayoutParams(0, dpToPx(42), 1));
        return button;
    }

    private TextView createLogView() {
        TextView view = new TextView(this);
        view.setId(View.generateViewId());
        view.setText("\u65e5\u5fd7\uff1a\u5f85\u5f00\u59cb");
        view.setTextSize(12);
        view.setTextColor(0xFF222222);
        view.setBackgroundColor(0xFFFFF7D6);
        view.setPadding(dpToPx(8), dpToPx(4), dpToPx(8), dpToPx(4));
        view.setMinLines(5);
        view.setMaxLines(8);
        view.setHeight(dpToPx(150));
        return view;
    }

    private void configureCookies() {
        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            cookieManager.setAcceptThirdPartyCookies(webView, true);
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void configureWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setGeolocationEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setTextZoom(100);
        settings.setSupportMultipleWindows(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        webView.setInitialScale(50);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme();
                if ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) {
                    view.loadUrl(uri.toString());
                    return true;
                }
                openExternal(uri);
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                progressBar.setVisibility(View.VISIBLE);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                progressBar.setVisibility(View.GONE);
                normalizePageScale();
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progressBar.setProgress(newProgress);
                progressBar.setVisibility(newProgress >= 100 ? View.GONE : View.VISIBLE);
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, android.os.Message resultMsg) {
                WebView popupWebView = new WebView(MainActivity.this);
                popupWebView.setWebViewClient(new WebViewClient() {
                    @Override
                    public boolean shouldOverrideUrlLoading(WebView popupView, WebResourceRequest request) {
                        webView.loadUrl(request.getUrl().toString());
                        return true;
                    }
                });
                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(popupWebView);
                resultMsg.sendToTarget();
                return true;
            }

            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> filePath, FileChooserParams fileChooserParams) {
                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                }
                filePathCallback = filePath;
                try {
                    startActivityForResult(fileChooserParams.createIntent(), FILE_CHOOSER_REQUEST_CODE);
                } catch (ActivityNotFoundException e) {
                    filePathCallback = null;
                    Toast.makeText(MainActivity.this, "No file chooser available", Toast.LENGTH_SHORT).show();
                    return false;
                }
                return true;
            }

            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M
                        || checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    callback.invoke(origin, true, false);
                    return;
                }
                geolocationOrigin = origin;
                geolocationCallback = callback;
                requestPermissions(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                }, LOCATION_PERMISSION_REQUEST_CODE);
            }

            @Override
            public boolean onJsAlert(WebView view, String url, String message, JsResult result) {
                return super.onJsAlert(view, url, message, result);
            }
        });

        webView.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition, String mimeType, long contentLength) {
                DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
                request.addRequestHeader("Cookie", CookieManager.getInstance().getCookie(url));
                request.addRequestHeader("User-Agent", userAgent);
                request.setMimeType(mimeType);
                request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "etax-download");
                DownloadManager downloadManager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                if (downloadManager != null) {
                    downloadManager.enqueue(request);
                    Toast.makeText(MainActivity.this, "Download started", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        webView.saveState(outState);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER_REQUEST_CODE && filePathCallback != null) {
            Uri[] result = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
            filePathCallback.onReceiveValue(result);
            filePathCallback = null;
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE && geolocationCallback != null) {
            boolean granted = false;
            for (int grantResult : grantResults) {
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    granted = true;
                    break;
                }
            }
            geolocationCallback.invoke(geolocationOrigin, granted, false);
            geolocationCallback = null;
            geolocationOrigin = null;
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

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.setWebChromeClient(null);
            webView.setWebViewClient(null);
            webView.destroy();
        }
        super.onDestroy();
    }

    private void openExternal(Uri uri) {
        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private void runReminderNoticeTest() {
        testRunning = true;
        testStep = 0;
        testLogs.clear();
        appendLog("Test started");
        runCurrentTestStep();
    }

    private void runCurrentTestStep() {
        if (!testRunning) {
            return;
        }
        handler.postDelayed(() -> {
            if (!testRunning) {
                return;
            }
            normalizePageScale();
            if (testStep == 0) {
                clickByText("unpaid notice", new String[]{
                        "\\u672a\\u7f34\\u7eb3\\u7a0e(\\u8d39)\\u6b3e\\u63d0\\u793a",
                        "\\u672a\\u7f34\\u7eb3\\u7a0e\\uff08\\u8d39\\uff09\\u6b3e\\u63d0\\u793a"
                }, true);
            } else if (testStep == 1) {
                clickReminderBreadcrumbOrBack();
            } else if (testStep == 2) {
                clickByText("notice", new String[]{"\\u901a\\u77e5\\u516c\\u544a"}, false);
            } else if (testStep == 3) {
                fillDatesAndQuery();
            }
        }, 5500);
    }

    private void clickByText(String name, String[] encodedKeys, boolean likelyNavigates) {
        StringBuilder keys = new StringBuilder("[");
        for (int i = 0; i < encodedKeys.length; i++) {
            if (i > 0) {
                keys.append(",");
            }
            keys.append("'").append(encodedKeys[i]).append("'");
        }
        keys.append("]");

        String script = jsBase()
                + "var n=findText(" + keys + ");"
                + "if(n){report('" + name + ": click');fire(clickable(n));return 'clicked';}"
                + "else{report('" + name + ": not found');return 'not_found';}"
                + "})();";
        webView.evaluateJavascript(script, value -> {
            if (value != null && value.contains("clicked")) {
                testStep++;
                if (!likelyNavigates) {
                    runCurrentTestStep();
                } else {
                    handler.postDelayed(this::runCurrentTestStep, 6500);
                }
            } else {
                testRunning = false;
            }
        });
    }

    private void normalizePageScale() {
        if (webView == null) {
            return;
        }
        for (int i = 0; i < 8; i++) {
            webView.zoomOut();
        }
        String script = "(function(){"
                + "var m=document.querySelector('meta[name=viewport]');"
                + "if(!m){m=document.createElement('meta');m.name='viewport';document.head.appendChild(m);}"
                + "m.setAttribute('content','width=1200, initial-scale=0.35, minimum-scale=0.25, maximum-scale=3, user-scalable=yes');"
                + "document.documentElement.style.webkitTextSizeAdjust='100%';"
                + "document.body.style.webkitTextSizeAdjust='100%';"
                + "})();";
        webView.evaluateJavascript(script, null);
    }

    private void clickReminderBreadcrumbOrBack() {
        String script = jsBase()
                + "if(findText(['\\u901a\\u77e5\\u516c\\u544a'])){report('reminder list: already open');return 'already';}"
                + "else{var n=findExactText(['\\u6211\\u7684\\u63d0\\u9192']);"
                + "if(n){report('my reminder text: click');fireSelf(n);return 'clicked';}"
                + "else{report('my reminder text: not found');return 'not_found';}}"
                + "})();";
        webView.evaluateJavascript(script, value -> {
            if (value != null && (value.contains("clicked") || value.contains("already"))) {
                testStep++;
                handler.postDelayed(() -> {
                    if (!testRunning) {
                        return;
                    }
                    verifyReminderListThenContinue();
                }, 6500);
            } else {
                testRunning = false;
            }
        });
    }

    private void verifyReminderListThenContinue() {
        String script = jsBase()
                + "if(findText(['\\u901a\\u77e5\\u516c\\u544a'])){report('reminder list: verified');return 'ok';}"
                + "else{report('reminder list: not open, goBack');return 'back';}"
                + "})();";
        webView.evaluateJavascript(script, value -> {
            if (value != null && value.contains("ok")) {
                runCurrentTestStep();
            } else {
                webView.goBack();
                handler.postDelayed(this::runCurrentTestStep, 6500);
            }
        });
    }

    private void fillDatesAndQuery() {
        appendLog("date picker start");
        clickDateInput(0, () -> handler.postDelayed(() ->
                clickCalendarDay("1", () -> handler.postDelayed(() ->
                        clickDateInput(1, () -> handler.postDelayed(() ->
                                clickCalendarDay("13", () -> handler.postDelayed(this::clickQueryAndFinish, 1200))
                        , 1200))
                , 1200))
        , 1200));
    }

    private void clickDateInput(int index, Runnable next) {
        String script = jsBase()
                + "function tapAt(doc,x,y){var e=doc.elementFromPoint(x,y);if(!e)return false;report('date input " + (index + 1) + ": tap');fireSelf(e);return true;}"
                + "function visibleInputs(){var out=[];docs().forEach(function(d){out=out.concat([].slice.call(d.querySelectorAll('input')).filter(function(i){return !i.disabled&&!i.readOnly;}));});return out;}"
                + "var inputs=visibleInputs();"
                + "var targets=inputs.filter(function(i){return ((i.placeholder||'').indexOf('\\u8bf7\\u9009\\u62e9\\u65e5\\u671f')>=0);});"
                + "if(targets[" + index + "]){report('date input " + (index + 1) + ": click');fireSelf(targets[" + index + "]);return 'clicked';}"
                + "var label=null;docs().some(function(d){var nodes=[].slice.call(d.querySelectorAll('span,div,label,p,td'));var c=nodes.filter(function(n){return visible(n)&&txt(n).indexOf('\\u63a5\\u6536\\u65e5\\u671f')>=0;}).sort(function(a,b){return txt(a).length-txt(b).length;});if(c.length){label=c[0];return true;}return false;});"
                + "if(label){var r=label.getBoundingClientRect();var doc=label.ownerDocument;var x=r.right+(" + (index == 0 ? "120" : "350") + ");var y=r.top+r.height/2;if(tapAt(doc,x,y)){return 'clicked';}}"
                + "report('date input " + (index + 1) + ": not found');return 'not_found';"
                + "})();";
        webView.evaluateJavascript(script, value -> {
            if (value != null && value.contains("clicked")) {
                next.run();
            } else {
                testRunning = false;
            }
        });
    }

    private void clickCalendarDay(String day, Runnable next) {
        String script = jsBase()
                + "function bad(n){var e=n;while(e&&e!==n.ownerDocument.body){var c=(e.className||'').toString();if(c.indexOf('disabled')>=0||c.indexOf('prev')>=0||c.indexOf('next')>=0){return true;}e=e.parentElement;}return false;}"
                + "function findDay(day){var best=null;docs().some(function(d){var nodes=[].slice.call(d.querySelectorAll('td,button,span,div,a'));var c=nodes.filter(function(n){return visible(n)&&txt(n)===day&&!bad(n);}).sort(function(a,b){return a.children.length-b.children.length;});if(c.length){best=c[0];return true;}return false;});return best;}"
                + "function tapDayByGrid(day){var tapped=false;docs().some(function(d){var nodes=[].slice.call(d.querySelectorAll('div,table,tbody'));var panels=nodes.filter(function(n){var t=txt(n);var r=n.getBoundingClientRect();return visible(n)&&r.width>250&&r.height>220&&t.indexOf('2026')>=0&&t.indexOf('13')>=0&&t.indexOf('31')>=0;}).sort(function(a,b){return a.getBoundingClientRect().height-b.getBoundingClientRect().height;});if(!panels.length)return false;var r=panels[0].getBoundingClientRect();var col,row;if(day==='1'){col=4;row=1;}else if(day==='13'){col=2;row=3;}else{return false;}var x=r.left+r.width*(col+0.5)/7;var y=r.top+r.height*(row+1.55)/7;var e=d.elementFromPoint(x,y);if(e){report('date day '+day+': grid tap');fireSelf(e);tapped=true;return true;}return false;});return tapped;}"
                + "var d=findDay('" + day + "');"
                + "if(d){report('date day " + day + ": click');fireSelf(d);return 'clicked';}"
                + "else if(tapDayByGrid('" + day + "')){return 'clicked';}"
                + "else{report('date day " + day + ": not found');return 'not_found';}"
                + "})();";
        webView.evaluateJavascript(script, value -> {
            if (value != null && value.contains("clicked")) {
                next.run();
            } else {
                testRunning = false;
            }
        });
    }

    private void clickQueryAndFinish() {
        String script = jsBase()
                + "var q=findText(['\\u67e5\\u8be2']);"
                + "if(q){report('query: click');fire(clickable(q));return 'finished';}"
                + "else{report('query: not found');return 'not_found';}"
                + "})();";
        webView.evaluateJavascript(script, value -> {
            testRunning = false;
            appendLog("Test finished");
        });
    }

    private String jsBase() {
        return "(function(){"
                + "function report(s){try{TestBridge.report(s);}catch(e){}}"
                + "function docs(){var out=[];function walk(d){if(!d)return;out.push(d);[].slice.call(d.querySelectorAll('iframe,frame')).forEach(function(f){try{walk(f.contentDocument||f.contentWindow.document);}catch(e){}});}walk(document);return out;}"
                + "function win(e){return (e.ownerDocument&&e.ownerDocument.defaultView)||window;}"
                + "function visible(e){var w=win(e),r=e.getBoundingClientRect(),s=w.getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden'&&s.opacity!=='0';}"
                + "function txt(e){return (e.innerText||e.textContent||e.value||'').replace(/\\s+/g,'').trim();}"
                + "function clickable(e){var p=e.closest('a,button,[role=button],[onclick],li,td');if(p)return p;p=e.parentElement;while(p&&p!==e.ownerDocument.body){var c=win(e).getComputedStyle(p).cursor;if(c==='pointer'||p.onclick||p.getAttribute('role')==='button')return p;p=p.parentElement;}return e;}"
                + "function fire(e){try{e.scrollIntoView({block:'center',inline:'center'});}catch(x){};['pointerdown','mousedown','mouseup','click'].forEach(function(t){try{e.dispatchEvent(new (win(e).MouseEvent)(t,{bubbles:true,cancelable:true,view:win(e)}));}catch(x){}});try{e.click();}catch(x){}}"
                + "function fireSelf(e){try{e.scrollIntoView({block:'center',inline:'center'});}catch(x){};var r=e.getBoundingClientRect(),cx=r.left+r.width/2,cy=r.top+r.height/2;['pointerdown','mousedown','mouseup','click'].forEach(function(t){try{e.dispatchEvent(new (win(e).MouseEvent)(t,{bubbles:true,cancelable:true,view:win(e),clientX:cx,clientY:cy}));}catch(x){}});try{e.click();}catch(x){}}"
                + "function findExactText(keys){var best=null;docs().some(function(d){var nodes=[].slice.call(d.querySelectorAll('a,button,[role=button],[onclick],li,td,span,div,p'));keys.some(function(k){var c=nodes.filter(function(n){return visible(n)&&txt(n)===k;}).sort(function(a,b){return a.children.length-b.children.length;});if(c.length){best=c[0];return true;}return false;});return !!best;});return best;}"
                + "function findText(keys){var best=null;docs().some(function(d){var nodes=[].slice.call(d.querySelectorAll('a,button,[role=button],[onclick],li,td,span,div,p'));keys.some(function(k){var c=nodes.filter(function(n){return visible(n)&&txt(n).indexOf(k)>=0;}).sort(function(a,b){return txt(a).length-txt(b).length;});if(c.length){best=c[0];return true;}return false;});return !!best;});return best;}";
    }

    private class TestBridge {
        @JavascriptInterface
        public void report(String message) {
            runOnUiThread(() -> appendLog(message));
        }
    }

    private void appendLog(String message) {
        String line = (testLogs.size() + 1) + ". " + translateLog(message);
        testLogs.add(line);
        while (testLogs.size() > 6) {
            testLogs.remove(0);
        }
        StringBuilder text = new StringBuilder("\u65e5\u5fd7\uff1a\n");
        for (String log : testLogs) {
            text.append(log).append("\n");
        }
        if (logView != null) {
            logView.setText(text.toString().trim());
        }
        Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
    }

    private String translateLog(String message) {
        if ("Test started".equals(message)) {
            return "\u6d4b\u8bd5\u5f00\u59cb";
        }
        if ("Test finished".equals(message)) {
            return "\u6d4b\u8bd5\u5b8c\u6210";
        }
        return message
                .replace("unpaid notice: click", "\u70b9\u51fb\u672a\u7f34\u7eb3\u7a0e\u8d39\u6b3e\u63d0\u793a")
                .replace("my reminder text: click", "\u70b9\u51fb\u6211\u7684\u63d0\u9192")
                .replace("reminder list: verified", "\u5df2\u8fdb\u5165\u63d0\u9192\u5217\u8868")
                .replace("notice: click", "\u70b9\u51fb\u901a\u77e5\u516c\u544a")
                .replace("date picker start", "\u5f00\u59cb\u9009\u62e9\u65e5\u671f")
                .replace("date input 1: click", "\u70b9\u51fb\u5f00\u59cb\u65e5\u671f")
                .replace("date input 2: click", "\u70b9\u51fb\u7ed3\u675f\u65e5\u671f")
                .replace("date input 1: tap", "\u70b9\u51fb\u5f00\u59cb\u65e5\u671f\u533a\u57df")
                .replace("date input 2: tap", "\u70b9\u51fb\u7ed3\u675f\u65e5\u671f\u533a\u57df")
                .replace("date day 1: click", "\u9009\u62e95\u67081\u65e5")
                .replace("date day 13: click", "\u9009\u62e95\u670813\u65e5")
                .replace("date day 1: grid tap", "\u6309\u65e5\u5386\u4f4d\u7f6e\u9009\u62e95\u67081\u65e5")
                .replace("date day 13: grid tap", "\u6309\u65e5\u5386\u4f4d\u7f6e\u9009\u62e95\u670813\u65e5")
                .replace("query: click", "\u70b9\u51fb\u67e5\u8be2")
                .replace("not found", "\u672a\u627e\u5230")
                .replace("already open", "\u5df2\u6253\u5f00");
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
