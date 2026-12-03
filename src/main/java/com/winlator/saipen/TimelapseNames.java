package com.winlator.saipen;

/**
 * A timelapse's name as shown. The DLL writes the canvas name it sees in
 * SAI's title, and writes what is not plain ASCII as '?' (tlc_canvas_name):
 * a Japanese canvas comes out as "????1". Shown like that it looks broken, so
 * the name of the drawing file the artist linked to it (DrawingLinks, the
 * real name on the device) is used instead, and else a plain "unnamed"
 * (never the folder: it is the same name with the letters left out).
 * The real fix is UTF-8 in the DLL; this only keeps '?' off the screen.
 *
 * No Android types: the JVM tests run it as it is.
 */
public final class TimelapseNames {
    private TimelapseNames() {}

    /** Whether the DLL lost letters in this name. */
    static boolean garbled(String name) {
        return name == null || name.isEmpty() || name.indexOf('?') >= 0;
    }

    /** title, else the linked file's name, else folder, else `unnamed`. */
    public static String shown(String title, String folder, String linkedFileKey, String unnamed) {
        if (!garbled(title)) return title;
        if (linkedFileKey != null && !linkedFileKey.isEmpty()) {
            String name = linkedFileKey.substring(linkedFileKey.lastIndexOf('/') + 1);
            int dot = name.lastIndexOf('.');
            if (dot > 0) name = name.substring(0, dot);
            if (!garbled(name)) return name;
        }
        /* the folder is made from the same name with the lost letters left
           out ("1 2026-12-03 ..."): only for a timelapse with no title at all */
        boolean noTitle = title == null || title.isEmpty();
        if (noTitle && !garbled(folder)) return folder;
        return unnamed;
    }
}
