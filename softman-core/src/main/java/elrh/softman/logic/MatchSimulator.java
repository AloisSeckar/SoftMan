package elrh.softman.logic;

import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.Team;
import elrh.softman.logic.core.data.PlayerInfo;
import elrh.softman.logic.core.data.PlayerRecord;
import elrh.softman.logic.core.data.PlayerStats;
import elrh.softman.logic.core.data.MatchPlayByPlay;
import elrh.softman.logic.core.Match;
import elrh.softman.logic.events.MatchEvent;
import static elrh.softman.logic.events.MatchEvent.Type.*;
import elrh.softman.logic.enums.PAOutcome;
import elrh.softman.logic.enums.PlayerPosition;
import elrh.softman.logic.enums.StatsType;
import static elrh.softman.logic.enums.MatchStatus.*;
import static elrh.softman.logic.enums.PlayerPosition.*;
import static elrh.softman.logic.enums.StatsType.*;
import elrh.softman.logic.core.stats.BoxScore;
import elrh.softman.logic.core.data.PlayerAttributes;
import elrh.softman.logic.interfaces.ISubstitutionStrategy;
import elrh.softman.utils.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class MatchSimulator {

    // the user substitutes for this team, the strategy only takes over during auto-simulation
    @Setter
    private Long managedTeamId;

    private boolean autoSimulation = false;

    private final World world;
    private final Match match;
    private final MatchRandom random;
    private final ISubstitutionStrategy awayStrategy;
    private final ISubstitutionStrategy homeStrategy;

    private final BoxScore boxScore;
    private Lineup awayLineup;
    private Lineup homeLineup;
    
    private boolean inningStart = true;
    @Getter
    private boolean halfInningStart = false;
    @Getter
    private int inning = 1;
    @Getter
    private boolean top = true;
    @Getter
    private int outs = 0;
    @Getter
    private int balls = 0;
    @Getter
    private int strikes = 0;
    @Getter
    private boolean plateAppearanceInProgress;
    private int awayBatter = 1;
    private int homeBatter = 1;
    private Lineup battingLineup;
    private Lineup fieldingLineup;

    private PlayerRecord batter;
    private PlayerAttributes batterAttr;
    private PlayerRecord pitcher;
    private PlayerAttributes pitcherAttr;

    @Getter
    private PlayerRecord base1;
    @Getter
    private PlayerRecord base2;
    @Getter
    private PlayerRecord base3;
    private final Map<Long, Long> runnerPitchers = new HashMap<>();
    private final Map<Long, Long> activePitchers = new HashMap<>();
    private EarnedRunTracker earnedRuns = new EarnedRunTracker();

    private record PitcherRef(Long teamId, Long playerId) { }

    private record PitcherEntry(int lead, int runnersOnBase) { }

    private static final class LeadDecision {
        private Long pitcherId;
        private Long losingPitcherId;
        private boolean takenByStarter;

        private void clear() {
            pitcherId = null;
            losingPitcherId = null;
            takenByStarter = false;
        }
    }

    public MatchSimulator(World world, Match match) {
        this.world = world;
        this.match = match;
        var state = match.getMatchInfo();
        this.random = state.isSimulationStatePresent()
            ? new MatchRandom(state.getSimulationRandomState()) : world.getMatchRandom(match.getId());
        this.awayStrategy = strategyOf(match.getMatchInfo().getAwayTeamId());
        this.homeStrategy = strategyOf(match.getMatchInfo().getHomeTeamId());
        awayLineup = match.getAwayLineup();
        homeLineup = match.getHomeLineup();
        boxScore = match.getBoxScore();
        restoreActivePitchers();
        if (match.isActive()) {
            restoreState();
        }
    }

    private void restoreActivePitchers() {
        boolean eventTop = true;
        for (var play : match.getPlayByPlay()) {
            var event = play.event();
            switch (event.type()) {
                case HALF_INNING_START -> eventTop = Boolean.parseBoolean(event.data().get(1));
                case PITCHER_ENTRY -> activePitchers.put(
                    Long.valueOf(event.data().get(1)), Long.valueOf(event.data().get(0)));
                case PITCHER_UP -> {
                    var teamId = eventTop ? match.getMatchInfo().getHomeTeamId() : match.getMatchInfo().getAwayTeamId();
                    activePitchers.put(teamId, Long.valueOf(event.data().get(0)));
                }
                default -> { }
            }
        }
    }

    private ISubstitutionStrategy strategyOf(Long teamId) {
        return world.getTeamById(teamId).getTeamInfo().getSubstitutionStrategy().create(random);
    }

    private void saveState() {
        var state = match.getMatchInfo();
        state.setSimulationStatePresent(true);
        state.setSimulationRandomState(random.getState());
        state.setSimulationInning(inning);
        state.setSimulationTop(top);
        state.setSimulationInningStart(inningStart);
        state.setSimulationHalfInningStart(halfInningStart);
        state.setSimulationOuts(outs);
        state.setSimulationBalls(balls);
        state.setSimulationStrikes(strikes);
        state.setSimulationAwayBatter(awayBatter);
        state.setSimulationHomeBatter(homeBatter);
        state.setSimulationPlateAppearanceInProgress(plateAppearanceInProgress);
        state.setSimulationBase1(base1 == null ? null : base1.getId());
        state.setSimulationBase2(base2 == null ? null : base2.getId());
        state.setSimulationBase3(base3 == null ? null : base3.getId());
        state.setSimulationBase1Pitcher(responsiblePitcherId(base1));
        state.setSimulationBase2Pitcher(responsiblePitcherId(base2));
        state.setSimulationBase3Pitcher(responsiblePitcherId(base3));
        state.setSimulationEarnedRuns(match.isFinished() ? null : earnedRuns.snapshot());
    }

    private void restoreState() {
        var state = match.getMatchInfo();
        if (!state.isSimulationStatePresent() || awayLineup == null || homeLineup == null
            || state.getSimulationInning() < 1 || state.getSimulationOuts() < 0 || state.getSimulationOuts() > 2
            || state.getSimulationBalls() < 0 || state.getSimulationBalls() > 3
            || state.getSimulationStrikes() < 0 || state.getSimulationStrikes() > 2
            || state.getSimulationAwayBatter() < 1 || state.getSimulationAwayBatter() > 9
            || state.getSimulationHomeBatter() < 1 || state.getSimulationHomeBatter() > 9
            || (state.isSimulationPlateAppearanceInProgress() && state.isSimulationInningStart())) {
            throw new IllegalStateException("Invalid active match simulation state");
        }
        inning = state.getSimulationInning();
        top = state.isSimulationTop();
        inningStart = state.isSimulationInningStart();
        halfInningStart = state.isSimulationHalfInningStart();
        outs = state.getSimulationOuts();
        balls = state.getSimulationBalls();
        strikes = state.getSimulationStrikes();
        awayBatter = state.getSimulationAwayBatter();
        homeBatter = state.getSimulationHomeBatter();
        plateAppearanceInProgress = state.isSimulationPlateAppearanceInProgress();
        battingLineup = top ? awayLineup : homeLineup;
        fieldingLineup = top ? homeLineup : awayLineup;
        base1 = findRunner(state.getSimulationBase1());
        base2 = findRunner(state.getSimulationBase2());
        base3 = findRunner(state.getSimulationBase3());
        restoreResponsibility(base1, state.getSimulationBase1Pitcher());
        restoreResponsibility(base2, state.getSimulationBase2Pitcher());
        restoreResponsibility(base3, state.getSimulationBase3Pitcher());
        earnedRuns = EarnedRunTracker.restore(state.getSimulationEarnedRuns());
        earnedRuns.validateRunners(base1, base2, base3, runnerPitchers, id -> {
            var responsible = findPitcher(id);
            if (responsible == null) {
                throw new IllegalStateException("Earned-run pitcher not found in lineup");
            }
            return responsible.getStats().getId();
        });
        if ((base1 != null && (base1 == base2 || base1 == base3)) || (base2 != null && base2 == base3)) {
            throw new IllegalStateException("A runner occupies more than one base");
        }
        if (plateAppearanceInProgress) {
            batter = battingLineup.getCurrentBatter(top ? awayBatter : homeBatter);
            pitcher = fieldingLineup.getCurrentPositionPlayer(PITCHER);
            if (batter == null || pitcher == null) {
                throw new IllegalStateException("Active plate appearance has no batter or pitcher");
            }
            batterAttr = batter.getPlayer().getAttributes();
            pitcherAttr = pitcher.getPlayer().getAttributes();
        }
    }

    private PlayerRecord findRunner(Long id) {
        if (id == null) {
            return null;
        }
        for (int order = 1; order <= Lineup.BATTING_SPOTS; order++) {
            var record = battingLineup.getCurrentBatter(order);
            if (record != null && id.equals(record.getId())) {
                return record;
            }
        }
        throw new IllegalStateException("Active runner not found in batting lineup");
    }

    private Long responsiblePitcherId(PlayerRecord runner) {
        if (runner == null) {
            return null;
        }
        var id = runnerPitchers.get(runner.getId());
        if (id == null) {
            throw new IllegalStateException("Runner has no responsible pitcher");
        }
        return id;
    }

    private void restoreResponsibility(PlayerRecord runner, Long pitcherId) {
        if (runner == null && pitcherId == null) {
            return;
        }
        if (runner == null || pitcherId == null || findPitcher(pitcherId) == null) {
            throw new IllegalStateException("Invalid runner pitcher responsibility");
        }
        runnerPitchers.put(runner.getId(), pitcherId);
    }

    private PlayerRecord findPitcher(Long id) {
        for (var spot : fieldingLineup.getPositionPlayers()) {
            if (spot != null) {
                for (var record : spot) {
                    if (record.getId().equals(id)) {
                        return record;
                    }
                }
            }
        }
        return null;
    }

    // keep simulating until the end of the match
    public void simulateMatch() {
        boolean previous = autoSimulation;
        autoSimulation = true;
        try {
            while (!match.isFinished()) {
                simulateInning();
            }
        } finally {
            autoSimulation = previous;
        }
    }

    // keep simulating until the end of current inning
    public void simulateInning() {
        boolean previous = autoSimulation;
        autoSimulation = true;
        try {
            int currentInning = inning;
            while (!match.isFinished() && inning == currentInning) {
                simulatePlay();
            }
        } finally {
            autoSimulation = previous;
        }
    }

    // simulate the remainder of the current plate appearance
    public void simulatePlay() {
        int currentInning = inning;
        boolean currentTop = top;
        do {
            simulatePitch();
        } while (!match.isFinished() && plateAppearanceInProgress
            && inning == currentInning && top == currentTop);
    }

    /** Simulates one pitch and all actions caused by it. */
    public void simulatePitch() {
        if (match.isScheduled()) {
            startMatch();
        }

        if (keepPlaying()) {
            if (!plateAppearanceInProgress) {
                setUpPlay();
            }
            if (batter != null) {
                var pitchQuality = pitcherAttr.getPitchingSkill() + random.nextInt(100);
                var hitQuality = batterAttr.getBattingSkill() + random.nextInt(100);
                var qualityFactor = hitQuality - pitchQuality;
                boolean inZone = random.nextInt(100) < 40 + pitcherAttr.getBallControl() / 4;
                boolean swing = random.nextInt(100) < (inZone
                    ? 55 + batterAttr.getSwingControl() / 4
                    : 35 - batterAttr.getPitchEvaluation() / 4);
                boolean hitByPitch = !inZone && !swing && random.nextInt(100) == 0;
                boolean completed = false;
                boolean runnerActions = false;
                boolean loosePitchEligible = false;
                pitcher.getStats().inc(PNP);
                if (hitByPitch) {
                    emit(MatchEvent.of(PITCH, "HIT_BY_PITCH"));
                    handleW(false);
                    completed = true;
                } else if (!swing && !inZone) {
                    emit(MatchEvent.of(PITCH, "BALL"));
                    if (++balls == 4) {
                        handleW(true);
                        completed = true;
                    }
                    runnerActions = true;
                    loosePitchEligible = true;
                } else if (!swing || random.nextInt(100) >= Math.clamp(65 + qualityFactor / 4, 20, 90)) {
                    pitcher.getStats().inc(PNS);
                    emit(MatchEvent.of(PITCH, swing ? "SWINGING_STRIKE" : "CALLED_STRIKE"));
                    if (++strikes == 3) {
                        handleK(swing);
                        completed = true;
                    }
                    runnerActions = true;
                    loosePitchEligible = strikes < 3;
                } else if (random.nextInt(100) < 30) {
                    pitcher.getStats().inc(PNS);
                    emit(MatchEvent.of(PITCH, "FOUL"));
                    strikes = Math.min(2, strikes + 1);
                } else {
                    pitcher.getStats().inc(PNS);
                    emit(MatchEvent.of(PITCH, "IN_PLAY"));
                    handleP(qualityFactor);
                    completed = true;
                }
                if (runnerActions && outs < 3 && keepPlaying()) {
                    handleRunnerActions(loosePitchEligible, !completed);
                }
                if (completed) {
                    wrapUpPlay();
                } else if (outs == 3 || !keepPlaying()) {
                    abortPlateAppearance();
                }
            } else {
                handleNoBatter();
                wrapUpPlay();
            }
            saveState();
        }
    }

    private void abortPlateAppearance() {
        plateAppearanceInProgress = false;
        balls = 0;
        strikes = 0;
        if (outs == 3) {
            wrapUpInning();
        }
        if (!keepPlaying()) {
            wrapUpMatch();
        }
    }

    private void handleRunnerActions(boolean loosePitchEligible, boolean allowSteal) {
        if (base1 == null && base2 == null && base3 == null) {
            return;
        }
        int loosePitch = loosePitchEligible ? random.nextInt(160) : 2;
        boolean loose = loosePitch < 2;
        var catcher = fieldingLineup.getCurrentPositionPlayer(CATCHER);
        for (int base = 3; base >= 1 && outs < 3 && keepPlaying(); base--) {
            var runner = runnerAt(base);
            if (runner == null || !allowSteal || (base < 3 && runnerAt(base + 1) != null)
                || random.nextInt(100) >= 3 + runner.getPlayer().getAttributes().getSpeed() / 20) {
                continue;
            }
            int chance = Math.clamp(55 + (runner.getPlayer().getAttributes().getSpeed()
                - catcher.getPlayer().getAttributes().getThrowControl()) / 3, 25, 90);
            boolean safe = loose || random.nextInt(100) < chance;
            setRunner(base, null);
            earnedRuns.runnerAction(runner.getId(), base, !safe);
            if (safe) {
                runner.getStats().inc(BSB);
                catcher.getStats().inc(CSB);
                emit(MatchEvent.of(RUNNER_ACTION, playerId(runner), "STOLEN_BASE", base + 1));
                if (base == 3) {
                    scoreRun(runner, false);
                } else {
                    setRunner(base + 1, runner);
                }
            } else {
                runner.getStats().inc(BCS);
                runnerPitchers.remove(runner.getId());
                catcher.getStats().inc(CCS);
                var covering = fieldingLineup.getCurrentPositionPlayer(base == 1 ? SECOND_BASE : base == 2 ? THIRD_BASE : CATCHER);
                if (covering != catcher) {
                    catcher.getStats().inc(FA);
                }
                covering.getStats().inc(FPO);
                StatsUtils.incIP(fieldingLineup);
                outs++;
                emit(MatchEvent.of(RUNNER_ACTION, playerId(runner), "CAUGHT_STEALING", base + 1));
            }
        }
        if (loose && outs < 3 && keepPlaying()) {
            boolean advanced = false;
            for (int base = 3; base >= 1 && keepPlaying(); base--) {
                var runner = runnerAt(base);
                if (runner == null || (base < 3 && runnerAt(base + 1) != null)) {
                    continue;
                }
                if (!advanced && loosePitch == 0) {
                    earnedRuns.wildPitch();
                }
                setRunner(base, null);
                emit(MatchEvent.of(RUNNER_ACTION, playerId(runner), loosePitch == 0 ? "WILD_PITCH" : "PASSED_BALL", base + 1));
                if (base == 3) {
                    scoreRun(runner, false);
                } else {
                    setRunner(base + 1, runner);
                }
                advanced = true;
            }
            if (advanced) {
                if (loosePitch == 0) {
                    pitcher.getStats().inc(PWP);
                } else {
                    catcher.getStats().inc(CPB);
                }
            }
        }
    }

    private PlayerRecord runnerAt(int base) {
        return switch (base) {
            case 1 -> base1;
            case 2 -> base2;
            case 3 -> base3;
            default -> throw new IllegalArgumentException("Invalid base: " + base);
        };
    }

    private void setRunner(int base, PlayerRecord runner) {
        switch (base) {
            case 1 -> base1 = runner;
            case 2 -> base2 = runner;
            case 3 -> base3 = runner;
            default -> throw new IllegalArgumentException("Invalid base: " + base);
        }
    }

    public boolean isBatting(Lineup lineup) {
        return lineup != null && lineup == (top ? awayLineup : homeLineup);
    }

    public int getUpcomingBatOrder(Lineup lineup) {
        return lineup == awayLineup ? awayBatter : homeBatter;
    }

    public World getWorld() {
        return world;
    }

    // PH for the upcoming batter, PR for a runner, null when the spot cannot be replaced on offense
    public PlayerPosition getOffensiveRole(Lineup lineup, int batOrder) {
        if (!isBatting(lineup) || batOrder == Lineup.FLEX_SPOT) {
            return null;
        }
        if (batOrder == getUpcomingBatOrder(lineup)) {
            return PINCH_HITTER;
        }
        var current = lineup.getCurrentBatter(batOrder);
        if (current != null && (current == base1 || current == base2 || current == base3)) {
            return PINCH_RUNNER;
        }
        return null;
    }

    public Result substitute(Lineup lineup, int batOrder, PlayerInfo player, PlayerPosition defensivePosition) {
        return substitute(lineup, batOrder, player, defensivePosition, false);
    }

    /**
     * Performs a substitution in the given lineup, handling WBSC 3.2.4 / 3.2.5 DP and FLEX transitions.
     *
     * @param lineup             lineup to modify
     * @param batOrder           1-based lineup spot (1-10)
     * @param player             entering player
     * @param defensivePosition  target position on defense (ignored on offense except when returning FLEX to spot 10)
     * @param returnFlexToSpot10 when FLEX is in the DP spot, true enters a substitute as DP and returns FLEX to spot 10
     * @return ok result or validation error
     */
    public Result substitute(Lineup lineup, int batOrder, PlayerInfo player, PlayerPosition defensivePosition, boolean returnFlexToSpot10) {
        if (!match.isActive()) {
            return new Result(false, "Substitutions are only possible during the game");
        }
        if (plateAppearanceInProgress) {
            return new Result(false, "Substitutions are only possible between plate appearances");
        }
        boolean offense = isBatting(lineup);
        int dpSpot = lineup.getDpSpot();
        boolean isFlexEnteringForDp = offense && lineup.startedWithDP() && batOrder == dpSpot
            && lineup.isFlexActive() && lineup.isCurrentFlex(player);
        boolean isFlexReturningToSpot10 = lineup.startedWithDP() && batOrder == dpSpot && lineup.isFlexInDpSpot()
            && (lineup.isStartingDp(player) || (!lineup.isStartingFlex(player)
                && (returnFlexToSpot10 || (!offense && defensivePosition == DESIGNATED_PLAYER))));
        boolean isFlexEnteringVacantSpot = !offense && batOrder == Lineup.FLEX_SPOT
            && lineup.startedWithDP() && !lineup.isFlexActive() && !lineup.isFlexInDpSpot();

        PlayerPosition position;
        if (offense) {
            if (batOrder == Lineup.FLEX_SPOT) {
                return new Result(false, "FLEX does not bat and cannot be substituted on offense");
            }
            if (lineup.isCurrentFlex(player) && batOrder != dpSpot) {
                return new Result(false, "FLEX may enter on offense only for the DP (illegal re-entry)");
            }
            position = getOffensiveRole(lineup, batOrder);
            if (position == null) {
                return new Result(false, "On offense only the upcoming batter (PH) or a runner (PR) can be replaced");
            }
            if (isFlexEnteringForDp) {
                position = lineup.getCurrentBatter(Lineup.FLEX_SPOT).getPosition();
            } else if (isFlexReturningToSpot10) {
                position = DESIGNATED_PLAYER;
            }
        } else {
            if (isFlexReturningToSpot10) {
                position = DESIGNATED_PLAYER;
            } else {
                position = defensivePosition;
                if (position == null || !lineup.getDefensivePositions(batOrder).contains(position)) {
                    return new Result(false, String.format("Select a defensive position for batting order %d", batOrder));
                }
            }
        }

        var replaced = lineup.getCurrentBatter(batOrder);
        var extraChanges = new ArrayList<PlayerRecord>();
        var result = lineup.replacePlayer(batOrder, player, position, offense, returnFlexToSpot10 || isFlexReturningToSpot10, extraChanges);
        if (result.ok()) {
            var entering = lineup.getCurrentBatter(batOrder);
            if (replaced != null) {
                if (replaced == base1) {
                    base1 = entering;
                } else if (replaced == base2) {
                    base2 = entering;
                } else if (replaced == base3) {
                    base3 = entering;
                }
                var responsible = runnerPitchers.remove(replaced.getId());
                if (responsible != null) {
                    runnerPitchers.put(entering.getId(), responsible);
                    earnedRuns.substitute(replaced.getId(), entering.getId());
                }
            }
            if (isFlexEnteringForDp) {
                emit(MatchEvent.of(FLEX_FOR_DP, playerId(entering), entering.getPosition(),
                    playerId(replaced), replaced.getPosition()));
            } else if (isFlexReturningToSpot10) {
                var flexBack = lineup.getCurrentBatter(Lineup.FLEX_SPOT);
                emit(MatchEvent.of(DP_RETURN, playerId(entering), playerId(flexBack), flexBack.getPosition()));
            } else if (isFlexEnteringVacantSpot) {
                emit(MatchEvent.of(FLEX_ENTER, playerId(entering), entering.getPosition()));
            } else {
                emit(MatchEvent.of(SUBSTITUTION, playerId(entering), entering.getPosition(),
                    playerId(replaced), replaced == null ? "" : replaced.getPosition()));
            }
            extraChanges.forEach(changed ->
                emit(MatchEvent.of(DEFENSIVE_CHANGE, playerId(changed), changed.getPosition())));
            saveState();
        }
        return result;
    }

    /**
     * Moves the DP onto defense for the FLEX (WBSC 3.2.4(b)(ii)), removing FLEX from the game and dropping the lineup to 9.
     *
     * @param lineup fielding lineup to modify
     * @return ok result or validation error
     */
    public Result dpPlayDefenseForFlex(Lineup lineup) {
        if (!match.isActive()) {
            return new Result(false, "Substitutions are only possible during the game");
        }
        if (plateAppearanceInProgress) {
            return new Result(false, "Substitutions are only possible between plate appearances");
        }
        if (isBatting(lineup)) {
            return new Result(false, "DP can only play defense for FLEX when the team is in the field");
        }
        var flexBefore = lineup.getCurrentBatter(Lineup.FLEX_SPOT);
        int dpSpot = lineup.getDpSpot();
        var extraChanges = new ArrayList<PlayerRecord>();
        var result = lineup.dpPlayDefenseForFlex(extraChanges);
        if (result.ok()) {
            var dpAfter = lineup.getCurrentBatter(dpSpot);
            emit(MatchEvent.of(DP_FOR_FLEX, playerId(dpAfter), dpAfter.getPosition(),
                playerId(flexBefore), flexBefore.getPosition()));
            for (var changed : extraChanges) {
                if (changed != dpAfter) {
                    emit(MatchEvent.of(DEFENSIVE_CHANGE, playerId(changed), changed.getPosition()));
                }
            }
            saveState();
        }
        return result;
    }

    public Result changePosition(Lineup lineup, int batOrder, PlayerPosition position) {
        if (!match.isActive()) {
            return new Result(false, "Position changes are only possible during the game");
        }
        if (plateAppearanceInProgress) {
            return new Result(false, "Position changes are only possible between plate appearances");
        }
        if (isBatting(lineup)) {
            return new Result(false, "Defensive positions can only be changed when the team is in the field");
        }
        var changes = new ArrayList<PlayerRecord>();
        var result = lineup.changePosition(batOrder, position, changes);
        if (result.ok()) {
            changes.forEach(changed ->
                emit(MatchEvent.of(DEFENSIVE_CHANGE, playerId(changed), changed.getPosition())));
            saveState();
        }
        return result;
    }

    // the defense only has to be complete when the team is about to field
    public Result checkDefense(Lineup lineup) {
        if (match.isActive() && !isBatting(lineup)) {
            return lineup.checkDefense();
        }
        return Constants.RESULT_OK;
    }

    /**
     * Starts a scheduled match with reassessed lineups, except for a manually managed team.
     * Does nothing if the match has already started.
     */
    public void startMatch() {
        if (!match.isScheduled()) {
            return;
        }
        var matchId = match.getId();
        var awayTeam = world.getTeamById(match.getMatchInfo().getAwayTeamId());
        var homeTeam = world.getTeamById(match.getMatchInfo().getHomeTeamId());
        var awayDefault = startingLineup(awayTeam, awayStrategy);
        var homeDefault = startingLineup(homeTeam, homeStrategy);
        var matchStr = String.format("%s @ %s",
            awayDefault.getLineupInfo().getTeamShortName(),
            homeDefault.getLineupInfo().getTeamShortName());

        var seasonYear = match.getMatchInfo().getMatchDay().getYear();
        var leagueInfo = world.getLeagueById(match.getMatchInfo().getLeagueId()).getLeagueInfo();
        awayLineup = Lineup.forMatch(awayDefault, matchId, matchStr, seasonYear, leagueInfo);
        homeLineup = Lineup.forMatch(homeDefault, matchId, matchStr, seasonYear, leagueInfo);
        match.start(awayLineup, homeLineup);

        emit(MatchEvent.of(GAME_START, awayLineup.getLineupInfo().getTeamId(), homeLineup.getLineupInfo().getTeamId()));
        recordPitcherEntry(awayLineup, awayLineup.getCurrentPositionPlayer(PITCHER), 0, 0);
        recordPitcherEntry(homeLineup, homeLineup.getCurrentPositionPlayer(PITCHER), 0, 0);
        saveState();
    }

    private Lineup startingLineup(Team team, ISubstitutionStrategy strategy) {
        if (!autoSimulation && team.getId().equals(managedTeamId)) {
            return team.getDefaultLineup();
        }
        var candidates = strategy.rankCandidates(this, team.getPlayers());
        if (candidates.size() < Lineup.BATTING_SPOTS) {
            throw new IllegalStateException("Not enough players for " + team.getName());
        }
        boolean useDP = candidates.size() >= Lineup.POSITION_PLAYERS && random.nextBoolean();
        int starterCount = useDP ? Lineup.POSITION_PLAYERS : Lineup.BATTING_SPOTS;
        var starters = new ArrayList<>(candidates.subList(0, starterCount));
        var pitcher = starters.stream().max((a, b) ->
            Integer.compare(a.getAttributes().getPitchingSkill(), b.getAttributes().getPitchingSkill())).orElseThrow();
        var positions = new ArrayList<>(Arrays.asList(CATCHER, FIRST_BASE, SECOND_BASE, THIRD_BASE,
            SHORT_STOP, LEFT_FIELD, CENTER_FIELD, RIGHT_FIELD));
        var lineup = new Lineup(world.getIds(), team.getId(), team.getName(), team.getTeamInfo().getClubInfo().getShortName(), team.getLogo());

        if (useDP) {
            var flex = starters.remove(random.nextInt(starters.size()));
            PlayerPosition position = flex == pitcher ? PITCHER : positions.remove(random.nextInt(positions.size()));
            lineup.initPositionPlayer(Lineup.FLEX_SPOT, new PlayerRecord(world.getIds(), flex, position));
            positions.add(DESIGNATED_PLAYER);
        }
        for (int i = 0; i < starters.size(); i++) {
            var player = starters.get(i);
            PlayerPosition position;
            if (player == pitcher) {
                position = PITCHER;
            } else {
                position = positions.remove(random.nextInt(positions.size()));
            }
            lineup.initPositionPlayer(i + 1, new PlayerRecord(world.getIds(), player, position));
        }
        int maxSubs = useDP ? Lineup.SUBSTITUTES - 1 : Lineup.SUBSTITUTES;
        for (int i = 0; i < maxSubs && starterCount + i < candidates.size(); i++) {
            lineup.initSubstitute(i + 1, new PlayerRecord(world.getIds(), candidates.get(starterCount + i), null));
        }
        return lineup;
    }

    private void setUpInning() {
        emit(MatchEvent.of(HALF_INNING_START, inning, top));
        if (top) {
            battingLineup = awayLineup;
            fieldingLineup = homeLineup;
            match.getMatchInfo().setHomeTeamFinishedBatting(false);
        } else {
            battingLineup = homeLineup;
            fieldingLineup = awayLineup;
            match.getMatchInfo().setHomeTeamFinishedBatting(true);
        }
        inningStart = false;
    }

    private void setUpPlay() {
        halfInningStart = inningStart;
        if (inningStart) {
            setUpInning();
        }
        evaluateSubstitutions();
        ensureDefense();

        StatsUtils.recordFieldingAppearance(fieldingLineup);
        pitcher = fieldingLineup.getCurrentPositionPlayer(PITCHER);
        pitcherAttr = pitcher.getPlayer().getAttributes();
        earnedRuns.startPitcher(pitcher, outs, base1, base2, base3);
        var fieldingTeamId = fieldingLineup.getLineupInfo().getTeamId();
        var pitcherId = playerId(pitcher);
        if (!pitcherId.equals(activePitchers.get(fieldingTeamId))) {
            boolean away = fieldingTeamId.equals(match.getMatchInfo().getAwayTeamId());
            int lead = boxScore.getTotalPoints(away) - boxScore.getTotalPoints(!away);
            int runners = (base1 == null ? 0 : 1) + (base2 == null ? 0 : 1) + (base3 == null ? 0 : 1);
            recordPitcherEntry(fieldingLineup, pitcher, lead, runners);
        }
        emit(MatchEvent.of(PITCHER_UP, playerId(pitcher)));

        batter = battingLineup.getCurrentBatter(top ? awayBatter : homeBatter);
        if (batter != null) {
            batterAttr = batter.getPlayer().getAttributes();
            emit(MatchEvent.of(BATTER_UP, playerId(batter)));
        }
        plateAppearanceInProgress = true;
    }

    private void wrapUpPlay() {
        plateAppearanceInProgress = false;
        balls = 0;
        strikes = 0;
        if (top) {
            awayBatter++;
            if (awayBatter > 9) {
                awayBatter = 1;
            }
        } else {
            homeBatter++;
            if (homeBatter > 9) {
                homeBatter = 1;
            }
        }

        if (outs == 3) {
            wrapUpInning();
        }

        if (!keepPlaying()) {
            wrapUpMatch();
        }
    }

    private void wrapUpInning() {
        finishEarnedRuns();
        getScore();
        swapLineups();
        base1 = null;
        base2 = null;
        base3 = null;
        runnerPitchers.clear();
    }

    private void wrapUpMatch() {
        finishEarnedRuns();
        boxScore.trimIfNeeded(inning);
        awardPitcherDecisions();
        emit(MatchEvent.of(GAME_OVER));
        match.getMatchInfo().setStatus(FINISHED);

        StatsUtils.saveStats(world, awayLineup);
        StatsUtils.saveStats(world, homeLineup);

        var leagueId = match.getMatchInfo().getLeagueId();
        var league = world.getLeagueById(leagueId);
        if (league != null) {
            league.saveMatch(match);
        } else {
            ErrorUtils.raise(String.format("Unknown leagueId %s", leagueId));
        }
    }

    private void finishEarnedRuns() {
        earnedRuns.finish().forEach((pitcherId, runs) -> {
            var responsible = findPitcher(pitcherId);
            if (responsible == null) {
                throw new IllegalStateException("Earned-run pitcher not found in lineup");
            }
            responsible.getStats().setPER(responsible.getStats().getPER() + runs);
        });
    }

    private void recordPitcherEntry(Lineup lineup, PlayerRecord pitcher, int lead, int runnersOnBase) {
        if (pitcher == null) {
            throw new IllegalStateException("Pitcher entry has no active pitcher");
        }
        Long teamId = lineup.getLineupInfo().getTeamId();
        Long pitcherId = playerId(pitcher);
        activePitchers.put(teamId, pitcherId);
        emit(MatchEvent.of(PITCHER_ENTRY, pitcherId, teamId, lead, runnersOnBase));
    }

    private void awardPitcherDecisions() {
        Long awayTeamId = match.getMatchInfo().getAwayTeamId();
        Long homeTeamId = match.getMatchInfo().getHomeTeamId();
        var startingPitchers = new HashMap<Long, Long>();
        var entries = new LinkedHashMap<PitcherRef, PitcherEntry>();
        var awayLead = new LeadDecision();
        var homeLead = new LeadDecision();
        int awayRuns = 0;
        int homeRuns = 0;
        boolean eventTop = true;
        Long chargedRunnerId = null;
        Long chargedPitcherId = null;

        for (var play : match.getPlayByPlay()) {
            var event = play.event();
            switch (event.type()) {
                case HALF_INNING_START -> eventTop = Boolean.parseBoolean(event.data().get(1));
                case PITCHER_ENTRY -> {
                    Long pitcherId = Long.valueOf(event.data().get(0));
                    Long teamId = Long.valueOf(event.data().get(1));
                    activePitchers.put(teamId, pitcherId);
                    startingPitchers.putIfAbsent(teamId, pitcherId);
                    entries.put(new PitcherRef(teamId, pitcherId),
                        new PitcherEntry(Integer.parseInt(event.data().get(2)), Integer.parseInt(event.data().get(3))));
                }
                case PITCHER_UP -> {
                    Long teamId = eventTop ? homeTeamId : awayTeamId;
                    Long pitcherId = Long.valueOf(event.data().get(0));
                    activePitchers.put(teamId, pitcherId);
                    startingPitchers.putIfAbsent(teamId, pitcherId);
                }
                case RUN_CHARGED_TO -> {
                    chargedRunnerId = Long.valueOf(event.data().get(0));
                    chargedPitcherId = Long.valueOf(event.data().get(1));
                }
                case RUN_SCORED -> {
                    Long runnerId = Long.valueOf(event.data().get(0));
                    if (!runnerId.equals(chargedRunnerId) || chargedPitcherId == null) {
                        throw new IllegalStateException("Run is missing its responsible pitcher");
                    }
                    int previousAwayRuns = awayRuns;
                    int previousHomeRuns = homeRuns;
                    if (eventTop) {
                        awayRuns++;
                    } else {
                        homeRuns++;
                    }
                    updateLeadDecision(awayLead, awayTeamId, previousAwayRuns - previousHomeRuns,
                        awayRuns - homeRuns, chargedPitcherId, startingPitchers);
                    updateLeadDecision(homeLead, homeTeamId, previousHomeRuns - previousAwayRuns,
                        homeRuns - awayRuns, chargedPitcherId, startingPitchers);
                    chargedRunnerId = null;
                    chargedPitcherId = null;
                }
                default -> { }
            }
        }

        if (awayRuns != boxScore.getTotalPoints(true) || homeRuns != boxScore.getTotalPoints(false)) {
            throw new IllegalStateException("Pitcher decisions do not match the final score");
        }
        if (awayRuns == homeRuns) {
            return;
        }

        boolean awayWon = awayRuns > homeRuns;
        Long winningTeamId = awayWon ? awayTeamId : homeTeamId;
        LeadDecision winningLead = awayWon ? awayLead : homeLead;
        Long starterId = startingPitchers.get(winningTeamId);
        if (winningLead.pitcherId == null || winningLead.losingPitcherId == null || starterId == null) {
            throw new IllegalStateException("Could not determine pitcher decisions for the winning lead");
        }

        int starterMinimumOuts = boxScore.getInnings() <= 5 ? 9 : 12;
        int saveMinimumOuts = boxScore.getInnings() <= 5 ? 6 : 9;
        PlayerRecord starter = findPitcherRecord(starterId);
        Long winningPitcherId;
        if (winningLead.takenByStarter && starter.getStats().getPIP() >= starterMinimumOuts) {
            winningPitcherId = starterId;
        } else if (winningLead.takenByStarter) {
            winningPitcherId = mostEffectiveReliever(winningTeamId, starterId, entries);
        } else {
            winningPitcherId = winningLead.pitcherId;
        }
        if (winningPitcherId == null) {
            throw new IllegalStateException("No eligible winning pitcher was recorded");
        }

        Long losingPitcherId = winningLead.losingPitcherId;
        Long finishingPitcherId = activePitchers.get(winningTeamId);
        Long savePitcherId = null;
        if (finishingPitcherId != null && !finishingPitcherId.equals(starterId)
            && !finishingPitcherId.equals(winningPitcherId)) {
            var entry = entries.get(new PitcherRef(winningTeamId, finishingPitcherId));
            if (entry != null && entry.lead() > 0
                && (entry.lead() <= 3 || entry.runnersOnBase() + 2 >= entry.lead()
                    || findPitcherRecord(finishingPitcherId).getStats().getPIP() >= saveMinimumOuts)) {
                savePitcherId = finishingPitcherId;
            }
        }

        awardDecision(winningPitcherId, PW, "W");
        awardDecision(losingPitcherId, PL, "L");
        if (savePitcherId != null) {
            awardDecision(savePitcherId, PS, "S");
        }
    }

    private void updateLeadDecision(LeadDecision lead, Long teamId, int previousLead, int currentLead,
                                    Long losingPitcherId, Map<Long, Long> startingPitchers) {
        if (previousLead <= 0 && currentLead > 0) {
            Long pitcherId = activePitchers.get(teamId);
            if (pitcherId == null || losingPitcherId == null) {
                throw new IllegalStateException("Lead change is missing a pitcher");
            }
            lead.pitcherId = pitcherId;
            lead.losingPitcherId = losingPitcherId;
            lead.takenByStarter = pitcherId.equals(startingPitchers.get(teamId));
        } else if (previousLead > 0 && currentLead <= 0) {
            lead.clear();
        }
    }

    private Long mostEffectiveReliever(Long teamId, Long starterId,
                                       Map<PitcherRef, PitcherEntry> pitcherEntries) {
        Long bestPitcherId = null;
        PlayerStats bestStats = null;
        for (var entry : pitcherEntries.entrySet()) {
            var ref = entry.getKey();
            if (!ref.teamId().equals(teamId) || ref.playerId().equals(starterId)) {
                continue;
            }
            var stats = findPitcherRecord(ref.playerId()).getStats();
            if (bestStats == null || isMoreEffective(stats, bestStats)) {
                bestPitcherId = ref.playerId();
                bestStats = stats;
            }
        }
        return bestPitcherId;
    }

    private boolean isMoreEffective(PlayerStats candidate, PlayerStats current) {
        if (candidate.getPIP() == 0 || current.getPIP() == 0) {
            return candidate.getPIP() > current.getPIP();
        }
        long candidateRate = (long) candidate.getPR() * current.getPIP();
        long currentRate = (long) current.getPR() * candidate.getPIP();
        return candidateRate < currentRate
            || (candidateRate == currentRate && candidate.getPIP() > current.getPIP());
    }

    private PlayerRecord findPitcherRecord(Long playerId) {
        for (var lineup : new Lineup[] {awayLineup, homeLineup}) {
            for (var spot : lineup.getPositionPlayers()) {
                if (spot != null) {
                    for (var record : spot) {
                        if (playerId.equals(record.getPlayer().getId())) {
                            return record;
                        }
                    }
                }
            }
        }
        throw new IllegalStateException("Decision pitcher not found in either lineup");
    }

    private void awardDecision(Long playerId, StatsType stat, String decision) {
        findPitcherRecord(playerId).getStats().inc(stat);
        emit(MatchEvent.of(PITCHER_DECISION, playerId, decision));
    }

    private boolean keepPlaying() {
        boolean ret = true;

        int awayPoints = boxScore.getTotalPoints(true);
        int homePoints = boxScore.getTotalPoints(false);

        if (top) {
            // match can end only before next inning
            // after that away Lineup will always finnish their batting
            if (inningStart) {
                if (inning >= 4 && (Math.abs(awayPoints - homePoints) >= 15)) {
                    ret = false;
                } else if (inning >= 5 && (Math.abs(awayPoints - homePoints) >= 10)) {
                    ret = false;
                } else if (inning >= 6 && (Math.abs(awayPoints - homePoints) >= 7)) {
                    ret = false;
                } else if (inning >= 8 && (Math.abs(homePoints - awayPoints) > 0)) {
                    ret = false;
                }

                if (!ret) {
                    // revert values for correct box score (new inning didn't actually start)
                    inning--;
                    top = false;
                }
            }
        } else {
            // match can end anytime homeLineup gets in the lead or triggers mercy rule
            ret = homePoints - awayPoints < getHomeLeadToEndGame();
        }

        return ret;
    }

    private int getHomeLeadToEndGame() {
        if (inning >= 7) {
            return 1;
        } else if (inning >= 5) {
            return 7;
        } else if (inning >= 4) {
            return 10;
        } else if (inning >= 3) {
            return 15;
        }
        return Integer.MAX_VALUE;
    }

    private void swapLineups() {
        outs = 0;
        top = !top;
        if (top) {
            inning++;
        }
        inningStart = true;
    }

    private void getScore() {
        emit(MatchEvent.of(INNING_SCORE, awayLineup.getLineupInfo().getTeamId(), boxScore.getTotalPoints(true),
            homeLineup.getLineupInfo().getTeamId(), boxScore.getTotalPoints(false)));
    }

    
    private void emit(MatchEvent event) {
        var pbp = new MatchPlayByPlay(match.getMatchInfo().getMatchId(), match.getPlayByPlay().size() + 1, event);
        pbp.setMatchPlayByPlayId(world.getIds().allocate());
        match.getPlayByPlay().add(pbp);
    }

    private Long playerId(PlayerRecord record) {
        return record == null ? null : record.getPlayer().getId();
    }

    private void handleNoBatter() {
        emit(MatchEvent.of(NO_BATTER));
        StatsUtils.incFielding(fieldingLineup, CATCHER, FPO);
        StatsUtils.incIP(fieldingLineup);
        earnedRuns.out();
        outs++;
    }

    private void handleK(boolean swinging) {
        var stance = swinging ? "swinging" : "looking";
        emit(MatchEvent.of(STRIKEOUT, playerId(batter), stance, playerId(pitcher)));

        StatsUtils.incK(batter);
        StatsUtils.handleFinishedBF(pitcher, PAOutcome.STRIKEOUT);
        pitcher.getStats().inc(PK);
        StatsUtils.incFielding(fieldingLineup, CATCHER, FPO);
        StatsUtils.incIP(fieldingLineup);

        earnedRuns.out();
        outs++;
    }

    private void handleW(boolean walked) {
        emit(MatchEvent.of(AWARD, playerId(batter), walked));

        batter.getStats().inc(BPA);
        if (walked) {
            batter.getStats().inc(BBB);
            pitcher.getStats().inc(PBB);
        } else {
            batter.getStats().inc(BHP);
            pitcher.getStats().inc(PHP);
        }
        StatsUtils.handleFinishedBF(pitcher, walked ? PAOutcome.WALK : PAOutcome.HIT_BY_PITCH);
        earnedRuns.walk(batter.getId());
        advanceForced(true);
        runnerPitchers.put(batter.getId(), pitcher.getId());
        base1 = batter;
    }

    private void advanceForced(boolean rbi) {
        if (base1 != null) {
            if (base2 != null) {
                if (base3 != null) {
                    scoreRun(base3, rbi);
                }
                base3 = base2;
            }
            base2 = base1;
        }
        base1 = null;
    }

    private void handleP(int qualityFactor) {
        boolean fly = random.nextInt(100) < 40 + batterAttr.getBattingPower() / 10;
        PlayerPosition[] infield = {PITCHER, FIRST_BASE, SECOND_BASE, THIRD_BASE, SHORT_STOP};
        PlayerPosition[] outfield = {LEFT_FIELD, CENTER_FIELD, RIGHT_FIELD};
        boolean deep = random.nextInt(100) < (fly ? 75 : 30);
        var choices = deep ? outfield : infield;
        var position = choices[random.nextInt(choices.length)];
        emit(MatchEvent.of(BATTED_BALL, fly ? "FLY" : "GROUND", position));

        int homeRunChance = Math.clamp((batterAttr.getBattingPower() + qualityFactor - 30) / 12, 0, 12);
        if (fly && deep && random.nextInt(100) < homeRunChance) {
            handleHit(4);
            return;
        }

        var fielder = fieldingLineup.getCurrentPositionPlayer(position);
        var attributes = fielder.getPlayer().getAttributes();
        emit(MatchEvent.of(FIELDER, playerId(fielder)));
        int reach = Math.clamp(45 + attributes.getFieldingReach() / 2 - qualityFactor / 4, 10, 90);
        if ((!fly && deep) || random.nextInt(100) >= reach) {
            emit(MatchEvent.of(FIELDING_PLAY, "NO_PLAY"));
            int bases = Math.clamp(SimUtils.getPseudoRandomTotalBases(qualityFactor, random), 1, 3);
            handleHit(bases);
            return;
        }
        int errorChance = Math.clamp(15 - attributes.getGloveControl() / 8, 2, 15);
        if (random.nextInt(100) < errorChance) {
            emit(MatchEvent.of(FIELDING_PLAY, "ERROR"));
            StatsUtils.incAB(batter);
            StatsUtils.handleFinishedBF(pitcher, PAOutcome.IN_PLAY);
            fielder.getStats().inc(FE);
            boxScore.addError(!top);
            runnerPitchers.put(batter.getId(), pitcher.getId());
            earnedRuns.error(batter.getId());
            int bases = 1;
            while (bases < 4 && random.nextInt(5) == 0) {
                bases++;
            }
            var runners = new PlayerRecord[] {batter, base1, base2, base3};
            for (int base = 3; base >= 0 && keepPlaying(); base--) {
                var runner = runners[base];
                if (runner == null) {
                    continue;
                }
                if (base > 0) {
                    setRunner(base, null);
                }
                int target = Math.min(4, base + bases);
                emit(MatchEvent.of(RUNNER_ACTION, playerId(runner), "ERROR_ADVANCE", target));
                if (target == 4) {
                    scoreRun(runner, false);
                } else {
                    setRunner(target, runner);
                }
            }
            return;
        }

        emit(MatchEvent.of(FIELDING_PLAY, "OUT"));
        if (fly || position == FIRST_BASE) {
            fielder.getStats().inc(FPO);
        } else {
            fielder.getStats().inc(FA);
            StatsUtils.incFielding(fieldingLineup, FIRST_BASE, FPO);
        }
        StatsUtils.incIP(fieldingLineup);
        earnedRuns.out();
        outs++;
        boolean sacrifice = fly && outs < 3 && advanceOnFly();
        if (sacrifice) {
            batter.getStats().inc(BPA);
            batter.getStats().inc(BSF);
            pitcher.getStats().inc(PSF);
            StatsUtils.handleFinishedBF(pitcher, PAOutcome.SACRIFICE_FLY);
        } else {
            StatsUtils.incAB(batter);
            StatsUtils.handleFinishedBF(pitcher, PAOutcome.IN_PLAY);
        }
    }

    private boolean advanceOnFly() {
        boolean scored = false;
        for (int base = 3; base >= 1 && keepPlaying(); base--) {
            var runner = runnerAt(base);
            if (runner == null || (base < 3 && runnerAt(base + 1) != null)
                || random.nextInt(100) >= 15 + runner.getPlayer().getAttributes().getSpeed() / 3) {
                continue;
            }
            setRunner(base, null);
            earnedRuns.runnerAction(runner.getId(), base, false);
            emit(MatchEvent.of(RUNNER_ACTION, playerId(runner), "TAG_UP", base + 1));
            if (base == 3) {
                scoreRun(runner);
                scored = true;
            } else {
                setRunner(base + 1, runner);
            }
        }
        return scored;
    }

    private void handleHit(int bases) {
        var runners = new PlayerRecord[] {null, base1, base2, base3};
        var moves = new ArrayList<RunnerMove>();
        int needed = Integer.MAX_VALUE;
        if (!top && getHomeLeadToEndGame() != Integer.MAX_VALUE) {
            needed = getHomeLeadToEndGame() - (boxScore.getTotalPoints(false) - boxScore.getTotalPoints(true));
        }
        int scored = 0;
        int decidingBase = 0;
        for (int base = 3; base >= 1; base--) {
            var runner = runners[base];
            if (runner == null) {
                continue;
            }
            runners[base] = null;
            int target = Math.min(4, base + bases);
            if (target < 4 && random.nextInt(100) < runner.getPlayer().getAttributes().getSpeed() / 3) {
                target++;
            }
            while (target < 4 && runners[target] != null) {
                target--;
            }
            if (target < 4) {
                runners[target] = runner;
            }
            moves.add(new RunnerMove(runner, base, target));
            if (target == 4 && ++scored == needed && bases < 4) {
                decidingBase = base;
                break;
            }
        }
        int credited = bases;
        if (decidingBase > 0) {
            credited = Math.min(bases, decidingBase == 1 ? 2 : 1);
            if (credited != bases) {
                emit(MatchEvent.of(WALK_OFF, bases, credited));
            }
        }
        StatsUtils.incH(batter);
        StatsUtils.handleFinishedBF(pitcher, PAOutcome.IN_PLAY);
        pitcher.getStats().inc(PH);
        boxScore.addHit(top);
        switch (credited) {
            case 4 -> {
                batter.getStats().inc(BHR);
                pitcher.getStats().inc(PHR);
            }
            case 3 -> {
                batter.getStats().inc(B3B);
                pitcher.getStats().inc(P3B);
            }
            case 2 -> {
                batter.getStats().inc(B2B);
                pitcher.getStats().inc(P2B);
            }
            default -> { }
        }
        emit(MatchEvent.of(HIT, playerId(batter), credited));
        earnedRuns.hit(batter.getId(), credited, moves.stream()
            .map(move -> new EarnedRunTracker.HitMove(move.runner().getId(), move.from(), move.to())).toList());
        for (var move : moves) {
            setRunner(move.from(), null);
            emit(MatchEvent.of(RUNNER_ACTION, playerId(move.runner()), "HIT_ADVANCE", move.to()));
            if (move.to() == 4) {
                scoreRun(move.runner());
            } else {
                setRunner(move.to(), move.runner());
            }
        }
        if (bases == 4) {
            runnerPitchers.put(batter.getId(), pitcher.getId());
            scoreRun(batter);
        } else if (decidingBase == 0) {
            runnerPitchers.put(batter.getId(), pitcher.getId());
            setRunner(credited, batter);
        }
    }

    private record RunnerMove(PlayerRecord runner, int from, int to) { }

    private void scoreRun(PlayerRecord runner) {
        scoreRun(runner, true);
    }

    private void scoreRun(PlayerRecord runner, boolean rbi) {
        runner.getStats().inc(BR);
        var responsible = findPitcher(responsiblePitcherId(runner));
        if (responsible == null) {
            throw new IllegalStateException("Responsible pitcher not found in lineup");
        }
        emit(MatchEvent.of(RUN_CHARGED_TO, playerId(runner), playerId(responsible)));
        emit(MatchEvent.of(RUN_SCORED, playerId(runner)));

        if (rbi) {
            batter.getStats().inc(BRB);
        }
        runnerPitchers.remove(runner.getId());
        earnedRuns.score(runner.getId());
        responsible.getStats().inc(PR);
        boxScore.addPoint(inning, top);
    }

    private void evaluateSubstitutions() {
        for (var lineup : new Lineup[] {battingLineup, fieldingLineup}) {
            boolean userDecides = !autoSimulation && managedTeamId != null
                && managedTeamId.equals(lineup.getLineupInfo().getTeamId());
            if (!userDecides) {
                strategyOf(lineup).evaluate(this, lineup);
            }
        }
    }

    private ISubstitutionStrategy strategyOf(Lineup lineup) {
        return lineup.getLineupInfo().getTeamId().equals(match.getMatchInfo().getAwayTeamId()) ? awayStrategy : homeStrategy;
    }

    // runs only when the fielding lineup was changed since its last check (substitution, position change or new half-inning)
    private void ensureDefense() {
        if (!fieldingLineup.isDefenseUnchecked()) {
            return;
        }
        if (!fieldingLineup.checkDefense().ok()) {
            fieldingLineup.settleDefense().forEach(record ->
                emit(MatchEvent.of(DEFENSIVE_CHANGE, playerId(record), record.getPosition())));
        }
        fieldingLineup.markDefenseChecked();
    }

}
