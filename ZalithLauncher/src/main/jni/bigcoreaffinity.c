//
// Created by maks on 19.06.2023.
//

#define _GNU_SOURCE // we are GNU GPLv3

#include <linux/limits.h>
#include <unistd.h>
#include <stdio.h>
#include <fcntl.h>
#include <stdlib.h>
#include <sched.h>
#include <string.h>
#include <errno.h>

#define FREQ_MAX 256

void bigcore_format_cpu_path(char* buffer, unsigned int cpu_core) {
    snprintf(buffer, PATH_MAX, "/sys/devices/system/cpu/cpu%u/cpufreq/cpuinfo_max_freq", cpu_core);
}

static unsigned long read_frequency(unsigned int cpu) {
    char path_buffer[PATH_MAX];
    char freq_buffer[FREQ_MAX];
    bigcore_format_cpu_path(path_buffer, cpu);
    int fd = open(path_buffer, O_RDONLY | O_CLOEXEC);
    if (fd < 0) return 0;
    ssize_t count = read(fd, freq_buffer, sizeof(freq_buffer) - 1);
    close(fd);
    if (count <= 0 || count == FREQ_MAX - 1) return 0;
    if (freq_buffer[count - 1] == '\n') --count;
    freq_buffer[count] = '\0';
    if (freq_buffer[0] < '0' || freq_buffer[0] > '9') return 0;

    char *end;
    errno = 0;
    unsigned long freq = strtoul(freq_buffer, &end, 10);
    return errno == 0 && end == freq_buffer + count ? freq : 0;
}

// Threads inherit their parent's mask. Never narrow it to a lone prime core,
// or infer a cluster from an incomplete view of the allowed CPUs.
static int select_cluster(const cpu_set_t *allowed, cpu_set_t *target,
                          unsigned long (*frequency)(unsigned int)) {
    unsigned long max_freq = 0;
    CPU_ZERO(target);
    for (int cpu = 0; cpu < CPU_SETSIZE; ++cpu) {
        if (!CPU_ISSET(cpu, allowed)) continue;
        unsigned long freq = frequency(cpu);
        if (!freq) return 0;
        if (freq > max_freq) {
            CPU_ZERO(target);
            max_freq = freq;
        }
        if (freq == max_freq) CPU_SET(cpu, target);
    }
    return CPU_COUNT(target) >= 2 && !CPU_EQUAL(allowed, target);
}

void bigcore_set_affinity(void) {
    cpu_set_t allowed, target;
    CPU_ZERO(&allowed);
    if (sched_getaffinity(0, sizeof(allowed), &allowed) != 0) {
        printf("bigcore: reading affinity failed: %s\n", strerror(errno));
        return;
    }
    if (!select_cluster(&allowed, &target, read_frequency)) return;
    if (sched_setaffinity(0, sizeof(target), &target) != 0) {
        printf("bigcore: setting affinity failed: %s\n", strerror(errno));
    }
}
