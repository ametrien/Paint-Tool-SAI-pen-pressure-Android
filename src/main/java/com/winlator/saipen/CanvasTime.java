package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Time spent on each drawing, for its page in All drawings: strokes, drawing
 * time (the pen on the glass plus pauses up to a minute, as DrawingStats
 * counts a day), and the first and last stroke.
 *
 * Which drawing a stroke is on comes from SAI's window title, which names the
 * open canvas: "PaintTool SAI Ver.2 (64bit) ... - My Computer /  (F:) /
 * comics / page.sai2 (*)". Drive F: is Documents/SAI Drawings, so the key is
 * "comics/page.sai2". A canvas never saved (or on another drive) has only its
 * name in the title; it is kept under ":" + the name (":NewCanvas1"), and its
 * time moves to the file when SAI saves it under a new name: the title turns
 * from that name to a file within MERGE_MS of the file being written. A tab
 * switch changes the title too but writes no file, so it moves nothing.
 *
 * Renames (2026-11-27, the owner: "what if we rename the file?"):
 * - Save As of a drawing already saved ("art.sai2" to "art-v2.sai2"): the
 *   title turns to a name not seen in SAI's title before in this SAI start,
 *   and that file is written within MERGE_MS. The new file gets a COPY of the
 *   history: the old file is still there, and its time stays true too. A
 *   switch to a document open before (and Ctrl+S on it) copies nothing: its
 *   name was in the title already.
 * - A rename or move in a file manager, with SAI closed: the file keeps its
 *   size and its time of change. follow() is given the files under SAI
 *   Drawings now; a drawing whose file is gone moves to the one file with no
 *   time of its own that has exactly the size and time its file last had.
 *
 * Drawings on another drive (2026-12-02, the owner: a drawing saved outside
 * F:, drawn on, then moved to F: lost all its time): SAI's title names the
 * drive, "My Computer / Download (D:) / art / x.sai2", kept under the
 * drive and path, "D:/art/x.sai2" (isOutside). SAI's title names such a
 * file as a Windows path too, "G:\\Pictures\\x.sai2" (the owner's
 * canvas-time.txt, 2026-12-02: SAI Pen before this kept those under
 * ":G:\\Pictures\\x.sai2", as if unsaved; parse turns them into
 * "G:/Pictures/x.sai2"). All drawings shows only F:,
 * so such time has no card of its own and is never listed as lost; it waits
 * for the file to come to F:, and then joins it:
 * - A new canvas (or a picture opened in SAI) saved on another drive: the
 *   title turns to a name not seen before in this SAI start, and that
 *   file's time of change (seeFiles: nothing watches other drives) is
 *   within MERGE_MS of it. The time moves, as for a save onto F:; a
 *   picture opened as a reference keeps its old time of change and takes
 *   nothing. From an F: drawing, the history is copied, as for F: to F:.
 * - Save As from SAI onto F:: the title turns from the other drive to a
 *   name not in SAI's title before in this SAI start, and that file is
 *   written within MERGE_MS. The time MOVES (not copied, as between two F:
 *   files): it is shown nowhere else, and a second Save As of the same
 *   file later would add the same strokes twice.
 * - Moved in a file manager, with SAI closed: follow() is told, for each
 *   drive that can be found, whether the file is still there (and its size
 *   and time of change). A file that is gone moves to the F: file with the
 *   size and time it last had; failing that, to the only F: file of the
 *   same name. One that is still there was copied, not moved: it keeps its
 *   time. See follow for the cases it leaves alone.
 * - The same file through another drive letter (E: is the whole storage,
 *   so E:/Documents/SAI Drawings/x.sai2 is F:/x.sai2): the start screen
 *   moves its time onto the F: key (move).
 *
 * Same names (2026-12-06, the owner: "if there is a canvas with the same
 * name, the statistics go to it"). A name says little: SAI calls every new
 * canvas "NewCanvas1" again after a restart, a file can be renamed and a new
 * one take its old name, and a file from elsewhere can come in under the name
 * of one deleted. So:
 * - An unsaved canvas's time lasts one SAI start (freshUnsaved): what is left
 *   under ":NewCanvas1" from a canvas closed without saving is not the next
 *   "NewCanvas1"'s.
 * - A Save As over a file that has time of its own (SAI asked "replace?"):
 *   the drawing that was there is gone; its time is set apart (detached) and
 *   listed in All drawings as lost, not added to the new one.
 * - Each F: file is known by more than its name and size and time of change
 *   (marks): its inode (the file system's own number for it, kept through a
 *   rename or move on the same storage, new for a copy) and a fingerprint of
 *   its bytes (FilePrint). Nothing is ever written into an artist's file. So
 *   follow can tell a renamed file with a new file in its old place, two
 *   names swapped, a file restored from a backup (same bytes: the same
 *   drawing) and another file brought in under a deleted one's name (other
 *   bytes: another drawing; the old time is set apart).
 * - A file SAI drew on or saved in this start is SAI's own doing: its mark
 *   is dropped, and the next look takes the file as it is then.
 *
 * No Android types: the JVM tests run it as it is.
 */
public final class CanvasTime {
    public static final String FILE = "canvas-time.txt";
    static final String HEADER = "# SAI Pen time per drawing: key, strokes, seconds, first and last stroke (ms)";
    static final long MERGE_MS = 15_000;
    /** A Save As writes the file just before SAI's title names it. A file
     *  changed longer than this before was there already: opened, not saved. */
    static final long SAVE_LEAD_MS = 5_000;
    /** Times of change on some storage are only kept to 2 s (FAT). */
    static final long CLOCK_SLACK_MS = 2_000;
    /** Preference: Winlator's drives setting SAI was last started with
     *  (drives), for finding files on other drives. */
    public static final String PREF_DRIVES = "saipen_sai_drives";

    public static final class Canvas {
        public int strokes;
        public double seconds;
        /** Wall clock, milliseconds; 0 when unknown. */
        public long first, last;
        /** Each sitting on this drawing, oldest first: its statistics by
         *  day (DrawingDays). Empty for time counted before sessions were
         *  kept. A sitting never spans midnight: it is split there, as
         *  DrawingStats starts a new session on a new day. */
        public final java.util.List<Session> sessions = new java.util.ArrayList<>();

