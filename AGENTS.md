# Shared development history

Before starting work, read PROJECT_STATUS.md on ice293/integration and check the latest remote tip, active CI and concurrent branches. If working elsewhere, read it with `git show origin/ice293/integration:PROJECT_STATUS.md` after fetching. Keep main untouched. Use a dedicated branch for each independent change.

At each milestone append a chronological entry to the shared record. Include the accessible user and agent exchange, rationale, affected files, commit IDs, commands, results, failures, fixes, risks and pending work. Exclude credentials, secrets and sensitive personal information. Never reconstruct missing messages as quotes. Record the prior log commit in the next entry since a commit cannot contain its own hash.

Commit and push the milestone and the updated log, then compare local and remote hashes using git ls-remote. Fetch first and retain concurrent entries. Never force-push or replace earlier history. If blocked, preserve local commits and report the blocker. Keep device measurements separate from host tests.

## Token-efficient tooling (₹0 budget)

- Default to targeted git diff, rg, exact source ranges and concise result reports. Never sacrifice correctness or omit blockers.
- Repomix (https://github.com/yamadashy/repomix): use scoped compressed snapshots for cross-module analysis; exclude builds, binaries, credentials and logs containing secrets. Inspect original source before edits.
- Caveman (https://github.com/JuliusBrussee/caveman): apply concise output style; use reviewed skill only if supported. Do not install a proxy by default.
- LLMLingua (https://github.com/microsoft/LLMLingua): optional compression of noncritical long prose. Never compress exact code, test failures, instructions or evidence needed for correctness.
- MarkItDown (https://github.com/microsoft/markitdown): convert relevant documents when needed; verify important details against originals.
- REA (https://github.com/morluto/rea): optional authorized APK/native analysis for compatibility or debugging.
- Browser Use (https://github.com/browser-use/browser-use): only for browser-dependent tests; prefer direct HTTP/docs and existing tools. No paid API or cloud services.
- llama.cpp (https://github.com/ggml-org/llama.cpp): optional local inference experiment, not an APK dependency.
- Discovery references: https://github.com/punkpeye/awesome-mcp-servers, https://github.com/awesome-selfhosted/awesome-selfhosted, https://github.com/sindresorhus/awesome. Use only relevant vetted entries.
- Review licenses, source, permissions and pin versions before installing anything. No unreviewed install scripts, external uploads, or new runtime dependencies merely for agent tooling. Install only when the current task benefits; report actual installation and test results.
