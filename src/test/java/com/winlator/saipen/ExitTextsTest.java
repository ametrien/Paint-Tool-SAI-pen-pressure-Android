package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.Test;

/** The texts of the side menu's Exit (SaiExit), in every language Pen has. */
public class ExitTextsTest {
    private static final String[] NAMES = {"saipen_menu_confirm", "saipen_exit_starting_title", "saipen_exit_starting",
        "saipen_exit_closing_title", "saipen_exit_closing", "saipen_exit_window_title", "saipen_exit_window",
        "saipen_exit_silent_title", "saipen_exit_silent", "saipen_exit_leave", "saipen_exit_wait"};

    @Test
    public void everyLanguageHasThem() throws Exception {
        for (String folder : new String[] {"values", "values-ru", "values-ja", "values-zh-rCN"}) {
            String xml = new String(Files.readAllBytes(new File("src/main/res/" + folder + "/saipen_strings.xml").toPath()),
                StandardCharsets.UTF_8);
            for (String name : NAMES) {
                Matcher m = Pattern.compile("<string name=\"" + name + "\">(.*?)</string>").matcher(xml);
                String text = m.find() ? m.group(1) : null;
                assertNotNull(folder + ": " + name, text);
                assertFalse(folder + ": " + name + " twice", m.find());
                assertFalse(folder + ": a long dash in " + name, text.contains("\u2014") || text.contains("\u2013"));
                assertEquals(folder + ": seconds in " + name, name.equals("saipen_exit_silent"), text.contains("%1$d"));
                assertTrue(folder + ": an apostrophe in " + name, !text.replace("\\'", "").contains("'"));
            }
        }
    }
}