        void add(Canvas o) {
            strokes += o.strokes;
            seconds += o.seconds;
            if (o.first > 0) first = first == 0 ? o.first : Math.min(first, o.first);
            last = Math.max(last, o.last);
            for (Session s : o.sessions) sessions.add(s.copy());
            sessions.sort((a, b) -> Long.compare(a.start, b.start));
        }
    }

    /** One sitting on a drawing: from its first to its last stroke, with no
     *  break over DrawingStats.SESSION_GAP and no SAI restart between. */
    public static final class Session {
        /** Wall clock, milliseconds. */
        public long start, end;
        public int strokes;
        public double seconds;

        Session copy() {
            Session s = new Session();
            s.start = start;
            s.end = end;
            s.strokes = strokes;
            s.seconds = seconds;
            return s;
        }
    }

    private final Map<String, Canvas> canvases = new TreeMap<>();
    /** What each drawing's file was when last seen (follow): how a file
     *  renamed in a file manager is found again. {size, time of change,
     *  inode, fingerprint, gone, look}: inode, fingerprint and look 0 when
     *  not known; gone is when a look first found no file there (ms), 0
     *  while it is. */
    private final Map<String, long[]> marks = new TreeMap<>();
    static final int SIZE = 0, TIME = 1, INODE = 2, PRINT = 3, GONE = 4, LOOK = 5;
    /** Two looks (Reader.look) this many bits apart or fewer: alike. */
    static final int LOOK_NEAR = 12;

    /** What SAI Pen can read of an F: drawing's file, by key; 0 when not known. */
    public interface Reader {
        /** Its bytes' fingerprint (FilePrint). */
        long print(String key);
        /** Its small picture on an 8 x 8 grey grid, a bit for each cell
         *  lighter than the picture's mean: alike for the same drawing
         *  drawn on some more, far apart for another one. */
        long look(String key);
    }
    /** Keys SAI's title named in this SAI start: a Save As goes to a new one. */
    private final java.util.Set<String> seenKeys = new java.util.HashSet<>();
    /** Unsaved canvases (":NewCanvas1") met in this SAI start. */
    private final java.util.Set<String> unsavedHere = new java.util.HashSet<>();
    /** The pending title change goes to a key not named before in this start. */
    private boolean switchFresh;
    /** Its file's time of change when the title named it (ms; 0 if not known). */
    private long switchFileTime;
    /** The pending title change is a Save As of a saved drawing: copy, not move. */
    private boolean copySwitch;
    /** The pending title change is a Save As from another drive: no Rename. */
    private boolean outsideSwitch;
    /** The time of change of an other-drive key's file (ms; 0 if none or
     *  not known), as SAI Pen sees the drive: how a save there is noticed. */
    private java.util.function.ToLongFunction<String> fileTimes;

    /** A new canvas SAI saved under a name: "NewCanvas1" became "hand.sai2"
     *  at `atMs`. The timelapse packer (TimelapseVideo) files a session of
     *  "NewCanvas1" under the name it got, when the DLL's frames never saw it. */
    public static final class Rename {
        public final String from, to;
        public final long atMs;

        Rename(String from, String to, long atMs) {
            this.from = from;
            this.to = to;
            this.atMs = atMs;
        }
    }

    private final java.util.List<Rename> renames = new java.util.ArrayList<>();
    static final int KEEP_RENAMES = 200;
    private double downAt = -1, lastUpAt = -1;
    private String lastKey;
    /** SAI was closed (cancel): the next stroke on any drawing opens a session. */
    private boolean freshStart = true;
    private boolean dirty;
    /* the last title change from an unsaved canvas to a file, and the last file written */
    private String switchFrom, switchTo, savedName;
    private long switchAt = -1, savedAt = -1;

    /* compiled once: key() runs on every pen up */
    private static final java.util.regex.Pattern WINDOWS_PATH = java.util.regex.Pattern.compile("^([A-Za-z]):\\\\(.*)$");
    private static final java.util.regex.Pattern DRIVE = java.util.regex.Pattern.compile("\\(([A-Za-z]):\\)");

    /** The drawing SAI's title names, or null if it names none. */
    public static String key(String title) {
        if (title == null) return null;
        int dash = title.indexOf(" - ");
        if (dash < 0 || !SaiStartup.isSaiTitle(title.substring(0, dash))) return null;
        String rest = title.substring(dash + 3).trim();
        if (rest.endsWith("(*)")) rest = rest.substring(0, rest.length() - 3).trim();
        if (rest.isEmpty()) return null;
        java.util.regex.Matcher win = WINDOWS_PATH.matcher(rest);
        if (win.matches()) return fromWindowsPath(win.group(1).charAt(0), win.group(2));
        int drive = rest.indexOf("(F:)");
        if (drive < 0) {
            java.util.regex.Matcher m = DRIVE.matcher(rest);
            if (!m.find()) return ":" + rest;
            /* another drive: "D:/art/x.sai2", kept apart from SAI Drawings */
            String path = pathAfter(rest, m.end());
            return path == null ? null : Character.toUpperCase(m.group(1).charAt(0)) + ":/" + path;
        }
        return pathAfter(rest, drive + 4);
    }

    /** "G:\\Pictures\\x.sai2" as a key: "G:/Pictures/x.sai2", or "x.sai2" on F:. */
    private static String fromWindowsPath(char letter, String rest) {
        StringBuilder path = new StringBuilder();
        for (String part : rest.split("[\\\\/]")) {
            String p = part.trim();
            if (p.isEmpty()) continue;
            if (path.length() > 0) path.append('/');
            path.append(p);
        }
        if (path.length() == 0) return null;
        char d = Character.toUpperCase(letter);
        return d == 'F' ? path.toString() : d + ":/" + path;
    }

