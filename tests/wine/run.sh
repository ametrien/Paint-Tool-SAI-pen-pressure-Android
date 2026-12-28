#!/bin/bash
# saistart.dll and wintab32.dll together in a real Wine, in a stand-in for SAI: do they work,
# and do they leave every byte of the program alone? Then winhandler.exe: does it know a canvas? Needs mingw-w64 and Wine Staging. Not part
# of build.sh, which has to run without Wine.
# Usage: bash tests/wine/run.sh   (WINE=/path/to/wine; PEN_DLL=, START=/path/to/saistart.c: older ones)
# Uses a new Wine folder of its own and removes it.
set -e
HERE="$(cd "$(dirname "$0")/../.." && pwd)"
WINE="${WINE:-/Applications/Wine Staging.app/Contents/Resources/wine/bin/wine}"
WORK="$(mktemp -d)"
export WINEPREFIX="$WORK/prefix" WINEDEBUG=-all WINEDLLOVERRIDES="mscoree,mshtml="
trap '"$(dirname "$WINE")/wineserver" -k 2>/dev/null || true; rm -rf "$WORK"' EXIT
x86_64-w64-mingw32-gcc -O2 -Wall -Wextra -Werror -o "$WORK/sai2.exe" "$HERE/tests/wine/start_in_wine.c" -luser32 -lgdi32
x86_64-w64-mingw32-gcc -O2 -Wall -Wextra -Werror -shared -static -s -I"$HERE/saistart" -o "$WORK/saistart.dll" \
  "${START:-$HERE/saistart/saistart.c}" -luser32
cp "${PEN_DLL:-$HERE/third_party/wintab/wintab32.dll}" "$WORK/pen-wintab32.dll"
cd "$WORK"
"$WINE" wineboot -i >/dev/null 2>&1
"$WINE" sai2.exe | tr -d '\r'; [ "${PIPESTATUS[0]}" = 0 ]
x86_64-w64-mingw32-gcc -O2 -Wall -Wextra -Werror -o "$WORK/canvas.exe" "$HERE/tests/wine/canvas_in_wine.c" -lws2_32 -luser32 -lgdi32
x86_64-w64-mingw32-gcc -O2 -Wall -Wextra -Werror -municode -mwindows -static -o "$WORK/winhandler.exe" "$HERE/winhandler/winhandler.c" \
  -lws2_32 -luser32 -lshell32 -lpsapi
"$WINE" canvas.exe 2>/dev/null | tr -d '\r'; [ "${PIPESTATUS[0]}" = 0 ]
