/* Build with glfw/event_wait.c and -Wl,--wrap=syscall on a Linux host. */
#include <assert.h>
#include <linux/futex.h>
#include <stdarg.h>
#include <sys/syscall.h>
#include "event_wait.h"

static unsigned wakes;
long __wrap_syscall(long number, ...) {
    assert(number == SYS_futex);
    va_list args;
    va_start(args, number);
    (void)va_arg(args, _Atomic uint32_t *);
    int operation = va_arg(args, int);
    va_end(args);
    assert(operation == FUTEX_WAKE_PRIVATE);
    ++wakes;
    return 0;
}

int main(void) {
    struct gw_event_wait events = {0};
    gw_events_reset(&events);
    for (int i = 0; i < 10000; ++i) {
        assert(gw_events_post(&events) == GW_EVENT_READY);
        assert(gw_events_wait(&events, 0, false) == GW_EVENT_READY);
        gw_events_begin_pump(&events);
        gw_events_end_pump(&events);
    }
    assert(wakes == 0);
    return 0;
}
