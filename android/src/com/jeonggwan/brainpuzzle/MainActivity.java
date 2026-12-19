package com.jeonggwan.brainpuzzle;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final String HOST = "appassets.androidplatform.net";
    private static final String ASSET_PREFIX = "/assets/";
    private static final String START_URL = "https://" + HOST + ASSET_PREFIX + "index.html";

    // GitHub Pages 자동 업데이트(OTA) 설정
    private static final String OTA_BASE = "https://ilovevorticity-lee.github.io/brain-puzzle/";
    private static final String OTA_VERSION_URL = OTA_BASE + "version.json";
    private static final String OTA_INDEX_URL = OTA_BASE + "index.html";
    private static final String PREFS_NAME = "brain_ota";
    private static final String KEY_CONTENT_VERSION = "content_version";
    private static final int BUNDLE_CONTENT_VERSION = 1;
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int READ_TIMEOUT_MS = 5000;
    private static final int MIN_HTML_BYTES = 1024;
    private static final int MAX_HTML_BYTES = 5 * 1024 * 1024;
    private static final long CHECK_COOLDOWN_MS = 60_000L;
    private static final long FRESH_LAUNCH_MS = 8_000L;

    private WebView web;
    private long createdAtMs = 0L;
    private volatile long lastCheckMs = 0L;
    private volatile boolean otaChecking = false;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        createdAtMs = System.currentTimeMillis();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(Color.parseColor("#E7F1FC"));
            getWindow().setNavigationBarColor(Color.parseColor("#E7F1FC"));
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            int flags = getWindow().getDecorView().getSystemUiVisibility()
                    | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            getWindow().getDecorView().setSystemUiVisibility(flags);
        }

        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#E7F1FC"));

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setDefaultTextEncodingName("utf-8");
        s.setTextZoom(100);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            s.setSafeBrowsingEnabled(false);
        }

        web.setHorizontalScrollBarEnabled(false);
        web.setVerticalScrollBarEnabled(false);
        web.setWebViewClient(new AssetClient());
        web.setWebChromeClient(new WebChromeClient());

        setContentView(web);
        web.loadUrl(START_URL);

        checkOtaInBackground();
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkOtaInBackground();
    }

    @Override
    public void onBackPressed() {
        if (web == null) {
            super.onBackPressed();
            return;
        }
        String js = "(function(){try{"
                + "var rep=document.getElementById('sectionReport');"
                + "if(rep&&rep.style.display!=='none'){"
                + "var tq=document.getElementById('tabQuiz');if(tq){tq.click();return 'handled';}}"
                + "}catch(e){}return 'exit';})()";
        web.evaluateJavascript(js, value -> {
            if (value != null && value.contains("exit")) {
                finish();
            }
        });
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.stopLoading();
            web.loadUrl("about:blank");
            web.removeAllViews();
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    // ===== 백그라운드 OTA 업데이트 체크 =====

    private void checkOtaInBackground() {
        long now = System.currentTimeMillis();
        if (otaChecking) {
            return;
        }
        if (lastCheckMs != 0L && now - lastCheckMs < CHECK_COOLDOWN_MS) {
            return;
        }
        lastCheckMs = now;
        otaChecking = true;
        new Thread(() -> {
            try {
                runOtaCheck();
            } catch (Throwable ignored) {
                // 오프라인·404·파싱 실패 등 모든 예외는 조용히 무시한다.
            } finally {
                otaChecking = false;
            }
        }, "brain-ota").start();
    }

    private void runOtaCheck() {
        long now = System.currentTimeMillis();

        byte[] versionBody = download(OTA_VERSION_URL + "?t=" + now, 64 * 1024);
        if (versionBody == null) {
            return;
        }
        int remoteVersion;
        try {
            remoteVersion = new JSONObject(new String(versionBody, StandardCharsets.UTF_8)).getInt("version");
        } catch (Exception e) {
            return;
        }

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        int localVersion = prefs.getInt(KEY_CONTENT_VERSION, BUNDLE_CONTENT_VERSION);
        if (remoteVersion <= localVersion) {
            return;
        }

        byte[] htmlBytes = download(OTA_INDEX_URL + "?t=" + System.currentTimeMillis(), MAX_HTML_BYTES);
        if (htmlBytes == null || htmlBytes.length < MIN_HTML_BYTES) {
            return;
        }
        String html = new String(htmlBytes, StandardCharsets.UTF_8);
        String lower = html.toLowerCase(Locale.ROOT);
        boolean validHtml = lower.contains("<html")
                && (html.contains("</html>") || html.contains("</HTML>"));
        if (!validHtml) {
            return;
        }

        File otaDir = new File(getFilesDir(), "ota");
        if (!otaDir.exists() && !otaDir.mkdirs()) {
            return;
        }
        File tmp = new File(otaDir, "index.html.tmp");
        File dest = new File(otaDir, "index.html");

        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(tmp);
            fos.write(htmlBytes);
            fos.flush();
            try {
                fos.getFD().sync();
            } catch (IOException ignored) {
            }
        } catch (IOException e) {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException ignored) {
                }
            }
            tmp.delete();
            return;
        }
        try {
            fos.close();
        } catch (IOException ignored) {
        }

        boolean replaced;
        try {
            // renameTo 는 같은 파일시스템에서 기존 대상을 원자적으로 덮어쓴다.
            replaced = tmp.renameTo(dest);
            if (!replaced && dest.exists() && dest.delete()) {
                replaced = tmp.renameTo(dest);
            }
        } catch (Throwable t) {
            replaced = false;
        }
        if (!replaced) {
            tmp.delete();
            return;
        }

        prefs.edit().putInt(KEY_CONTENT_VERSION, remoteVersion).apply();

        final boolean fresh = (System.currentTimeMillis() - createdAtMs) <= FRESH_LAUNCH_MS;
        new Handler(Looper.getMainLooper()).post(() -> {
            if (isFinishing()) {
                return;
            }
            Toast.makeText(MainActivity.this,
                    "새 버전으로 업데이트되었어요! 다음 화면부터 반영됩니다.",
                    Toast.LENGTH_SHORT).show();
            if (fresh && web != null) {
                web.reload();
            }
        });
    }

    private static byte[] download(String urlStr, int maxBytes) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setUseCaches(false);
            conn.setRequestMethod("GET");
            if (conn.getResponseCode() != 200) {
                return null;
            }
            return readBytes(conn.getInputStream(), maxBytes);
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static byte[] readBytes(InputStream in, int maxBytes) throws IOException {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            int total = 0;
            while ((n = in.read(buf)) != -1) {
                total += n;
                if (total > maxBytes) {
                    return null;
                }
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        } finally {
            try {
                in.close();
            } catch (IOException ignored) {
            }
        }
    }

    private class AssetClient extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            if (uri != null && HOST.equals(uri.getHost())) {
                String path = uri.getPath();
                if (path != null && path.startsWith(ASSET_PREFIX)) {
                    String name = path.substring(ASSET_PREFIX.length());
                    if ("index.html".equals(name)) {
                        WebResourceResponse ota = openOtaIndex();
                        if (ota != null) {
                            return ota;
                        }
                    }
                    try {
                        InputStream in = getAssets().open(name);
                        String mime = name.endsWith(".html") ? "text/html"
                                : name.endsWith(".js") ? "application/javascript"
                                : name.endsWith(".css") ? "text/css"
                                : "application/octet-stream";
                        return new WebResourceResponse(mime, mime.startsWith("text/") ? "utf-8" : null, in);
                    } catch (IOException e) {
                        return null;
                    }
                }
            }
            return null;
        }

        private WebResourceResponse openOtaIndex() {
            try {
                File f = new File(new File(getFilesDir(), "ota"), "index.html");
                if (f.exists() && f.isFile() && f.length() >= MIN_HTML_BYTES) {
                    InputStream in = new FileInputStream(f);
                    return new WebResourceResponse("text/html", "utf-8", in);
                }
            } catch (Throwable ignored) {
                // 읽기 실패 시 번들 자산으로 fallback
            }
            return null;
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            return uri == null || !HOST.equals(uri.getHost());
        }
    }
}
