# ARCHITECTURE.md

<!-- ↓↓↓ agentcreed ↓↓↓ -->

This file describes the project tech stack, structure and the coding conventions used. Rules for handling this file are defined in [AGENTS.md](./AGENTS.md).

<!-- ↑↑↑ agentcreed ↑↑↑ -->

## Overview

SoftMan is a single-player desktop softball club/team management simulator. It is a Maven multi-module monolith:
a framework-free game core, an SQLite persistence adapter and a JavaFX client. Local desktop app only.

This file describes the current state. Pending work, known bugs and the backlog are in [.creed/BACKLOG.md](./.creed/BACKLOG.md).

## Tech Stack

| Category | Technology |
| --- | --- |
| Language | Java 27 (`maven.compiler.release` 27), OpenJDK; JPMS named modules, including JavaFX on the module path |
| Build | Maven multi-module (`elrh:softman:1.0-SNAPSHOT`, packaging `pom`), compiler plugin 3.15.0 (Lombok annotation processor), surefire 3.5.4, `maven-build-cache-extension` 1.3.0 (`.mvn/`) |
| UI | JavaFX 27 (base/controls/graphics; programmatic, **no FXML**, built through `gui.kit`), AtlantaFX 3.0.0 (`NordLight` / `NordDark`, `Card`), Ikonli 12.4.0 + Feather pack, ControlsFX 11.2.4 (`GridView`) |
| Persistence | SQLite (`sqlite-jdbc` 3.51.1.0) via `ormlite-jdbc` 6.1 — snapshot save/load, not active record |
| Utilities | Lombok 1.18.48 (`LOG` field via `lombok.config`), commons-lang3 3.20.0 |
| Logging | SLF4J 2.0.17 API + Logback 1.6.8 (`logback-classic`, see Repository Layout and Resources) |
| Testing | None — test sources were deleted. JUnit, Hamcrest and TestFX dependencies remain in the POMs |
| Run plugin | `javafx-maven-plugin` 0.0.8 — module main `elrh.softman.desktop/elrh.softman.Softman`, native access enabled only for `javafx.graphics` and `org.xerial.sqlitejdbc` in normal and debug launches; extra `debug` execution (JDWP on `*:8000`, `suspend=y`) |
| CI / infra | None — no CI workflows, no containers |

## Architecture

Ports & adapters around the instance-scoped `World` façade. Dependencies point inward to `softman-core`;
the boundary is enforced by the module POMs (no JavaFX or JDBC dependency in core).

| Module | Packages | Allowed dependencies |
| --- | --- | --- |
| `softman-core` (`elrh.softman.core`) | `elrh.softman.logic`, `elrh.softman.utils` | commons-lang3, Lombok, SLF4J only — **no JavaFX, no JDBC** |
| `softman-db` (`elrh.softman.db`) | `elrh.softman.db` | core + sqlite-jdbc + ORMLite |
| `softman-desktop` (`elrh.softman.desktop`) | `elrh.softman` (main class `Softman`), `elrh.softman.gui.*` | core + db + JavaFX and UI libraries |

### Runtime wiring

```mermaid
graph TD
    A[Softman.java<br/>JavaFX Application] --> B[MainLayout<br/>BorderPane]
    A --> C[AssociationFactory<br/>world generation]
    A --> P[SqliteGameRepository<br/>load on start / save on exit]
    B --> D[GUI frames / tabs / tiles / tables]
    D --> E[World<br/>instance-scoped façade]
    C --> E
    P --> E
    E --> F[ClockManager]
    E --> G[UserManager]
    E --> H[League / Club / Team / Player / Match / Lineup]
    E --> I[SimulationController → SimulationService<br/>JavaFX Service calls World.advanceTo]
    I --> J[MatchSimulator]
    J --> K[SimUtils / StatsUtils]
    P --> L[GameDatabase → OrmLite DAOs<br/>schema in TableConfigs]
    L --> M[(sav/game-career.db)]
    A --> N[SqliteNameSource] --> O[(softman.db — names)]
```

### Package map

