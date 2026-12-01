# AgentCreed Backlog

<!-- ↓↓↓ agentcreed ↓↓↓ -->

This file is used to collect tasks for the project codebase discovered during development (e.g. refactoring, duplicated or unused code, bugs, missing tests, missing or outdated documentation, changes out of the current task scope). Findings about agent instructions belong in `SUGGESTIONS.md`.

This file holds pending tasks only, as a numbered list. Resolved items are deleted, never marked as done. When resolved items are deleted, the remaining items are renumbered.

<!-- ↑↑↑ agentcreed ↑↑↑ -->

Entries marked **ARCHITECTURE.md:** name the sections to update once the item is done.

## Bugs

1. Unexplained stats bug, observed once (2026-10-31): after a simulated match with a substitution (starter replaced by a bench player in the same spot), the saved and reloaded game credited both stats lines of that match to the starter; the substitute had none. The play-by-play stats printout was correct. Not reproducible: tests of a single match, 30 full simulated games, and a save/load round trip all credited stats correctly. The user will start a new simulation and watch whether it recurs. If it does, capture the save before and after loading, and check whether the starter's `PlayerStats` rows carry the substitute's `playerId`.
2. **Pitch clamp** — `StatsUtils` uses `Math.min(..., 1)` for pitch counts where `Math.max(..., 1)` is meant, capping pitches at 1.

## Architecture

Carried over from the archived [2026-architecture-changes.md](../docs/archive/2026-architecture-changes.md) (headless core for a future async multiplayer server). Rationale and the "what not to do now" list live there.

 1. **Instance-scoped `World` instead of singletons** — `AssociationManager` becomes a `World` passed explicitly (clock, leagues, clubs, players, RNG); delete `testMode` (exists only to bypass JavaFX in tests). Conflicts with the current `getInstance()` convention — decide before starting. **ARCHITECTURE.md:** Cross-cutting patterns (Façade, Singletons everywhere), Conventions (Singletons).
 2. **Seeded, injected RNG** — one `RandomGenerator` per world, seeded from a stored long; remove the `new Random()` calls in `MatchSimulator`, `SimUtils`, `StatsUtils`, `PlayerAttributes`, `Team`, `RandomSubstitutionStrategy` and the factories. Enables replays from `(seed, matchId)`. Also replaces the shared static `Random` instances that contend across `ForkJoinPool` workers: each simulator gets its own generator. **ARCHITECTURE.md:** Cross-cutting patterns (new RNG bullet), Match simulation model; add the "no `new Random()`, use the world RNG" rule to Conventions.
 3. **`MatchSimulator` / `SimUtils` / `StatsUtils` tests** — deterministic once the RNG is seeded. **ARCHITECTURE.md:** Tests.
 4. **Explicit tick in core** — a pure `advanceTo(date)` returning results; `SimulationService` becomes a thin wrapper instead of `AssociationManager` delegating to `ISimulationRunner` (or `plainAdvanceToNextDay` in test mode). Matchday stays data, not "the user clicked Next Day".
 5. **Commands in, events out** — sealed `Command` records (`SetLineup`, advance time, …) validated by core; `LineupTab` currently builds a `Lineup` and sets it directly. Simulation emits events instead of text lines through `IMatchReporter`. **ARCHITECTURE.md:** Cross-cutting patterns (Ports & adapters), Match simulation model; add the "GUI changes game state only through commands" rule to Conventions.
 6. **Orders + deadline model** — orders accumulate, the tick resolves them; AI managers are just another order source.
 7. **Identity and ownership** — a `ManagerId` that teams reference; split "who am I" (`activeClub`) from "what am I looking at" (`focusedClub`/`focusedTeam`) in `UserManager`; authorization checks in core.
 8. **Reconsider OrmLite (optional)** — slowly maintained; plain JDBC + records or JDBI 3 are the candidates. Now a `softman-db`-only change behind `IGameRepository`. **ARCHITECTURE.md:** Tech Stack (Persistence row), module table (`softman-db` row), Package map (`db` row), Persisted tables.
 9. **JPMS (optional)** — `module-info.java` per module; fixes the "unnamed module" JavaFX warning. **ARCHITECTURE.md:** Tech Stack (Language row), module table, Conventions.
