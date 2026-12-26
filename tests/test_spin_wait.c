/* Tests for box64/spin-wait.c, our rule for Box64: which reads get a barrier.
 *
 *     cc -fsanitize=address,undefined -o t tests/test_spin_wait.c && ./t
 *
 * Every instruction lies in a block of memory of exactly its size, so the
 * sanitizer sees a byte read too far. What Box64 then makes of the marks is
 * tested on a device: box64/freeze-test. */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "../box64/spin-wait.c"

static int failed, checked;
#define EXPECT(ok, what) do { checked++; if (!(ok)) { failed++; printf("  FAIL %s\n", what); } } while (0)

enum { MAX = 40, OTHER = 1 << 7 | 1 << 6 | 1 << 5 | 1 << 3 | 3 };
static uint8_t insts[MAX * INST], before[MAX * INST];
static block_t dyn = { insts, 0 };
static int calls;
static int seen_marks[MAX];

/* Box64's own next pass: here it only notes that everything was ready and passed on */
uintptr_t native_pass2(block_t *d, uintptr_t addr, int alternate, int is32bits, int inst_max)
{
    calls++;
    for (int i = 0; i < d->size; i++) seen_marks[i] = d->insts[i * INST + MARKS] & LOCK;
    return d == &dyn && addr == 0x7000001234u && alternate == 1 && (is32bits == 0 || is32bits == 1) && inst_max == 32760 ? 0x99 : 0;
}

static void clear(void)
{
    for (int i = 0; i < dyn.size; i++) free(*(void **)(insts + i * INST));
    dyn.size = 0;
    memset(insts, 0, sizeof insts);
}

/* one x86 instruction: its bytes as hex, and whether Box64 itself marked it as a read */
static void add(const char *hex, int will_read)
{
    uint8_t b[16], *own, *i = insts + dyn.size * INST;
    int32_t n = 0;
    for (; *hex; hex += *hex == ' ') { char *end; b[n++] = (uint8_t)strtoul(hex, &end, 16); hex = end; }
    own = malloc((size_t)n);
    memcpy(own, b, (size_t)n);
    memset(i, 0x5a, INST);                      /* whatever else Box64 keeps there */
    memcpy(i + X64_ADDR, &own, sizeof own);
    memcpy(i + X64_SIZE, &n, sizeof n);
    i[MARKS] = (uint8_t)(OTHER | (will_read ? WILL_READ : 0));
    dyn.size++;
}

/* runs it, and checks what must hold every time: called on once, with the marks in place, nothing but `lock` touched */
static void run(int is32bits, const char *what)
{
    char text[200];
    int same = 1, passed = 1;
    memcpy(before, insts, sizeof insts);
    calls = 0;
    uintptr_t r = spin_wait(&dyn, 0x7000001234u, 1, is32bits, 32760);
    snprintf(text, sizeof text, "%s: Box64 goes on, once, with the same words", what);
    EXPECT(calls == 1 && r == 0x99, text);
    for (int i = 0; i < dyn.size; i++) {
        passed &= seen_marks[i] == (insts[i * INST + MARKS] & LOCK);
        before[i * INST + MARKS] |= insts[i * INST + MARKS] & LOCK;
    }
    same = memcmp(before, insts, sizeof insts) == 0;
    snprintf(text, sizeof text, "%s: the marks are set before Box64 goes on", what);
    EXPECT(passed, text);
    snprintf(text, sizeof text, "%s: nothing else of the block changes", what);
    EXPECT(same, text);
}

static int locked(int i) { return (insts[i * INST + MARKS] & LOCK) != 0; }

/* one instruction in a block with PAUSE: does it get a barrier? */
static int alone(const char *hex, int will_read, int is32bits)
{
    clear();
    add("f3 90", 0);
    add(hex, will_read);
    run(is32bits, hex);
    int r = locked(1);
    EXPECT(!locked(0), "PAUSE itself gets no barrier");
    return r;
}

