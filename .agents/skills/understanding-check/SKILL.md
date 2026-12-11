---
name: understanding-check
description: Rehearse the why-questions a reviewer would ask about my change or a topic.
disable-model-invocation: true
---

# Understanding Check

A quick **rehearsal** for review: ask the questions a teammate would ask, let the user answer first, and turn every weak answer into a fix they can make before the PR. Read-only: leave files and Git state untouched.

## 1. Pick the questions
- **Change** (default): read the diff, `git diff <default-branch>...HEAD` or the named PR/branch, plus the ticket's acceptance criteria via the issue-tracker MCP when the ID can be inferred.
- **Topic:** the user's free text.

Pick the **3–5 decisions** a reviewer is most likely to challenge (non-obvious design, a library or API choice, error handling, performance, security), highest risk first. Skip anything self-explanatory. For a change, look up the ticket's entries with the `decision-log` skill and skip decisions already logged with a clear Why.

Done when the shortlist is picked; announce only the count ("4 quick questions").

## 2. Ask
One question per message: *why…?*, *why not <alternative>?*, or *what breaks if…?* Wait for the answer, then reply in one or two lines:

- **Clear:** say so and move on.
- **Unclear or wrong:** give the short answer, name the **fix** (code comment, PR description line, test, or question for the team), and move on.

An answer is clear when it ends at a requirement, a hard constraint, or a measured fact. Allow one follow-up per question at most.

Done when every shortlisted question is answered, or the user says stop.

## 3. Wrap up
List the **fixes** to make before opening the PR, one line each. If every answer was clear, say "Ready to defend" and stop.