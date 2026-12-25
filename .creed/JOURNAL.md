# AgentCreed Journal

<!-- ↓↓↓ agentcreed ↓↓↓ -->

This file is an open journal for recording decisions made during conversations and lessons learned from troubles encountered during development and debugging. Use it as a reference to explain historical reasons and to avoid repeating the same mistakes. Journal entries are permanent and should not be deleted.

Group entries under `## YYYY-MM-DD` headings with the newest day at the top (immediately after this managed block). List items as unordered, unstructured bullet points (`- ...`). Keep each entry descriptive and short, not long prose.

<!-- ↑↑↑ agentcreed ↑↑↑ -->

## 2026-12-25

- Clubs now have separate men's and women's home/away uniforms. Shorts are available to all female teams, including girls, and previews show knee-high socks with an exposed mannequin leg. Save schema 16 stores the four kits.

## 2026-12-24

- Uniforms are home/away kits shared by the teams of a club. Use curated secondary logo colours in `ClubSpec` and seeded random styles; core stays free of image libraries. Preview lettering is sample NAME / 27.
- The user approved a task-specific exception for data-driven garment RGB colours and vector drawing. UI surfaces and captions still use theme tokens. Uniform edits go through an ownership-checked command; save schema 15 stores both kits.

## 2026-12-20

- JPMS exports do not permit OrmLite to access private persisted fields. Open the mapped core data/stats packages and persistence rows only to `ormlite.jdbc`; keep core free of an OrmLite dependency.
- User decision: a save with any incompatible schema, older or newer, may be overwritten by the next save. Other load failures still block overwriting.
- The initial safeguard blocked later saves after any failed load, even if a world was already open. It logged the original failure when blocking a save; see the later schema exception above.
- Stats qualification uses decimal 2.1 PA but scorekeeping 2.1 IP (seven outs) per completed team game. Overall counts only team seasons with an appearance in the selected role. Unchecking Qualified still requires a role appearance.
- For initial earned-run scoring, reconstruct each responsible pitcher's inning separately; relief pitchers start from the actual outs and bases, while inherited runners keep the prior pitcher's reconstruction. Ignore team unearned runs.
- In the reconstructed inning, hits advance by their credited bases; also use an actual extra advance when the runner starts on the same real and ideal base. Walks and hit batters force runners, and wild pitches advance runners. Ignore errors and passed balls; allow steals and tag-ups only when the actual and ideal bases match. A runner caught stealing remains in the reconstruction if those bases differ.
- On a fielding error, advance the batter and all runners by the same number of bases: one, two, three or four with respective probabilities 80%, 16%, 3.2% and 0.8%.
- Pitcher decisions use the user-confirmed adapted scoring policy: starter wins require four innings (three in games of five innings or fewer); an ineligible starter gives the win to the most effective reliever (lowest runs per out, tie-break most outs). Saves require a finishing reliever other than the winning pitcher; the long-outing threshold is three innings (two in games of five innings or fewer), with lead-size and tying-run conditions also qualifying.

## 2026-12-19

- Record appearances by batting spot and by defensive play, and pitching outs separately, so role-specific game totals and pitching IP remain correct after position changes and substitutions.
- Do not display pitching IP or ERA until pitching outs are tracked separately from all fielding innings; the existing ERA helper does not calculate an ERA.
- For the proposed integer-ID redesign, use a thread-safe 64-bit sequence per world, persist its next value, and keep incompatible saves protected. The user approved a one-time exception to the CSPRNG requirement for internal IDs.
- For the planned pitch-by-pitch simulator, use supported WBSC fastpitch rules, optional safe advances and tag-ups, sacrifice flies, and no runner outs on batted balls, force plays or double plays.
- Save compact structured match events with current-name rendering and persist active match state and random progress; reject incompatible saves without overwriting them.
- Restrict substitutions to between plate appearances, use provisional attribute-based probabilities, and include earned runs and pitcher responsibility in scoring.
- The planned simulator supports simultaneous runner advances and steal attempts, and awards official pitcher wins, losses and saves for supported games.
- Save loading must be read-only: creating tables during load and saving after a failed startup load can otherwise alter or replace an incompatible save.

## 2026-12-17

- Save play-by-play in one compressed block per match; SQLite remains the load source.
- Before matches, automated teams rank the full roster with their existing substitution strategy and choose DP/FLEX randomly. A manually opened match keeps the managed team's default lineup.
- Same-day matches involving the same team run in order, so lineup selection can use statistics from earlier games without concurrent access to that team's players.
- Removed same-team daily match sequencing: the current schedule has one match per team per day; the weekend pair is played on separate days.

## 2026-12-15

