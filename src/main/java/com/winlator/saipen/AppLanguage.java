package com.winlator.saipen;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.os.LocaleList;
import android.preference.PreferenceManager;

import java.util.Locale;

/**
 * SAI Pen's own language: the words of this app (its screens, and its keys,
 * settings and notes over SAI). Not SAI's: SAI's menus are SaiLanguage.
 *
 * "" follows the device: Android picks the first of the device's languages
 * SAI Pen has (values-ru, values-ja, values-zh-rCN), else English.
 *
 * Android 13 and newer keep a language per app themselves (Settings > Apps >
 * SAI Pen > Language, listed by res/xml/saipen_locales.xml): the choice here
 * is that same setting (LocaleManager), so the two always agree, and Android
 * redraws SAI Pen's screens itself. Older Android has no such setting: the
 * choice is kept in SAI Pen's preferences and put into each screen as it is
 * made (applyOld, from SaiLauncherActivity and XServerDisplayActivity).
 */
public final class AppLanguage {
    /** Android 12 and older only: "", or one of CHOICES. */
    static final String PREF = "saipen_app_language";
    /** The languages SAI Pen has, "" first (the device's): as in saipen_locales.xml. */
    static final String[] CHOICES = {"", "en", "ja", "ru", "zh-CN"};
    /** Simplified Chinese: its tag, and its strings' folder (values-zh-rCN). */
    static final String ZH_CN = "zh-CN";

    private AppLanguage() {}

    /** Each language's name in itself, as the list shows it. */
    static String nameOf(String tag) {
        switch (tag) {
            case "en": return "English";
            case "ru": return "Русский";
            case "ja": return "日本語";
            case ZH_CN: return "简体中文";
            default:   return tag;
        }
    }

    /** "", or a language of CHOICES: what is chosen now. */
    static String chosen(Context c) {
        if (Build.VERSION.SDK_INT >= 33) {
            android.app.LocaleManager lm = c.getSystemService(android.app.LocaleManager.class);
            LocaleList list = lm == null ? LocaleList.getEmptyLocaleList() : lm.getApplicationLocales();
            return list.isEmpty() ? "" : supported(list.get(0).toLanguageTag());
        }
        return supported(prefs(c).getString(PREF, ""));
    }

    /** The language SAI Pen shows when it follows the device: the first of
     *  the device's languages it has, else English. */
    static String forDevice() {
        LocaleList list = Resources.getSystem().getConfiguration().getLocales();
        for (int i = 0; i < list.size(); i++) {
            String l = supported(list.get(i).toLanguageTag());
            if (!l.isEmpty()) return l;
        }
        return "en";
    }

    /** The language of CHOICES a tag ("ja", "en-US", "zh-Hans-CN",
     *  "zh_CN"...) is, else "" (follow the device). Chinese counts only
     *  when it is Simplified: zh-Hant, zh-TW, zh-HK and zh-MO are not. */
    static String supported(String tag) {
        if (tag == null) return "";
        String t = tag.replace('_', '-').toLowerCase(Locale.ROOT);
        String[] parts = t.split("-");
        String lang = parts[0];
        if (lang.equals("zh")) return simplified(parts) ? ZH_CN : "";
        for (String c : CHOICES) if (!c.isEmpty() && c.equals(lang)) return c;
        return "";
    }

    /** zh's other parts: Hans says Simplified, Hant or TW/HK/MO says
     *  Traditional; plain "zh", "zh-CN", "zh-SG" are Simplified. */
    private static boolean simplified(String[] parts) {
        for (int i = 1; i < parts.length; i++) if (parts[i].equals("hans")) return true;
        for (int i = 1; i < parts.length; i++) {
            switch (parts[i]) {
                case "hant": case "tw": case "hk": case "mo": return false;
                default: break;
            }
        }
        return true;
    }

    /** Chooses SAI Pen's language ("" = the device's). Android 13+: Android
     *  redraws the screens by itself. Older: the activity is made again. */
    static void choose(Activity a, String tag) {
        tag = supported(tag);
        if (Build.VERSION.SDK_INT >= 33) {
            android.app.LocaleManager lm = a.getSystemService(android.app.LocaleManager.class);
            if (lm != null) lm.setApplicationLocales(tag.isEmpty() ? LocaleList.getEmptyLocaleList() : LocaleList.forLanguageTags(tag));
            return;
        }
        prefs(a).edit().putString(PREF, tag).apply();
        a.recreate();
    }

    /**
     * Android 12 and older: puts the chosen language into this activity's
     * words, and the app's (toasts, notes made from the app context), before
     * its views are made. Nothing on Android 13+ (Android does it) or when
     * the device's language is followed.
     */
    @SuppressWarnings("deprecation")
    public static void applyOld(Activity a) {
        if (Build.VERSION.SDK_INT >= 33) return;
        String tag = supported(prefs(a).getString(PREF, ""));
        if (tag.isEmpty()) return;
        Locale locale = Locale.forLanguageTag(tag);
        Locale.setDefault(locale);
        for (Resources r : new Resources[] {a.getResources(), a.getApplicationContext().getResources()}) {
            Configuration conf = new Configuration(r.getConfiguration());
            conf.setLocales(new LocaleList(locale));
            r.updateConfiguration(conf, r.getDisplayMetrics());
        }
    }

    private static SharedPreferences prefs(Context c) {
        return PreferenceManager.getDefaultSharedPreferences(c);
    }
}
