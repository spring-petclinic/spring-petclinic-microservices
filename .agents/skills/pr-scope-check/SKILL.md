---
name: pr-scope-check
description: Audit a PR or branch diff against its ticket's acceptance criteria for scope creep and infra edits. Use when checking PR scope or infra owner review.
---

# PR Scope Check

Read-only review: report findings and leave files, Git state, and PR comments untouched.

## 1. Gather
- **Ticket:** Infer the ticket ID from the PR title, branch name, or commits if not given. Read summary, description, and acceptance criteria via the available issue-tracker MCP (Jira, Linear, GitHub/GitLab Issues); fall back to asking for pasted ticket text.
- **Diff:** Read the complete target-to-PR diff (`git diff <base>...<head>` or PR diff tool). Note if uncommitted local edits exist and were excluded.
- Record the **ticket source** and **diff range**. Request missing criteria or truncated hunks whenever they could change the verdict.

Done when the acceptance criteria and full diff are loaded. If either is missing, stop and ask for it before auditing.

## 2. Audit
- Inspect every changed file **hunk by hunk**—a single file can mix required work with unrelated cleanup.
- Classify each hunk against the acceptance criteria: **in scope**, **outside scope**, or **unclear**.
- Trace lockfiles and generated files to an in-scope dependency or schema edit; classify unbacked churn as **outside scope**.
- Separately collect every **infra** edit (Helm, Kubernetes, Terraform/IaC, Dockerfiles, env/secret config, CI/CD pipelines), even when required by the ticket. Check `CODEOWNERS` for expected owners if present; mark approval **confirmed** only when evidenced in the inputs, otherwise **unconfirmed**.

Done when every changed hunk is classified and every infra edit has an approval status.

## 3. Report
- **Verdict:** `Scope creep` if any hunk is outside scope, else `Needs clarification` if any is unclear, else `In scope`. Cite ticket source and diff range.
- **Outside scope:** `path` + hunk/line, one-sentence rationale, and action (`revert` or `split`).
- **Unclear:** `path` + hunk/line, ambiguity, and the smallest resolving question.
- **Infra review:** `path` + hunk/line, criterion supported (if any), expected owner (if known), and approval (`confirmed` / `unconfirmed`).
- **In scope:** Concise summary grouped by criterion.