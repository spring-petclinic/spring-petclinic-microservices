---
name: pr-size-guard
description: Measure a PR or branch diff against the line limit and plan reviewable splits. Use when auditing diff size or breaking up an oversized PR.
---

# PR Size Guard

Advisory review: propose splits for the author to make; leave branches, commits, and PRs untouched.

## 1. Measure
Get the complete diff from PR stats or `git diff --numstat -M <base>...<head>` using actual refs.

- Sum additions and deletions across every changed file.
- Tag each file **authored**, **generated** (lockfiles, codegen, snapshots), or **binary** (Git supplies no line count; list separately).
- Flag uncommitted local edits if present, and label any subset of files or commits as **partial**.

Done when every file in the diff is tagged and counted.

## 2. Evaluate
Compare the counted total against the user's or repo's stated limit (default **1,000** lines).

- **At or under limit:** Report the totals and stop.
- **Over limit:** Issue a size warning and proceed to Step 3. If the excess is solely generated churn or pure dead-code deletion, note that before proposing splits.

## 3. Split
Inspect the diff to find natural **seams** before proposing slices.

- Separate **mechanical** changes (renames, formatting, moves) from **behavioral** changes.
- Group slices as **independent** PRs or an ordered **stack** (foundations before callers).
- Keep tests coupled with the behavior they verify.
- Keep every slice **green** (builds and passes tests on its own, or notes the required feature flag) and under the line limit.

For each slice, state: **purpose**, **scope/files**, **estimated lines**, and **depends on** (`none` or prior PR).

Done when every changed file maps to a green slice under the limit.