int main(void)
{
    /* a wait as compilers write it: arrive, look once, wait, go on */
    clear();
    add("f0 0f c1 06", 1);              /*  0 lock xadd [rsi], eax   */
    add("39 f8", 0);                    /*  1 cmp eax, edi           */
    add("7c 04", 0);                    /*  2 jl                     */
    add("87 06", 1);                    /*  3 xchg [rsi], eax        */
    add("8b 06", 0);                    /*  4 mov eax, [rsi]         the look before the loop */
    add("85 c0", 0);                    /*  5 test eax, eax          */
    add("74 0b", 0);                    /*  6 je                     */
    add("83 3a 00", 1);                 /*  7 cmp dword [rdx], 0     */
    add("f3 90", 0);                    /*  8 pause                  */
    add("8b 06", 0);                    /*  9 mov eax, [rsi]         the read that sees the gate open, after the last PAUSE */
    add("85 c0", 0);                    /* 10 test eax, eax          */
    add("75 f2", 0);                    /* 11 jne                    */
    add("89 0a", 0);                    /* 12 mov [rdx], ecx         a write */
    add("c3", 0);                       /* 13 ret                    */
    run(0, "a wait");
    {
        static const int want[14] = { 1, 0, 0, 1, 1, 0, 0, 1, 0, 1, 0, 0, 0, 0 };
        int ok = 1;
        for (int i = 0; i < dyn.size; i++) if (locked(i) != want[i]) { ok = 0; printf("  instruction %d: %d\n", i, locked(i)); }
        EXPECT(ok, "a wait: every read keeps its place, and only the reads");
    }

    /* the same without PAUSE: not one bit is different */
    free(*(void **)(insts + 8 * INST));
    memmove(insts + 8 * INST, insts + 9 * INST, 5 * INST);
    memset(insts + 13 * INST, 0, INST);
    dyn.size--;
    for (int i = 0; i < dyn.size; i++) insts[i * INST + MARKS] &= (uint8_t)~LOCK;
    memcpy(before, insts, sizeof insts);
    calls = 0;
    EXPECT(spin_wait(&dyn, 0x7000001234u, 1, 0, 32760) == 0x99 && calls == 1 && memcmp(before, insts, sizeof insts) == 0,
           "no PAUSE: the block stays exactly as it was");

    /* PAUSE at either end of a block counts as well */
    clear(); add("8b 06", 0); add("f3 90", 0); run(0, "PAUSE last"); EXPECT(locked(0), "PAUSE last: the read before it");
    clear(); add("f3 90", 0); add("8b 06", 0); run(0, "PAUSE first"); EXPECT(locked(1), "PAUSE first: the read after it");

    /* what looks like PAUSE and is not */
    static const char *const no_pause[] = { "90", "f3 48 90", "f3 c3", "f2 90", "f3 0f 90 c0", "90 90", "f3" };
    for (unsigned k = 0; k < sizeof no_pause / sizeof *no_pause; k++) {
        clear(); add(no_pause[k], 0); add("8b 06", 0); run(0, no_pause[k]);
        EXPECT(!locked(1), "not PAUSE: no barrier");
    }

    /* every way to write a MOV from memory */
    static const char *const reads[] = {
        "8b 06", "8a 06", "48 8b 06", "44 8a 47 10", "66 8b 06", "66 41 8b 04 24", "8b 05 00 01 00 00", "65 48 8b 04 25 30 00 00 00",
        "8b 44 24 08", "8b 80 00 01 00 00", "67 8b 06", "a1 00 00 00 00 01 00 00 00", "48 a1 00 00 00 00 01 00 00 00", "a0 00 00 00 00 01 00 00 00",
    };
    for (unsigned k = 0; k < sizeof reads / sizeof *reads; k++) EXPECT(alone(reads[k], 0, 0), reads[k]);
    /* and what is none */
    static const char *const none[] = {
        "8b c1", "48 8b c1", "8a c1", "89 06", "88 06", "48 89 44 24 08", "8d 06", "a3 00 00 00 00 01 00 00 00", "b8 8b 06 00 00", "0f 8b 06 00 00 00",
        "c3", "50", "66", "48", "8b", "66 48 8b", "e8 00 8b 06 00", "81 c0 8b 06 00 00",
    };
    for (unsigned k = 0; k < sizeof none / sizeof *none; k++) EXPECT(!alone(none[k], 0, 0), none[k]);
    /* what Box64 marked as a read is one, whatever its bytes */
    EXPECT(alone("83 3f 00", 1, 0) && alone("0f b6 07", 1, 0) && alone("f7 07 01 00 00 00", 1, 0), "Box64's own marks count");

    /* 32-bit code: 40 to 4F are instructions there, not prefixes */
    EXPECT(alone("8b 06", 0, 1) && !alone("40", 0, 1) && !alone("48", 0, 1), "32-bit code");
    EXPECT(!alone("48 8b 06", 0, 1), "32-bit code: 48 is no prefix");

    clear(); run(0, "an empty block");
    clear();

    printf("  ok   %d checks of box64/spin-wait.c, %d failed\n", checked, failed);
    return failed != 0;
}
