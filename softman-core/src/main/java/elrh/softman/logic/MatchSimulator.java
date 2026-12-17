package elrh.softman.logic;

import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.Team;
import elrh.softman.logic.core.data.PlayerInfo;
import elrh.softman.logic.core.data.PlayerRecord;
import elrh.softman.logic.core.data.MatchPlayByPlay;
import elrh.softman.logic.core.Match;
import elrh.softman.logic.events.MatchEvent;
import elrh.softman.logic.enums.PAOutcome;
import elrh.softman.logic.enums.PlayerPosition;
import static elrh.softman.logic.enums.MatchStatus.*;
import static elrh.softman.logic.enums.PlayerPosition.*;
import static elrh.softman.logic.enums.StatsType.*;
import elrh.softman.logic.core.stats.BoxScore;
import elrh.softman.logic.core.data.PlayerAttributes;
import elrh.softman.logic.interfaces.ISubstitutionStrategy;
import elrh.softman.utils.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.UUID;
import java.util.random.RandomGenerator;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class MatchSimulator {

    // the user substitutes for this team, the strategy only takes over during auto-simulation
    @Setter
    private UUID managedTeamId;

    private boolean autoSimulation = false;

    private final World world;
    private final Match match;
    private final RandomGenerator random;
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
    private boolean top = true;
    @Getter
    private int outs = 0;
    private int awayBatter = 1;
    private int homeBatter = 1;
    private Lineup battingLineup;
    private Lineup fieldingLineup;

    private PlayerRecord batter;
    private PlayerAttributes batterAttr;
    private PlayerRecord pitcher;
    private PlayerAttributes pitcherAttr;

    private PlayerRecord base1;
    private PlayerRecord base2;
    private PlayerRecord base3;

    public MatchSimulator(World world, Match match) {
        this.world = world;
        this.match = match;
        this.random = world.getMatchRandom(match.getId());
        this.awayStrategy = strategyOf(match.getMatchInfo().getAwayTeamId());
        this.homeStrategy = strategyOf(match.getMatchInfo().getHomeTeamId());
        awayLineup = match.getAwayLineup();
        homeLineup = match.getHomeLineup();
        boxScore = match.getBoxScore();
    }

    private ISubstitutionStrategy strategyOf(UUID teamId) {
        return world.getTeamById(teamId).getTeamInfo().getSubstitutionStrategy().create(random);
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

    // single new situation
    public void simulatePlay() {
        if (match.isScheduled()) {
            startMatch();
        }

        if (keepPlaying()) {
            setUpPlay();
            if (batter != null) {
                var pitchQuality = pitcherAttr.getPitchingSkill() + random.nextInt(100);
                var hitQuality = batterAttr.getBattingSkill() + random.nextInt(100);
                var qualityFactor = hitQuality - pitchQuality;
                var pitchOutcome = SimUtils.getPseudoRandomPitchOutcome(qualityFactor, random);


                emit(new MatchEvent.Pitch(hitQuality, pitchQuality, qualityFactor, pitchOutcome));

                switch (pitchOutcome) {
                    case SimUtils.O_K -> handleK();
                    case SimUtils.O_W -> handleW();
                    default -> handleP(qualityFactor);
                }
            } else {
                handleNoBatter();
            }
            wrapUpPlay();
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
            }
            if (isFlexEnteringForDp) {
                emit(new MatchEvent.FlexForDp(String.valueOf(entering), String.valueOf(entering.getPosition()),
                    String.valueOf(replaced), String.valueOf(replaced.getPosition())));
            } else if (isFlexReturningToSpot10) {
                var flexBack = lineup.getCurrentBatter(Lineup.FLEX_SPOT);
                emit(new MatchEvent.DpReturn(String.valueOf(entering), String.valueOf(flexBack), String.valueOf(flexBack.getPosition())));
            } else if (isFlexEnteringVacantSpot) {
                emit(new MatchEvent.FlexEnter(String.valueOf(entering), String.valueOf(entering.getPosition())));
            } else {
                emit(new MatchEvent.Substitution(String.valueOf(entering), String.valueOf(entering.getPosition()),
                    String.valueOf(replaced), String.valueOf(replaced.getPosition())));
            }
            extraChanges.forEach(changed ->
                emit(new MatchEvent.DefensiveChange(String.valueOf(changed), String.valueOf(changed.getPosition()))));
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
        if (isBatting(lineup)) {
            return new Result(false, "DP can only play defense for FLEX when the team is in the field");
        }
        var flexBefore = lineup.getCurrentBatter(Lineup.FLEX_SPOT);
        int dpSpot = lineup.getDpSpot();
        var extraChanges = new ArrayList<PlayerRecord>();
        var result = lineup.dpPlayDefenseForFlex(extraChanges);
        if (result.ok()) {
            var dpAfter = lineup.getCurrentBatter(dpSpot);
            emit(new MatchEvent.DpForFlex(String.valueOf(dpAfter), String.valueOf(dpAfter.getPosition()),
                String.valueOf(flexBefore), String.valueOf(flexBefore.getPosition())));
            for (var changed : extraChanges) {
                if (changed != dpAfter) {
                    emit(new MatchEvent.DefensiveChange(String.valueOf(changed), String.valueOf(changed.getPosition())));
                }
            }
        }
        return result;
    }

    public Result changePosition(Lineup lineup, int batOrder, PlayerPosition position) {
        if (!match.isActive()) {
            return new Result(false, "Position changes are only possible during the game");
        }
        if (isBatting(lineup)) {
            return new Result(false, "Defensive positions can only be changed when the team is in the field");
        }
        var changes = new ArrayList<PlayerRecord>();
        var result = lineup.changePosition(batOrder, position, changes);
        if (result.ok()) {
            changes.forEach(changed ->
                emit(new MatchEvent.DefensiveChange(String.valueOf(changed), String.valueOf(changed.getPosition()))));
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

        emit(new MatchEvent.GameStart(awayLineup.getLineupInfo().getTeamName(), homeLineup.getLineupInfo().getTeamName()));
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
        var lineup = new Lineup(team.getId(), team.getName(), team.getTeamInfo().getClubInfo().getShortName(), team.getLogo());

        if (useDP) {
            var flex = starters.remove(random.nextInt(starters.size()));
            PlayerPosition position = flex == pitcher ? PITCHER : positions.remove(random.nextInt(positions.size()));
            lineup.initPositionPlayer(Lineup.FLEX_SPOT, new PlayerRecord(flex, position));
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
            lineup.initPositionPlayer(i + 1, new PlayerRecord(player, position));
        }
        int maxSubs = useDP ? Lineup.SUBSTITUTES - 1 : Lineup.SUBSTITUTES;
        for (int i = 0; i < maxSubs && starterCount + i < candidates.size(); i++) {
            lineup.initSubstitute(i + 1, new PlayerRecord(candidates.get(starterCount + i), null));
        }
        return lineup;
    }

    private void setUpInning() {
        emit(new MatchEvent.HalfInningStart(inning, top));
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

        pitcher = fieldingLineup.getCurrentPositionPlayer(PITCHER);
        pitcherAttr = pitcher.getPlayer().getAttributes();
        emit(new MatchEvent.PitcherUp(String.valueOf(pitcher), pitcherAttr.getPitchingSkill()));

        batter = battingLineup.getCurrentBatter(top ? awayBatter : homeBatter);
        if (batter != null) {
            batterAttr = batter.getPlayer().getAttributes();
            emit(new MatchEvent.BatterUp(String.valueOf(batter), batterAttr.getBattingSkill()));
        }
    }

    private void wrapUpPlay() {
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
        getScore();
        swapLineups();
        base1 = null;
        base2 = null;
        base3 = null;
    }

    private void wrapUpMatch() {
        boxScore.trimIfNeeded(inning);
        emit(new MatchEvent.GameOver());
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

    // runs this hit counts before the game ends on it, 0 when it doesn't end the game
    private int getWalkOffRuns(int bases) {
        if (top || bases >= 4) {
            return 0; // over-the-fence home run counts every run
        }
        int lead = getHomeLeadToEndGame();
        if (lead == Integer.MAX_VALUE) {
            return 0;
        }
        int needed = lead - (boxScore.getTotalPoints(false) - boxScore.getTotalPoints(true));
        int runs = 0;
        if (base3 != null) {
            runs++;
        }
        if (base2 != null && bases >= 2) {
            runs++;
        }
        if (base1 != null && bases >= 3) {
            runs++;
        }
        return runs >= needed ? needed : 0;
    }

    // the game ends as the deciding runner scores, so the batter only gets the bases needed for that
    private int getWalkOffBases(int walkOffRuns) {
        int count = 0;
        for (var runner : new PlayerRecord[] {base3, base2}) {
            if (runner != null && ++count == walkOffRuns) {
                return 1;
            }
        }
        return 2;
    }

    private void advanceOnHit(int bases, int walkOffRuns) {
        if (walkOffRuns > 0) {
            int scored = 0;
            for (var runner : new PlayerRecord[] {base3, base2, base1}) {
                if (runner != null && scored < walkOffRuns) {
                    scoreRun(runner);
                    scored++;
                }
            }
            base1 = null;
            base2 = null;
            base3 = null;
        } else {
            handleAdvances(bases, false);
        }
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
        emit(new MatchEvent.InningScore(awayLineup.getLineupInfo().getTeamName(), boxScore.getTotalPoints(true),
            homeLineup.getLineupInfo().getTeamName(), boxScore.getTotalPoints(false)));
    }

    
    private void emit(MatchEvent event) {
        var pbp = new MatchPlayByPlay(match.getMatchInfo().getMatchId(), match.getPlayByPlay().size() + 1, event);
        match.getPlayByPlay().add(pbp);
    }

    private void handleNoBatter() {
        emit(new MatchEvent.NoBatter());
        StatsUtils.incFielding(fieldingLineup, CATCHER, FPO);
        StatsUtils.incIP(fieldingLineup);
        outs++;
    }

    private void handleK() {
        var stance = random.nextInt() % 3 == 0 ? "looking" : "swinging";
        emit(new MatchEvent.Strikeout(String.valueOf(batter), stance, String.valueOf(pitcher)));

        StatsUtils.incK(batter);
        StatsUtils.handleFinishedBF(pitcher, PAOutcome.STRIKEOUT, random);
        pitcher.getStats().inc(PK);
        StatsUtils.incFielding(fieldingLineup, CATCHER, FPO);
        StatsUtils.incIP(fieldingLineup);


        outs++;
    }

    private void handleW() {
        boolean walked  = random.nextInt() % 5 != 0;
        emit(new MatchEvent.Walk(String.valueOf(batter), walked));

        batter.getStats().inc(BPA);
        if (walked) {
            batter.getStats().inc(BBB);
        } else {
            batter.getStats().inc(BHP);
        }
        StatsUtils.handleFinishedBF(pitcher, walked ? PAOutcome.WALK : PAOutcome.HIT_BY_PITCH, random);

        //if (base1 != null && base2 != null && base3 != null) {
        //    batter.getStats().inc(BRB);
        //}

        handleAdvances(1, true);
        base1 = batter;
    }

    private void handleP(int qualityFactor) {
        var playOutcome = SimUtils.getPseudoRandomPlayOutcome(qualityFactor, random);
        emit(new MatchEvent.InPlay(playOutcome));

        if (SimUtils.P_H.equals(playOutcome)) {
            StatsUtils.incH(batter);
            StatsUtils.handleFinishedBF(pitcher, PAOutcome.IN_PLAY, random);
            pitcher.getStats().inc(PH);

            String hitString;
            int bases = SimUtils.getPseudoRandomTotalBases(qualityFactor, random);
            int walkOffRuns = getWalkOffRuns(bases);
            if (walkOffRuns > 0) {
                int credited = Math.min(bases, getWalkOffBases(walkOffRuns));
                if (credited < bases) {
                    emit(new MatchEvent.WalkOff(bases, credited));
                    bases = credited;
                }
            }
            switch (bases) {
                case 4 -> {
                    hitString = "HOMERUN";
                    batter.getStats().inc(BHR);
                    batter.getStats().inc(BRB);
                    pitcher.getStats().inc(PHR);
                    scoreRun(batter);
                    handleAdvances(4, false);
                }
                case 3 -> {
                    hitString = "TRIPLE";
                    batter.getStats().inc(B3B);
                    pitcher.getStats().inc(P3B);
                    advanceOnHit(3, walkOffRuns);
                    base3 = batter;
                }
                case 2 -> {
                    hitString = "DOUBLE";
                    batter.getStats().inc(B2B);
                    pitcher.getStats().inc(P2B);
                    advanceOnHit(2, walkOffRuns);
                    base2 = batter;
                }
                default -> {
                    hitString = "SINGLE";
                    advanceOnHit(1, walkOffRuns);
                    base1 = batter;
                }
            }
            emit(new MatchEvent.Hit(String.valueOf(batter), hitString));
        } else {


            var fielder = fieldingLineup.getCurrentPositionPlayer(SimUtils.getRandomPosition(random));
            var fielderAttr = fielder.getPlayer().getAttributes();
            emit(new MatchEvent.Fielder(String.valueOf(fielder), fielderAttr.getFieldingSkill()));
            int fieldingQuality = fielderAttr.getFieldingSkill() + random.nextInt(100);
            var fieldingFactor = fieldingQuality - qualityFactor;
            var fieldingOutcome = SimUtils.getPseudoRandomFieldingOutcome(fieldingFactor, random);

            emit(new MatchEvent.FieldingPlay(fieldingQuality, qualityFactor, fieldingFactor, fieldingOutcome));

            if (SimUtils.F_O.equals(fieldingOutcome)) {
                StatsUtils.incAB(batter);
                StatsUtils.handleFinishedBF(pitcher, PAOutcome.IN_PLAY, random);
                fielder.getStats().inc(FPO);
                StatsUtils.incIP(fieldingLineup);


                outs++;

            } else {
                StatsUtils.incAB(batter);
                StatsUtils.handleFinishedBF(pitcher, PAOutcome.IN_PLAY, random);
                fielder.getStats().inc(FE);

                handleAdvances(1, false);
                base1 = batter;


            }
        }
    }

    private void handleAdvances(int guarantedAdvance, boolean deadBall) {


        if (base3 != null && guarantedAdvance > 0) {
            scoreRun(base3);
            base3 = null;
        }

        if (base2 != null) {
            if (guarantedAdvance > 0) {
                if (guarantedAdvance > 1) {
                    scoreRun(base2);
                } else {
                    base3 = base2;
                }
                base2 = null;
            }
        }

        if (base1 != null) {
            if (guarantedAdvance > 0) {
                if (guarantedAdvance > 2) {
                    scoreRun(base1);
                } else if (guarantedAdvance > 1) {
                    base3 = base1;
                } else {
                    base2 = base1;
                }
                base1 = null;
            }
        }
    }

    private void scoreRun(PlayerRecord runner) {
        runner.getStats().inc(BR);
        emit(new MatchEvent.RunScored(String.valueOf(runner)));

        batter.getStats().inc(BRB);
        pitcher.getStats().inc(PR);
        pitcher.getStats().inc(PER);
        boxScore.addHit(top);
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
                emit(new MatchEvent.DefensiveChange(String.valueOf(record), String.valueOf(record.getPosition()))));
        }
        fieldingLineup.markDefenseChecked();
    }

}
