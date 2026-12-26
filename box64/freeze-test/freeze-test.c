/* Does a thread that waits ever go on with an old value? An x86-64 Linux program, for Box64 on a device.
 * box64/freeze-test/run.sh builds it and runs it on Winlator's Box64 and on ours.
 *
 * Threads meet: each adds 1 to a counter, the last one sets it back to 0, the others wait for that 0 in a
 * loop with PAUSE, the usual way to do it. Before a meeting the first thread writes something, after it all
 * of them read it. On x86 that is always the new value.
 *
 *     freeze-test THREADS SECONDS CPUS        e.g. 4 4 6,7,0,1
 *
 * old values: counted, for three ways to read the counter (MOV, CMP, a byte with MOVZX).
 * freezes: the threads act on what they read, as a program does. One that reads the old value goes to
 * another meeting than the rest, and all of them wait for good. */
typedef unsigned long size_t;
typedef unsigned int u32;
typedef unsigned long u64;
int pthread_create(u64 *, const void *, void *(*)(void *), void *);
int pthread_join(u64, void **);
int printf(const char *, ...);
int fflush(void *);
int usleep(u32);
int atoi(const char *);
int sched_setaffinity(int, size_t, const void *);

/* void meet(int n, volatile int *counter, volatile int *stop, void (**call)(void))
 * It looks once before the loop, leaves the loop when *stop is set, and says PAUSE only every 1000th time
 * round: a barrier at PAUSE alone would not be enough. The indirect call at the end is there to have one in
 * a block with PAUSE. */
#define MEET(NAME, READ) \
    ".p2align 4\n" NAME ":\n push %rbx\n mov %rcx, %rbx\n mov $1, %eax\n lock xaddl %eax, (%rsi)\n inc %eax\n cmp %edi, %eax\n jl 1f\n" \
    " xor %eax, %eax\n xchgl %eax, (%rsi)\n jmp 3f\n" \
    "1: xor %ecx, %ecx\n " READ "\n je 3f\n" \
    "2: cmpl $0, (%rdx)\n jne 3f\n inc %ecx\n cmp $1000, %ecx\n jl 4f\n xor %ecx, %ecx\n pause\n" \
    "4: " READ "\n jne 2b\n" \
    "3: test %rbx, %rbx\n je 5f\n call *(%rbx)\n" \
    "5: pop %rbx\n ret\n"
__asm__(".text\n"
    MEET("meet_mov", "movl (%rsi), %eax\n test %eax, %eax")
    MEET("meet_cmp", "cmpl $0, (%rsi)")
    MEET("meet_byte", "movzbl (%rsi), %eax\n test %eax, %eax")
    "nothing: ret\n"
    /* the program's start, as the C library wants it */
    ".globl _start\n_start:\n xor %ebp, %ebp\n mov %rdx, %r9\n pop %rsi\n mov %rsp, %rdx\n and $-16, %rsp\n push %rax\n push %rsp\n"
    " xor %r8d, %r8d\n xor %ecx, %ecx\n lea main(%rip), %rdi\n call __libc_start_main@PLT\n hlt\n");
typedef void MEETING(int, volatile int *, volatile int *, void *);
extern MEETING meet_mov, meet_cmp, meet_byte;
extern void nothing(void);

#define OWN_LINE __attribute__((aligned(256)))
static OWN_LINE volatile int first;                                 /* the two meetings' counters */
static OWN_LINE volatile int second;
static OWN_LINE volatile int more;                                  /* what the first thread tells the others */
static OWN_LINE volatile int turn;
static OWN_LINE volatile int stop;
static OWN_LINE volatile int leave;                                 /* a meeting ends without the others */
static OWN_LINE volatile int gate_n;
static OWN_LINE volatile int gate_turn;
static struct { OWN_LINE volatile u64 turns, old; } T[16];
static int threads, act, cpus[16], ncpu;
static MEETING *meet;
static void *call = (void *)nothing;

