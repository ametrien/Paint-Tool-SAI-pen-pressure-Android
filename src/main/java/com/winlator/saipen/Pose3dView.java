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
import java.io.File;
import java.io.FileInputStream;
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
 *
 * Own models: .glb files the person puts in F:\3D models (on the tablet
 * Documents/SAI Drawings/3D models) are offered beside the two bodies,
 * read from there as they are (own/list.json, own/<name>.glb).
 */
final class Pose3dView {
    private static final String TAG = "SaiPen";
    /** The page's own address: never looked up, the WebView is answered here. */
    static final String HOST = "https://pen.assets/";
    static final String FOLDER = "saipen/pose3d/";
    /** The own models' folder, beside References in SAI's drawings folder. */
    static final String OWN_MODELS = "3D models";
    /** Bigger files are left out: a phone's WebView would struggle. */
    static final long OWN_MAX_BYTES = 150L << 20;

    static File ownFolder() {
        return new File(SaiPenSetup.drawingsFolder(), OWN_MODELS);
    }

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
        w.loadUrl(HOST + "index.html?lang=" + pageLanguage(AppLanguage.chosen(a), AppLanguage.forDevice()));
        return w;
    }

    /** The page's language: SAI Pen's own (chosen, else the device's), as the page names it. */
    static String pageLanguage(String chosen, String device) {
        String l = chosen == null || chosen.isEmpty() ? device : chosen;
        if (AppLanguage.ZH_CN.equals(l)) return "zh";
        return "ja".equals(l) || "ru".equals(l) ? l : "en";
    }

    /** A file of the page from the assets, or an empty "not found". */
    static WebResourceResponse answer(Activity a, String url) {
        String path = assetPath(url);
        if ("own/list.json".equals(path)) {
            byte[] json = listJson(ownFolder().list()).getBytes(java.nio.charset.StandardCharsets.UTF_8);
            return new WebResourceResponse("application/json", "utf-8", 200, "OK", noStore(), new ByteArrayInputStream(json));
        }
        String own = ownName(path);
        if (own != null) {
            File f = new File(ownFolder(), own);
            if (f.isFile() && f.length() <= OWN_MAX_BYTES) {
                try {
                    return new WebResourceResponse(mimeOf(own), "utf-8", 200, "OK", noStore(), new FileInputStream(f));
                } catch (IOException e) {
                    Log.w(TAG, "3D body: an own model could not be read");
                }
            }
        } else if (path != null && !path.startsWith("own/")) {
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

    private static Map<String, String> noStore() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Cache-Control", "no-store");
        return headers;
    }

    static boolean isModelFile(String name) {
        return name != null && name.toLowerCase(Locale.ROOT).endsWith(".glb") && !name.startsWith(".")
            && name.indexOf('/') < 0 && name.indexOf('\\') < 0 && !name.contains("..");
    }

    /** The own model a page path asks for ("own/My%20dragon.glb" -> "My dragon.glb"), or null. */
    static String ownName(String path) {
        if (path == null || !path.startsWith("own/")) return null;
        String name;
        try {
            name = java.net.URLDecoder.decode(path.substring(4).replace("+", "%2B"), "UTF-8");
        } catch (Exception e) {
            return null;
        }
        return isModelFile(name) ? name : null;
    }

    /** The own models' file names, sorted, as a JSON array of strings. */
    static String listJson(String[] names) {
        java.util.List<String> ok = new java.util.ArrayList<>();
        if (names != null) for (String n : names) if (isModelFile(n)) ok.add(n);
        java.util.Collections.sort(ok, String.CASE_INSENSITIVE_ORDER);
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < ok.size(); i++) {
            if (i > 0) b.append(',');
            b.append('"');
            for (char c : ok.get(i).toCharArray()) {
                if (c == '"' || c == '\\') b.append('\\').append(c);
                else if (c < 0x20) b.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                else b.append(c);
            }
            b.append('"');
        }
        return b.append(']').toString();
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
