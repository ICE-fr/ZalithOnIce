// Linux host test. Never change the test runner's affinity.
#include "../../main/jni/bigcoreaffinity.c"
#include <assert.h>

static unsigned long frequencies[CPU_SETSIZE];
static unsigned long frequency(unsigned int cpu) { return frequencies[cpu]; }

int main(void) {
    cpu_set_t allowed, target;
    CPU_ZERO(&allowed);
    assert(!select_cluster(&allowed, &target, frequency));
    CPU_SET(0, &allowed);
    CPU_SET(3, &allowed);
    CPU_SET(7, &allowed);
    frequencies[1] = 4000; // Outside the permitted mask.
    frequencies[0] = frequencies[3] = 1800;
    assert(!select_cluster(&allowed, &target, frequency)); // Missing CPU 7.
    frequencies[7] = 1800;
    assert(!select_cluster(&allowed, &target, frequency)); // Uniform.
    frequencies[7] = 3000;
    assert(!select_cluster(&allowed, &target, frequency)); // Lone prime.
    frequencies[3] = 3000;
    assert(select_cluster(&allowed, &target, frequency));
    assert(CPU_COUNT(&target) == 2 && CPU_ISSET(3, &target) && CPU_ISSET(7, &target));
}
