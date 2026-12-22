package com.winlator.saipen;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The errors SAI itself wrote down, for "Report a problem" and Help. SAI
 * Ver.2 keeps them in SAIv2/error beside its settings folder, a file per
 * session that had an error: errlog.sai2.20261216.205542.txt. On Android that
 * folder is inside the app, where nobody could reach it but through Winlator's
 * file manager (the owner, 2026-12-22).
 *
 * A file: "App Version = ...", the memory at the start, the processors; then
 * for each error
 *   -2026-12-16 21:18:59.758           when
 *   #0=0000000140000000+00527000,C:\..\sai2.exe    the loaded modules (first error only)
 *   !Exception(C0000005): Flags=0 ...  what
 *   $rax=...                           the registers, for a crash
 *   @thid=EC,cnt=7:#0+29BD1A,...       where, the innermost first
 *   .
 * SAI writes each error as it happens (125 files on the owner's Mac: last
 * changed within 2 s of their last error), so one that was swiped away left
 * its errors too; a SAI that only hangs notices no error and writes nothing.
 *
 * THE TRAPS: an error's text can hold a path, and so a drawing's name: every
 * path is taken out here. And SAI's clock can be hours off the device's (Wine
 * without a time zone): the file's own time says by how much.
 *
 * No Android types: the JVM tests feed it files.
 */
public final class SaiErrorLog {
    /** In SAIv2. */
    public static final String FOLDER = "error";
    /** Files in a report, and on Help's own page. */
    public static final int REPORT_FILES = 5, ALL_FILES = 30;
    /** Different errors shown of one file, and steps of where each was. */
    static final int MAX_ERRORS = 8, MAX_STEPS = 8;
    private static final int MAX_BYTES = 512 * 1024;

