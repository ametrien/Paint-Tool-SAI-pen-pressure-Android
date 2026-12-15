package com.winlator.saipen;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Color;
import android.util.Log;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The 3D body of the reference window (ReferencePanel, 3D): a posable body
 * to draw from, in a WebView. Everything comes out of the APK's assets
 * (saipen/pose3d: the page, three.js, two CC0 bodies by Quaternius); the
 * page is served under a made-up https address so its modules load, and
 * any other address gets nothing: the 3D body never goes online.
 */
final class Pose3dView {
    private static final String TAG = "SaiPen";
    /** The page's own address: never looked up, the WebView is answered here. */
    static final String HOST = "https://pen.assets/";
    static final String FOLDER = "saipen/pose3d/";

    private Pose3dView() {}

    @SuppressLint("SetJavaScriptEnabled")
    static WebView make(Activity a, Object bridge) {
        WebView w = new WebView(a);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setDomStorageEnabled(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(true);
        w.setBackgroundColor(Color.rgb(0x18, 0x18, 0x1B));
        w.setVerticalScrollBarEnabled(false);
        w.setHorizontalScrollBarEnabled(false);
        w.setOverScrollMode(WebView.OVER_SCROLL_NEVER);
        w.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest r) {
                return answer(a, r.getUrl().toString());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest r) {
                /* no links out of the page */
                return true;
            }
        });
        /* the page's only way out: ReferencePanel's PenBridge (keep the pose, the
         * window's height, ⇋, a picture of the view); no other page ever loads */
        if (bridge != null) w.addJavascriptInterface(bridge, "PenBridge");
        w.loadUrl(HOST + "index.html");
        return w;
    }

    /** A file of the page from the assets, or an empty "not found". */
    static WebResourceResponse answer(Activity a, String url) {
        String path = assetPath(url);
        if (path != null) {
            try {
                InputStream in = a.getAssets().open(FOLDER + path);
                Map<String, String> headers = new HashMap<>();
                headers.put("Cache-Control", "no-store");
                return new WebResourceResponse(mimeOf(path), "utf-8", 200, "OK", headers, in);
            } catch (IOException e) {
                Log.w(TAG, "3D body: no " + path + " in the APK");
            }
        }
        return new WebResourceResponse("text/plain", "utf-8", 404, "Not here", new HashMap<>(),
            new ByteArrayInputStream(new byte[0]));
    }

    /** The asset path of a page address ("three/build/three.module.min.js"),
     *  or null for anything outside the page's folder. */
    static String assetPath(String url) {
        if (url == null || !url.startsWith(HOST)) return null;
        String p = url.substring(HOST.length());
        int cut = p.length();
        for (char c : new char[] {'?', '#'}) {
            int i = p.indexOf(c);
            if (i >= 0 && i < cut) cut = i;
        }
        p = p.substring(0, cut);
        if (p.isEmpty()) p = "index.html";
        /* nothing above the folder */
        if (p.startsWith("/") || p.contains("..") || p.contains("\\")) return null;
        return p;
    }

    static String mimeOf(String path) {
        String p = path.toLowerCase(Locale.ROOT);
        if (p.endsWith(".html")) return "text/html";
        if (p.endsWith(".js")) return "text/javascript";
        if (p.endsWith(".glb")) return "model/gltf-binary";
        if (p.endsWith(".json")) return "application/json";
        return "application/octet-stream";
    }
}
