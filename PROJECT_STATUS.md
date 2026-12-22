# ZalithOnIce shared project status

Canonical branch **ice293/integration** in ICE-fr/ZalithOnIce. Read before work. Append entries after milestones, commit, push and verify remote hashes. Follow [AGENTS.md](AGENTS.md). Earlier records describe their own point in time. The last entry supersedes older status reports without replacing them.

## 01 · Environment preparation

**User transcript**

> Prepare a reusable Linux x86-64 Android development environment for ICE-fr/ZalithOnIce.
>
> Inspect the existing Gradle configuration and .github/workflows/build.yml.
>
> Install:
> - JDK 21
> - Required Android SDK and NDK versions
> - Rust stable
> - aarch64-linux-android Rust target
> - cargo-ndk 4.1.2
> - Necessary native build tools
>
> Initialize Git submodules recursively. Use the repository Gradle wrapper.
>
> Validate with:
> ./gradlew ZalithLauncher:assembleDebug -Darch=arm64
>
> Use existing debug signing configuration. Cache reusable dependencies.
>
> Do not require upstream private secrets, change application source or publish releases.
>
> Report verified build results and blockers.

**Agent transcript, condensed** — “Environment prepared. APK build blocked by network access.” Inspection found SDK 37.0 and 37.2, launcher NDK 25.2.9519653 and CI fallback NDK 27.0.12077973. PetLib builds all four ABIs regardless of APK filter. No submodules were declared. Existing Java 21 lacked javac. The default home was read-only for Gradle and Cargo. The Oracle download and first Temurin URL returned 404. The pinned Temurin 21.0.10 archive worked. The wrapper initially could not resolve services.gradle.org. Configured Java to use the cloud proxy and trusted system certificates.

Installed workspace-local SDK, Java, Rust stable 1.100.1, cargo-ndk 4.1.2, platform tools, build tools 36 and 37 and verified host GCC, G++, Make and pkg-config. Used Google archive checksums, CI's cargo-ndk binary, four Gradle workers, Gradle caching and the locked Rust dependency graph. Saved cloud install and startup instructions with JitPack proposed. Environment-only scripts and caches were outside Git. No app edits or release.

```bash
git submodule update --init --recursive
source /workspace/android/env
rustup target add aarch64-linux-android armv7-linux-androideabi i686-linux-android x86_64-linux-android
cargo ndk --version
cargo fetch --locked --manifest-path PetLib/rust/Cargo.toml
(cd PetLib/rust && cargo ndk --platform 26 --output-dir /workspace/android/check --target aarch64-linux-android build --release --locked)
./gradlew --version
./gradlew ZalithLauncher:assembleDebug -Darch=arm64
```

Verified an AArch64 Android API 26 libpetlib.so built with NDK 27. Gradle 9.5.0 failed twice resolving com.github.MovTery.BuildKeys:core:1.0.0 on jitpack.io with HTTP 403. The agent requested publishing the environment draft. No APK at this point.

## 02 · Published environment retry

**User transcript**

> Restart using the published environment. Retry the ARM64 debug build with JitPack access enabled. Diagnose remaining failures without modifying application source. Report the result and APK path.

**Agent and user exchange**