10. **Manager pillars** — training, transfer market, finances; build on top of the items above. **ARCHITECTURE.md:** Feature Status.

## Match substitutions

 1. **DP/FLEX rules** — DP playing defense (for FLEX or another player → OPO), FLEX batting for DP, lineup dropping to 9. Currently the DP spot is offense-only and FLEX defense-only.
 2. **Pitcher-specific rules** — restrictions on a removed pitcher returning to the circle.
 3. **Courtesy runners** for pitcher/catcher (do not count as substitution).
 4. **Offensive substitutions other than PH/PR** — currently only the upcoming batter or a runner can be replaced while batting.
 5. **Systematic substitution strategy** — new `ISubstitutionStrategy` beside `RandomSubstitutionStrategy`: pull the pitcher after a series of hits/walks (per-game `PlayerStats` of the current pitcher), pull a batter after 2–3 failed at-bats, pick replacements by attributes instead of at random.
 6. **Per-team strategy** — `MatchSimulator` uses one strategy for both teams; allow a different one per team (e.g. user-chosen coaching style for auto-simulated games).

## Match simulation

 1. **One simulator per match** — `ScheduleRowTile` creates its own `MatchSimulator` (on every refresh), independent from the one in `MatchTab`, so game state (inning, outs, runners) diverges between them.
 2. **Simulator state is not persisted** — after loading a saved game, an `ACTIVE` match restarts from inning 1 with empty bases.
 3. **Match lineup is the team's default lineup** — `League.scheduleMatches` passes `team.getDefaultLineup()` into every `Match`, so all matches of a team share one `Lineup` instance. `Lineup.setUp` then writes the match stats onto the default lineup's `PlayerRecord`s and resets the starters' stats on each new match; finished matches lose their own lineup and box score; in-game substitutions stay visible in `LineupTab` until the next game's `setUp`; `Team.setLineup` leaves scheduled matches holding the old lineup object. Consider a per-match lineup copy.
 4. **`Team.randomizeLineup` can put the DP into spot 10** — positions are drawn at random for all batting spots incl. the FLEX spot, so the DP may land in spot 10 and never bat. DP must be in spots 1–9 and spot 10 must hold a defensive position (the FLEX).
 5. **`Team.randomizeLineup` crashes on small rosters** — the substitutes loop calls `availablePlayers.remove(rand.nextInt(size))` without checking the list is non-empty, so a roster too small to fill the bench throws `IllegalArgumentException`. The loop condition (`i <= SUBSTITUTES || i < availablePlayers.size()`) is also off and keeps drawing past spot 8.
 6. **Random runner actions and extra advances** — `MatchSimulator`: runner handling has no random actions yet; add random advances beyond the guaranteed ones, where runners may be out during them.
 7. **Runners advancing on strikeouts and outs** — `MatchSimulator`: runners may advance even after a strikeout or an out.
 8. **RBI and batted-in runs** — `MatchSimulator`: RBI are not credited for walks or hits, and not every run is the batter's (BRB).
 9. **Extra-base and worse-than-single errors** — `MatchSimulator`: extra-base errors are not modeled; errors can be worse than a 1B outcome.
10. **Assists during fielding** — `MatchSimulator`: assists are not recorded.
11. **Inherited runners** — `MatchSimulator`: pitcher's PR stat ignores inherited runners.
12. **Unearned runs** — `MatchSimulator`: pitcher's PER stat ignores unearned runs.

## GUI

 1. **Dev tools (GUI plan 3.3, optional)** — dev-only DevToolsFX or Scenic View for live scene-graph inspection. **ARCHITECTURE.md:** Tech Stack (UI and Run plugin rows), Quick Commands if it adds a launch profile.

 2. **Lineup read-only workaround** — `MatchTab`: `setReadOnly(true)` on both lineup tiles; without it the 8th substitute spot is sometimes active, but the fix is suspected incorrect.
 3. **Today's match check per refresh** — `MatchTab.refreshMatch`: `isTodayMatch` is queried on every refresh; consider caching.
 4. **Schedule refresh per play** — `MatchTab.refreshMatch`: `ClubTab.refreshSchedule()` runs after every play.
 5. **Player list lookup** — `LineupTile`: reach the player list more directly and correctly.
 6. **Custom title bar** — `MenuFrame`: needed before going live (title, minimize, close).
 7. **About dialog** — `MenuFrame`: the About entry is not implemented.
 8. **Simulation service placement** — `SimulationService`: decide whether this logic belongs elsewhere (maybe a separate UI action).
 9. **Confirmation before going live** — `Softman`: enable exit confirmation before going live.
