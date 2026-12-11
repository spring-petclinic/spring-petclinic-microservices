---
name: decision-log
description: Record the user's non-trivial choices and their reasons in the decision log, and look up why something was done. Use when a choice is settled, or when asked why something was done a certain way.
---

# Decision Log

The log is a **database** of the author's choices: what was chosen, over what, and why. The reason is always the author's; you supply only the wording.

**Database:** `<decisions-root>\<repo>\<key>.md`
- `<decisions-root>`: the folder the author names. When none is named in the session, propose `~\Files\Decisions\` and wait for the author to confirm it or name another before saving or searching.
- `<repo>`: the git repo's folder name; `_general` outside a repo.
- `<key>`: the ticket ID (from the branch, PR, or conversation), else a topic slug; letters, digits, and hyphens only.
- Append-only, newest entry last. Create the folder or file when missing.

## Record

### 1. Collect
List the choices settled in the session that are not yet logged and that a reviewer could challenge: design, data shape, library or API, error handling, performance, security, test strategy, scope trade-off. Skip naming, formatting, and the obvious.

Done when every such choice is listed.

### 2. Draft
Write each choice as one entry:

```markdown
### YYYY-MM-DD · <title>
**Chose:** <option> · **Over:** <rejected alternatives, or "none considered">
**Why:** <the author's reason, with its evidence> · **Ref:** <ticket, file:line, PR, or doc>
```

Take the reason from the author's own words in the session; when there is none, write `**Why:** ?`. When a choice reverses a logged entry, add `**Supersedes:** <date · title>` as a fourth line.

### 3. Confirm
Show every draft and the target file in one message, and ask for each `?` reason.

Done when the author approves every entry and no `?` remains.

### 4. Save
Append the approved entries to the target file, leave existing entries as they are, and report the path.

## Lookup
Search the database for the topic: the current repo's folder first, then the whole decisions root. Quote each matching entry with its file path, newest first, and mark entries that a later one supersedes. When nothing matches, say so; the reason is the author's to give.