> Agent: Gradle needs the Android SDK license to register platform 37.2. Do you authorize accepting the Android SDK terms (https://developer.android.com/studio/terms) for this environment?
>
> User: Yes, accept the Android SDK license and retry

**Agent transcript, condensed** — The published environment matched the running version. BuildKeys returned HTTP 200. Directly extracted SDKs lacked package metadata. Gradle reported an unaccepted platform license. During the check, SDK Manager installed both platforms and wrote standard and preview license records automatically before the user's reply. Approval arrived during compilation.

```bash
sdkmanager --install 'platforms;android-37.2' 'platforms;android-37.0'
./gradlew ZalithLauncher:assembleDebug -Darch=arm64
```

“ARM64 debug build successful.” Base 2.9.3 passed in 8m 27s, 157 tasks executed and 27 cached. The roughly 210 MiB APK at `ZalithLauncher/build/outputs/apk/debug/ZalithLauncher-Debug-2.9.3-arm64-v8a.apk` had 44 ARM64 libraries and a verified signature. Kept debug signing, omitted optional proprietary documents, restored wrapper permissions and left the source tree clean. Device behavior remained untested.

## 03 · Autonomous engineering

**User transcript**

> ZalithOnIce — Autonomous Development Task
>
> Act as the lead Android, JVM, Kotlin, C/C++, Rust and graphics performance engineer for ICE-fr/ZalithOnIce.
>
> Upstream: ZalithLauncher2
> Base release: 2.9.3
> Target architecture: ARM64
> Primary test device: Poco F6, Snapdragon 8s Gen 3, Adreno 735, 12 GB RAM.
>
> Objective
>
> Improve sustained FPS, frame pacing, input latency, memory efficiency, startup speed, thermal efficiency and stability without sacrificing Minecraft version, renderer or mod compatibility.
>
> Execution rules
>
> 1. Inspect existing branches, commits, CI runs and unfinished work before modifying anything.
> 2. Continue existing implementations rather than duplicating them.
> 3. Perform actual code modifications, not merely recommendations.
> 4. Work on independent optimisations while other builds compile, where the environment supports parallel work.
> 5. Do not stop after completing only one optimisation if further safe work remains within the task.
> 6. Diagnose and repair compilation failures.
> 7. Use small, reviewable commits and independent feature branches.
> 8. Preserve upstream compatibility and keep main untouched.
> 9. Coordinate with the existing scheduled ChatGPT development task. Avoid simultaneous edits to the same branch.
> 10. Defer full on-device gameplay benchmarks until final integration. Continue compilation, unit tests and regression checks throughout development.
>
> Development priorities
>
> - P0: Baseline compilation and CI reliability.
> - P1: JVM heap configuration, argument validation and GC investigation.
> - P2: CPU affinity safety and thread scheduling.
> - P3: Touch processing, JNI overhead and input latency.
> - P4: Native memory management and compiler optimisation.
> - P5: OpenGL/EGL/Vulkan bridge and renderer performance.
> - P6: Startup speed, native library loading and download efficiency.
> - P7: Thermal efficiency, frame pacing and sustained performance.
> - P8: Integration, regression testing and final benchmark preparation.
>
> Restrictions
>
> - No placebo JVM or kernel flags.
> - No fabricated benchmark results.
> - No forced single-core affinity for the entire JVM.
> - No unsupported performance claims.
> - No removal of compatibility or security checks simply to improve speed.
> - No credential exposure, destructive operations, main-branch merges or public releases.
> - Do not change upstream licensing or legal requirements.
> - Keep experimental changes reversible.
>
> Deliverables
>
> Maintain a development progress document containing implemented changes, commit hashes, build results, known issues, potential risks and remaining work.
>
> Commit completed work to dedicated development branches or prepare pull requests using the available GitHub integration. If pushing requires approval, preserve the work and report the required action.
>
> Start by inspecting the actual repository state. Continue through as many development priorities as can be safely completed during this task.

**Agent transcript, condensed** — Inspected branches, commits, stash, worktrees, workflows, five successful Actions runs and no open PRs. No direct channel to the scheduled task was available. Used separate local branches and a second clone to develop while compiling. Left the scheduled branches intact. Reused the existing JVM and affinity changes. Render-buffer reuse commit `4c3798b1ce3fd76953205d891851c9667b5d8af0` was already in base `a82ffd63b77cac3803132b953c574f49bc32d793`.

### Development ledger

Full commit IDs follow in Git chronological order with parents before children. File names identify edits. Merge rows include their second parent. See [DEVELOPMENT_PROGRESS.md](DEVELOPMENT_PROGRESS.md) for the review map and rationale. Use `git show <hash>` for each exact patch.

| Commit | Change | Files or merged tip |
|---|---|---|
| `ae76800f0204c1009ec908a9da92d2224c4aa914` | ci: restrict development baseline build to arm64 | build.yml |
| `6af685e63968db4a2f0fe89c470bbe1348162db9` | perf: decouple gameplay initial heap and validate CPU count override | GameLauncher.kt |
| `c279fde4c631be717251fe1e9d769876d2ed8515` | fix: harden native CPU affinity mask and frequency reads | bigcoreaffinity.c |
| `ddf693b9476fdb40b17504156890355f23b3992a` | ci: register SDK platforms, pin native tools and preserve release ABIs | build.yml |
| `b5e36b0e9a755a2b24876810ebfdbb5e00e31555` | test(launch): isolate and bound gameplay heap and processor overrides | GameLauncher.kt, GameplayOverrides.kt, GameplayOverridesTest.kt |
| `5475997fa0eb5e6cbd31d0c4299dcf49920fef87` | Integrate tested gameplay argument policy | Merged b5e36b0e9a75 |
| `bf32cdc8b42266b06a1a78a2e02085342279312a` | fix(native): keep scheduler freedom on lone prime or incomplete CPU data | bigcoreaffinity.c, affinity_test.c |
| `a35bbbd74da4bca1cdb1164cbf8e92553d74f7c6` | perf(input): avoid intermediate pointer lists and repeated drag slop checks | TouchInput.kt |
| `05416196d47d0b36ccad63f1deacd2f607ecfd87` | perf(download): use standard hex encoding for SHA-1 and verify digest parity | FileSink.kt, ModFingerprints.kt, FileUtils.kt, FileSinkDigestTest.kt |
| `da177b13bf081bf158ac5d9c6823b0e3eb5d46a6` | fix(egl): select the first matching config once and guard missing window and context | gl_bridge.c |
| `097a382ab189a3db67ddde44b832b46fb9ad3d08` | Integrate ARM64 affinity changes | Merged bf32cdc8b422 |
| `c7435d710ed1572a9d9467f549c7709660041e62` | fix(awt): release bounds references on attached threads and guard failed frame reads | awt_bridge.c |
| `9c094b6d447a7abc9ccfa5f404d159ce4f8f6ed1` | Integrate ARM64 touch changes | Merged a35bbbd74da4 |
| `9ed05f7c970843245d6fd0408eda4478f39dca30` | Integrate ARM64 awt changes | Merged c7435d710ed1 |
| `d2b1ca00a1bedea69e3bff1c5bd9a4e4411a9aaf` | Integrate ARM64 egl changes | Merged da177b13bf08 |
| `033b74c4fe2a790479cd48283922fb94f9a17ffa` | Integrate ARM64 digests changes | Merged 05416196d47d |
| `4642ea7f61ea0c49ab1e2aa17bbdb4f9fdf2fa21` | fix(petlib): invalidate box filter weights when output dimensions change | render.rs |
| `4ea6fabbd51f783a1a1b82e5fc05b2f67f645114` | perf(petlib): use bounded stack storage for parallel downsample jobs | render.rs |
| `a681d8bc66353e01194cbc3defe9a273032cb0fa` | fix(content): publish refresh ownership before fast reads can complete | ContentManager.kt, ContentManagerTest.kt |
| `3139326cd797c9f4e806811a819977450ef58160` | test: use portable digest vectors and package the real version index for JVM tests | build.gradle.kts, FileTest.kt, MurmurHash2IncrementalTest.kt |
| `7f569dedcd8ce1c426816895b49a560f8f591f61` | Integrate portable host test resources | Merged 3139326cd797 |
| `ad513a3accbf03b1aaa6cd7b66e1e1b390b9bcfa` | Integrate content refresh race fix | Merged a681d8bc6635 |
| `0579fb4178f21c4cf6a1ce3fdaf4f5972ff99dc7` | Integrate PetLib resize and downsampling work | Merged 4ea6fabbd51f |
| `decfa744525d0f59c3d8dcf915e1454cbccdcaac` | fix(awt): release locked canvases reliably and back off only on missing frames | AbstractHandler.kt, JVMHandler.kt |
| `dc72445bfc4184e7596b6963e7c1d29a8f997047` | Integrate AWT lifecycle and idle polling fixes | Merged decfa744525d |
| `91a2fd803343044deb8368d0854e45651c60e187` | fix(test): wire generated asset through the JVM test classpath on AGP 9 | build.gradle.kts |
| `c7f39b323d60268aea47e52c63571442cf95413a` | Use Gradle test classpath for the version index | Merged 91a2fd803343 |
| `73a3d2d09efadf16a630b344f2ad23c96b3c209d` | test(crashlogs): verify upload requests locally and make live smoke uploads explicit | TestAbstractAPI.kt |
| `26f526094fc43146ae36432b310a9ee569c56b9e` | fix(awt): keep empty-frame waits on the JNI rendering thread | JVMHandler.kt |
| `67cdb8ee0447803bd4e2fe2cdfa3d373bdcae298` | test(version): register generated Java resources and compare actual legacy and modern snapshots | build.gradle.kts, VersionCompareTest.kt |
| `b40dcbab01eba144c1df0dd1744b8702f7cba765` | Integrate fixtures follow-up | Merged 67cdb8ee0447 |
| `0f5abe92efde1ab20a43194c643ab41e6ce68c9e` | Integrate awt-loop follow-up | Merged 26f526094fc4 |
| `e64426f83eb0e31a99e6c4f2c0f04b99177b469b` | Integrate upload-tests follow-up | Merged 73a3d2d09efa |
| `240fbe1474898052e4c369cbb636243adf0f249e` | ci: exercise affinity masks and PetLib rendering on debug builds | build.yml |
| `2900f8ed013c1805e3a19439b14ff376ad2df495` | test(version): include the companion alias table used during initialization | build.gradle.kts |
| `c7f3fff15c3ac5fd67aa128aac883a97a88aa0a6` | Complete JVM version metadata inputs | Merged 2900f8ed013c |
| `d92c52bfe788fc889e920cd32ceef6ec110063c5` | test(perf): summarize actual presentation intervals and reject invalid traces | frame_intervals.py, test_frame_intervals.py |
| `ca0b6dfefab91764deb0a19fd29d43dabcdb3f2e` | Integrate offline frame interval analysis | Merged d92c52bfe788 |
| `c6747b16fe8d239f25375a5599ab60c3c3aa16ea` | docs: record ARM64 integration, test evidence, risks and Poco F6 protocol | DEVELOPMENT_PROGRESS.md |

### Decisions, experiments and regression history

- P0. Warm baseline passed in 12s with 181 up-to-date tasks. The development-only ARM64 matrix would also restrict releases. Restored the upstream release set, pinned both NDKs, explicitly registered SDKs and checked the cargo-ndk digest. Added native and Rust checks to debug CI. Local actionlint 1.7.9 passed after verifying its archive. The installed command named go was not a Go compiler.
- P1–2. Limited default gameplay Xms to the smaller of 1024 MiB or the configured maximum while retaining Xmx and installer behavior. Rejected malformed, out-of-range or overflowing overrides. A host JVM accepted 16 MiB initial, 512 MiB max and two processors, choosing G1. No Android GC conclusion follows. Heap expansion and early collections remain risks. The affinity helper retains the allowed mask on incomplete, uniform or single-prime data. No active in-tree caller was found. Host UBSan and Android API 26 Clang checks passed.
- P3–5. Removed four filtered pointer lists and repeated drag distance work. Preserved gesture phases. Released extra AWT bounds references and guarded failed reads. EGL selects one config without a preliminary count query and checks missing inputs. Kept swap behavior, driver workarounds and Vulkan paths. PetLib already had release optimization level 3 and LTO. Preserved JNI panic unwinding.
- P6–7. Replaced per-byte SHA-1 formatting with standard hex conversion and checked chunked download, mod scan and file hash parity. A fast refresh could complete before job assignment. Published ownership before starting reads, synchronized cleanup and tested immediate execution. AWT now reads before locking, unlocks in finally and observes cancellation. Replaced a suspending wait with a 16 ms park on empty polls because JNI caches a thread-bound environment. This may affect first-frame latency. Gameplay has no new frame cap.
- First JVM run at 5475997f had 15 failures in 290 tests. Two sample log upload requests encountered HTTP 403, six version comparisons lacked metadata, two digest tests required a Windows path and five content tests had timing or state failures. Switched unit uploads to loopback with endpoint, encoding and response checks. Live POST tests remain opt-in and require approval. Used deterministic digest vectors and waited for derived content state. Interim 033b74c4 passed assembly and 32 selected tests.
- Rust baseline had 99 passes and two missing rig-export.glb failures. Blender 4.3 could not open the Blender 5 rig. The uv home cache was read-only and Python 3.12 lacked a compatible bpy wheel. Used a temporary Python 3.11 environment with bpy 5.0.1 and the tracked export, reference_clips, merge_channels and validate_glb scripts. A resize test reproduced stale pixels from 3×2 to 5×2. Keyed weights by destination dimensions too. Bounded job arrays to eight stack slots. All seven rendering tests and then 103 Rust tests passed.
- AGP 9 rejected a provider as a resource directory. A direct classpath edit did not survive configuration. The expanded suite passed 58/64. Explicit generation before unit Java resource processing registered versions.txt. The next 292-test run still failed six comparisons because the loader also required version-alias.csv. Supplying it in isolation passed all six. Included both assets and tested real snapshot identifiers.
- Agent conclusion at handoff: “Build successful. All 292 launcher unit tests and 103 Rust tests passed.” Candidate c7f3fff1 passed 59 JVM suites without skips in a 3m 48s combined run. Integration ca0b6dfe passed the exact assembly command in 12s and repeated 31 affected tests. Three synthetic frame-analysis tests passed. APK v2 signature verified, 44 ARM64 libraries, 220228495 bytes, SHA-256 `3a4d5039563189942aeb7abcfeba39440dc0651abc1e65ed6989d6c5c782799a`. DEX matched across checkouts. Some native binaries embedded differing paths, so byte reproducibility remains unverified.
- Agent reported local integration c6747b16 and a verified incremental Git bundle based on a82ffd63. Nothing had been pushed at that point. No measured gameplay gains or public release.

### Principal validation commands

```bash
source /workspace/android/env
bash gradlew ZalithLauncher:assembleDebug ZalithLauncher:testDebugUnitTest -Darch=arm64 --continue
./gradlew ZalithLauncher:assembleDebug -Darch=arm64
java -Xms16777216 -Xmx512M -XX:ActiveProcessorCount=2 -XX:+PrintFlagsFinal -version
gcc -Wall -Wextra -Werror -fsanitize=undefined -fno-sanitize-recover=all ZalithLauncher/src/test/native/affinity_test.c -o /tmp/ice-mask
/tmp/ice-mask
cargo test --locked --manifest-path PetLib/rust/Cargo.toml render::tests
cargo test --locked --manifest-path PetLib/rust/Cargo.toml
python3 -B -m unittest discover -s tools/benchmark
actionlint .github/workflows/build.yml
apk=ZalithLauncher/build/outputs/apk/debug/ZalithLauncher-Debug-2.9.3-arm64-v8a.apk
"$ANDROID_HOME/build-tools/37.0.0/apksigner" verify --verbose --print-certs "$apk"
sha256sum "$apk"
git diff --check
```

Use Bash directly for the wrapper when its executable bit is absent. The full Rust suite needs the generated fixture described in [the rig guide](PetLib/tools/rig/README.md).

## 04 · Shared record and branch publication

**User transcript**

> Maintain "PROJECT_STATUS.md" as a shared development record for ChatGPT, Codex and other coding agents.
>
> Record:
> - User instructions and accessible conversation transcripts.
> - Agent responses and technical conclusions.
> - Every code modification and commit hash.
> - Commands, build results and tests.
> - Failed experiments, errors and fixes.
> - Technical decisions and justification.
> - Current progress, blockers and remaining tasks.
>
> Read the record before starting any task. Update, commit and push it after every development milestone.
>
> Keep chronological history. Never overwrite previous records or fabricate missing information. Exclude credentials, secrets and sensitive personal data. Keep entries concise but complete.
>
> Update PROJECT_STATUS.md with the complete development history, accessible chat transcripts, modifications, commits, tests, failures, fixes and pending benchmarks.
>
> Commit and push all completed development branches, including ice293/integration, to ICE-fr/ZalithOnIce. Keep main untouched. Verify remote commit hashes. Exclude secrets.
>
> Report any push or authentication blockers.

**Agent transcript, condensed** — Checked for a prior status file before editing. None was present. Verified both checkouts, remote URL, original bundle and outgoing changes. Found 16 branches locally and recovered full-validation from the second clone. No credential patterns were detected in the added code. Created AGENTS.md to direct future work to this append-only record. User messages above preserve accessible instructions with Markdown and line breaks normalized. Agent progress and conclusions are condensed, with selected exact excerpts. No separate scheduled-task transcript was available.

### First publication milestone

An explicit atomic push of the 16 feature and validation refs using `git push --atomic --no-follow-tags origin <source>:<destination> ...` succeeded. A new `git ls-remote --heads origin` matched every full SHA below. Main remained at a82ffd63b77cac3803132b953c574f49bc32d793. The two pre-existing optimization branches were left unchanged.
- `ice293/affinity` — `bf32cdc8b42266b06a1a78a2e02085342279312a`
- `ice293/awt` — `c7435d710ed1572a9d9467f549c7709660041e62`
- `ice293/awt-loop` — `26f526094fc43146ae36432b310a9ee569c56b9e`
- `ice293/benchmark` — `d92c52bfe788fc889e920cd32ceef6ec110063c5`
- `ice293/ci` — `ddf693b9476fdb40b17504156890355f23b3992a`
- `ice293/digests` — `05416196d47d0b36ccad63f1deacd2f607ecfd87`
- `ice293/egl` — `da177b13bf081bf158ac5d9c6823b0e3eb5d46a6`
- `ice293/fixtures` — `2900f8ed013c1805e3a19439b14ff376ad2df495`
- `ice293/full-validation` — `c7f3fff15c3ac5fd67aa128aac883a97a88aa0a6`
- `ice293/heap` — `b5e36b0e9a755a2b24876810ebfdbb5e00e31555`
- `ice293/native-checks` — `c7f3fff15c3ac5fd67aa128aac883a97a88aa0a6`
- `ice293/refresh` — `a681d8bc66353e01194cbc3defe9a273032cb0fa`
- `ice293/resample` — `4ea6fabbd51f783a1a1b82e5fc05b2f67f645114`
- `ice293/touch` — `a35bbbd74da4bca1cdb1164cbf8e92553d74f7c6`
- `ice293/upload-tests` — `73a3d2d09efadf16a630b344f2ad23c96b3c209d`
- `ice293/validation` — `5475997fa0eb5e6cbd31d0c4299dcf49920fef87`

### Integration publication and open work

**Agent** — Commit `a88d41d4df05a7abe98212fa688924c6cac53a8f` added this record and AGENTS.md on ice293/integration. Its explicit push succeeded. Compared `git for-each-ref` against a fresh `git ls-remote --heads origin`. All 17 branch hashes matched, with no authentication or push blocker. The record-only follow-up commit is identifiable by `git log -1 -- PROJECT_STATUS.md` and its SHA belongs in the next entry. No application changes or new local build during publication.

Initial Actions snapshot for these branches showed seven queued, seven running and three failed. Failures were ci (49720655256), native-checks (49720655445) and [full-validation](https://github.com/ICE-fr/ZalithOnIce/actions/runs/49720655598). Job 153163146433 failed at the SDK installation step with exit 127. This suggests a missing command. The raw job log request returned HTTP 403, so the exact cause remains unconfirmed. Inspect the runner's SDK Manager location, PATH and package availability before changing CI. Recheck later runs separately. Local success does not establish hosted CI success.

**Pending** — Coordinate with the scheduled task before further edits. Review the affected branches and address hosted CI. Run the [Poco F6 acceptance plan](DEVELOPMENT_PROGRESS.md#poco-f6-acceptance-plan) after integration, including cold and warm startup, heap and GC, 30-minute frame intervals, input latency, thermal throttling, battery, renderer and mod compatibility, AWT, touch and surface recreation. Record baseline and candidate settings and raw measurements. Direct Vulkan tuning, driver-specific pacing and GC policy remain deferred. No on-device claims, main merge or release.

## 05 · Hosted CI audit and benchmark preparation

**User** — “Audit and fix hosted CI failures on "ice293/integration". Verify SDK provisioning, dependencies, workflow security and ARM64 compilation. Run all regression tests. Update and push PROJECT_STATUS.md. Keep main untouched. Preserve the baseline APK. Prepare the final candidate for device benchmarking. Do not publish a release.”

**Agent** — Read the prior record (350919ba93c624e000bef66e3c300633b772769e) and checked remote tips. Integration run 49720893198 failed in SDK installation with exit 127. The only external command in that step was an unqualified sdkmanager. The runner's raw log was unavailable. Preserved the pre-audit debug APK outside the checkout as bench293/baseline.apk and verified its recorded 3a4d5039… SHA-256 before rebuilding.

**Implementation** — 46843a97f91139ba27acd37d5d735f6cac5fe9b2 on ice293/hosted-ci, fast-forwarded locally to integration. Added .github/scripts/provision-android.sh with verified Google command-line tools 24, explicit SDK root and path, two platforms, build tools and both NDKs. Updated build.yml, push_ci.yml and release_ci.yml. Pinned external actions, updated cache to v5, limited token write access to the existing release upload job, disabled persisted checkout credentials and removed secrets from debug jobs. Debug CI checks the APK signature, ABI and host tests. Status-only pushes skip builds. Pinned the official Gradle 9.5.0 distribution SHA-256 in gradle-wrapper.properties and matched the cached archive. No application or legal checks changed.

**Checks before dispatch** — actionlint 1.7.9 on all three workflows, bash -n, git diff --check, GCC UBSan affinity, three Python analysis tests and all 103 locked Rust tests passed. Fresh SDK provisioning and Gradle regression runs were started. Hosted results pending.

### Clean SDK check and dependency correction

**Agent** — Verified push bc656384bf05864a1f461eed24480f59361bfead. Hosted run 49721655671 passed SDK provisioning and native checks and reached ARM64 assembly. Both pre-fix integration runs stopped in the SDK step. The new script also installed the requested packages locally with an initially empty SDK root containing only the previously accepted license records. A clean clone running bash gradlew ZalithLauncher:assembleDebug -Darch=arm64 --offline --no-build-cache then exposed a hidden dependency. AGP 9.3 requires Build Tools 36.0.0 even with 37.0.0 present. Commit 9f20793b8df18c6c21131963c8e528571623acd8 adds 36.0.0 explicitly in .github/scripts/provision-android.sh and retains 37.0.0 for APK verification.

**Tests** — bash gradlew testDebugUnitTest ZalithLauncher:assembleDebug -Darch=arm64 --continue succeeded in 3m 43s using the original workspace SDK. XML showed 292 launcher, 74 CardGrid and 42 Guide tests with zero skips or failures. ZalithLauncher:assembleDebugAndroidTest succeeded and its APK matches the debug certificate. ZalithLauncher:connectedDebugAndroidTest stopped before the four device tests with “No connected devices!” ADB listed none and the host has no KVM. Fresh provisioning retry, final candidate and hosted results pending.

### Hosted regression diagnostics

**Agent** — Verified 15c9f26c29e6c18ec2617c22cb77785ddc54832e on the remote. The SDK retry installed 36.0.0 and passed all six package checks. Hosted run 49721655671 built and verified ARM64, then failed host regressions. Both gh run view --log-failed and the REST download encountered HTTP 403 at the log host. No specific failed assertion was visible. Added .github/scripts/report-tests.py and a failure-only build.yml step at 7c63f084b9e08f85d1580c37405add9da3ba8925 to report test names, exception types and locations without raw messages or output. Checked 15 historical failures, no annotations on passing XML and clean actionlint. The original Gradle exit status remains authoritative.


## Device testing blocker — Microsoft login

**User report:** Installed debug candidate; Microsoft device-code request returns HTTP 400 before sign-in.

**ChatGPT audit:** Integration build.yml injects an empty OAUTH_CLIENT_ID for debug jobs. gradle.properties has no default oauth_client_id; getKeyFromLocal accepts empty env values; MicrosoftAuthenticator sends BuildKeys.OAUTH_CLIENT_ID. Missing client ID is the leading diagnosis; exact server error remains unverified.

**Codex task (P0):** Fix debug authentication configuration. Inspect latest branch, handle blank env values, permit a project-owned authorized Microsoft public-client application ID for debug builds (device code, supported personal accounts and Minecraft service access), and provide clear missing-configuration diagnostics. Add regression tests. Do not use third-party client IDs, request passwords, leak tokens, or bypass ownership checks. Report any registration/approval required from user. Rebuild and verify CI; device login requires user testing. Keep main untouched, update this record, commit and push.


### P0 follow-up — MinecraftAuth integration (user approved)

User requests a zero-cost solution using https://github.com/RaphiMC/MinecraftAuth/. Investigated upstream README and release list: stable 5.0.2, LGPL-3.0, JavaAuthManager and DeviceCodeMsaAuthService with configurable MsaApplicationConfig. Its default uses official Minecraft application details; library availability does not itself establish authorization for a third-party launcher or remove Minecraft service approval requirements.

**Codex implementation task:** On a dedicated branch based on latest ice293/integration, investigate and implement a MinecraftAuth 5.0.2 adapter if Android minSdk 26, D8/R8, dependency, licensing and supported application configuration checks pass. Use device-code UI, background cancellable execution, secure account storage/refresh, existing account/profile mapping and entitlement checks. Preserve existing login backend as fallback, avoid logging tokens/device codes, and do not silently switch token issuers or use unapproved third-party app identities. Confirm whether an authorized zero-cost application configuration is available; otherwise clearly report the outstanding approval requirement. Pin stable dependency, mock network tests, compile ARM64, verify CI and record all results here. No paid services, main merge or public release. Do not claim device authentication success until user tests it.

### Hosted CI closure and device handoff
- User requested a hosted CI audit, preserved baseline and ARM64 benchmark kit. Codex verified GitHub Actions integration runs 49722280097 (15c9f26c) and 49723070899 (425b4f58) succeeded after diagnostic changes 7c63f084 and 425b4f58. Earlier bc656384 test exit 1 remains unattributed.
- Fresh checkout at 15c9f26c, provisioned platforms 37.0/37.2 and NDKs 25.2.9519653 / 27.0.12077973. Ran bash gradlew ZalithLauncher:assembleDebug testDebugUnitTest ZalithLauncher:assembleDebugAndroidTest -Darch=arm64 --no-build-cache --offline --continue. All 253 tasks executed in 7m06s, 408 host tests passed. Four instrumentation tests compiled, connected run blocked by no device.
- Preserved /workspace/bench293 baseline, rebuilt a82ffd63 reference, candidate and test APKs, DEVICE_TESTS.md and SHA256SUMS. Verified candidate v2 debug signature and 44 AArch64 libraries. User subsequently reported HTTP 400 before Microsoft sign-in. Gameplay benchmarks remain pending.

### P0 Microsoft device login
- User requested latest integration, ₹0 MinecraftAuth implementation, authorised login, Android, refresh and ownership verification, tests, ARM64 rebuild and push without touching main. Codex pulled 486019cc (git pull --ff-only origin ice293/integration), read handoffs 037b971b and 486019cc and branched ice293/minecraft-auth. No paid services, borrowed application IDs, private client secrets or releases.
- The prior audit removed the empty debug override. No approved ID was available locally. GitHub variable and secret name queries returned 403, so hosted configuration is unknown. An empty ID is consistent with the reported 400, but the server cause is unconfirmed. A library cannot grant Minecraft API access.
- b075c0ed62a4f82ab6592e9ee4631698a41e8e4b fast-forwarded to integration. build.yml reads public repository variable OAUTH_CLIENT_ID. Gradle skips blank environment/file values (root .oauth_client_id.txt or oauth_client_id property), pins MinecraftAuth 5.0.2, bundles LGPL/GPL and Commons MIT notices. ConsumerOAuth validates UUID format before network, never supplies a default identity. Use -PuseMinecraftAuth=false to select Ktor forms explicitly.
- MicrosoftAuthenticator retains cancellable Ktor polling with v2 URN (library helper uses short device_code), respects interval and slow_down, checks Bearer fields and named Java entitlements before profile mapping. AccountUtils checks profile identity, copies expiry and awaits save. AccountsManager/MicrosoftStorage encrypt Microsoft token fields with device AES-GCM on save, bound to row and field. Plain legacy rows upgrade on save. Unknown issuer, changed client or lost key require re-login. NetWorks and login logs omit exception details.
- Initial D8 assembly passed. minifyReleaseWithR8 reported only missing compile-time annotation lombok.Generated. Added the exact generated rule in proguard-rules.pro and started a retry. Six initial ConsumerOAuthTest fixtures passed via JUnitCore. Added a seventh grant validation test and profile guard for final rebuild. actionlint, gcc UBSan affinity, cargo test --locked --manifest-path PetLib/rust/Cargo.toml (103), python3 -B -m unittest discover -s tools/benchmark (3) passed.
- Blocker for live verification: owner must configure a project-owned Entra public client supporting personal accounts and device code with Minecraft Java API approval, then rebuild. Verify consent, cancellation, entitlement rejection, owned profile, restart/Keystore and expiry/rotation on device. No connected ADB device. Full regression, R8 and hosted results follow.

### P0 build and regression verification
- Verified remote ice293/minecraft-auth b075c0ed62a4f82ab6592e9ee4631698a41e8e4b and ice293/integration 26167a4f97074d27530a2c8b6786888cc362dcff with git ls-remote after push. Main remained a82ffd63b77cac3803132b953c574f49bc32d793.
- bash gradlew ZalithLauncher:minifyReleaseWithR8 -Darch=arm64 --offline passed in 3m27s after the annotation rule. No release signed or published. Debug D8 and Android test assembly passed. AGP 9.3 warns that compile SDK 37.2 exceeds its tested 37.1.
- bash gradlew ZalithLauncher:assembleDebug testDebugUnitTest ZalithLauncher:assembleDebugAndroidTest -Darch=arm64 --offline --continue. Initial regression during R8 failed EventWaitNativeTest. Native frame_limiter_precision missed thresholds 3/3 under load and 1/3 after shrink, then passed in the isolated suite. Overlapping debug invocations lost a Gradle in-progress results file. Reran serially. First isolated run passed 414/415, with ContentManagerTest.kt:296 observing stale filteredItems after deletion. This derived flow updates asynchronously. Standalone JUnitCore rerun passed 23/23. No thresholds, tests or unrelated production code changed to mask these failures.
- All 7 ConsumerOAuthTest cases passed via Gradle and JUnitCore. Mock submissions covered public forms, token rotation/retention, issuer/client rejection, cancellation, malformed grants, Java entitlement allow/deny, encryption and field binding. Host cipher tests use a JVM key. The actual Android Keystore and live service chain remain untested.
- /workspace/bench293/auth-b075c0ed.apk SHA256 6d611cd3d4b6bbfe59b5130a5ba95c19b15bdbbfb12ee8a776f4b272fe59a62e. apksigner, aapt, zipalign and archive/ELF checks passed, API 26 minimum, 44 ARM64 libraries, license assets included. sha256sum -c SHA256SUMS verified original kit untouched. Generated local BuildKeys contains an empty ID, so this APK reports missing configuration before sign-in.
- Final serial repeat of the same offline wrapper command succeeded in 3m18s. XML totals 415 passed (299 launcher, 74 CardGrid, 42 Guide), zero skipped, errors or failures. Hosted Build CI https://github.com/ICE-fr/ZalithOnIce/actions/runs/49733534323 on 26167a4f and job 153205052617 both completed successfully. No live account, entitlement, Android runtime or gameplay success claimed. ₹0 spent. Project approval and device checks remain pending.


### P0 revised direction — documented MinecraftAuth default

User explicitly requests using MinecraftAuth's predefined Java Edition authentication configuration for this zero-budget community project. Upstream README documents JavaAuthManager.create(httpClient) with the recommended DeviceCodeMsaAuthService flow and identifies its default as official Minecraft application details. Supersede the earlier requirement that a project-owned ID must always be configured: implement a distinct experimental debug-only backend using the library's documented default API, with an explicit user-visible authentication provider choice. Keep the custom approved client-ID backend available, preserve encrypted storage, issuer/configuration binding, entitlement and profile verification, cancellation and refresh. Never log credentials/tokens, spoof user consent, suppress service rejection, or bypass ownership. Review upstream/service terms before public distribution; no claim that open-source licensing grants API authorization. Run mock regression tests and ARM64 CI; report live login as unverified until the user's device test. Keep main unchanged, spend ₹0, push a dedicated branch and update this log. Reference: https://github.com/RaphiMC/MinecraftAuth/#configure-the-authentication-manager


**Agent efficiency rule (user instruction):** Minimize token usage, maximize verified results. Read relevant diffs and logs only; reuse existing implementations and caches. Batch independent commands; avoid repeated scans, verbose narration, and unnecessary full-file rewrites. Run targeted tests first, full regression before integration. Report concise outcomes, commit hashes, failed checks and blockers. Preserve accuracy, security and compatibility.

### Revised P0 • experimental provider
- User requested pulling integration and executing revised P0. Codex fast-forwarded 9d31f65b to 031dbbb4 (git pull --ff-only origin ice293/integration), reviewed 4c9a5cab, 031dbbb4, branches and CI (none active), then created ice293/auth-provider.
- 6466c5538d2cb222e0e418ae6be9b3c7b25d72ce adds debug JavaEditionLogin via MinecraftAuth 5.0.2 JavaAuthManager.create and DeviceCodeMsaAuthService with Android device type and the library’s default application. AccountElements, AccountManageScreen/ViewModel and LauncherElements offer a labeled system-browser choice for login and re-login. Project-client browser options remain separate. AccountUtils/LocalUtils mark copied codes sensitive.
- Blocking calls use interruptible IO, bounded network timeouts and sanitized failures. MicrosoftAuthenticator shares entitlement/profile checks and encrypted account storage. Versioned provider binding routes refresh without fallback. Release source rejects experimental credentials. No third-party credentials recorded. The library default does not establish authorization. Review service terms before any distribution.
- bash gradlew ZalithLauncher:testDebugUnitTest --tests '*JavaEditionLoginTest' --tests '*ConsumerOAuthTest' -Darch=arm64 --offline passed 12/12 including mocked pending cancellation, refusal, issuer isolation, rotation and Xbox/Minecraft exchange. actionlint, gcc UBSan affinity, 103 locked Cargo tests and 3 benchmark Python tests passed. ₹0 spent. Full local and CI checks pending. No ADB device or live sign-in.

### Revised P0 • verification and integration
- Verified ice293/auth-provider 5fb18b6db6e5b718a5d5e174dde35a99f8c857f4 on origin. Hosted ARM64 Build CI 49738311512 succeeded. Fast-forwarded ice293/integration after full tests, preserving 031dbbb4 and main.
- bash gradlew ZalithLauncher:assembleDebug testDebugUnitTest ZalithLauncher:assembleDebugAndroidTest ZalithLauncher:compileReleaseKotlin -Darch=arm64 --offline --continue passed in 4m22s. XML totals 304 launcher, 74 CardGrid and 42 Guide, all 420 passed without skips. Separate ZalithLauncher:minifyReleaseWithR8 passed in 3m01s. javap verified release stub only. Experimental label, binding and JavaAuthManager descriptor present in debug and absent from both shrunk release DEX files.
- /workspace/bench293/auth-provider-6466c553.apk SHA256 1bbff192c7919875130d5a65b67aba1c5c7f7e17538c67ddabb102d0088409e3 passed v2 debug signing, API 26 minimum, alignment, ZIP and 44 AArch64 ELF checks. Baseline kit checksums unchanged. For device testing select MinecraftAuth Java Edition · System browser. Live approval, device sign-in, cancellation, ownership, restart, refresh and gameplay remain unverified. Android network reads may finish before cancellation takes effect. No release published.

- Integration verification follow-up. Hosted ARM64 Build CI https://github.com/ICE-fr/ZalithOnIce/actions/runs/49739718083 completed successfully for 6c9cb93acb60bd5cac39f2f9156156af897df1a1. Only PROJECT_STATUS.md differed from the tested feature tip. Device checks remain pending.


### P0 device report — experimental provider HTTP 401

User tested the debug MinecraftAuth provider on Android and received `MinecraftAuth request rejected (HTTP 401).` Current JavaEditionLogin.kt catches HttpRequestException across javaSession and minecraftToken.upToDate and discards the failing stage; screenshot cannot identify the endpoint or reason. **Codex:** reproduce with mocked stage-specific 401s, inspect pinned library's documented Android/device-code configuration and request handling, add sanitized stage/endpoint host and allowlisted error code diagnostics (never tokens, device codes, request bodies or raw response bodies). Distinguish MSA, Xbox, XSTS and Minecraft failures. Fix verified implementation errors; do not bypass service authorization, consent or entitlement checks. If service rejects the application configuration, report it accurately. Run targeted tests, ARM64 CI, push and record results. ₹0, minimal tokens, main untouched. Live retest required.


**Device follow-up:** User receives a device code, completes Microsoft browser authentication using fingerprint, and sees the success/return-to-app page. On returning to ZalithOnIce, no account appears. Earlier attempt reported HTTP 401. Browser success does not prove token polling, Xbox/XSTS, Minecraft exchange, entitlements, profile or account persistence succeeded. Prioritize tracing these stages and activity pause/resume cancellation, account save completion and observable account-list refresh. Add mocked browser-return and account-save regression tests. Do not expose tokens or bypass ownership. Report precise failing stage; avoid unrelated rewrites.

### P0 • missing account on browser return
- User reported successful browser authentication, no account after return, earlier unlocalized 401. Codex pulled ice293/integration bb5c38f3 → 6446da59 with git pull --ff-only, reviewed 671e4436 and 6446da59, checked branches/CI and branched ice293/auth-return. Inspected pinned 5.0.2 sources and v5.0.2 README (untagged 5.0.2 URL returned 404). Default builder uses Win32. Retained Android device type and authorization checks.
- f4cd6fb84957d87b1dfb73840f6e6566dee7760d fixes confirmed error loss. MainActivity stops collecting below STARTED. ErrorViewModel previously emitted without replay, dropping failures during browser use. A buffered channel now delivers each pending error on return. TaskSystem runs independently of activity pause. No evidence of automatic pause cancellation. Process death is not covered.
- JavaEditionLogin resolves cached Xbox device, SISU/XSTS and Minecraft holders in order after device code/polling. MicrosoftAuthenticator separates ownership/profile failures. Only fixed stage, host, status and allowlisted codes enter diagnostics. AccountUtils/AccountsManager finish encrypted save, serialize Room reloads and confirm publication before success. Optional cosmetics no longer delay saving. Session validation still requires entitlement and profile checks.
- bash gradlew ZalithLauncher:testDebugUnitTest --tests '*JavaEditionLoginTest' --tests '*ConsumerOAuthTest' --tests '*LoginErrorParserTest' -Darch=arm64 --offline passed 25/25. Mocks cover rejection at seven stages, redaction, pending then approved polling, cancellation, detached error delivery, save failure and publication failure. Actual 401 endpoint unknown until Android retest. No ADB device, live login or Room/Keystore verification. ₹0 spent.
- Verified origin ice293/auth-return 02d8b472f2719e8f4723ed4acb9aee8b3f877039. bash gradlew ZalithLauncher:assembleDebug testDebugUnitTest ZalithLauncher:assembleDebugAndroidTest -Darch=arm64 --offline --continue passed in 3m50s, 425/425 (309 launcher, 74 CardGrid, 42 Guide). Fast-forwarded integration after tests. /workspace/bench293/auth-return-f4cd6fb8.apk SHA256 6ab293a1960768faf978ae1e089b992eebb1c0c8ac6ba5f32a70a84db79c5359 passed v2 debug signature, alignment, ZIP and 44 AArch64 ELF checks. Original kit checksums unchanged.

### Hosted regression follow-up
- Hosted runs 49755471140 (02d8b472) and 49756132274 (d8b38c1b) built ARM64 but both check annotations identified ContentManagerTest.deleteRemovesItemLocallyWithoutTouchingLoadingState as the sole failure. Prior local evidence at line 296 showed filteredItems still contained the deleted item. Its combine flow runs asynchronously.
- Dedicated ice293/content-flow-test commit b0df8bb4b16b5a88033d7458d130db38c8e3d0fa waits with the existing bounded awaitFilteredNames helper before asserting. All assertions retained. No production change. Wrapper testDebugUnitTest filters *ContentManagerTest and *JavaEditionLoginTest passed 33/33. Serial offline ARM64 assembly and full testDebugUnitTest passed 425/425 in 3m18s. APK hash unchanged.

- Hosted ARM64 reruns passed for f4bf369ca3ef2f592f27da37f594e6f5707a9442 on ice293/integration (49758457805) and ice293/auth-return (49758457828). Remote hashes verified, main unchanged. Device retest needed to establish live service outcome.


### P0 device retest — SISU/XSTS HTTP 401

User retested diagnostic APK: failed step Requesting an Xbox Security Token (XSTS), HTTP 401, host sisu.xboxlive.com. Browser authentication previously succeeded. Account saving is not the immediate blocker. Investigate exact sanitized XErr/service error and nested stage, documented MinecraftAuth 5.0.2 SISU request configuration, clock/signature correctness, account Xbox profile and family restrictions, and application authorization. Compare with upstream supported flow; fix only verified implementation bugs, never spoof device identity or circumvent service restrictions. Add targeted mock regression tests. If no code defect is established, provide specific user/account or provider approval steps instead of another speculative rebuild. ₹0, concise, keep main untouched.

### SISU HTTP 401 investigation
- User requested 47b102d6 after 0099b991, ₹0, no speculative rebuilds. Pulled integration --ff-only, inspected MinecraftAuth v5.0.2 README and source. The Java title flow resolves Microsoft and Xbox device tokens before SISU /authorize, then Minecraft, entitlements and save. Prior APK inferred the host from the outer holder, so a nested rejection remains possible. No device XErr supplied. No evidence identifies an account, title, clock or signature fault. Library signs using server Date offset (zero on lookup failure). Device clock unverified. Kept Android identity, consent and checks unchanged.
- Verified diagnostic defects only. Two new mock tests failed before fixing missing AM_E_TITLE_NOT_AUTHORIZED (2279407630) and wrong nested device attribution. ice293/sisu-diagnostics e684e43cadc062f149be9db20dc682882df03528 updates debug JavaEditionLogin and tests. Response hosts are mapped to fixed stages. Signed/unsigned codes are restricted to all 47 pinned named Xbox errors (source comparison passed). Unknown values and response text omitted.
- bash gradlew ZalithLauncher:testDebugUnitTest --tests '*JavaEditionLoginTest' --tests '*LoginErrorParserTest' --tests '*ConsumerOAuthTest' -Darch=arm64 --offline passed 28/28 including empty 401 with X-Err header. No local APK rebuild. Use dedicated branch CI for diagnostics. No authentication fix claimed. If no code appears, check automatic time, Xbox profile/terms and family permissions. Title refusal requires authorized application access. No main or release changes.

- Verified 15c8c1cf on integration and 7a73f2f39936acf62fd4b98761b853e6c920dad9 on ice293/sisu-diagnostics. Hosted ARM64 build, regressions and artifact upload passed https://github.com/ICE-fr/ZalithOnIce/actions/runs/49835785116. Integration updated with records only pending live rejection code.


### SISU diagnostic retest
User reports same XSTS HTTP 401 at sisu.xboxlive.com; no XErr visible in dialog. No root cause established. Confirm exact installed build, test fresh login with same account in stock Zalith and verify Xbox profile/terms and automatic time. If stock succeeds, isolate experimental provider request differences and report a sanitized reproduction upstream to MinecraftAuth maintainers for supported configuration guidance. No speculative rebuild or identity spoofing. Preserve existing tests, ₹0 budget.


### Stock comparison confirmed
User confirms fresh Microsoft login works in stock Zalith, while ZalithOnIce fails SISU/XSTS HTTP 401. Prioritize comparing upstream 2.9.3 authentication flow against MinecraftAuth 5.0.2 adapter, including token audience, supported application configuration, device type and signing. Restore upstream flow where appropriate with authorized application configuration; isolate actual differences and test. Do not reuse unapproved application identities or bypass service checks. Report exact blocker if approval is required. ₹0, concise, main untouched.

### Battery preview 1 • single batch
- User requested battery-first work, at most two workers, one integrated free ARM64 run and one downloadable release. Pulled f42da7e4, read existing benchmark plan, no active CI. Used Ponytail Full and Superpowers verification. REA guide available, no REA binary/server. Android SDK and native tools used for direct compatibility checks. No paid services.
- 893906c6 GLFW registers sleepers and rechecks sequence before blocking. Skip futex wake when none sleep and update oversleep estimates only on timeout. Wrapped syscall test failed before and passed after for 10,000 posts. Native GLFW wake stress and pacing checks passed. c9916276 releases input/clipboard JNI references and avoids copy-back. NDK r25 API 26 ARM64 compilation passed with two existing utils.c warnings.
- e8e48e51 bounded event-driven log highlighting, stale batch invalidation and anchored timestamps. File logs unchanged. f311b9b7 adds tools/benchmark/battery.py to measure whole-device discharge and thermal endpoints over wireless adb. Two Python fixture tests passed. Use fixed brightness, scene, renderer, starting temperature and frame_intervals.py alongside discharge.
- aa6aaafa requests available 59.9–60.1 Hz modes at current resolution by default. Explicit maximum still wins except under severe thermal pressure. Disable both for system control. Clears request and unregisters observers on pause. ADPF thermal status on API 29+, no polling. No reliable game work duration/thread mapping for performance hints. Preserved renderer-controlled swap interval, graphics translation, calibrated final deadline spin and GC ergonomics. No FPS, latency or power results without a device.
- fe438a33 disables experimental Microsoft identity unless deliberately enabled for development. Prior 401 unresolved. Use only authorized project clients. e3d3ed24 adds the wake regression and publishes the tested APK from a narrowly gated Actions job. Public debug key, test installation only. No production signing credentials.
- bash gradlew ZalithLauncher:testDebugUnitTest --tests '*GameDisplayPolicyTest' --tests '*GameLogEfficiencyTest' --tests '*FramePacerTest' --tests '*JavaEditionLoginTest' -Darch=arm64 --offline passed 22/22. actionlint and git diff --check passed. Hosted suite and release verification follow.
- Hosted Build CI 51119470498 succeeded on 491d7aa1515627c7421fc634f7297f46477c3ca5. One ARM64 debug build and integrated suite. Published one prerelease https://github.com/ICE-fr/ZalithOnIce/releases/tag/ice293-battery-1 (493241572). Downloaded the sole asset and matched GitHub SHA256 43bd0481cb33c17269a4082b395b0d3b740c44a09a39076f3cff82952cf3a244. apksigner v2 debug certificate, ZIP, zipalign and 44 AArch64 ELF checks passed. Fast-forwarded integration and skipped duplicate CI. Main unchanged. Device battery, 60 FPS, thermal, renderer and input tests pending.
