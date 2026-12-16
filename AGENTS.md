# Shared development history

Before starting work, read PROJECT_STATUS.md on ice293/integration and check the latest remote tip, active CI and concurrent branches. If working elsewhere, read it with `git show origin/ice293/integration:PROJECT_STATUS.md` after fetching. Keep main untouched. Use a dedicated branch for each independent change.

At each milestone append a chronological entry to the shared record. Include the accessible user and agent exchange, rationale, affected files, commit IDs, commands, results, failures, fixes, risks and pending work. Exclude credentials, secrets and sensitive personal information. Never reconstruct missing messages as quotes. Record the prior log commit in the next entry since a commit cannot contain its own hash.

Commit and push the milestone and the updated log, then compare local and remote hashes using git ls-remote. Fetch first and retain concurrent entries. Never force-push or replace earlier history. If blocked, preserve local commits and report the blocker. Keep device measurements separate from host tests.
