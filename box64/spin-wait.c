/*
 * Box64: a loop that waits for another thread keeps the order of its reads.
 *
 * On x86, two reads always happen in the order they are written in. On ARM they
 * do not, and Box64 leaves it at that unless BOX64_DYNAREC_STRONGMEM=4 puts a
 * barrier at every single read, which is very slow. Most code never notices. A
 * thread that waits for another one can:
 *
 *     while (*gate) pause();      the other one writes `next`, then opens the gate
 *     if (*next) ...              ARM may have read `next` before the gate opened
 *
 * It then goes on with an old value, and may wait for good for something that is
 * already over. A program with several threads can freeze that way.
 *
 * x86 programs say themselves where they wait like this: with the PAUSE
 * instruction, made for such loops and used for nothing else. So: in a block of
 * code with PAUSE in it, every read is followed by a barrier. A barrier at PAUSE
 * alone would not do, the read that sees the gate open comes after the last PAUSE.
 * Code without PAUSE is translated as before, and is as fast as before.
 *
 * How: after its first pass Box64 knows every instruction of a block, and it has a
 * mark (`lock`) for "a barrier before and after this one", for x86's LOCK prefix.
 * This sets the same mark on the reads, before the pass that measures the block.
 *
 * tools/box64_spin_wait.py puts it into Winlator's Box64 0.4.4, in front of its
 * one call of native_pass2. Tests: tests/test_spin_wait.c (the rule itself),
 * box64/freeze-test (on a device: old values with and without it).
 */
#include <stdint.h>

/* dynarec_arm_t begins with these two (src/dynarec/arm64/dynarec_arm64_private.h) */
typedef struct {
    uint8_t *insts;     /* instruction_arm64_t[] */
    int32_t size;       /* how many */
} block_t;

/* and this is where instruction_arm64_t has what is needed here */
enum {
    INST = 0x168,       /* sizeof(instruction_arm64_t) */
    X64_ADDR = 0,       /* x64.addr: the x86 instruction */
    X64_SIZE = 8,       /* x64.size: its length in bytes */
    MARKS = 0xa9,       /* the byte with will_write:2, will_read:1, last_write:1, lock:1 */
    WILL_READ = 1 << 2,
    LOCK = 1 << 4
};

uintptr_t native_pass2(block_t *dyn, uintptr_t addr, int alternate, int is32bits, int inst_max);
uintptr_t spin_wait(block_t *dyn, uintptr_t addr, int alternate, int is32bits, int inst_max);

static int is_pause(const uint8_t *p, int32_t size)
{
    return size == 2 && p[0] == 0xf3 && p[1] == 0x90;
}

/* MOV from memory to a register. Box64 marks the other reads itself (will_read), not this one. */
static int is_mov_read(const uint8_t *p, int32_t size, int is32bits)
{
    const uint8_t *end = p + size;
    for (; p < end; ++p) {
        uint8_t b = *p;
        if (b == 0x66 || b == 0x67 || b == 0x2e || b == 0x36 || b == 0x3e || b == 0x26 || b == 0x64 || b == 0x65
            || b == 0xf2 || b == 0xf3 || (!is32bits && (b & 0xf0) == 0x40))
            continue;                                       /* a prefix */
        if (b == 0xa0 || b == 0xa1) return 1;               /* MOV AL/EAX, [address] */
        return (b == 0x8a || b == 0x8b) && p + 1 < end && (p[1] & 0xc0) != 0xc0;
    }
    return 0;
}

/* Called where Box64 calls native_pass2, with the same words, and goes on to it. */
uintptr_t spin_wait(block_t *dyn, uintptr_t addr, int alternate, int is32bits, int inst_max)
{
    uint8_t *end = dyn->insts + (intptr_t)dyn->size * INST;
    int waits = 0;
    for (uint8_t *i = dyn->insts; i != end && !waits; i += INST)
        waits = is_pause(*(const uint8_t **)(i + X64_ADDR), *(int32_t *)(i + X64_SIZE));
    if (waits)
        for (uint8_t *i = dyn->insts; i != end; i += INST)
            if ((i[MARKS] & WILL_READ) || is_mov_read(*(const uint8_t **)(i + X64_ADDR), *(int32_t *)(i + X64_SIZE), is32bits))
                i[MARKS] |= LOCK;
    return native_pass2(dyn, addr, alternate, is32bits, inst_max);
}