- League schedule redesign (12 teams, 22 playing weeks): Wednesday games go after the weekend before the summer break and before the weekend after it, so every game stays inside April–September. Summer break ends just before the first Wednesday of August, so games resume then (not centred).
- Home/away alternation: Hosts are chosen per round from the previous round's roles, separately for weekends and Wednesdays; the second go mirrors the first to keep 3/3 per pair.
- Wednesday opponent must differ from the weekends around it: using the next circle-method round repeated the following weekend's opponent (fixed by using a round half a go ahead).
- Substitution strategy is a per-team attribute (`TeamInfo.substitutionStrategy`, persisted, schema v8); `MatchSimulator` resolves one strategy per team at match start. The choice is code-only for now (no UI).
- `PREFER_*` substitution strategies extend `RandomSubstitutionStrategy` and override only the pinch-hitter roll; pinch runners and defense stay random. The pull odds are `(PA - 1) / 3` (completed PAs without H/BB/HP), so the pull is never certain before the 4th PA.

- User decision: all test files deleted and test rules removed from `AGENTS.md`, `ARCHITECTURE.md` and `gui.instructions.md` to speed up feature development. Tests are a deliberate non-goal until the user reinstates them.
- Repo tests (JUnit, Hamcrest, TestFX) conflict with AgentCreed `creed-dev` Tests rules; overridden in the project-specific part of `AGENTS.md`.

## 2026-12-12

- AtlantaFX `ComboBox` `.arrow` reports `0` preferred width, so `ComboBoxBaseSkin` sizes `.arrow-button` from its left+right padding alone; tightening `.arrow-button` horizontal padding clips the chevron against the right border unless right padding accounts for half the chevron width (`0.85em` right / `0.5em` left on `.sm-position-combo`).
- OpenJFX 27 `Headless` glass does not implement `HeadlessDnDClipboard.pushToSystem` (throws `UnsupportedOperationException` on `startDragAndDrop`), and `HeadlessRobot.mouseMove` hardcodes `modifiers = 0` so `Scene.MouseHandler` exits full press-drag-release after the first drag step.
- Replaced OS-level `startDragAndDrop` + `Dragboard.setDragView` and `Node.snapshot()` in `LineupTile`/`PlayerChip` with JavaFX full press-drag-release (`startFullDrag()`) and a styled `Label` ghost on a mouse-transparent in-scene `dragLayer` `Pane` inside `LineupTile`'s `StackPane` body; calling `Node.snapshot()` synchronously inside `onDragDetected` blocked on the render thread under maximized Windows D3D, whereas a styled `Label` ghost needs no render-thread round-trip and scene-level `MOUSE_DRAGGED`/`MOUSE_RELEASED` handlers guarantee cleanup.

## 2026-12-11

- Scheduled matches hold no lineups (`awayLineup`/`homeLineup` are `null`, only team IDs on `MatchInfo`); match-owned lineups are created via `Lineup.forMatch` only when a match starts (`Command.StartMatch` from the schedule Play button, or on first play during simulation).
- Implemented WBSC 3.2.4 / 3.2.5 DP, FLEX and OPO rules: `LineupInfo` persists `flexActive`, `flexInDpSpot`, `dpReEntered` and `flexReEntered`, bumping `GameMeta.SCHEMA_VERSION` from 6 to 7 (schema-6 saves fail to load and are replaced on next save).
- DP stays in its own batting spot when playing defense (auto-swapping with OPO for non-FLEX players, or removing FLEX via `Command.DpPlayDefenseForFlex` to drop to 9); FLEX carries its defensive position into the DP spot when batting for DP (dropping to 9) and keeps one unified `PlayerStats` object across spots.
- When FLEX bats in the DP spot (9 players), both reverting to 10 (entering DP/sub and returning FLEX to spot 10 via position `DP` on defense or the "Return FLEX" toggle on offense) and replacing FLEX directly at 9 are supported.

## 2026-12-10

- Explicit day tick moved into core: `World.advanceTo(date)` returns `AdvanceResult`; `ISimulationRunner` removed, `SimulationService` is a thin wrapper.
- Fatigue recovery and league recreation now also run on the no-GUI path; the two day loops had diverged.
- Decision: creed-dev large-scope pause is skipped in this project (user request, prototype phase); see AGENTS.md.

- World RNG is a seeded `SplittableRandom` injected explicitly; each match gets its own generator derived from (world seed, matchId) via SplitMix mixing, so simulators no longer share static `Random` instances.
- World seed is persisted in `GameMeta` (`worldSeed`) and `SCHEMA_VERSION` bumped to 5. Schema-4 saves fail to load with an SQL error (load does not recreate tables) and are replaced on the next save.
- Full `MatchSimulator` replay test skipped: `StatsUtils` mutates player fatigue during simulation, so re-simulating the same players changes results. Tests cover `SimUtils` outcomes instead.
- Commands in, events out: GUI changes game state only through `World.execute(Command)`; `CommandHandler` validates (team ownership, complete lineup, match not finished, defense set before a play) and owns the live `MatchSimulator` per match, so in-progress state survives UI reloads within a session (not persisted).
- Play-by-play rows store the event kind (`eventType`) next to the rendered text; `SCHEMA_VERSION` bumped to 6. Schema-5 saves fail to load and are replaced on the next save. Reloaded events keep kind and text only, not structured payloads.
- `IMatchReporter` removed; `BoxScore.getBoxScoreText()` returns the text instead of pushing it to a reporter.
- In-match commands reject finished matches, which guards against background-simulated matches being changed from the GUI.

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
