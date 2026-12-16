# ZalithOnIce 2.9.3 ARM64 development log

Base `a82ffd63` (upstream 2.9.3). Local integration branch `ice293/integration`. The feature branches use the `ice293/` prefix. The candidate compiled for validation is `c7f3fff1`. Later changes add host analysis tools and this log only.

## Verified result

- Candidate `c7f3fff1` in an isolated local clone passed ARM64 assembly and the full launcher suite in 3m 48s. Gradle XML recorded 292 tests across 59 suites with zero failures, errors or skips. These are host tests, including loopback uploads. No new remote CI or gameplay runs.
- Integration `ca0b6dfe` includes the host benchmark tool `d92c52bf`. The exact command `./gradlew ZalithLauncher:assembleDebug -Darch=arm64` succeeded in 12 seconds with 180 tasks up to date. The wrapper mode was restored afterward. The 31 version, content and upload tests passed again. Rust passed 103 tests again and the Python 3.10+ analysis tool passed three synthetic tests.
- Primary output is `ZalithLauncher/build/outputs/apk/debug/ZalithLauncher-Debug-2.9.3-arm64-v8a.apk`, 220228495 bytes. SHA-256 `3a4d5039563189942aeb7abcfeba39440dc0651abc1e65ed6989d6c5c782799a`. APK Signature Scheme v2 verified with the existing debug signer. All 44 native libraries use arm64-v8a. The two checkouts produced matching DEX files but different native binaries with embedded checkout paths. Bit-for-bit reproducibility is unverified.
- Remaining gates are independent device testing, Android runtime compatibility, live service validation where authorized, remote CI and review. No FPS, power, latency or memory improvements have been measured. No direct Vulkan or Minecraft frame limiter changes were made.

## Coordination

At inspection the fork had five successful Actions runs and no open PRs. The scheduled task was not directly accessible. I reused the existing optimization commits and left their branches untouched. Before continuing, fetch the latest tips, check for active runs and compare with this log. Avoid editing the same branch as a scheduled run. The newer work is local. No release, main merge, credential or legal document changes were made.

## Review map

| Area and branch | Commits | Change and limits |
|---|---|---|
| P0 ci, native-checks | ae76800f, ddf693b9, 240fbe14 | ARM64 debug, restore all release ABIs, default manual builds to Debug, verify cargo-ndk 4.1.2, install both platform revisions and both NDKs. Debug CI runs native mask and Rust renderer tests. Update the pinned digest when upgrading the archive. |
| P1 heap | 6af685e6, b5e36b0e | Continue the gameplay-only initial heap policy. Default to the lesser of 1024 MiB and the configured maximum. Validate byte, K, M and G overrides against 16 MiB and the maximum before multiplication. Keep processor counts within the detected range. Installer defaults and GC selection remain unchanged. More heap growth or early GC is possible. |
| P2 affinity | c279fde4, bf32cdc8 | Start from the calling thread's permitted CPUs. Keep the original mask if data is incomplete, all CPUs are equivalent or only one has the highest frequency. No in-tree call was found. No general JVM pinning or priority changes. |
| P3 touch | a35bbbd7 | Traverse pointer changes without four intermediate filter lists. Preserve gesture phases and consumption checks. Skip distance calculation after dragging starts. Check overlapping presses, blocked halves, long press, cancellation and scroll on hardware. |
| P4 awt | c7435d71 | Release the extra bounds reference per AWT window, cache the frame count for the loop, and handle failed JNI array access. Cross-VM attachment and recovery after JVM errors still need device coverage. |
| P4–5 resample | 4642ea7f, 4ea6fabb | Rebuild filter weights when the destination changes. The 3×2 to 5×2 regression failed before the fix. Bound two per-call task arrays to the existing eight-worker cap on the stack. The pool waits for completion before return. This affects PetLib software rendering, not Minecraft GPU throughput. |
| P5 egl | da177b13 | Select the first matching EGL config in one call and guard absent renderer, context, allocation and native window. Preserve pbuffer fallback, driver workaround, swap interval and Vulkan paths. Test surface loss on actual drivers. |
| P6 digests | 05416196 | Use standard hex conversion instead of formatting each byte. Cross-check a chunked file against a known SHA-1 in downloads, file hashing and mod scans. Keep integrity checks and atomic replacement. |
| P6 refresh | a681d8bc | Publish refresh ownership before starting the job, prevent obsolete results replacing newer ones and synchronize cleanup. Regression covers immediate completion. Recheck rapid cancellation and directory changes. |
| P7 awt-loop | decfa744, 26f52609 | Read the Cacio frame before locking the canvas, always unlock, observe cancellation and surface destruction, and park for 16 ms only when no frame is available. Stay on the JNI thread. The wait may add startup latency. This is the AWT path, not a Minecraft FPS limiter. |
| P0/P8 fixtures, upload-tests | 3139326c, 91a2fd80, 67cdb8ee, 2900f8ed, 73a3d2d0 | Use deterministic files with equality assertions. Include the real version index and aliases in JVM tests. Replace placeholder version comparisons with real legacy and modern snapshots. Check both log endpoints, form encoding and response parsing on loopback. Live uploads require explicit ZALITH_LIVE_LOG_TESTS=1 and provider access. |