    /** A key as an older SAI Pen wrote it: ":G:\\Pictures\\x.sai2" (a file on
     *  another drive taken for an unsaved canvas) to "G:/Pictures/x.sai2". */
    static String upgradeKey(String key) {
        if (key.length() > 4 && key.charAt(0) == ':' && key.charAt(2) == ':' && key.charAt(3) == '\\'
            && Character.isLetter(key.charAt(1))) {
            String k = fromWindowsPath(key.charAt(1), key.substring(4));
            if (k != null) return k;
        }
        return key;
    }

    /** How SAI Pen sees other drives' files: key to time of change (ms), 0
     *  when there is none or the drive is not known. */
    public synchronized void seeFiles(java.util.function.ToLongFunction<String> times) {
        fileTimes = times;
        lookOutside();
    }

    /** A title change onto another drive waits for that file to be written:
     *  its time of change, read now, settles it (mergeIfSaved). A file
     *  changed well before the title named it was opened, not saved: nothing
     *  moves, and nothing waits for it any more (a later Ctrl+S on it is
     *  no Save As either). */
    private void lookOutside() {
        if (fileTimes == null || switchAt < 0 || !isOutside(switchTo)) return;
        long m = fileTime(switchTo);
        if (m <= 0) return;
        if (m < switchAt - SAVE_LEAD_MS || m > switchAt + MERGE_MS) {
            switchAt = -1;
            return;
        }
        savedName = switchTo;
        savedAt = m;
        mergeIfSaved();
    }

    /** The time of change of a key's file as SAI Pen sees it (ms), 0 if
     *  none or not known. */
    private long fileTime(String key) {
        if (fileTimes == null || key == null) return 0;
        try {
            return fileTimes.applyAsLong(key);
        }
        catch (RuntimeException e) {
            return 0;
        }
    }

    /** A save onto another drive waiting to be seen: looked for now. Once a
     *  second while SAI runs (SpeedSession's tick, off the pen's path), and
     *  when SAI closes. */
    public synchronized void settle() {
        lookOutside();
    }