    private static final Pattern NAME = Pattern.compile("errlog\\..*?(\\d{8})\\.(\\d{6}).*\\.txt", Pattern.CASE_INSENSITIVE);
    /** To the end of the line, or to the "(12) : what is wrong in it" after a settings file's name:
     *  a name may hold spaces, commas and brackets. */
    private static final Pattern PATH = Pattern.compile("(?:[A-Za-z]:[\\\\/]|\\\\\\\\).*?(?=\\(\\d+\\) : |\\]?$)");
    private static final Pattern MODULE = Pattern.compile("#([0-9A-Fa-f]+)=[0-9A-Fa-f]+\\+[0-9A-Fa-f]+,(.*)");
    private static final Pattern STEP = Pattern.compile("#([0-9A-Fa-f]+)\\+([0-9A-Fa-f]+)");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ROOT);
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT);

    private SaiErrorLog() {}

    private static final class Kind {
        LocalDateTime first, last;
        int times;
        String where = "";
    }

    /** SAI's newest files, newest first, each as its lines (the first one says which session). */
    public static List<List<String>> newest(File saiV2, int files) {
        List<List<String>> out = new ArrayList<>();
        File[] all = saiV2 == null ? null
            : new File(saiV2, FOLDER).listFiles(f -> f.isFile() && NAME.matcher(f.getName()).matches());
        if (all == null) return out;
        Arrays.sort(all, (a, b) -> started(b.getName()).compareTo(started(a.getName())));
        for (int i = 0; i < all.length && i < files; i++) {
            try {
                out.add(lines(read(all[i]), started(all[i].getName()), all[i].lastModified(), ZoneId.systemDefault()));
            }
            catch (IOException | RuntimeException e) {
                Guard.caught("reading SAI's error log", e);
            }
        }
        return out;
    }

    /** "20261216205542" */
    private static String started(String name) {
        Matcher m = NAME.matcher(name);
        return m.matches() ? m.group(1) + m.group(2) : "";
    }

    static List<String> lines(String text, String started, long changedAt, ZoneId zone) {
        String build = "", free = "";
        Map<String, String> modules = new HashMap<>();
        Map<String, Kind> kinds = new LinkedHashMap<>();
        LocalDateTime at = null, last = null;
        Kind now = null;
        for (String raw : text.split("\r?\n")) {
            String l = raw.trim();
            if (l.isEmpty()) continue;
            char c = l.charAt(0);
            if (c == '-') {
                now = null;
                try {
                    at = LocalDateTime.parse(l.substring(1, 20), TIME);
                    last = at;
                }
                catch (RuntimeException e) {
                    at = null;
                }
            }
            else if (c == '#') {
                Matcher m = MODULE.matcher(l);
                if (m.matches()) modules.put(m.group(1), m.group(2).substring(m.group(2).lastIndexOf('\\') + 1));
            }
            else if (c == '!') {
                String what = withoutPaths(l.substring(1).trim());
                now = kinds.get(what);
                if (now == null) kinds.put(what, now = new Kind());
                if (now.times++ == 0) now.first = at;
                now.last = at;
            }
            else if (c == '@') {
                if (now != null && now.where.isEmpty()) now.where = where(l, modules);
            }
            else if (now == null && l.contains("=")) {
                String key = l.substring(0, l.indexOf('=')).trim(), value = l.substring(l.indexOf('=') + 1).trim();
                if (key.endsWith("App Version")) build = value.substring(value.lastIndexOf(' ') + 1);
                else if (key.equals("AvailPhys")) free = value;
            }
        }

        Duration off = off(last, changedAt, zone);
        LocalDateTime start = null;
        try {
            start = LocalDateTime.parse(started, DateTimeFormatter.ofPattern("yyyyMMddHHmmss", Locale.ROOT)).plus(off);
        }
        catch (RuntimeException ignored) {}
        List<String> out = new ArrayList<>();
        out.add((start == null ? "a session" : "SAI started " + TIME.format(start))
            + (build.isEmpty() ? "" : ", " + withoutPaths(build)) + (free.isEmpty() ? "" : ", " + withoutPaths(free) + " free then"));
        int shown = 0;
        for (Map.Entry<String, Kind> e : kinds.entrySet()) {
            if (shown++ == MAX_ERRORS) {
                out.add("and " + (kinds.size() - MAX_ERRORS) + " other kinds of errors");
                break;
            }
            Kind k = e.getValue();
            String when = k.first == null ? "" : CLOCK.format(k.first.plus(off)) + " ";
            if (k.times > 1) when += "(" + k.times + " times" + (k.last == null || k.last.equals(k.first) ? "" : ", last " + CLOCK.format(k.last.plus(off))) + ") ";
            out.add(when + e.getKey() + (k.where.isEmpty() ? "" : " at " + k.where));
        }
        return out;
    }

    static String withoutPaths(String s) {
        return PATH.matcher(s).replaceAll("(a path, hidden)");
    }

    /** "@thid=EC,cnt=7:#0+29BD1A,#4+5692B" as "sai2.exe+29BD1A, user32.dll+5692B" */
    private static String where(String l, Map<String, String> modules) {
        StringBuilder b = new StringBuilder();
        Matcher m = STEP.matcher(l);
        for (int n = 0; n < MAX_STEPS && m.find(); n++) {
            if (n > 0) b.append(", ");
            String name = modules.get(m.group(1));
            b.append(name == null ? "#" + m.group(1) : name).append('+').append(m.group(2));
        }
        return b.toString();
    }

    /** How far the device's clock is ahead of SAI's: whole quarters of an hour,
     *  as time zones are; anything else is a file that was copied later. */
    static Duration off(LocalDateTime lastError, long changedAt, ZoneId zone) {
        if (lastError == null || changedAt <= 0) return Duration.ZERO;
        LocalDateTime changed = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(changedAt), zone);
        long s = Duration.between(lastError, changed).getSeconds(), quarters = Math.round(s / 900.0);
        if (Math.abs(s - quarters * 900) > 60 || Math.abs(quarters) > 14 * 4) return Duration.ZERO;
        return Duration.ofSeconds(quarters * 900);
    }

    private static String read(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] b = new byte[16384];
            int n;
            while (out.size() < MAX_BYTES && (n = in.read(b)) > 0) out.write(b, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