| Module | Package | Contents |
| --- | --- | --- |
| desktop | `.` | `Softman` — JavaFX `Application` entry point, active `World` owner, game setup/teardown, theme switch and persistence |
| desktop | `gui` | `MainLayout` (BorderPane root) |
| desktop | `gui.frame` | `MenuFrame`, `FocusFrame`, `ContentFrame` (+ `Screen` enum for navigation), `ActionFrame` |
| desktop | `gui.kit` | `Cards`, `Tables`, `Ratings`, `Icons`, `Images`, `Layouts`, `Tokens` — shared UI component and styling factories |
| desktop | `gui.tab` | `ClubTab`, `MatchTab`, `TeamTab`, `PlayerTab`, `LineupTab`, `StandingsTab`, `StatsTab` |
| desktop | `gui.tile` | `ClubInfoTile`, `CalendarTile`, `MonthCalendarTile`, `ScheduleRowTile`, `MatchHeaderTile`, `BoxScoreTile`, `LineupTile`, `LineupRowTile`, `PlayerChip`, `LineupPlayerTile`, `DefenseTile`, `PlayerInfoTile`, `PlayerAttributesTile` |
| desktop | `gui.table` | `LeagueStadingsTable`, `TeamPlayersTable`, `StatsTable` |
| desktop | `gui.sim` | `SimulationController`, `SimulationService` |
| desktop | `gui.utils` | `FormatUtils`, `GUIUtils`, `InfoUtils` |
| db | `db` | `GameDatabase` (connection + DAOs), `TableConfigs` (the whole schema), `SqliteGameRepository`, `SqliteNameSource`, `LocalDatePersister`, and persistence-only rows including `GameMeta` and `PlayByPlayBlock` |
| core | `logic` | `World`, `MatchSimulator`, `AdvanceResult`, `DayMatchSimulation`, `Result` (a `record`) |
| core | `logic.commands` | `Command` (sealed records the GUI sends: `SetLineup`, `Substitute`, `ChangePosition`, `DpPlayDefenseForFlex`, `StartMatch`, `PlayMatch`), `CommandHandler` (validates and executes them, owns the live `MatchSimulator` of each match) |
| core | `logic.events` | `MatchEvent` (sealed typed match events, each rendering its play-by-play text) |
| core | `logic.core` | `League`, `Club`, `Team`, `Player`, `Match`, `Lineup` |
| core | `logic.core.data` | `AbstractEntity` + plain data holders: `ClubInfo`, `LeagueInfo`, `TeamInfo`, `LineupInfo`, `MatchInfo`, `MatchPlayByPlay`, `PlayerInfo`, `PlayerAttributes`, `PlayerRecord`, `PlayerStats` |
| core | `logic.core.stats` | `Standing`, `BoxScore`, `LeagueStats` |
| core | `logic.managers` | `ClockManager`, `UserManager` |
| core | `logic.enums` | `PlayerPosition`, `PlayerLevel`, `PlayerGender`, `MatchStatus`, `StatsType`, `StatsCategory`, `ActivityType`, `PAOutcome` |
| core | `logic.interfaces` | `IFocusedClubListener`, `IFocusedTeamListener`, `IConfirmationPrompt`, `IGameRepository`, `INameSource`, `ISubstitutionStrategy` |
| core | `logic.strategy` | `RandomSubstitutionStrategy`, `PreferSubstitutionStrategy` (abstract) with `PreferAttributesSubstitutionStrategy`, `PreferStatsSubstitutionStrategy`, `PreferYoungSubstitutionStrategy` |
| core | `utils` | `Constants`, `ErrorUtils`, `SimUtils`, `StatsUtils`, `Utils` |
| core | `utils.factory` | `AssociationFactory`, `ClubFactory`, `TeamFactory`, `PlayerFactory` |

### Cross-cutting patterns

