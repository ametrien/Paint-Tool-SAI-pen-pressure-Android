/* Names only, to link freeze-test against a "libc.so.6" without having one for x86-64 here. On the device Box64 gives the real functions. */
#define F(name) void name(void) {}
F(pthread_create) F(pthread_join) F(printf) F(fflush) F(usleep) F(atoi) F(sched_setaffinity) F(__libc_start_main)