    /** A picture kind (.png, .jpg ...): a reference photo opened in SAI, or
     *  an export. Never a drawing's time moves onto one from another drive. */
    static boolean isPicture(String key) {
        if (key == null) return false;
        int dot = key.lastIndexOf('.');
        return dot > 0 && ExportedImages.KINDS.contains(key.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    /** The folders and file after the drive in SAI's title, "/" between. */
    private static String pathAfter(String rest, int from) {
        StringBuilder path = new StringBuilder();
        for (String part : rest.substring(from).split("/")) {
            String p = part.trim();
            if (p.isEmpty()) continue;
            if (path.length() > 0) path.append('/');
            path.append(p);
        }
        return path.length() == 0 ? null : path.toString();
    }

    /** A key of a drawing on another drive than F: ("D:/art/x.sai2"). A
     *  key under SAI Drawings never has a colon (Windows allows none in a
     *  name), and an unsaved canvas's starts with one. */
    public static boolean isOutside(String key) {
        return key != null && key.length() > 3 && key.charAt(1) == ':' && key.charAt(2) == '/'
            && Character.isLetter(key.charAt(0));
    }

    /** Time set apart from its name (detach): "|<ms>|/comics/page.sai2".
     *  A '|' is in no Windows file name, so no file ever has such a key, and
     *  All drawings lists it as lost under its name, "page.sai2". */
    public static boolean isDetached(String key) {
        return key != null && key.startsWith("|");
    }

    static String detachedKey(String key, long atMs) {
        return "|" + atMs + "|/" + key;
    }

    /** The key the file had before its time was set apart; `key` itself otherwise. */
    public static String keyBefore(String key) {
        if (!isDetached(key)) return key;
        int at = key.indexOf("|/", 1);
        return at < 0 ? key : key.substring(at + 2);
    }

    /** A drawing under SAI Drawings (F:), by its path there. */
    static boolean isF(String key) {
        return key != null && !key.isEmpty() && !key.startsWith(":") && !isOutside(key) && !isDetached(key);
    }

    /** The file's name alone, its drive and folders left out. */
    static String nameOf(String key) {
        int slash = key.lastIndexOf('/');
        return slash < 0 ? key : key.substring(slash + 1);
    }

    /** Winlator's drives setting ("S:/a/sD:/dlF:/x", Container.drivesIterator
     *  reads it the same way) as letter to folder. */
    public static Map<Character, String> drives(String setting) {
        Map<Character, String> out = new TreeMap<>();
        if (setting == null) return out;
        int colon = setting.indexOf(':');
        while (colon > 0) {
            int next = setting.indexOf(':', colon + 1);
            String path = setting.substring(colon + 1, next > 0 ? next - 1 : setting.length());
            out.put(Character.toUpperCase(setting.charAt(colon - 1)), path);
            colon = next;
        }
        return out;
    }

    /** Where an other-drive key's file is on the device ("D:/art/x.sai2"
     *  to ".../Download/art/x.sai2"), or null when the drive is not known
     *  now (an SD card taken out, say). */
    public static String pathOf(String key, Map<Character, String> drives) {
        if (!isOutside(key)) return null;
        String root = drives.get(Character.toUpperCase(key.charAt(0)));
        if (root == null || root.isEmpty()) return null;
        return (root.endsWith("/") ? root : root + "/") + key.substring(3);
    }

    /** Where a key's file is on the device, F: keys ("comics/x.sai2") and
     *  other drives' alike; null for an unsaved canvas or a drive not known. */
    public static String fileOf(String key, Map<Character, String> drives) {
        if (key == null || key.startsWith(":")) return null;
        if (isOutside(key)) return pathOf(key, drives);
        String root = drives.get('F');
        if (root == null || root.isEmpty()) return null;
        return (root.endsWith("/") ? root : root + "/") + key;
    }

    /** The keys of drawings on other drives that have time. */
    public synchronized java.util.Set<String> outsideKeys() {
        java.util.Set<String> out = new java.util.TreeSet<>();
        for (String k : canvases.keySet()) if (isOutside(k)) out.add(k);
        return out;
    }

    public synchronized void penDown(double t) {
        if (downAt < 0) downAt = t;
    }

    /** Ends a stroke on `key` (null: no drawing known, nothing counted).
     *  t in seconds on a steady clock, wallMs the time of day. */
    public synchronized void penUp(double t, String key, long wallMs) {
        if (downAt < 0) return;
        double start = downAt;
        downAt = -1;
        if (key == null) {
            lastUpAt = -1;
            return;
        }
        if (key.startsWith(":")) freshUnsaved(key);
        /* drawn on in SAI: whatever its file is now is SAI's doing */
        else if (isF(key)) marks.remove(key);
        double pen = Math.min(Math.max(0, t - start), DrawingStats.LONGEST_STROKE);
        double added = pen;
        if (lastUpAt >= 0 && key.equals(lastKey)) {
            double gap = start - lastUpAt;
            if (gap > 0 && gap <= DrawingStats.IDLE_GAP) added += gap;
        }
        Canvas c = canvases.computeIfAbsent(key, k -> new Canvas());
        c.strokes++;
        c.seconds += added;
        if (c.first == 0) c.first = wallMs;
        c.last = Math.max(c.last, wallMs);
        Session s = c.sessions.isEmpty() ? null : c.sessions.get(c.sessions.size() - 1);
        if (s == null || freshStart || wallMs - s.end > DrawingStats.SESSION_GAP * 1000
            || !sameDay(s.start, wallMs)) {
            s = new Session();
            s.start = wallMs;
            c.sessions.add(s);
        }
        s.end = Math.max(s.end, wallMs);
        s.strokes++;
        s.seconds += added;
        freshStart = false;
        lastUpAt = t;
        lastKey = key;
        dirty = true;
    }

    /** Same local calendar day: a sitting past midnight goes on as a new one,
     *  so each day of a drawing is its own. */
    static boolean sameDay(long aMs, long bMs) {
        java.time.ZoneId zone = java.time.ZoneId.systemDefault();
        return java.time.Instant.ofEpochMilli(aMs).atZone(zone).toLocalDate()
            .equals(java.time.Instant.ofEpochMilli(bMs).atZone(zone).toLocalDate());
    }

    /** SAI closed mid-stroke: drop it, and the time away is not drawing. */
    public synchronized void cancel() {
        downAt = -1;
        lastUpAt = -1;
        freshStart = true;
        unsavedHere.clear();
    }

    /** An unsaved canvas named for the first time in this SAI start: time
     *  left under its name is an older canvas's, closed without saving (SAI
     *  calls every new canvas "NewCanvas1" again after a restart). The
     *  daily statistics keep those strokes; no drawing takes them. */
    private void freshUnsaved(String key) {
        if (!unsavedHere.add(key)) return;
        if (canvases.remove(key) != null) dirty = true;
    }

    /** SAI's title went from naming `from` to naming `to` (keys, may be null). */
    public synchronized void titleChanged(String from, String to, long nowMs) {
        boolean fresh = to != null && !seenKeys.contains(to);
        if (to != null && to.startsWith(":")) freshUnsaved(to);
        /* on to another drawing: what waited for a save is over */
        if (from != null && to != null && !from.equals(to)) switchAt = -1;
        if (from != null) seenKeys.add(from);
        if (to != null) seenKeys.add(to);
        if (from != null && from.startsWith(":") && to != null && !to.startsWith(":") && !isOutside(to)) {
            switchFrom = from;
            switchTo = to;
            switchAt = nowMs;
            switchFresh = fresh;
            switchFileTime = fileTime(to);
            copySwitch = false;
            outsideSwitch = false;
            mergeIfSaved();
        }
        else if (from != null && isOutside(to) && !from.equals(to) && fresh && !isPicture(to)) {
            /* saved on another drive: seen by the file's time of change. Not
               onto a picture: a photo opened as a reference may have been
               saved there a moment ago (from Telegram, say) */
            switchFrom = from;
            switchTo = to;
            switchAt = nowMs;
            switchFresh = fresh;
            switchFileTime = fileTime(to);
            copySwitch = !from.startsWith(":") && !isOutside(from);
            outsideSwitch = isOutside(from);
            lookOutside();
        }
        else if (isOutside(from) && to != null && !to.startsWith(":") && !isOutside(to) && fresh
                 && !openedNotSaved(to, nowMs)) {
            /* Save As from another drive onto F:: the time comes along (it
               MOVES, so an F: drawing that was only opened must not take it) */
            switchFrom = from;
            switchTo = to;
            switchAt = nowMs;
            switchFresh = fresh;
            switchFileTime = fileTime(to);
            copySwitch = false;
            outsideSwitch = true;
            mergeIfSaved();
        }
        else if (from != null && !from.startsWith(":") && !isOutside(from) && to != null && !to.startsWith(":")
                 && !isOutside(to) && !from.equals(to) && fresh) {
            switchFrom = from;
            switchTo = to;
            switchAt = nowMs;
            switchFresh = fresh;
            switchFileTime = fileTime(to);
            copySwitch = true;
            outsideSwitch = false;
            mergeIfSaved();
        }
    }

    /** The F: file `key` was there, unchanged, well before SAI's title named
     *  it: an existing drawing opened, so a Ctrl+S on it soon after is no Save
     *  As. False when not known (no file seen, or no way to look). */
    private boolean openedNotSaved(String key, long nowMs) {
        long m = fileTime(key);
        return m > 0 && m < nowMs - SAVE_LEAD_MS;
    }

    /** A file was written under SAI Drawings: `path` relative to it, "/" between folders. */
    public synchronized void fileSaved(String path, long nowMs) {
        /* SAI's own save: the next look takes the file as it is then */
        if (isF(path) && marks.remove(path) != null) dirty = true;
        savedName = path;
        savedAt = nowMs;
        mergeIfSaved();
    }

    private void mergeIfSaved() {
        if (switchAt < 0 || savedAt < 0 || switchTo == null || !switchTo.equals(savedName)) return;
        if (Math.abs(switchAt - savedAt) > MERGE_MS) return;
        setApartIfReplaced();
        if (copySwitch) {
            /* Save As of a saved drawing: both files keep the history */
            Canvas from = canvases.get(switchFrom);
            if (from != null) {
                Canvas to = canvases.computeIfAbsent(switchTo, k -> new Canvas());
                Canvas copy = new Canvas();
                copy.add(from);
                to.add(copy);
                dirty = true;
            }
            if (switchFrom.equals(lastKey)) lastKey = switchTo;
            switchAt = savedAt = -1;
            return;
        }
        Canvas from = canvases.remove(switchFrom);
        if (from != null) canvases.computeIfAbsent(switchTo, k -> new Canvas()).add(from);
        if (outsideSwitch) {
            marks.remove(switchFrom);
        }
        else {
            /* a new canvas named: its timelapse frames may say the old name */
            renames.add(new Rename(switchFrom.substring(1), switchTo, savedAt));
            while (renames.size() > KEEP_RENAMES) renames.remove(0);
        }
        dirty = true;
        if (switchFrom.equals(lastKey)) lastKey = switchTo;
        switchAt = savedAt = -1;
    }

    /**
     * A Save As over a drawing that has time of its own (SAI asked "replace?"):
     * that drawing is gone, so its time is set apart (detached), listed as
     * lost, and not added to the drawing saved in its place. Only for a name
     * not in SAI's title before in this start (a drawing open in a tab, saved
     * just after a switch to it, is the same drawing), and only when the file
     * was written before or as the title named it (one just opened, then
     * saved, is the same drawing too). When unsure, as before: added.
     * Pictures (an export saved again over "x.png") are left as they were:
     * their time is a copy of the drawing's anyway (ExportedImages.mergedTime
     * counts it once).
     */
    private void setApartIfReplaced() {
        if (!switchFresh || !isF(switchTo) || isPicture(switchTo) || switchTo.equals(switchFrom)) return;
        /* written as SAI's title turned to it (a Save As writes, then titles),
           not opened and saved a moment later: a drawing opened keeps its
           old time of change until then */
        boolean writtenFirst = savedAt <= switchAt
            || (switchFileTime > 0 && switchFileTime >= switchAt - SAVE_LEAD_MS);
        if (!writtenFirst) return;
        Canvas there = canvases.get(switchTo);
        if (there == null || there.strokes <= 0) return;
        canvases.remove(switchTo);
        Canvas apart = canvases.get(detachedKey(switchTo, savedAt));
        if (apart == null) canvases.put(detachedKey(switchTo, savedAt), there);
        else apart.add(there);
        marks.remove(switchTo);
        if (switchTo.equals(lastKey)) lastKey = null;
        dirty = true;
    }

    /** The name a new canvas called `unsaved` ("NewCanvas1") was saved
     *  under, the last time it happened at or after `sinceMs`; null if none.
     *  The file's name only, its folder left out, as SAI's canvas title. */
    public synchronized String savedAs(String unsaved, long sinceMs) {
        Rename best = null;
        for (Rename r : renames) {
            if (!r.from.equals(unsaved) || r.atMs < sinceMs) continue;
            if (best == null || r.atMs > best.atMs) best = r;
        }
        if (best == null) return null;
        int slash = best.to.lastIndexOf('/');
        return slash < 0 ? best.to : best.to.substring(slash + 1);
    }

    /**
     * The files under SAI Drawings now, by key ("comics/page.sai2"), each
     * {size, time of change}. A drawing whose file is gone moves to the one
     * file that has no time of its own and exactly the size and time its own
     * file had when last seen: renamed or moved in a file manager. Then every
     * drawing's file is noted as it is now. Call it with SAI closed (its
     * running count would write over the move). True if anything changed.
     */
    public synchronized boolean follow(Map<String, long[]> files) {
        return follow(files, null, null);
    }

    /** As above; each move made goes into `moved` (old key to new), if given. */
    public synchronized boolean follow(Map<String, long[]> files, Map<String, String> moved) {
        return follow(files, moved, null);
    }

    /**
     * As above, and drawings on other drives: `outside` has each such key
     * whose drive is known now, with its file's {size, time of change}, or
     * an empty array when the file is not there any more. A key left out
     * (its drive unknown: a card taken out) is left alone, as is one whose
     * file is still there: a copy on F: is another drawing from then on.
     * A file that is gone joins (followOutside):
     * - the one F: file with exactly the size and time it last had, or else
     * - the one F: file with the same name (a move to another storage can
     *   change the time of change), and only when no other gone drawing
     *   has that name too;
     * and, either way, only when the F: file has no time of its own from
     * before the last stroke on the gone one (drawn on after the move is
     * fine; a drawing with a past of its own is another one of that name).
     */
    public synchronized boolean follow(Map<String, long[]> files, Map<String, String> moved,
                                       Map<String, long[]> outside) {
        return follow(files, moved, outside, null);
    }

    /**
     * As above, with more than a name and a size to go by. A value in `files`
     * may have a third number, the file's inode (0 when not known), and
     * `read` reads an F: file's fingerprint and look, asked only when a
     * file's size, time of change or inode is not what was noted (once per
     * file per look, and once for each drawing noted before fingerprints were
     * kept). May be null: then name, size and time of change alone, as
     * before. See followF.
     */
    public synchronized boolean follow(Map<String, long[]> files, Map<String, String> moved,
                                       Map<String, long[]> outside, Reader read) {
        long now = System.currentTimeMillis();
        java.util.function.ToLongFunction<String> printOf = cached(read == null ? null : read::print);
        java.util.function.ToLongFunction<String> lookOf = cached(read == null ? null : read::look);
        boolean changed = outside != null && followOutside(files, moved, outside);
        if (followF(files, moved, printOf, lookOf, now)) changed = true;
        /* every drawing's file noted as it is now */
        for (String k : canvases.keySet()) {
            if (k.startsWith(":") || isDetached(k)) continue;
            if (isOutside(k)) {
                long[] v = outside == null ? null : outside.get(k);
                if (v == null || v.length < 2) continue;
                long[] m = marks.get(k);
                if (m == null || m[SIZE] != v[0] || m[TIME] != v[1]) {
                    marks.put(k, mark(v[0], v[1], 0, 0));
                    changed = true;
                }
                continue;
            }
            long[] v = files.get(k);
            long[] m = marks.get(k);
            if (v == null || v.length < 2) {
                /* gone: noted once, so that a file coming later under its
                   name is weighed before it takes the time (followF) */
                if (m != null && m[GONE] == 0) {
                    m[GONE] = now;
                    changed = true;
                }
                continue;
            }
            long ino = v.length > 2 ? v[2] : 0;
            boolean same = m != null && m[SIZE] == v[0] && m[TIME] == v[1] && m[GONE] == 0
                && (ino == 0 || m[INODE] == ino);
            if (same && (m[PRINT] != 0 || read == null)) continue;
            long p = printOf.applyAsLong(k);
            if (same && p == m[PRINT]) continue;
            long[] n = mark(v[0], v[1], ino, p);
            n[LOOK] = lookOf.applyAsLong(k);
            marks.put(k, n);
            changed = true;
        }
        if (marks.keySet().retainAll(canvases.keySet())) changed = true;
        if (changed) dirty = true;
        return changed;
    }

    private static long[] mark(long size, long time, long inode, long print) {
        return new long[] {size, time, inode, print, 0, 0};
    }

    /** `f` asked once per key; 0 for a key it fails on, or when there is no `f`. */
    private static java.util.function.ToLongFunction<String> cached(java.util.function.ToLongFunction<String> f) {
        Map<String, Long> had = new java.util.HashMap<>();
        return key -> {
            if (f == null) return 0;
            Long v = had.get(key);
            if (v != null) return v;
            long n;
            try {
                n = f.applyAsLong(key);
            }
            catch (RuntimeException e) {
                n = 0;
            }
            had.put(key, n);
            return n;
        };
    }

    static boolean looksAlike(long a, long b) {
        return a != 0 && b != 0 && Long.bitCount(a ^ b) <= LOOK_NEAR;
    }

    private static long inodeOf(long[] v) {
        return v != null && v.length > 2 ? v[2] : 0;
    }

    /**
     * The drawings under SAI Drawings (F:) whose file is not what was noted:
     * gone, or another file in its place. Where each one's drawing is now:
     * - the file noted, found under another name (movedTo): its time goes
     *   there. A rename, a move to another folder, and the cases a name alone
     *   got wrong: renamed with a new file put in its old place, two names
     *   swapped (both go at once);
     * - another file under its name, after its own had been gone at a look,
     *   with other bytes and another look: another drawing came in under a
     *   deleted one's name. The time is set apart (detachedKey) and listed as
     *   lost ("Find its file" puts it back); the new file starts with none.
     *   Looking alike (the drawing taken to a computer, drawn on there and
     *   brought back), or not known (noted before fingerprints were kept):
     *   as before, the file keeps the time;
     * - gone, and one file has the same name but for upper and lower case:
     *   SAI's title wrote the name one way, the file another (shared storage
     *   takes them for one name). It joins that file; its time too, when the
     *   key never had a file of its own (only SAI's title named it);
     * - changed outside SAI, the old file nowhere: edited elsewhere or
     *   replaced, nobody can tell. As before, the file keeps the time.
     * A time never goes to a file that keeps time of its own, nor to a file
     * two drawings would go to.
     */
    private boolean followF(Map<String, long[]> files, Map<String, String> moved,
                            java.util.function.ToLongFunction<String> printOf,
                            java.util.function.ToLongFunction<String> lookOf, long now) {
        java.util.Set<String> unsure = new java.util.HashSet<>();
        for (String k : canvases.keySet()) {
            if (!isF(k)) continue;
            long[] at = files.get(k);
            long[] m = marks.get(k);
            if (at == null || at.length < 2) unsure.add(k);
            else if (m != null && !sameFile(k, at, m, printOf)) unsure.add(k);
        }
        if (unsure.isEmpty()) return false;
        Map<String, String> dest = new TreeMap<>();
        java.util.Set<String> joins = new java.util.HashSet<>();
        for (String k : unsure) {
            long[] m = marks.get(k);
            long[] at = files.get(k);
            boolean there = at != null && at.length >= 2;
            String hit = m == null ? null : movedTo(k, m, there, files, unsure, printOf);
            if (hit != null) {
                dest.put(k, hit);
                continue;
            }
            if (there) {
                if (m[GONE] > 0 && m[PRINT] != 0) {
                    long p = printOf.applyAsLong(k);
                    if (p != 0 && p != m[PRINT] && !looksAlike(m[LOOK], lookOf.applyAsLong(k)))
                        dest.put(k, detachedKey(k, now));
                }
                continue;
            }
            String other = onlyCaseApart(k, files);
            if (other != null) {
                dest.put(k, other);
                if (m == null) joins.add(k);
            }
        }
        /* never two into one file; never into a file whose own time stays */
        boolean again = true;
        while (again) {
            again = false;
            Map<String, Integer> count = new java.util.HashMap<>();
            for (String t : dest.values()) count.merge(t, 1, Integer::sum);
            for (java.util.Iterator<Map.Entry<String, String>> it = dest.entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<String, String> e = it.next();
                String t = e.getValue();
                if (isDetached(t)) continue;
                boolean twice = count.get(t) > 1;
                boolean taken = canvases.containsKey(t) && !dest.containsKey(t) && !joins.contains(e.getKey());
                if (twice || taken) {
                    it.remove();
                    again = true;
                }
            }
        }
        if (dest.isEmpty()) return false;
        Map<String, Canvas> leaving = new java.util.HashMap<>();
        for (String k : dest.keySet()) {
            leaving.put(k, canvases.remove(k));
            marks.remove(k);
        }
        for (Map.Entry<String, String> e : dest.entrySet()) {
            String k = e.getKey(), t = e.getValue();
            Canvas c = leaving.get(k);
            Canvas had = canvases.get(t);
            if (had == null) canvases.put(t, c);
            else had.add(c);
            if (k.equals(lastKey)) lastKey = t;
            if (moved != null) moved.put(k, t);
        }
        return true;
    }

    /** The file at `k` is the one noted in `m`: the same size and time of
     *  change; or the same inode (edited in place outside SAI; not after it
     *  was gone, as a new file may get a freed number); or the same bytes. */
    private static boolean sameFile(String k, long[] at, long[] m, java.util.function.ToLongFunction<String> printOf) {
        if (at[0] == m[SIZE] && at[1] == m[TIME]) return true;
        long ino = inodeOf(at);
        if (m[GONE] == 0 && ino != 0 && ino == m[INODE]) return true;
        if (m[PRINT] == 0) return false;
        long p = printOf.applyAsLong(k);
        return p != 0 && p == m[PRINT];
    }

    /**
     * Where the file noted for `k` (mark `m`) is now, if anywhere but `k`:
     * the one file with its size and time of change (two alike, copies: the
     * one with its inode); failing that, when `k` has no file, the one with
     * its bytes (a copy back, a move that changed the time). When `k` has a
     * file (`there`), only the very same file (its inode) counts: a copy
     * elsewhere must not take a drawing that is still in its place. Files
     * whose own time stays are left out.
     */
    private String movedTo(String k, long[] m, boolean there, Map<String, long[]> files,
                           java.util.Set<String> unsure, java.util.function.ToLongFunction<String> printOf) {
        java.util.List<String> alike = new java.util.ArrayList<>();
        java.util.List<String> sized = new java.util.ArrayList<>();
        for (Map.Entry<String, long[]> f : files.entrySet()) {
            String g = f.getKey();
            long[] v = f.getValue();
            if (g.equals(k) || v == null || v.length < 2) continue;
            if (canvases.containsKey(g) && !unsure.contains(g)) continue;
            if (v[0] != m[SIZE]) continue;
            sized.add(g);
            if (v[1] == m[TIME]) alike.add(g);
        }
        String hit = pick(alike, m, files);
        if (there) return hit != null && m[INODE] != 0 && inodeOf(files.get(hit)) == m[INODE] ? hit : null;
        if (hit != null || alike.size() > 1 || m[PRINT] == 0) return hit;
        java.util.List<String> bytes = new java.util.ArrayList<>();
        for (String g : sized) if (printOf.applyAsLong(g) == m[PRINT]) bytes.add(g);
        return pick(bytes, m, files);
    }

    /** The only one; of several, the only one with the noted inode; else none. */
    private static String pick(java.util.List<String> keys, long[] m, Map<String, long[]> files) {
        if (keys.size() == 1) return keys.get(0);
        if (keys.size() < 2 || m[INODE] == 0) return null;
        String hit = null;
        for (String g : keys) {
            if (inodeOf(files.get(g)) != m[INODE]) continue;
            if (hit != null) return null;
            hit = g;
        }
        return hit;
    }

    /** The one file whose key is `k` but for upper and lower case; null if none or several. */
    private static String onlyCaseApart(String k, Map<String, long[]> files) {
        String hit = null;
        for (Map.Entry<String, long[]> f : files.entrySet()) {
            String g = f.getKey();
            long[] v = f.getValue();
            if (g.equals(k) || !g.equalsIgnoreCase(k) || v == null || v.length < 2) continue;
            if (hit != null) return null;
            hit = g;
        }
        return hit;
    }

    private boolean followOutside(Map<String, long[]> files, Map<String, String> moved,
                                  Map<String, long[]> outside) {
        java.util.List<String> gone = new java.util.ArrayList<>();
        Map<String, Integer> goneNames = new java.util.HashMap<>();
        for (String k : canvases.keySet()) {
            long[] v = outside.get(k);
            if (!isOutside(k) || v == null || v.length >= 2) continue;
            gone.add(k);
            goneNames.merge(nameOf(k).toLowerCase(Locale.ROOT), 1, Integer::sum);
        }
        boolean changed = false;
        for (String k : gone) {
            Canvas c = canvases.get(k);
            long[] m = marks.get(k);
            String hit = null;
            int hits = 0;
            if (m != null) {
                for (Map.Entry<String, long[]> f : files.entrySet()) {
                    long[] v = f.getValue();
                    if (v != null && v.length >= 2 && v[0] == m[0] && v[1] == m[1]) { hit = f.getKey(); hits++; }
                }
            }
            if (hits != 1) {
                hit = null;
                hits = 0;
                String name = nameOf(k).toLowerCase(Locale.ROOT);
                /* a moved file keeps its time of change or gets a newer one;
                   an F: file older than that (or than the gone drawing's first
                   stroke) was there before: another drawing of the same name,
                   and the gone one was deleted, not moved */
                long notBefore = (m != null ? m[1] : c.first) - CLOCK_SLACK_MS;
                if (goneNames.get(name) == 1) {
                    for (Map.Entry<String, long[]> f : files.entrySet()) {
                        long[] v = f.getValue();
                        if (!nameOf(f.getKey()).toLowerCase(Locale.ROOT).equals(name)) continue;
                        if (v != null && v.length >= 2 && v[1] > 0 && v[1] < notBefore) continue;
                        hit = f.getKey();
                        hits++;
                    }
                }
            }
            if (hits != 1) continue;
            Canvas there = canvases.get(hit);
            if (there != null && there.first > 0 && there.first < c.last) continue;
            if (there == null) canvases.put(hit, canvases.remove(k));
            else there.add(canvases.remove(k));
            marks.remove(k);
            if (k.equals(lastKey)) lastKey = hit;
            if (moved != null) moved.put(k, hit);
            changed = true;
        }
        return changed;
    }

    /** "Find its file" in All drawings: the time on `from`, whose file is
     *  gone, goes to `to` (added to any time `to` has). With SAI closed. */
    public synchronized boolean move(String from, String to) {
        if (from.equals(to)) return false;
        Canvas c = canvases.remove(from);
        if (c == null) return false;
        Canvas there = canvases.get(to);
        if (there == null) canvases.put(to, c);
        else there.add(c);
        marks.remove(from);
        if (from.equals(lastKey)) lastKey = to;
        dirty = true;
        return true;
    }

    /** "Forget it": the time on a drawing whose file is gone. With SAI closed. */
    public synchronized boolean remove(String key) {
        boolean had = canvases.remove(key) != null;
        marks.remove(key);
        if (had) dirty = true;
        return had;
    }

    /** The time on the drawing at `path` (relative to SAI Drawings), or null. */
    public synchronized Canvas get(String path) {
        Canvas c = canvases.get(path);
        if (c == null) return null;
        Canvas copy = new Canvas();
        copy.add(c);
        return copy;
    }

    /** Every drawing's time, copied, by key; for the cards of All drawings. */
    public synchronized Map<String, Canvas> all() {
        Map<String, Canvas> out = new TreeMap<>();
        for (Map.Entry<String, Canvas> e : canvases.entrySet()) {
            Canvas copy = new Canvas();
            copy.add(e.getValue());
            out.put(e.getKey(), copy);
        }
        return out;
    }

    /* ---- the file ---- */

    public static CanvasTime load(File file) {
        CanvasTime t = new CanvasTime();
        try {
            if (file.isFile()) t.parse(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
        }
        catch (IOException | RuntimeException ignored) {
            /* a broken file: counting starts over, the stats of days are elsewhere */
        }
        return t;
    }

    synchronized void parse(String text) {
        for (String line : text.split("\n")) {
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] f = line.split("\t");
            if (f[0].equals("@session")) {
                if (f.length >= 6) {
                    try {
                        Session s = new Session();
                        s.start = Long.parseLong(f[2]);
                        s.end = Long.parseLong(f[3]);
                        s.strokes = Integer.parseInt(f[4]);
                        s.seconds = Double.parseDouble(f[5]);
                        canvases.computeIfAbsent(upgradeKey(f[1]), k -> new Canvas()).sessions.add(s);
                    }
                    catch (NumberFormatException ignored) {
                    }
                }
                continue;
            }
            if (f[0].equals("@file")) {
                if (f.length >= 4) {
                    try {
                        marks.put(upgradeKey(f[1]), mark(Long.parseLong(f[2]), Long.parseLong(f[3]), 0, 0));
                    }
                    catch (NumberFormatException ignored) {
                    }
                }
                continue;
            }
            if (f[0].equals("@id") || f[0].equals("@gone") || f[0].equals("@look")) {
                /* after its @file line: what else is known of that file */
                long[] m = f.length >= 3 ? marks.get(upgradeKey(f[1])) : null;
                if (m != null) {
                    try {
                        if (f[0].equals("@gone")) m[GONE] = Long.parseLong(f[2]);
                        else if (f[0].equals("@look")) m[LOOK] = Long.parseLong(f[2]);
                        else if (f.length >= 4) {
                            m[INODE] = Long.parseLong(f[2]);
                            m[PRINT] = Long.parseLong(f[3]);
                        }
                    }
                    catch (NumberFormatException ignored) {
                    }
                }
                continue;
            }
            if (f[0].equals("@rename")) {
                if (f.length >= 4) {
                    try {
                        renames.add(new Rename(f[1], f[2], Long.parseLong(f[3])));
                    }
                    catch (NumberFormatException ignored) {
                    }
                }
                continue;
            }
            if (f.length < 5) continue;
            try {
                /* two lines may be one drawing now (upgradeKey): they add up */
                Canvas row = new Canvas();
                row.strokes = Integer.parseInt(f[1]);
                row.seconds = Double.parseDouble(f[2]);
                row.first = Long.parseLong(f[3]);
                row.last = Long.parseLong(f[4]);
                canvases.computeIfAbsent(upgradeKey(f[0]), k -> new Canvas()).add(row);
            }
            catch (NumberFormatException ignored) {
            }
        }
    }

    synchronized String serialize() {
        StringBuilder out = new StringBuilder(HEADER).append('\n');
        for (Map.Entry<String, Canvas> e : canvases.entrySet()) {
            Canvas c = e.getValue();
            out.append(e.getKey().replace('\t', ' ').replace('\n', ' ')).append('\t').append(c.strokes)
               .append('\t').append(String.format(Locale.ROOT, "%.0f", c.seconds))
               .append('\t').append(c.first).append('\t').append(c.last).append('\n');
        }
        for (Map.Entry<String, Canvas> e : canvases.entrySet()) {
            String k = e.getKey().replace('\t', ' ').replace('\n', ' ');
            for (Session s : e.getValue().sessions) {
                out.append("@session\t").append(k).append('\t').append(s.start).append('\t').append(s.end)
                   .append('\t').append(s.strokes).append('\t').append(String.format(Locale.ROOT, "%.0f", s.seconds))
                   .append('\n');
            }
        }
        /* four fields at most: an older SAI Pen skips lines shorter than five */
        for (Map.Entry<String, long[]> e : marks.entrySet()) {
            String k = e.getKey().replace('\t', ' ').replace('\n', ' ');
            long[] m = e.getValue();
            out.append("@file\t").append(k).append('\t').append(m[SIZE]).append('\t').append(m[TIME]).append('\n');
            if (m[INODE] != 0 || m[PRINT] != 0)
                out.append("@id\t").append(k).append('\t').append(m[INODE]).append('\t').append(m[PRINT]).append('\n');
            if (m[GONE] != 0) out.append("@gone\t").append(k).append('\t').append(m[GONE]).append('\n');
            if (m[LOOK] != 0) out.append("@look\t").append(k).append('\t').append(m[LOOK]).append('\n');
        }
        for (Rename r : renames) {
            out.append("@rename\t").append(r.from.replace('\t', ' ')).append('\t')
               .append(r.to.replace('\t', ' ')).append('\t').append(r.atMs).append('\n');
        }
        return out.toString();
    }

    /** Saves when something new was counted. False only on a failed write. */
    public boolean saveIfChanged(File file) {
        String text;
        synchronized (this) {
            if (!dirty) return true;
            text = serialize();
            dirty = false;
        }
        if (DrawingStats.write(file, text)) return true;
        synchronized (this) { dirty = true; }
        return false;
    }
}
