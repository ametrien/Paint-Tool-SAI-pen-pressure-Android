package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.Test;

/** The texts for adding references and taking colours, in every language. */
public class RefTextsTest {
    private static final String[] NAMES = {"saipen_ref_add", "saipen_ref_adding", "saipen_ref_some_unread", "saipen_ref_from_mine",
        "saipen_ref_from_downloads", "saipen_ref_no_downloads", "saipen_ref_add_this", "saipen_ref_add_this_long", "saipen_ref_added",
        "saipen_ref_pipette", "saipen_ref_pipette_how", "saipen_color_no_wheel", "saipen_color_busy", "saipen_color_not_taken",
        "saipen_share_label", "saipen_share_later", "saipen_share_first"};

    @Test
    public void everyLanguageHasThem() throws Exception {
        for (String folder : new String[] {"values", "values-ru", "values-ja", "values-zh-rCN"}) {
            String xml = new String(Files.readAllBytes(new File("src/main/res/" + folder + "/saipen_strings.xml").toPath()), StandardCharsets.UTF_8);
            for (String name : NAMES) {
                Matcher m = Pattern.compile("<string name=\"" + name + "\">(.*?)</string>").matcher(xml);
                assertTrue(folder + ": " + name, m.find());
                String text = m.group(1);
                assertFalse(folder + ": " + name + " twice", m.find());
                assertFalse(folder + ": a long dash in " + name, text.contains("\u2014") || text.contains("\u2013"));
                assertFalse(folder + ": an apostrophe in " + name, text.replace("\\'", "").contains("'"));
                boolean two = name.equals("saipen_ref_adding") || name.equals("saipen_ref_some_unread");
                assertEquals(folder + ": numbers in " + name, two, text.contains("%1$d") && text.contains("%2$d"));
                if (folder.equals("values")) assertFalse(name, text.toLowerCase().contains("color"));
            }
        }
    }
}