- **Commands in, events out** — the GUI changes game state only through `World.execute(Command)`. `CommandHandler` validates each command (ownership of the team, complete lineup, match not finished, defense set before a play) and returns a `Result`; `World.getLiveSimulator(matchId)` returns the simulator holding the in-progress state. `MatchSimulator` records structured `MatchEvent` types and values; descriptions are rendered using current player and team names.
- **Instance-scoped `World` façade** — `World` owns clubs, leagues, teams, players, matches, the clock (`ClockManager`) and user focus (`UserManager`). Core classes receive `World` (or the value they need, such as the current year) explicitly — there are no singletons in `softman-core`. `World.advanceTo(date)` runs the explicit day tick synchronously and returns an `AdvanceResult`; `confirmNextDay()` asks the `IConfirmationPrompt` when the current day is unfinished, so no `testMode` flag is needed.
- **Desktop shell singletons** — `Softman` holds the active `World` and replaces it with a fresh instance on New game / Load game; GUI frames and tabs in `softman-desktop` still expose `getInstance()` and re-bind to the active `World` in `MainLayout.setUp()`.
- **`Result` record** — `(boolean ok, String message)` returned from most mutating operations instead of exceptions; `ErrorUtils.handleException()` converts throwables into it. `World.advanceTo()` returns an `AdvanceResult` that wraps a `Result` with the day and match counts.
- **Domain / data split** — rich domain objects (`Player`, `Team`, …) wrap plain Lombok data holders in `logic.core.data` that extend `AbstractEntity` (only `getId()` + `equals`/`hashCode`).
- **Ports & adapters at the edges** — core defines the ports in `logic.interfaces`. `Softman.setupGame()` wires `SqliteGameRepository` (`IGameRepository`) and `SqliteNameSource` (`INameSource`); `Softman.setupStage()` creates `SimulationController` and wires `InfoUtils::confirm` (`IConfirmationPrompt`). The `ISubstitutionStrategy` implementations are `RandomSubstitutionStrategy` and its `PreferSubstitutionStrategy` subclasses.
- **Snapshot persistence** — `SqliteGameRepository` writes the whole world in a transaction to a fresh database and then replaces the previous save. Loads open saves read-only and check `GameMeta.SCHEMA_VERSION`. A save with an incompatible schema is replaced on the next save; other load failures block overwriting until a successful load. The load failure is logged and repeated when it blocks a save. Nothing touches the database during simulation. Each match's play-by-play is stored as a versioned zlib-compressed block containing event IDs, order, types and structured values, not rendered text. Active matches persist their count, runners, earned-run reconstructions, batting order and match RNG state.
- **Schema lives outside the domain** — OrmLite `DatabaseTableConfig`s are built by hand in `softman-db/TableConfigs`, so no persistence annotations leak into core. JPMS opens `logic.core.data`, `logic.core.stats` and `db` only to `ormlite.jdbc` for reflective field access; core has no dependency on OrmLite.
- **Integer identity** — SoftMan uses positive 64-bit IDs generated by a thread-safe sequence per world instead of UUID identifiers. The next value is saved and restored; IDs are unique within a world, not across saves. Using UUIDs for internal identifiers would bloat the database and cannot be justified in the single-player nature of this project. Managers use `LinkedHashMap<Long, …>` to keep insertion order stable.
- **Seeded RNG** — `World` owns one `RandomGenerator` (`SplittableRandom`) seeded from a stored `long` (`World.getSeed()`, `World()` draws it with `SecureRandom`, `restoreSeed` on load). Per-match `MatchRandom` generators come from `World.getMatchRandom(matchId)`, derived from the world seed and match ID; their current state is saved for active matches. Generators are passed explicitly into simulation and factory code.
- **Observer** — `UserManager` broadcasts focused-club/focused-team changes to registered tabs (`IFocusedClubListener` / `IFocusedTeamListener`).
- **GUI kit** — screens are composed from `gui.kit` factories on AtlantaFX `NordLight`/`NordDark` (starts light on first run, runtime toggle via Settings → Dark Theme / Light Theme, persisted via `java.util.prefs.Preferences`); tab navigation goes through `ContentFrame.switchTo(Screen)`. Every tab sits in a fit-to-size `ScrollPane` (scrollbars only below the content's min size); `MainLayout` carries `sm-compact`, a tighter control density.
- **Club logos** — the desktop loads smoothly resized images for their display sizes and keeps a bounded in-memory cache; calendar logos are reloaded at the available size as the layout changes.
- **Club uniforms** — `ClubInfo` holds separate immutable home and away `Uniform` records for male and female teams, shared by a club's teams of that gender. `ClubSpec` combines the club colour with a curated secondary logo colour and chooses styles using the world RNG. `gui.kit.Uniforms` draws front/back vector previews with curved garment outlines, colour-derived shading and seams; the match header uses the same artwork for each team's current home or away jersey. `UniformEditorDialog` keeps edits local until `SetUniform` passes core ownership and gender validation. Garment colours are stored RGB data, not theme colours; preview surfaces and captions use theme tokens.
- **Two databases** — read-only `softman.db` (name pools, seeded from `names.sql`) and the save file `sav/game-<id>.db` — a single slot today, `sav/game-career.db`.

## Conventions

- **Language** — Java 27 source/target; modern Java features (records, sealed types, pattern matching) are used.
- **Naming** — Interfaces are prefixed `I` (`IGameRepository`); GUI classes are suffixed by role (`*Tab`, `*Tile`, `*Frame`, `*Table`); factories live in `utils.factory`; utility classes are named `*Utils`.
- **Instance-scoped core, no DI framework** — `softman-core` has no singletons; `World` (or the needed value) is passed explicitly by constructor or method parameter. GUI frames and tabs in `softman-desktop` expose `getInstance()` and read the active `World` from `Softman.getWorld()`. No DI framework is used.
- **Errors** — Mutating operations return `Result(ok, message)`; exceptions are converted via `ErrorUtils.handleException(source, ex)` and assertions via `ErrorUtils.raise(msg)`.
- **Commands** — GUI code changes game state only through `World.execute(Command)`; never call `Lineup`, `Team` or `MatchSimulator` mutators directly from `softman-desktop`. Queries (reads) may use the domain objects directly.
- **Lombok** — Explicit imports only (`import lombok.*` breaks javac 27 on `var`); logging uses `@Slf4j` with the logger field renamed to `LOG` in `lombok.config`.
- **Core purity** — `softman-core` has no JavaFX or JDBC dependencies; domain classes carry no persistence annotations (schema lives in `TableConfigs`).
- **JPMS** — each Maven module declares `module-info.java`; exported packages define the cross-module API, and JavaFX runs as a named module.
- **Randomness** — no `new Random()` or `Math.random()` in `softman-core`; take the world RNG (`World.getRandom()`) or the per-match generator (`World.getMatchRandom(matchId)`) as a parameter.
- **GUI** — Plain Java with no FXML; UI is built via `gui.kit`, hex colours live only in the `.root` token block of `softman.css`, `sm-` prefixed style classes are mirrored in `Tokens`, and layout avoids pixel positioning (history: [docs/archive/2026-javafx-gui-update.md](./docs/archive/2026-javafx-gui-update.md)).
- **Working directory** — Runtime paths (`softman.db`, `sav/`, `log/`) resolve relative to the repo root; surefire and `javafx-maven-plugin` set `workingDirectory` to `${project.basedir}/..`.
- No linters/formatters, git hooks, CI or containers are configured.

## Quick Commands

| Action | Command |
| --- | --- |
| Full build | `mvn clean install` |
| Fast compile check | `mvn -pl softman-desktop -am compile` |
| Rebuild all (fallback for stale-module errors) | `mvn clean -pl softman-desktop -am compile` |
| Run (quiet Maven output) | `mvn -q -pl softman-desktop -am javafx:run` |
| Debug (JDWP :8000, waits for the debugger) | `mvn -pl softman-desktop -am javafx:run@debug` |

Normal launches use `-q` to hide Maven INFO and WARNING messages, including OrmLite's filename-based automatic-module warning. Maven errors and application logging remain visible. Omit `-q` when diagnosing build or launch problems.

Local Maven build cache (`.mvn/maven-build-cache-config.xml`) is enabled by default: unchanged modules restore compiled classes/artifacts from `~/.m2/build-cache/` and skip the compile step. Keep `-am` with `-pl` to ensure fresh module resolution (cache will be used if no changes since last build). Use `clean` or `-Dmaven.build.cache.enabled=false` to force re-build w/o cache only when stale-module errors appear.

Windows PowerShell 5.1 output redirection rules are in [AGENTS.md](./AGENTS.md#build-and-shell).

## Data Model

### Domain entities

Entities use 64-bit integer IDs allocated within their world.

- **Club** → owns many **Team**s (one per `PlayerLevel` + squad letter A/B/C), has money (`START_FUNDS = 100 000`), city, stadium, logo, a colour stored as a hex string (`#ADD8E6`) rather than a JavaFX `Color`, and male/female home/away uniforms.
- **Uniform** → immutable RGB colours for cap, jersey primary/secondary, pants, socks, belt, shoes, back number and name/front lettering; plain, pinstripe, side-panel, outlined or contrasting-sleeve jersey; chest logo or club name (two-word names appear on two lines); full pants, 3/4 pants or above-knee shorts. Shorts are available only for female teams, including girls' teams, and show knee-high socks and a neutral mannequin leg. The front/back preview uses sample `NAME` / `27`. The club tile uses toggle buttons to select gender and home/away kit; only the user's club shows the editor. Save applies the draft, Cancel discards it. Colour pickers store opaque RGB values; secondary and sock controls are disabled when their styles hide them.
- **Team** → 20 generated **PlayerInfo**s + a `defaultLineup`; belongs to a `LeagueInfo`.
- **Player** → `PlayerInfo` (name, gender, birth year, jersey #, portrait) + `PlayerAttributes` + per-match `PlayerStats` lines; season, league and career totals are derived from them. Stats record batting, fielding and pitching appearances separately, plus outs pitched.
- **League** → teams, matches, `Standing` map (keyed by team ID); knows `leagueAbove` / `leagueBelow` for promotion/relegation.
- **Match** → `MatchInfo` + away/home `Lineup` (`null` while `SCHEDULED`; created when the match starts, using the managed team's default lineup for manual play and reassessed lineups for other teams) + `BoxScore` + `MatchPlayByPlay` list.
- **Lineup** → 9 batting spots + 10th non-batting FLEX spot (`ArrayList<PlayerRecord>` per spot to model substitutions) + up to 8 substitutes (7 when DP/FLEX is used, 17-player lineup card cap); implements WBSC 3.2.4 / 3.2.5 DP, FLEX and OPO rules with `flexActive`, `flexInDpSpot`, `dpReEntered` and `flexReEntered` persisted on `LineupInfo`.

### Player attributes (16, all `1..100`, randomly rolled)

`battingPower`, `swingControl`, `pitchEvaluation`, `pitchingSpeed`, `ballControl`, `pitchVariety`, `fieldingReach`, `gloveControl`, `throwControl`, `strength`, `speed`, `endurance`, `recovery`, `talent`, `dedication`, `luck`, plus mutable `fatigue` (0–100).

Derived: `battingSkill`, `pitchingSkill`, `fieldingSkill`, `physicalSkill`, `total`.

### Persisted tables (`TableConfigs`)

`softman_club_info`, `softman_league_info`, `softman_team_info`, `softman_lineup_info`, `softman_match_info`,
`softman_match_pbp`, `softman_player_info`, `softman_player_attributes`, `softman_player_record`,
`softman_player_stats`, `softman_standing`, `softman_team_player`, `softman_lineup_spot`,
`softman_box_score`, `softman_training`, `softman_game_meta`.

`softman_match_pbp` holds one compressed block per match with events. Join/snapshot rows (`TeamPlayerRow`, `LineupSpotRow`, `BoxScoreRow`, `TrainingRow`) and save-file metadata (`GameMeta`: schema version, save date, clock dates, user focus, world seed, next ID) have no domain counterpart.

`softman_club_info` stores `homeUniform`, `awayUniform`, `womenHomeUniform` and `womenAwayUniform` through
`UniformPersister`, using a versioned, validated string rather than Java object serialization. Save schema 16 rejects older saves; the existing
incompatible-schema policy permits replacement on the next save.

## Game Flow

Entry points: `Softman` (JavaFX `Application`), `AssociationFactory.populateAssociation()` (world generation), `SqliteGameRepository` (save/load) with the schema in `TableConfigs`.

1. `Softman.setupGame()` → installs `SqliteNameSource` and `SqliteGameRepository`, then **loads `sav/game-career.db` if it exists**. World generation runs when there is no save file or the load fails; a failed load is reported. The new game replaces a save with an incompatible schema on the next save; other load failures prevent overwriting it.
2. `AssociationFactory.populateAssociation()` → registers 30 hardcoded clubs, creates three men's leagues with 12 teams each: "1st League Men" ("A" teams of clubs 1-12), "2nd League Men" ("A" teams of clubs 13-24) and "3rd League Men" ("A" teams of clubs 25-30 plus "B" teams of clubs 1-6; "B" teams start in tier 3). Each team gets 20 random players and each league schedules its season. Forces the user onto `CLUB01`, which plays "A" in 1st league and "B" in 3rd league. Women and junior leagues remain commented out.
3. `Softman.setupStage()` creates `SimulationController` and wires the confirmation prompt, then `MainLayout.setUp()` builds the UI. The game starts on the initial or loaded date.
4. User advances time with **Next day** / **Simulate until** in `ActionFrame` → `SimulationController` → `SimulationService` (JavaFX `Service` calling `World.advanceTo(date)`; each day's matches are simulated in parallel by `DayMatchSimulation` on `ForkJoinPool`) → progress spinner.
5. Matches can also be played in `MatchTab` — *Simulate pitch*, *Simulate PA*, *Simulate inning*, *Simulate game* — with manual substitutions / position changes for the user's team between plate appearances. `ScheduleRowTile` rows offer simulate / play / view icon buttons.
6. Closing the window by any route (title bar, Esc key, or Game → Exit via `Softman.requestClose()`) passes through the stage's close-request handler (`Softman.onCloseRequest`, where the quit confirmation belongs; currently disabled) and ends in `Softman.stop()` → `saveGame("career")`, which writes the whole world to a fresh database in one transaction.

### Season structure

- The clock starts on `Constants.START_DATE` (1 April). Each season runs from the first whole weekend of April to the last whole weekend of September of the league's year.
- `getTotalRounds() = (teams - 1) * 2` → **22 playing weeks** for 12 teams. Each week has a Saturday+Sunday doubleheader (one team hosts both games) and one Wednesday game; 44 + 22 = 66 games per team. Every pair meets 6 times (3 home, 3 away).
- Circle-method pairings: the first go (weeks 1-11) pairs teams per round, the second go repeats them with home/visitor mirrored. Wednesday pairings use the round half a go ahead (round 6 of 11), so they differ from the weekend before, the weekend after and the same week.
- Home/away: weekend and Wednesday games are oriented separately. In the first go each pair's host is chosen greedily so that a team that was away in its previous weekend (or Wednesday) hosts now; ties are random. The second go is the mirror, so each pair still hosts 3 of its 6 games. Alternation is best effort, not guaranteed every week.
- Summer break: the weekends in the span minus 22, placed directly before the first Wednesday of August, so games resume then. Wednesdays come after the weekend before the break and before the weekend after it, so all games stay inside the season window.
- At each 1 January `recreateLeagues()` decides promotion/relegation top-down (the last 2 teams of each league go down, the best 2 of the league below come up; a club's "A" and "B" teams never end up in the same league), creates the new leagues, relinks `leagueAbove` / `leagueBelow` between them and schedules them (the user's focused league is refreshed).
- Standings points = `wins * 2 + loses` (participation point per loss); tiebreak: points → games → run diff → RF → RA.

### Match simulation model (`MatchSimulator` + `SimUtils`)

- Each pitch resolves the zone, batter's swing, contact and count. A fair ball is a fly or grounder toward a fielder, followed by a hit, out or error. On an error, the batter and all runners advance one to four bases, with each additional base less likely. Runners may steal, be caught stealing, advance on wild pitches or passed balls, or tag up on a fly out.
- Mercy rules implemented (15/10/7 run margins by inning, walk-off after 7). A walk-off ends on the deciding run: extra runs don't count, and the batter is credited with a single (deciding runner from 2nd/3rd) or at most a double (from 1st). Over-the-fence home runs count every run.
- Box score, hits, errors, pitch counts and batting/pitching/fielding stat lines are produced in memory. A batting appearance includes anyone in a batting spot, including a pinch runner; a fielding or pitching appearance is recorded when the player takes the field for a play. Pitching innings count outs while the player pitches, independently of other fielding positions. Inherited runs are charged to the responsible pitcher. Earned runs are determined at the end of each half-inning or game by reconstructing play without errors and passed balls. Each pitching stint has its own reconstruction, starting from the actual outs and runners; inherited runners retain their responsible pitcher's reconstruction. Hits advance runners by the credited bases, plus actual extra advances when their starting bases match. Walks and hit batters force runners, wild pitches advance them, and steals and tag-ups count only from the same actual and reconstructed base. A caught stealing removes a reconstructed runner only when those bases match. Team unearned runs are not tracked. Wins go to an eligible starter who pitched when the team took its lasting lead, or otherwise to the relief pitcher at that lead change; if the starter is ineligible while on the mound at the lasting lead change, the most effective reliever (lowest runs per out, tie-break most outs) gets the win. Losses go to the pitcher responsible for the lasting go-ahead run. Saves go to a different finishing reliever who entered with a lead and meets a save condition (lead of three or less, tying run within two batters, or enough innings pitched); the long-outing threshold is three innings, or two in games of five innings or fewer. Holds and blown saves are not tracked.
- Every play is emitted as a typed `MatchEvent` (`MatchSimulator.emit`) and stored in `Match.playByPlay` as an event kind and structured values. Play-by-play is collected for auto-simulated matches too; `MatchTab` renders it with `Match.getPlayByPlayText(World)` on each refresh. The batting and pitching stats printout is computed on demand from the match lineups and appended for finished matches; the pitching summary shows a W/L/S decision column before IP and ERA after IP.
- In-game substitutions: each team's `TeamInfo.substitutionStrategy` (`SubstitutionStrategyType`: `RANDOM`, `PREFER_ATTRIBUTES`, `PREFER_STATS`, `PREFER_YOUNG`; picked at random per team by `TeamFactory` on creation) is resolved per match by `MatchSimulator`; the strategy decides for AI teams and for the user's team during auto-simulation, otherwise the user substitutes manually. The `PREFER_*` strategies pinch hit for a batter with 0 H/BB/HP after 2 PAs, with odds of 1/3, 2/3, then 100% for each further PA; the replacement is the best available by batting skill, current-season AVG, or youngest age (ties random). Pinch runners and defense use the random logic. Defense is re-settled automatically if a lineup becomes invalid.
- Before a match starts, each automated team ranks its full roster using the same strategy criteria and fills its starters and bench in that order. Ties are random, as is the decision to use DP/FLEX. The best pitcher among the selected starters pitches; other defensive positions are random. When a match is opened for manual play, the managed team's default lineup is kept; direct simulation reassesses both teams. Match lineups do not change the default lineups.
- Randomness: every roll uses the generator passed in (per-match from `World.getMatchRandom`, or the world RNG for factories). `StatsUtils` mutates player fatigue during simulation, so re-simulating the same players does not reproduce results.
- Fatigue increases per `ActivityType` after a match and recovers each new day.

## Feature Status

Known bugs in the features below are tracked in [.creed/BACKLOG.md](./.creed/BACKLOG.md).

### Implemented

- World generation: 30 clubs, teams, procedurally-named players with portraits.
- Men's and women's home/away club uniforms with seeded styles, club/logo-based colours, front/back previews and an ownership-checked editor in the club tile.
- Season scheduling (22 playing weeks, 12 teams per league, weekend doubleheaders plus Wednesday games).
- Three men's leagues with promotion/relegation between neighbouring tiers at each 1 January.
- League switcher in the app bar (`FocusFrame`): choosing a league selects the user's team in it; `StandingsTab` and `ClubTab` follow the displayed league.
- Full match simulation with play-by-play text, box score, mercy rules, substitutions, WBSC 3.2.4 / 3.2.5 DP/FLEX/OPO rules.
- Batting / pitching / fielding statistics tracking, including pitcher W/L/S; AVG / SLG / IP / ERA / FLD computation; per-match, per-season (league and team rows) and per-league-tier totals. ERA is earned runs normalized to a seven-inning game and appears to two decimals in finished-match and player pitching statistics.
- Statistics centre (`StatsTab`): individual and team views share batting, fielding and pitching columns with `PlayerTab`. Both default to the focused team and current season. Team stats list every team in the selected league and season, with the focused team selected when present. Games come from standings, other counts sum player lines, and rates use the summed counts. SLG is `(H + 2B + 2 × 3B + 3 × HR) / AB`.
- Individual stats require a role appearance and filter by league, optional team and season. Player names link to `PlayerTab` without changing the focused team. *Overall* spans all seasons at the selected league level and tier. *Qualified* defaults on: at least 2.1 PA per completed team game for batting, or 2⅓ innings (seven outs) per game in the displayed defensive role. Only team seasons with an appearance in that role count toward the threshold.
- League standings with promotion/relegation ordering helpers.
- Player fatigue gain and daily recovery.
- Lineup editor with validation (no duplicate players across starters and substitutes, no duplicate positions), persisted per team.
- Defensive field visualisation, player rating bars, roster tables, daily calendar/schedule.
- Team tab: the left half shows a month calendar (Monday-first weeks, January to December of the current year) with matches and scheduled trainings. Cells are two thirds as high as wide. The right half shows the roster.
- Match days use the host club's colour, the opponent's logo fills the cell with the day number overlaid, and the opponent's name shows on hover. Today's cell has a thick ring that contrasts with its background. Click any match to open a preview with links to previous meetings this season and a button. For a scheduled match the button starts it, enabled only on game day. For live and finished games it opens the Match tab.
- Training scheduling — `ScheduleTraining` / `CancelTraining` commands (managed team, today or later, current year, not on a match day). The calendar selects a day by clicking it and changes its training via the *Schedule training* / *Cancel training* buttons. A training runs when the clock leaves its day; `World.conductTraining` is a stub that applies `increaseFatigue(ActivityType.TRAINING)` to all team players. Trainings persist in `softman_training`.
- Time control: next day, simulate-until-date, simulate single inning, day/round browsing, spinner + background simulation.
- **Save / load** — the persisted world (clubs including uniforms, leagues, teams, players, lineups, matches, box scores, play-by-play, standings, clock and user focus) is saved through `SqliteGameRepository` in a single transaction and loaded from SQLite. Save schema 16 does not load older saves. Auto-load on start, auto-save on exit, plus Game → New game / Load game / Save game (all refresh the UI via `MainLayout.setUp()`).
- GUI on AtlantaFX + Ikonli with a light/dark theme toggle.

### Partially implemented

| Feature | State |
| --- | --- |
| Multi-league / multi-tier pyramid | Three men's leagues are live in `AssociationFactory.createLeagues()`; women and junior leagues stay **commented out** for start-up speed |
| Promotion / relegation | Live between the three men's leagues (`leagueAbove` / `leagueBelow` relinked on each 1 January). A club's "A" and "B" teams never share a league: a team is skipped for promotion if its partner plays in the upper league or higher, and skipped for relegation if its partner plays in the lower league |
| Multi-season progression | `recreateLeagues()` creates a fresh league and schedule each 1 January for the new year; rosters carry over unchanged |
| Save slots | One fixed slot, `Constants.DEFAULT_GAME_ID = "career"`; no file picker, no multiple saves |
| Career statistics | `PlayerTab` has batting, fielding and pitching tabs for season and career views; pitching includes W/L/S. Match and career rows require an appearance in that role, while the season total remains visible. Career shows per-season rows by league and team, plus a total per league level and tier |
| Standings UI | `StandingsTab` still contains temporary "MOCK Play league" / "MOCK Play round" buttons, now wired to `SimulationController.advance()` (31 Oct) and to the day after the next match day from `World.findNextMatchDay()` |
| `MatchTab` refresh | Works, but refreshes the whole schedule after every play |
| About dialog | `MenuFrame` item exists with an empty handler |

### Not implemented

- **Training** — only the scheduling and fatigue stub exist (see Feature Status above); no attribute adjustments from training yet.
- **Transfer market** tab — a "coming soon" placeholder; no contracts, wages, scouting or trading despite `money` existing on clubs.
- **Club selection** — user is force-assigned `CLUB01`.
- **Player aging / development / retirement** — age is computed, but nothing changes attributes over time.
- **Finance model** — `START_FUNDS` is set and displayed, never spent or earned.
- **AI roster management** — CPU teams do not change their rosters.
- **Playoffs / cups / international competition** — none.
- Fullscreen mode, custom window chrome, and exit confirmation are all commented out ("before going live").

## Repository Layout and Resources

```text
SoftMan/
├── .mvn/                   # Maven core extensions (maven-build-cache-extension) and build cache config
├── pom.xml                 # parent POM: modules, dependencyManagement, plugin config
├── lombok.config           # log field renamed to LOG
├── names.sql               # seed data for the softman.db name pool
├── softman.db              # read-only name-pool DB
├── softman-core/           # src/main (see Package map)
├── softman-db/             # src/main only, package elrh.softman.db
├── softman-desktop/        # src/main (Softman + gui.*, resources below)
├── docs/                   # archive/ (2026-javafx-gui-update.md, 2026-architecture-changes.md), screenshots/old
├── .github/instructions/   # gui.instructions.md (applies to softman-desktop/**)
├── .agents/skills/         # AgentCreed skills
├── .creed/                 # BACKLOG.md (pending work, known bugs), SUGGESTIONS.md (agent instruction findings), JOURNAL.md (decisions and lessons)
├── sav/, log/              # runtime output, gitignored
└── */target/               # build output
```

| Path | Contents |
| --- | --- |
| `docs/` | Project documents: `archive/` (historical plans) and `screenshots/old/`; index in [docs/README.md](./docs/README.md) |
| `softman-desktop/src/main/resources/css/softman.css` | `sm-*` token layer over AtlantaFX NordLight/NordDark |
| `softman-desktop/src/main/resources/img/faces/` | AI-generated portraits (`m*` / `f*`) |
| `softman-desktop/src/main/resources/img/teams/` | AI-generated club logos as 300×300 transparent PNGs |
| `softman-desktop/src/main/resources/img/vecteezy/` | field, blank avatars |
| `softman-desktop/src/main/resources/img/` | `ball.png` (menu brand), `stadium.jpg` (CSS background) |
| `softman-desktop/src/main/resources/logback.xml` | INFO level → console + `log/softman.log` |
| `names.sql` | first/last names seeding `softman.db` |
| `log/`, `sav/` | Runtime folders resolved against the repo root; `log` is auto-created by Logback and `sav` by `GameDatabase` |
