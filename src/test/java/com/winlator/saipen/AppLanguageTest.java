package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.Test;

public class AppLanguageTest {
    @Test public void onlyItsOwnLanguagesAreKept() {
        assertEquals("ru", AppLanguage.supported("ru"));
        assertEquals("ja", AppLanguage.supported("ja"));
        assertEquals("en", AppLanguage.supported("en"));
        /* a region or script after the language: still that language */
        assertEquals("en", AppLanguage.supported("en-US"));
        assertEquals("ja", AppLanguage.supported("ja_JP"));
        /* Chinese: only Simplified has strings (values-zh-rCN) */
        assertEquals("zh-CN", AppLanguage.supported("zh-CN"));
        assertEquals("zh-CN", AppLanguage.supported("zh"));
        assertEquals("zh-CN", AppLanguage.supported("zh-Hans-CN"));
        assertEquals("zh-CN", AppLanguage.supported("zh-SG"));
        assertEquals("zh-CN", AppLanguage.supported("zh-Hans-HK"));
        assertEquals("", AppLanguage.supported("zh-TW"));
        assertEquals("", AppLanguage.supported("zh-Hant-TW"));
        assertEquals("", AppLanguage.supported("zh-HK"));
        assertEquals("", AppLanguage.supported("zh_MO"));
        /* a language SAI Pen doesn't have, or nothing: follow the device */
        assertEquals("", AppLanguage.supported("de"));
        assertEquals("", AppLanguage.supported(""));
        assertEquals("", AppLanguage.supported(null));
    }

    @Test public void namesAreInTheirOwnLanguage() {
        assertEquals("English", AppLanguage.nameOf("en"));
        assertEquals("Русский", AppLanguage.nameOf("ru"));
        assertEquals("日本語", AppLanguage.nameOf("ja"));
        assertEquals("简体中文", AppLanguage.nameOf("zh-CN"));
    }

    /** Android's per-app language list (saipen_locales.xml) and the choices
     *  in SAI Pen are the same languages, and each one has its strings. */
    @Test public void androidsListMatchesTheChoices() throws Exception {
        File res = new File("src/main/res");
        String xml = new String(Files.readAllBytes(new File(res, "xml/saipen_locales.xml").toPath()), StandardCharsets.UTF_8);
        List<String> listed = new ArrayList<>();
        Matcher m = Pattern.compile("android:name=\"([^\"]+)\"").matcher(xml);
        while (m.find()) listed.add(m.group(1));
        List<String> choices = new ArrayList<>();
        for (String c : AppLanguage.CHOICES) if (!c.isEmpty()) choices.add(c);
        assertEquals(choices, listed);
        for (String c : choices) {
            if (c.equals("en")) continue;
            /* "zh-CN" is values-zh-rCN: Android's folder names put r before a region */
            String folder = "values-" + c.replace("-", "-r");
            for (String f : new String[] {"saipen_strings.xml", "saipen_browse_strings.xml", "saipen_gestures_strings.xml",
                    "saipen_keys_strings.xml", "saipen_recap_strings.xml"})
                assertTrue(folder + "/" + f, new File(res, folder + "/" + f).isFile());
        }
    }
}