static int add(volatile int *p, int v) { __asm__ volatile("lock xaddl %0, %1" : "+r"(v), "+m"(*p)::"memory"); return v; }
static void idle(u32 n) { while (n--) __asm__ volatile("nop"); }
/* a meeting that cannot go wrong: it waits with a locked read */
static void gate(void)
{
    int t = gate_turn;
    if (add(&gate_n, 1) + 1 == threads) { gate_n = 0; add(&gate_turn, 1); }
    else while (add(&gate_turn, 0) == t && !stop) idle(20);
}

static void *run(void *arg)
{
    int me = (int)(long)arg, left = 0;
    u32 r = 2463534242u + 7919u * (u32)(me + 1);
#define RANDOM (r ^= r << 13, r ^= r >> 17, r ^= r << 5)
    if (ncpu) { u64 mask = 1ul << cpus[me % ncpu]; sched_setaffinity(0, 8, &mask); }
    if (!act) for (int i = 1; !leave; i++) {
        if (me == 0) { idle(RANDOM % 40); turn = i; }
        meet(threads, &first, &leave, 0);
        int seen = turn;
        if (seen != i && add(&gate_n, 0) == 0 && !stop) T[me].old++;      /* (the locked read: `stop` as it is now) */
        idle(RANDOM % 60);
        meet(threads, &second, &leave, (r & 1023) ? 0 : &call);
        T[me].turns++;
        if (me == 0 && stop) leave = 1;
    }
    else for (;;) {
        gate();
        if (me == 0) { left = 1 + RANDOM % 12; more = 1; }
        gate();
        if (stop) return 0;
        for (;;) {                                                      /* a job: turns until the first thread says "no more" */
            if (me == 0) { idle(RANDOM % 200); if (left-- == 0) more = 0; }
            meet(threads, &first, &stop, 0);
            if (!more) break;                                           /* the old `more`: on to a meeting nobody else comes to */
            idle(RANDOM % 100);
            meet(threads, &second, &stop, 0);
            T[me].turns++;
            if (stop) return 0;
        }
    }
    return 0;
}

static void measure(const char *what, MEETING *m, int acts, int secs)
{
    u64 turns = 0, old = 0, t[16];
    int froze = 0;
    meet = m; act = acts;
    for (int slept = 0; slept < secs * 40;) {
        u64 last = ~0ul;
        int quiet = 0;
        first = second = more = turn = stop = leave = gate_n = gate_turn = 0;
        for (int i = 0; i < threads; i++) T[i].turns = T[i].old = 0;
        for (int i = 0; i < threads; i++) pthread_create(&t[i], 0, run, (void *)(long)i);
        while (slept++ < secs * 40 && quiet < 16) {                     /* 0.4 s without one turn: frozen */
            u64 now = 0;
            usleep(25000);
            for (int i = 0; i < threads; i++) now += T[i].turns;
            quiet = now == last ? quiet + 1 : 0;
            last = now;
        }
        froze += quiet >= 16;
        stop = 1;
        usleep(100000);
        leave = 1;
        for (int i = 0; i < threads; i++) { pthread_join(t[i], 0); old += T[i].old; }
        turns += T[0].turns;
    }
    if (act) printf("%-14s %9lu turns, froze %d times\n", what, turns, froze);
    else printf("%-14s %9lu turns, %lu old values%s\n", what, turns, old, froze ? ", and it hung" : "");
    fflush(0);
}

int main(int c, char **v)
{
    if (c < 4 || (threads = atoi(v[1])) < 2 || threads > 16) { printf("freeze-test THREADS SECONDS CPUS\n"); return 2; }
    for (char *p = v[3]; *p; p++) if (*p >= '0' && *p <= '9' && ncpu < 16) cpus[ncpu++] = *p - '0';
    int secs = atoi(v[2]);
    measure("read by MOV", meet_mov, 0, secs);
    measure("read by CMP", meet_cmp, 0, secs);
    measure("read by MOVZX", meet_byte, 0, secs);
    measure("acting on it", meet_cmp, 1, 2 * secs);
    return 0;
}