## Build and regression record

- Linux x86-64, Temurin 21.0.10, wrapper 9.5.0, AGP 9.3.0, SDK 37.0 and 37.2, ndk-build 25.2.9519653, PetLib NDK 27.0.12077973, Rust stable 1.100.1 and cargo-ndk 4.1.2. PetLib requires the four Android targets even for ARM64 packaging. JitPack is required. Use SDK Manager to install the platforms so that package metadata is present.
- Baseline assembly passed in 12 seconds with 181 tasks up to date. This is a warm build, not a startup benchmark. The first JVM suite at 5475997f reported 15 failures in 290 tests. Two live POST attempts with test content were denied by the proxy, six tests lacked version assets, two relied on a Windows path and five had refresh or timing failures.
- Interim 033b74c4 passed assembly and 32 selected tests. AGP rejected a task provider as a resource directory. A test classpath edit was overwritten. Explicit Java resource dependencies and both asset files resolved initialization in isolated JUnit. The first artifact with only versions.txt still lacked version-alias.csv.
- Running the host Rust suite without the ignored rig export produced 99 passes and two missing-file failures. Generated the fixture from the tracked rig with Blender 5.0.1 and the three scripts in PetLib/tools/rig/README.md. Validated the GLB. The updated suite passed 103 tests including the new resize and band tests.
- The native CPU mask host test passed under GCC with UBSan. The affinity translation unit compiled for Android API 26 with warnings treated as errors. The edited workflow passed actionlint 1.7.9. New GitHub Actions runs have not been triggered.
- Host JDK 21 accepted 16 MiB initial, 512 MiB maximum and two active processors, selecting G1 ergonomically. This does not establish an optimal collector for Android. PetLib already uses release optimization level 3 and LTO. Keep unwind for JNI panic handling. No speculative compiler, kernel or collector flags were added.
- AGP warns that 37.2 exceeds its tested 37.1 level. Existing deprecation and native warnings remain. The debug build omits optional proprietary legal assets. Private service features and external log uploads were not validated.

### Reproduction in the cloud workspace

Run from the repository root in Bash. The wrapper is tracked without its executable bit.

```bash
source /workspace/android/env
git submodule update --init --recursive
bash gradlew ZalithLauncher:assembleDebug ZalithLauncher:testDebugUnitTest -Darch=arm64 --continue
gcc -Wall -Wextra -Werror -fsanitize=undefined -fno-sanitize-recover=all ZalithLauncher/src/test/native/affinity_test.c -o /tmp/ice-mask
/tmp/ice-mask
cargo test --locked --manifest-path PetLib/rust/Cargo.toml render::tests
# For all Rust tests, first generate the reference clips and rig export per the rig README.
cargo test --locked --manifest-path PetLib/rust/Cargo.toml
python3 -B -m unittest discover -s tools/benchmark
```

### Poco F6 acceptance plan

No on-device measurements have been taken. Use the same Snapdragon 8s Gen 3 / Adreno 735 device, OS, drivers, RAM setting, screen brightness, fixed refresh rate, game resolution, render distance, world snapshot, route and graphics options. Avoid charging while profiling. Record ambient temperature, battery and starting thermal state. Cool down between runs. Use the same build type and signing setup for baseline and candidate. Alternate order over at least three pairs and report all runs.

1. Check supported Java 8, 17 and 21 game combinations. Cover legacy vanilla, modern vanilla, Fabric with Sodium, and a representative Forge or NeoForge pack. Repeat available OpenGL, translation and Vulkan renderer paths with identical drivers and settings. Include world reload, shader reload, minimize/resume, rotation and surface recreation. Verify AWT installers separately.
2. Measure cold and warm launch to menu and world separately. Record GC collection counts, pauses, committed heap and peak PSS over 30 minutes. Compare default and explicit valid heap sizes. Keep modpack versions fixed. Check logs for allocation failures, missing natives, crashes, corruption and incorrect checksums.
3. Capture device traces with Perfetto including scheduler, CPU frequency, thermal events and frame timelines where supported. Confirm the gameplay layer. Use actual presentation timestamps from that layer only. Reject incomplete traces, pause transitions and unrelated UI frames. Compare the first and last five minutes separately, preserving stalls. Record battery drain and thermal throttling onset alongside frame intervals. Inspect input delivery and use synchronized high-speed video for touch-to-photon latency.
4. Run the host script below with one actual presentation timestamp in nanoseconds per line in chronological order for a single uninterrupted segment. Use the intended target rate for that run. It reports nearest-rank percentiles, not GPU duration or Minecraft engine FPS. The threshold count is a diagnostic, not Android's jank classification.

```bash
python3 tools/benchmark/frame_intervals.py --target-hz 60 < presents-ns.txt
```

Reject changes causing compatibility failures or repeatable regressions beyond baseline variation. Isolate by testing the feature commits individually on their declared parent. Avoid rolling back unrelated work or merging into main until hardware validation and review are complete.
