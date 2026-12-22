package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SaiErrorLogTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static final String HEAD = "\uFEFFApp Version     = PaintTool SAI Ver.2 (64bit) Alpha.2026.12.01\r\n"
        + "OS Name         = Windows 10 Pro\r\n\r\nIniAvailVirtual = 999MB\r\nAvailPhys       = 506MB\r\n"
        + "CPU No.00       = ARM\r\n\r\n";
    private static final String MODULES = "#0=0000000140000000+00527000,C:\\users\\xuser\\Furisode Girl\\sai2.exe\r\n"
        + "#4=00006FBB3C200000+001C0000,C:\\windows\\system32\\USER32.dll\r\n";
    private static final ZoneId UTC = ZoneOffset.UTC;

    private static String error(String time, String modules, String what, String where) {
        return "-2026-12-16 " + time + ".758\r\n" + modules + "!" + what + "\r\n@thid=EC,cnt=7:" + where + "\r\n.\r\n\r\n";
    }

    private static long at(int hour, int min, int sec) {
        return LocalDateTime.of(2026, 12, 16, hour, min, sec).toInstant(ZoneOffset.UTC).toEpochMilli();
    }

    @Test
    public void saysWhatWhenAndWhere() {
        String t = HEAD + error("21:18:58", MODULES, "SysError(0x00000002): File not found.", "#0+29BD1A,#4+5692B,#9+1");
        List<String> l = SaiErrorLog.lines(t, "20261216205542", at(21, 18, 59), UTC);
        assertEquals("SAI started 2026-12-16 20:55:42, Alpha.2026.12.01, 506MB free then", l.get(0));
        assertEquals("21:18:58 SysError(0x00000002): File not found. at sai2.exe+29BD1A, USER32.dll+5692B, #9+1", l.get(1));
        assertEquals(2, l.size());
    }

    @Test
    public void theSameErrorAgainIsOneLine() {
        String t = HEAD + error("21:18:59", MODULES, "Exception(C0000005): Addr=1402A3104", "#0+2A3104")
            + error("21:18:59", "", "Exception(C0000005): Addr=1402A3104", "#0+2A3104")
            + error("21:20:01", "", "Exception(C0000005): Addr=1402A3104", "#0+77")
            + error("21:22:57", "", "AppError: The memory block is already freed.", "#0+5");
        List<String> l = SaiErrorLog.lines(t, "20261216205542", at(21, 22, 57), UTC);
        assertEquals(3, l.size());
        assertEquals("21:18:59 (3 times, last 21:20:01) Exception(C0000005): Addr=1402A3104 at sai2.exe+2A3104", l.get(1));
        assertEquals("21:22:57 AppError: The memory block is already freed. at sai2.exe+5", l.get(2));
    }

    @Test
    public void noPathAndNoDrawingsName() {
        String t = HEAD
            + error("21:18:58", MODULES, "FileError(161): Path is invalid. [F:\\Anna, my girl] (2)\\furisode v2.sai2]", "#0+1")
            + error("21:18:59", "", "InvError: C:\\users\\xuser\\My Anna\\12.saitdat(1) : End of settings section is incorrect.", "#0+2")
            + error("21:19:00", "", "FileError(2): \\\\?\\unix\\storage\\Anna\\x.psd", "#0+3")
            + error("21:19:01", "", "FileError(3): D:/Anna/x.psd", "#0+4");
        List<String> l = SaiErrorLog.lines(t, "20261216205542", at(21, 19, 1), UTC);
        String all = String.join("\n", l);
        for (String secret : new String[] {"Anna", "girl", "furisode", "Furisode", "x.psd", "xuser", ":\\"})
            assertFalse(secret + " in\n" + all, all.contains(secret));
        assertEquals("21:18:58 FileError(161): Path is invalid. [(a path, hidden)] at sai2.exe+1", l.get(1));
        assertEquals("21:18:59 InvError: (a path, hidden)(1) : End of settings section is incorrect. at sai2.exe+2", l.get(2));
        /* nothing more is taken out when the report cleans it once more */
        for (String s : l) assertEquals(s, BugReport.safe(s));
    }

    @Test
    public void saisClockAnHourBehindIsPutRight() {
        String t = HEAD + error("21:18:58", MODULES, "AppError: x", "#0+1");
        List<String> l = SaiErrorLog.lines(t, "20261216205542", at(22, 18, 59), UTC);
        assertTrue(l.get(0), l.get(0).startsWith("SAI started 2026-12-16 21:55:42"));
        assertTrue(l.get(1), l.get(1).startsWith("22:18:58 "));
        /* India, five and a half hours; behind too */
        assertTrue(SaiErrorLog.lines(t, "20261216205542", at(15, 48, 58), UTC).get(1).startsWith("15:48:58 "));
        /* a file copied later says nothing about the clock */
        assertTrue(SaiErrorLog.lines(t, "20261216205542", at(22, 25, 0), UTC).get(1).startsWith("21:18:58 "));
        assertTrue(SaiErrorLog.lines(t, "20261216205542", at(21, 18, 58) + 3L * 86_400_000, UTC).get(1).startsWith("21:18:58 "));
    }

    @Test
    public void manyKindsAreCutShort() {
        StringBuilder t = new StringBuilder(HEAD);
        for (int i = 0; i < 20; i++) t.append(error("21:18:58", "", "AppError: number " + i, "#0+1"));
        List<String> l = SaiErrorLog.lines(t.toString(), "20261216205542", 0, UTC);
        assertEquals(1 + SaiErrorLog.MAX_ERRORS + 1, l.size());
        assertEquals("and 12 other kinds of errors", l.get(l.size() - 1));
    }

    @Test
    public void newestFilesFirstAndNothingElseInTheFolder() throws Exception {
        File dir = new File(tmp.getRoot(), SaiErrorLog.FOLDER);
        assertTrue(SaiErrorLog.newest(tmp.getRoot(), 5).isEmpty());
        assertTrue(SaiErrorLog.newest(null, 5).isEmpty());
        assertTrue(dir.mkdir());
        for (String day : new String[] {"20261124.180040", "20261216.205542", "20261205.214437"})
            Files.write(new File(dir, "errlog.sai2." + day + ".txt").toPath(),
                (HEAD + error("21:18:58", "", "AppError: " + day, "#0+1")).getBytes(StandardCharsets.UTF_8));
        Files.write(new File(dir, "notes.txt").toPath(), "Anna".getBytes(StandardCharsets.UTF_8));
        Files.write(new File(dir, "errlog.sai2.20261217.000000.txt").toPath(), new byte[0]);
        List<List<String>> l = SaiErrorLog.newest(tmp.getRoot(), 3);
        assertEquals(3, l.size());
        assertEquals("an empty file is only its first line", 1, l.get(0).size());
        assertTrue(l.get(1).get(1).contains("20261216.205542"));
        assertTrue(l.get(2).get(1).contains("20261205.214437"));
    }

    @Test
    public void brokenFilesAreNoCrash() {
        for (String t : new String[] {"", "-", "-2026", "!", "@", "#0=", "-2026-99-99 99:99:99\n!x", "=\n$\n@#0+1"})
            assertFalse(SaiErrorLog.lines(t, "2026", 5, UTC).isEmpty());
    }
}
