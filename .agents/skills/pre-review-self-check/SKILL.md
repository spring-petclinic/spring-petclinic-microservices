---
name: pre-review-self-check
description: Self-check a branch before review for build and tests, leftovers, naming, security, PR description, scope, and size. Use before opening a PR or marking it ready for review.
---

# Pre-Review Self-Check

One pass that catches what a reviewer would bounce. Report every finding with `file:line` for the author to fix; the only edits are approved **trivial fixes**, left uncommitted.

## 1. Detect
Find each input in the repo; ask the user, in one message, for any you cannot find.

- **Diff:** the base branch (PR base, else the remote default branch) and the complete `git diff <base>...HEAD`. Flag uncommitted edits.
- **Build and test command:** from wrapper scripts, build manifests, README, or CI config.
- **Linter** and **secret scanner** (e.g. gitleaks): use them when configured or installed; without them, rely on reading the diff.
- **PR template** (e.g. `.github/pull_request_template.md`) and the **PR description**: the open PR's body, else the user's draft.

Done when the diff, build command, PR template, and PR description are in hand, from the repo or the user.

## 2. Check
Run every check, even after a failure, and tag each finding **blocker** or **suggestion**.

- **Build and tests:** run the detected command; failure is a blocker. A green CI run on the same head commit counts as evidence.
- **Leftovers** in changed lines: debug output (`System.out`, `console.log`, `printStackTrace`), unused imports, commented-out code, and stray files (IDE, scratch, local config). Blocker.
- **Naming:** judged against the surrounding code's conventions and the linter output. Suggestion.
- **Security:** secrets (API keys, tokens, passwords, connection strings), sensitive data in logs or tracking (personal or health data), real client data in tests or fixtures. Run the scanner when available and read every added line regardless. Blocker.
- **PR description:** every required template section filled with content specific to this change. A missing section is a blocker.
- **Scope and size:** invoke the `pr-scope-check` and `pr-size-guard` skills. Scope creep and unconfirmed infra approval are blockers; unclear scope and size over the limit (with its split plan) are suggestions.

Done when every check has a result: passed with evidence, or findings with `file:line` and severity.

## 3. Trivial fixes
**Trivial fixes** are debug output, unused imports, and commented-out code in changed lines. List them, ask once for approval, apply them as uncommitted edits, and re-run the build and tests. Skip this step when there are none.

Done when approved fixes are applied and the build re-run, or the user declines (the findings stay blockers).

## 4. Report
- **Verdict:** `Ready for review` when zero blockers remain, else `Not ready`.
- **Blockers**, then **Suggestions:** `file:line`, the finding, and the fix.
- **Passed:** one line per check with its evidence (command output or CI run).
- **Unverified:** any check that could not run, and why.

When the verdict is `Ready for review`, end with one line suggesting `/understanding-check` to rehearse the review.