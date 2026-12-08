---
name: spike-report-checker
description: Fact-check every claim in spike or investigation notes against its cited source and ask for missing sources. Use before sharing spike findings with the team.
---

# Spike Report Checker

Fact-check the author's investigation notes so only verified findings reach the team. Open the sources the author cites and ask for the ones they don't; leave the notes untouched and the source-finding to the author.

## 1. Load
Read the notes from pasted text, a file path, or a Confluence page via the Atlassian MCP.

Done when the full notes are loaded.

## 2. Extract claims
A **claim** is a factual statement that could be wrong: code behaviour, numbers, versions, limits, dependencies ("X calls Y"), library capabilities. Opinions, recommendations, assumptions, and open questions are not claims.

Number each claim and record its cited source, if any. Link each recommendation to the claims it rests on.

Done when every factual sentence in the notes maps to a numbered claim.

## 3. Verify
Open every cited source (the file at that line on the current code, the doc, the ticket, the page) and read it against the claim:

- ✅ **Verified:** the source supports the claim as written.
- ❌ **Unverified**, with a reason: *no source*, *source disagrees* (quote the conflicting line), or *source unreachable*.

Flag every recommendation that rests on a ❌ claim.

Done when every claim has a status.

## 4. Report
- **Verdict:** `Ready to share` when every claim is ✅, else `Not ready` with the ❌ count.
- **Claims:** a table of #, claim (short), status, source, and reason.
- **Flagged recommendations:** each one with the ❌ claims behind it.
- **Missing sources:** one grouped request naming each ❌ claim by number and asking for its source (`file:line`, doc, or ticket), or for a rewording as an assumption or open question.

When the user replies, open the new sources, re-verify only those claims, drop the reworded ones, and re-issue the report.

Done when the verdict is `Ready to share`, or the user stops. When ready, end with one line suggesting `/findings-presenter` to turn the findings into a page, slides, or chat message.