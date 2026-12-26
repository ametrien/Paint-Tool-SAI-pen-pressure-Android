package com.winlator.saipen;

/**
 * Three programs of Wine's that SAI has no use for stay out of its start:
 *
 * - winemenubuilder.exe turns Windows shortcuts into the start menu of a Linux
 *   desktop. Android has no such menu. It needs a desktop window, so Wine also
 *   started its desktop program once more, just for this.
 * - winebus.sys looks for game controllers, for Windows games, in a process of
 *   its own. Wine did not go on before it was ready, and with SAI open it woke
 *   60 times a second. No SAI reads a controller (10 versions, 2026-12-25).
 * - start.exe: Wine does not find "explorer" by that name, so it loads this
 *   program, which looks for it, starts it, and stays in memory until it ends.
 *   By its full name Wine starts the desktop program itself.
 *
 * THE TRAP: people draw with buttons (an 8BitDo, a keypad), and those must go on
 * working. They never came through winebus.sys: Android gives them to Pen, and
 * Pen presses the keys in SAI (ControllerButtons, KeyboardKeys).
 *
 * IF A CONTROLLER'S BUTTONS STOP WORKING (all 15 rows worked with winebus and without
 * it, on a Galaxy Tab S6 Lite with a simulated 8BitDo Micro, 2026-12-25; not tried
 * with a real one):
 *  1. Try it with Wine's controller driver, no new build needed: close SAI, then
 *         adb shell setprop debug.saipen.wine_without 5
 *     (5 leaves out only the menus and start.exe; an empty value is the default
 *     again, and so is a restart of the tablet), and open SAI.
 *  2. If that helps: in SaiPenSetup, where wineWithout is set, make the default (the
 *     second argument) WineParts.MENUS | WineParts.STARTER. The next start of SAI
 *     writes winebus back into system.reg by itself. It costs about 0.4 s a start.
 *  3. If it does not help, winebus is not the reason: look at ControllerButtons.
 *
 * THE TRAP: winebus's "Start" value does not keep it out. It is a device of the
 * computer to Wine, and those start whenever they name a "Service". Without that
 * value it is like winebth and wineusb, its neighbours, which never start here.
 *
 * Wine puts neither back by itself, only a new container has them: so this looks
 * at every start. Another program, started from Winlator's own screens, gets all
 * three back (StartHelp.oldWay): it may read a controller. No Android types: the
 * JVM tests use the settings Winlator ships.
 */
public final class WineParts {
    public static final int MENUS = 1, CONTROLLERS = 2, STARTER = 4, ALL = MENUS | CONTROLLERS | STARTER;

    /** Speed tests only, no switch in the app: which stay out (a sum), 0 starts all three as before.
     *      adb shell setprop debug.saipen.wine_without 0 */
    public static final String PROP = "debug.saipen.wine_without";

    static final String RUN_SERVICES = "[Software\\\\Microsoft\\\\Windows\\\\CurrentVersion\\\\RunServices]";
    private static final String MENUS_NAME = "\"winemenubuilder\"=";
    private static final String MENUS_LINE = MENUS_NAME + "\"C:\\\\windows\\\\system32\\\\winemenubuilder.exe -a -r\"";

    static final String WINEBUS = "[System\\\\ControlSet001\\\\Enum\\\\ROOT\\\\WINE\\\\WINEBUS]";
    private static final String CONTROLLERS_NAME = "\"Service\"=";
    private static final String CONTROLLERS_LINE = CONTROLLERS_NAME + "\"winebus\"";

    /** Wine's desktop program in drive C; Wine loads nothing in its place if it is not there. */
    public static final String DESKTOP_FILE = "windows/system32/explorer.exe";
    private static final String DESKTOP = "wine C:\\windows\\system32\\explorer.exe";
    private static final String DESKTOP_BEFORE = "wine explorer";

    private WineParts() {}

    /** What starts Wine's desktop, without its options. */
    public static String desktop(int without, boolean fileThere) {
        return (without & STARTER) != 0 && fileThere ? DESKTOP : DESKTOP_BEFORE;
    }

    /** system.reg without those parts (and with the others, if they were out before).
     *  The same string when there is nothing to change. */
    public static String apply(String systemReg, int without) {
        String s = value(systemReg, RUN_SERVICES, MENUS_NAME, (without & MENUS) != 0 ? null : MENUS_LINE);
        return value(s, WINEBUS, CONTROLLERS_NAME, (without & CONTROLLERS) != 0 ? null : CONTROLLERS_LINE);
    }

    /** One value of one section: `line`, or gone when that is null. A section that is not there is left so. */
    private static String value(String reg, String section, String name, String line) {
        int head = section(reg, section);
        if (head < 0) return reg;
        int end = reg.indexOf("\n[", head);
        end = end < 0 ? reg.length() : end + 1;
        int last = head;                                 /* behind the section's last line that says something */
        for (int at = head; at < end; ) {
            int nl = reg.indexOf('\n', at);
            int next = nl < 0 || nl >= end ? end : nl + 1;
            if (reg.startsWith(name, at)) {
                return line != null ? reg : reg.substring(0, at) + reg.substring(next);
            }
            if (next - at > 1) last = next;
            at = next;
        }
        if (line == null) return reg;
        String before = reg.substring(0, last);
        return before + (before.endsWith("\n") ? "" : "\n") + line + "\n" + reg.substring(last);
    }

    /** Where the section's line starts, or -1. Its time follows the name: "[...] 1758569995". */
    private static int section(String reg, String section) {
        for (int at = reg.indexOf(section); at >= 0; at = reg.indexOf(section, at + 1)) {
            if (at == 0 || reg.charAt(at - 1) == '\n') return at;
        }
        return -1;
    }
}
