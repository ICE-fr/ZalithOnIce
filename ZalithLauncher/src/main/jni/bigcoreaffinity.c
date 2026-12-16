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

void bigcore_set_affinity() {
    char path_buffer[PATH_MAX];
    char freq_buffer[FREQ_MAX];
    unsigned long max_freq = 0;
    int big_core_id = -1;
    cpu_set_t allowed;
    CPU_ZERO(&allowed);
    if (sched_getaffinity(0, sizeof(allowed), &allowed) != 0) {
        printf("bigcore: reading affinity failed: %s\n", strerror(errno));
        return;
    }

    // Only consider CPUs the calling thread is currently allowed to use.
    for (int cpu = 0; cpu < CPU_SETSIZE; ++cpu) {
        if (!CPU_ISSET(cpu, &allowed)) continue;
        bigcore_format_cpu_path(path_buffer, (unsigned int)cpu);
        int fd = open(path_buffer, O_RDONLY);
        if (fd < 0) continue;
        ssize_t count = read(fd, freq_buffer, sizeof(freq_buffer) - 1);
        close(fd);
        if (count <= 0) continue;
        freq_buffer[count] = '\0';

        char* end;
        errno = 0;
        unsigned long freq = strtoul(freq_buffer, &end, 10);
        if (errno != 0 || end == freq_buffer || freq == 0) continue;
        if (freq >= max_freq) {
            max_freq = freq;
            big_core_id = cpu;
        }
    }
    if (big_core_id < 0) {
        printf("bigcore: no readable allowed CPU frequency; keeping current affinity\n");
        return;
    }

    printf("bigcore: big CPU number is %d, frequency %lu kHz\n", big_core_id, max_freq);
    cpu_set_t target;
    CPU_ZERO(&target);
    CPU_SET(big_core_id, &target);
    if (sched_setaffinity(0, sizeof(target), &target) != 0) {
        printf("bigcore: setting affinity failed: %s\n", strerror(errno));
    } else {
        printf("bigcore: forced current thread onto big core\n");
    }
}
