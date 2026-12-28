package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.Test;

/**
 * The texts' links to our own pages on GitHub lead to repositories that exist.
 * Changing SAI to SAI2 in the texts had changed the links as well (0.7.7).
 */
public class OurLinksTest {
    private static final Pattern REPOSITORY = Pattern.compile("github\\.com/ametrien/([A-Za-z0-9_-]+)");

    @Test
    public void theyNameARealRepository() throws Exception {
        for (String folder : new String[] {"values", "values-ru", "values-ja", "values-zh-rCN"}) {
            File[] files = new File("src/main/res/" + folder).listFiles((dir, name) -> name.startsWith("saipen_") && name.endsWith(".xml"));
            assertTrue(folder, files != null && files.length > 0);
            for (File f : files) {
                Matcher m = REPOSITORY.matcher(read(f));
                while (m.find()) assertTrue(folder + "/" + f.getName() + ": " + m.group(1),
                    m.group(1).equals("Paint-Tool-SAI-pen-pressure-Android") || m.group(1).equals("Paint-Tool-SAI-pen-pressure-macOS-fix"));
            }
        }
    }

    @Test
    public void theVersionsThatWorkOpenInTheLanguageOfTheTexts() throws Exception {
        String[][] readmes = {{"values", "README.md"}, {"values-ru", "README.ru.md"}, {"values-ja", "README.ja.md"}, {"values-zh-rCN", "README.zh-CN.md"}};
        for (String[] r : readmes) {
            Matcher m = Pattern.compile("<string name=\"saipen_versions_url\"[^>]*>([^<#]*)#[^<]+</string>")
                .matcher(read(new File("src/main/res/" + r[0] + "/saipen_keys_strings.xml")));
            assertTrue(r[0], m.find());
            assertEquals(r[0], "https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/blob/main/" + r[1], m.group(1));
        }
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }
}
