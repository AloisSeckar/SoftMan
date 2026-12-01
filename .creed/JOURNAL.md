# AgentCreed Journal

<!-- ↓↓↓ agentcreed ↓↓↓ -->

This file is an open journal for recording decisions made during conversations and lessons learned from troubles encountered during development and debugging. Use it as a reference to explain historical reasons and to avoid repeating the same mistakes. Journal entries are permanent and should not be deleted.

Group entries under `## YYYY-MM-DD` headings with the newest day at the top (immediately after this managed block). List items as unordered, unstructured bullet points (`- ...`). Keep each entry descriptive and short, not long prose.

<!-- ↑↑↑ agentcreed ↑↑↑ -->

## 2026-12-01

- Career stats show per-league totals only; no cross-league career total, since league tiers are not comparable.
- League IDs change every season (`recreateLeagues`), so career totals group by league level and tier, not by leagueId.
- Player stats lines carry seasonYear, leagueId/leagueStr, leagueLevel/leagueTier and teamId/teamStr; schema bumped to 4, so saves from older schemas are rejected and replaced on exit.
- Season and career totals are derived from single-game lines, grouped by season, league and team; career has a total per league level and tier.
- Coding conventions live only in ARCHITECTURE.md; the duplicate AGENTS.md section was removed and its build/shell rule kept as a separate section.
- Code TODO comments were erased; open items are tracked only in BACKLOG.md.
