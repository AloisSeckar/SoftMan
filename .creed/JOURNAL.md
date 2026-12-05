# AgentCreed Journal

<!-- ↓↓↓ agentcreed ↓↓↓ -->

This file is an open journal for recording decisions made during conversations and lessons learned from troubles encountered during development and debugging. Use it as a reference to explain historical reasons and to avoid repeating the same mistakes. Journal entries are permanent and should not be deleted.

Group entries under `## YYYY-MM-DD` headings with the newest day at the top (immediately after this managed block). List items as unordered, unstructured bullet points (`- ...`). Keep each entry descriptive and short, not long prose.

<!-- ↑↑↑ agentcreed ↑↑↑ -->

## 2026-12-05

- Replaced the `AssociationManager` singleton with an instance-scoped `World` in `softman-core` and deleted `testMode` (`World` runs synchronously when no `ISimulationRunner` is wired). GUI frames/tabs in `softman-desktop` remain singletons for now.
- `Softman` owns the active `World` and creates a fresh instance on startup, New game, and Load game (leaving the current world untouched if load fails); `ContentFrame.setUp()` re-registers tab focus listeners on the new `World.getUser()`.

## 2026-12-02

- `Match.toString()` prints a compact header (id, teams, date) instead of the Lombok dump of the whole play-by-play list, which was slowing per-match logging on the `ForkJoinPool` workers.
- Play-by-play is generated for every match, including background simulations, because finished matches can be displayed later; the reporter push was removed, since `MatchTab` re-renders the whole play-by-play on each refresh.
- Stats printout is computed on demand from the match lineups (`Match.getPlayByPlayText`); matches saved earlier still hold it as a play-by-play entry, which `hasStoredStats` detects to avoid printing it twice.
- Each match owns copies of both teams' lineups (`Lineup.copyOf` at scheduling). `Lineup.setUp` copies the team's current default lineup into fresh records before writing stats, so match stats no longer land on the default lineup and in-game substitutions no longer leak into `LineupTab`.

## 2026-12-01

- Career stats show per-league totals only; no cross-league career total, since league tiers are not comparable.
- League IDs change every season (`recreateLeagues`), so career totals group by league level and tier, not by leagueId.
- Player stats lines carry seasonYear, leagueId/leagueStr, leagueLevel/leagueTier and teamId/teamStr; schema bumped to 4, so saves from older schemas are rejected and replaced on exit.
- Season and career totals are derived from single-game lines, grouped by season, league and team; career has a total per league level and tier.
- Coding conventions live only in ARCHITECTURE.md; the duplicate AGENTS.md section was removed and its build/shell rule kept as a separate section.
- Code TODO comments were erased; open items are tracked only in BACKLOG.md.