10. **Full screen before going live** — `Softman`: switch to full screen before going live.

## Core model

1. **League retrieval** — `League`: the retrieval code is not nice; rework it.
2. **Lineup validations** — `Lineup`: add checks (no player twice in a lineup, all positions set, etc.); `LineupTile.checkLineup` should also reject bench duplicates and starters listed as substitutes.
3. **Defensive player lookup** — `Lineup`: add a method returning the current player at a given defensive position; `Team.getFielder` should use it instead of its own loop.
4. **Substitutes type** — `Lineup.substitutes` holds `PlayerRecord`; change it to `PlayerInfo`.
5. **Multiple seasons** — `Player.seasonTotal` and the `PlayerTab` career total: deal with multiple seasons and make the career count variable for each year yet to come.
6. **User info** — `UserManager`: keep some of the user's info.
7. **Season date constant** — `Constants`: change the date constant to 01.01.
8. **Club choice** — `AssociationFactory`: allow players to pick their club.
9. **Women and junior leagues** — `AssociationFactory`: add women and junior leagues.
10. **Direct league access** — `AssociationFactory`: access the league by ID instead of `getLast()`.
11. **StatsUtils efficiency** — `StatsUtils`: the loop is inefficient; review it.
12. **StatsUtils naming** — `StatsUtils`: rename the method if it stays in this class.
13. **Fatigue by playtime** — `StatsUtils`: base fatigue on actual playtime.

## Logging

1. **Rolling log file** — `logback.xml`: switch to RollingFileAppender with daily rotation before going live.

## Tests

1. **Player factory in tests** — `AssociationManagerTest`: use a player factory method.
2. **Untested methods** — `AssociationManagerTest`: test the listed methods that have no tests yet.

## OPTIMIZATION

 1. **Compact match logging** — `League.saveMatch` logs `match` at `INFO`, and Lombok's generated `Match.toString()` dumps the entire `playByPlay` list (~50–100 KB per match) synchronously to both console and `log/softman.log`, serializing `ForkJoinPool` workers on Logback's lock. Override `Match.toString()` (or log only a compact summary / `match.getId()`) and lower per-match, per-day, and per-schedule logs to `DEBUG`.
 2. **Skip or batch play-by-play in background simulations** — `MatchSimulator.appendText` runs even when `reporter == null`, creating hundreds of `String.format` strings and `MatchPlayByPlay` instances (each calling synchronized `UUID.randomUUID()`) per match, and `printStats` calls `appendText` ~180 times per match. Skip play-by-play generation for background-simulated matches (or record it only for user-club / interactive matches), and batch `printStats` into a `StringBuilder` when enabled.
 3. **Reduce per-day overhead on off-days in `SimulationService`** — `advanceToNextDay` linearly scans all league matches via `League.getMatchesForDay`, submits empty lists to `ForkJoinPool.commonPool()`, logs two `INFO` lines every day, and copies active players via `AssociationManager.getPlayers(true)` just to run `decreaseFatigue()`. Index matches by `LocalDate` in `League`, skip pool submission when there are 0–1 matches, fast-path `decreaseFatigue()` when fatigue is 0 (without copying the player list), and consider jumping across consecutive off-days during bulk sims.
 4. **Cut per-play allocations and redundant scans in `Lineup`** — `MatchSimulator.ensureDefense` calls `Lineup.checkDefense()` on every plate appearance (allocating an `EnumMap` and calling `PlayerPosition.getAvailablePositions(false, false)` 11 times), and `StatsUtils.incIP` scans 10 spots 9 times per out via `Lineup.getCurrentFielders()`. Cache the immutable lists in `PlayerPosition.getAvailablePositions`, run `ensureDefense()` only at half-inning start or after lineup changes, and iterate the 10 lineup spots once in `incIP`.
