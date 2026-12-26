#!/bin/bash
# The freeze test: threads that wait for each other, on Winlator's Box64 and on ours (../spin-wait.c), on a
# connected device. About a minute. Needs no root and does not touch Pen or SAI: it runs in the device's
# folder for tests (/data/local/tmp) and takes its files away again.
#
#   SAIPEN_WORK=<build folder> box64/freeze-test/run.sh [serial] [seconds]
#
# Winlator's Box64 should show old values and freezes, ours none. How many depends on the processor: one
# where all cores read in order shows none with either.
set -euo pipefail
HERE=$(cd "$(dirname "$0")" && pwd); REPO=$HERE/../..
WORK=${SAIPEN_WORK:-$HOME/Documents/sai-android-build}
SDK=${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}
BIN=$(dirname "$(ls "$SDK"/ndk/24.0.8215888/toolchains/llvm/prebuilt/*/bin/clang | head -1)")
ADB=(adb); [ -z "${1:-}" ] || ADB=(adb -s "$1")
SECS=${2:-4}
ASSETS=app/src/main/assets
ON=/data/local/tmp/pen-freeze-test
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
mkdir -p "$T/old" "$T/new" "$T/lib" "$T/push"

X86=(--target=x86_64-linux-gnu -ffreestanding -fno-builtin -fno-stack-protector)
"$BIN/clang" "${X86[@]}" -w -fPIC -c "$HERE/libc-stub.c" -o "$T/stub.o"
"$BIN/ld.lld" -shared -soname libc.so.6 "$T/stub.o" -o "$T/libc.so.6"
"$BIN/clang" "${X86[@]}" -O2 -Wall -Wextra -Werror -fno-asynchronous-unwind-tables -c "$HERE/freeze-test.c" -o "$T/test.o"
"$BIN/ld.lld" -dynamic-linker /lib64/ld-linux-x86-64.so.2 -o "$T/push/freeze-test" "$T/test.o" "$T/libc.so.6"

zstd -q -dc "$WORK/winlator-pristine/$ASSETS/box64/"box64-*.tzst | tar -xf - -C "$T/old"
zstd -q -dc "$WORK/winlator-app/$ASSETS/box64/"box64-*.tzst | tar -xf - -C "$T/new"
zstd -q -dc "$WORK/winlator-pristine/$ASSETS/rootfs.tzst" | tar -xf - -C "$T/lib" ./usr/lib/ld-linux-aarch64.so.1 \
  ./usr/lib/libc.so.6 ./usr/lib/libm.so.6 ./usr/lib/libresolv.so.2 ./usr/lib/libpthread.so.0 ./usr/lib/libdl.so.2 \
  ./usr/lib/librt.so.1 ./usr/lib/libutil.so.1 ./usr/lib/libgcc_s.so.1
cp "$T/lib/usr/lib/"* "$T/push/"
cp "$T/old/usr/local/bin/box64" "$T/push/box64.old"
cp "$T/new/usr/local/bin/box64" "$T/push/box64.new"
chmod 755 "$T/push/"*
"${ADB[@]}" shell "mkdir -p $ON" </dev/null
trap 'rm -rf "$T"; "${ADB[@]}" shell "rm -r $ON" </dev/null' EXIT
"${ADB[@]}" push "$T/push/." "$ON/" >/dev/null

# the two fastest cores and the two slowest: threads that are not equally quick meet the trouble most
CPUS=$("${ADB[@]}" shell 'for c in /sys/devices/system/cpu/cpu[0-9]; do echo "$(cat $c/cpufreq/cpuinfo_max_freq) ${c##*cpu}"; done' </dev/null \
  | tr -d '\r' | sort -rn | awk '{c[NR]=$2} END {printf "%s,%s,%s,%s", c[1], c[2], c[NR-1], c[NR]}')
# the settings Pen gives Box64 (Winlator's preset "Performance", see ARCHITECTURE.md)
ENV="BOX64_NOBANNER=1 BOX64_LOG=0 BOX64_NORCFILES=1 BOX64_DYNACACHE=0"
for s in SAFEFLAGS=1 FASTNAN=1 FASTROUND=1 X87DOUBLE=0 BIGBLOCK=3 STRONGMEM=0 FORWARD=512 CALLRET=1 WAIT=1 NATIVEFLAGS=1 WEAKBARRIER=2; do
  ENV="$ENV BOX64_DYNAREC_$s"
done
echo "4 threads on cores $CPUS, $SECS s each"
for b in old new; do
  [ $b = old ] && echo "Winlator's Box64:" || echo "ours:"
  "${ADB[@]}" shell "cd $ON && $ENV ./ld-linux-aarch64.so.1 --library-path $ON ./box64.$b ./freeze-test 4 $SECS $CPUS" </dev/null | tr -d '\r' | sed 's/^/  /'
done
