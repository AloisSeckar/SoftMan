package elrh.softman.logic.core;

import elrh.softman.logic.Result;
import elrh.softman.logic.World;
import elrh.softman.logic.IdSequence;
import elrh.softman.utils.Constants;
import elrh.softman.logic.core.data.LeagueInfo;
import elrh.softman.logic.core.data.MatchInfo;
import elrh.softman.logic.core.stats.Standing;
import elrh.softman.utils.ErrorUtils;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j @RequiredArgsConstructor
public class League {

    /** Season spans from the first whole weekend of April to the last whole weekend of September. */
    private static final int SEASON_START_MONTH = 4;
    private static final int SEASON_END_MONTH = 9;

    /** Summer break ends so that games resume with the first Wednesday of August. */
    private static final int RESUME_MONTH = 8;

    /** Wednesday offsets relative to the Saturday of the same week. */
    private static final int WEDNESDAY_AFTER_WEEKEND = 4;
    private static final int WEDNESDAY_BEFORE_WEEKEND = -3;

    /** Saturday and Sunday of one playing week, and the Wednesday game of that week. */
    private record PlayingWeek(LocalDate saturday, LocalDate wednesday) {}

    @Getter
    @NonNull
    private final LeagueInfo leagueInfo;

    @Getter
    private ArrayList<Team> teams = new ArrayList<>();

    private final Map<Long, Match> matches = new LinkedHashMap<>();

    private final Map<LocalDate, List<Match>> matchesByDay = new HashMap<>();

    private final Map<Long, Standing> standings = new LinkedHashMap<>();

    public Long getId() {
        return leagueInfo.getLeagueId();
    }

    public String getName() {
        return leagueInfo.getLeagueName() + " " + leagueInfo.getYear();
    }

    @Override
    public String toString() {
        return getName();
    }

    /**
     * Returns the league standings sorted by rank.
     *
     * @return unmodifiable list of standings in descending rank order
     */
    public List<Standing> getStandings() {
        return standings.values().stream().sorted().toList();
    }

    public Result registerTeam(Team team, IdSequence ids) {
        try {
            teams.add(team);
            var standing = new Standing(getId(), team.getId(), team.getName());
            standing.setStandingId(ids.allocate());
            standings.put(team.getId(), standing);
            team.getTeamInfo().setLeagueInfo(this.leagueInfo);
            LOG.debug("Team {} registered", team.getId());
            return Constants.RESULT_OK;
        } catch (Exception ex) {
            return ErrorUtils.handleException("League.registerTeam", ex);
        }
    }

    /**
     * Schedules the season. Each playing week has a Saturday+Sunday doubleheader and one Wednesday game.
     * The first go follows the circle-method pairings, the second go repeats them with home/visitor swapped.
     * Wednesday pairings use a round half a go ahead, so they differ from the weekend pairings before, after and in the same week.
     * In the first go, the host of each pair is chosen so that teams alternate home and away from week to week where possible.
     */
    public Result scheduleMatches(World world) {
        try {
            var matchNumber = leagueInfo.getMatchNumber();
            var roundsPerGo = teams.size() - 1;
            var playingWeeks = getPlayingWeeks(leagueInfo.getYear());

            Collections.shuffle(teams);

            var weekendFirstHome = new ArrayList<boolean[]>();
            var wednesdayFirstHome = new ArrayList<boolean[]>();
            var weekendHomeLastWeek = new boolean[teams.size()];
            var wednesdayHomeLastWeek = new boolean[teams.size()];

            for (int week = 0; week < playingWeeks.size(); week++) {
                var slot = playingWeeks.get(week);
                var round = week + 1;
                var secondGo = week >= roundsPerGo;
                var index = week % roundsPerGo;

                var weekendPairs = pairingRound(index);
                var wednesdayPairs = pairingRound((index + roundsPerGo / 2) % roundsPerGo);

                boolean[] weekendFirstIsHome;
                boolean[] wednesdayFirstIsHome;
                if (secondGo) {
                    // the second go mirrors the first one, so each pair hosts three of its six games
                    weekendFirstIsHome = invert(weekendFirstHome.get(index));
                    wednesdayFirstIsHome = invert(wednesdayFirstHome.get(index));
                } else {
                    weekendFirstIsHome = orientPairs(weekendPairs, weekendHomeLastWeek);
                    wednesdayFirstIsHome = orientPairs(wednesdayPairs, wednesdayHomeLastWeek);
                    weekendFirstHome.add(weekendFirstIsHome);
                    wednesdayFirstHome.add(wednesdayFirstIsHome);
                }

                for (int p = 0; p < weekendPairs.size(); p++) {
                    var pair = weekendPairs.get(p);
                    var home = weekendFirstIsHome[p] ? pair[0] : pair[1];
                    var visitor = weekendFirstIsHome[p] ? pair[1] : pair[0];
                    for (var day : List.of(slot.saturday(), slot.saturday().plusDays(1))) {
                        matchNumber++;
                        scheduleMatch(world, matchNumber, day, round, teams.get(home), teams.get(visitor));
                    }
                }

                for (int p = 0; p < wednesdayPairs.size(); p++) {
                    var pair = wednesdayPairs.get(p);
                    var home = wednesdayFirstIsHome[p] ? pair[0] : pair[1];
                    var visitor = wednesdayFirstIsHome[p] ? pair[1] : pair[0];
                    matchNumber++;
                    scheduleMatch(world, matchNumber, slot.wednesday(), round, teams.get(home), teams.get(visitor));
                }
            }
            LOG.debug("League matches scheduled");
            return Constants.RESULT_OK;
        } catch (Exception ex) {
            return ErrorUtils.handleException("League.scheduleMatches", ex);
        }
    }

    public List<Match> getMatchesForDay(LocalDate currentDate) {
        if (currentDate != null) {
            return List.copyOf(matchesByDay.getOrDefault(currentDate, Collections.emptyList()));
        } else {
            ErrorUtils.raise("Called 'getMatchesForDay' with parameter NULL");
            return null;
        }
    }

    public List<Match> getMatchesForRound(int round) {
        if (round >= 0 && round <= getTotalRounds()) {
            return matches.values().stream().filter(match -> match.getMatchInfo().getLeagueRound() == round).toList();
        } else {
            ErrorUtils.raise(String.format("Called 'getRoundMatches' with parameter out-of-bounds (called %d, available %d)", round, getTotalRounds()));
            return null;
        }
    }

    public Result saveMatch(Match match) {
        try {
            includeMatchIntoStandings(match);
            LOG.debug("Match {} included into league standings", match);
            return Constants.RESULT_OK;
        } catch (Exception ex) {
            return ErrorUtils.handleException("League.saveMatch", ex);
        }
    }

    // used when reassembling a loaded world
    public void restoreMatch(Match match) {
        matches.put(match.getId(), match);
        indexMatchByDay(match);
    }

    /**
     * Restores a standing entry when reassembling a loaded world.
     *
     * @param standing standing entry to insert, keyed by its team ID
     */
    public void restoreStanding(Standing standing) {
        standings.put(standing.getTeamId(), standing);
    }

    public Long[] getAdvancingTeams() {
        var sorted = getStandings();
        return new Long[] {sorted.get(0).getTeamId(), sorted.get(1).getTeamId()};
    }

    public Long[] getRelegatedTeams() {
        var sorted = getStandings();
        return new Long[] {sorted.get(sorted.size() - 2).getTeamId(), sorted.get(sorted.size() - 1).getTeamId()};
    }

    ////////////////////////////////////////////////////////////////////////////

    /** Each team meets every opponent once in each go, so the playing weeks are twice the number of opponents. */
    private int getTotalRounds() {
        return (teams.size() - 1) * 2;
    }

    /**
     * Returns the playing weeks of the season. The summer break is placed directly before the first Wednesday of August,
     * so games resume then. Saturdays of the break are skipped, so that the number of weeks equals {@link #getTotalRounds()}.
     * Wednesdays go after the weekend before the break and before it after the break.
     */
    private List<PlayingWeek> getPlayingWeeks(int year) {
        var firstSaturday = LocalDate.of(year, SEASON_START_MONTH, 1).with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
        var lastSaturday = LocalDate.of(year, SEASON_END_MONTH, 1).with(TemporalAdjusters.lastDayOfMonth())
            .minusDays(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY));

        int weekends = (int) (ChronoUnit.DAYS.between(firstSaturday, lastSaturday) / 7) + 1;
        int breakWeeks = weekends - getTotalRounds();
        if (breakWeeks < 0) {
            throw new IllegalStateException("Season span has fewer weekends than required: " + weekends);
        }

        var firstWednesdayAfterBreak = LocalDate.of(year, RESUME_MONTH, 1).with(TemporalAdjusters.nextOrSame(DayOfWeek.WEDNESDAY));
        var resumeSaturday = firstWednesdayAfterBreak.plusDays(-WEDNESDAY_BEFORE_WEEKEND);
        int resumeIndex = (int) (ChronoUnit.DAYS.between(firstSaturday, resumeSaturday) / 7);
        int breakStart = Math.clamp(resumeIndex - breakWeeks, 0, weekends - breakWeeks);

        var playingWeeks = new ArrayList<PlayingWeek>();
        for (int i = 0; i < weekends; i++) {
            if (i >= breakStart && i < breakStart + breakWeeks) {
                continue;
            }
            var saturday = firstSaturday.plusWeeks(i);
            var offset = i < breakStart ? WEDNESDAY_AFTER_WEEKEND : WEDNESDAY_BEFORE_WEEKEND;
            playingWeeks.add(new PlayingWeek(saturday, saturday.plusDays(offset)));
        }
        return playingWeeks;
    }

    /**
     * Returns the circle-method round of the team indices: a perfect matching in which the last team is fixed.
     * Over all rounds from 0 to N-2 every pair of teams meets exactly once.
     */
    private List<int[]> pairingRound(int round) {
        int n = teams.size();
        var pairs = new ArrayList<int[]>();
        pairs.add(new int[] {n - 1, round});
        for (int i = 1; i < n / 2; i++) {
            pairs.add(new int[] {(round + i) % (n - 1), (round - i + (n - 1)) % (n - 1)});
        }
        return pairs;
    }

    /**
     * Decides the host of each pair in one round of games of a single kind (weekend or Wednesday).
     * A team that was away in its previous game of that kind hosts now, a team that was home visits now.
     * Each team appears in one pair per round, so the choices are independent and the greedy choice is optimal per round.
     *
     * @param pairs pairs of team indices of the round
     * @param homeLastRound whether each team hosted in its previous round of this kind; updated in place
     * @return for each pair, whether its first team hosts
     */
    private boolean[] orientPairs(List<int[]> pairs, boolean[] homeLastRound) {
        var firstIsHome = new boolean[pairs.size()];
        for (int p = 0; p < pairs.size(); p++) {
            var a = pairs.get(p)[0];
            var b = pairs.get(p)[1];
            int firstHomeScore = (homeLastRound[a] ? 0 : 1) + (homeLastRound[b] ? 1 : 0);
            int secondHomeScore = (homeLastRound[b] ? 0 : 1) + (homeLastRound[a] ? 1 : 0);
            firstIsHome[p] = firstHomeScore == secondHomeScore
                ? ThreadLocalRandom.current().nextBoolean()
                : firstHomeScore > secondHomeScore;
            homeLastRound[a] = firstIsHome[p];
            homeLastRound[b] = !firstIsHome[p];
        }
        return firstIsHome;
    }

    private static boolean[] invert(boolean[] values) {
        var inverted = new boolean[values.length];
        for (int i = 0; i < values.length; i++) {
            inverted[i] = !values[i];
        }
        return inverted;
    }

    private void scheduleMatch(World world, int matchNumber, LocalDate day, int round, Team home, Team visitor) {
        var info = new MatchInfo();
        info.setMatchId(world.getIds().allocate());
        info.setMatchNumber(matchNumber);
        info.setMatchDay(day);
        info.setLeagueId(getId());
        info.setLeagueRound(round);
        info.setStadium(home.getTeamInfo().getClubInfo().getStadium());

        var match = new Match(info, visitor.getId(), home.getId());
        LOG.debug("Match: {} - {} @ {}; {} (rnd {})",
            info.getMatchNumber(),
            visitor.getName(),
            home.getName(),
            info.getMatchDay(),
            info.getLeagueRound());
        matches.put(match.getId(), match);
        indexMatchByDay(match);
        world.addCurrentMatch(match);
    }

    private void indexMatchByDay(Match match) {
        matchesByDay.computeIfAbsent(match.getMatchInfo().getMatchDay(), day -> new ArrayList<>()).add(match);
    }

    private void includeMatchIntoStandings(Match match) {
        var homeTeamId = match.getMatchInfo().getHomeTeamId();
        var homeTeamStanding = standings.get(homeTeamId);
        if (homeTeamStanding == null) {
            throw new IllegalStateException("Home team not found in league standings: " + homeTeamId);
        }

        var awayTeamId = match.getMatchInfo().getAwayTeamId();
        var awayTeamStanding = standings.get(awayTeamId);
        if (awayTeamStanding == null) {
            throw new IllegalStateException("Away team not found in league standings: " + awayTeamId);
        }

        homeTeamStanding.setGames(homeTeamStanding.getGames() + 1);
        awayTeamStanding.setGames(awayTeamStanding.getGames() + 1);

        int homeRuns = match.getBoxScore().getTotalPoints(false);
        int awayRuns = match.getBoxScore().getTotalPoints(true);

        homeTeamStanding.setRunsFor(homeTeamStanding.getRunsFor() + homeRuns);
        homeTeamStanding.setRunsAgainst(homeTeamStanding.getRunsAgainst() + awayRuns);

        awayTeamStanding.setRunsFor(awayTeamStanding.getRunsFor() + awayRuns);
        awayTeamStanding.setRunsAgainst(awayTeamStanding.getRunsAgainst() + homeRuns);

        if (homeRuns > awayRuns) {
            homeTeamStanding.setWins(homeTeamStanding.getWins() + 1);
            awayTeamStanding.setLoses(awayTeamStanding.getLoses() + 1);
        } else {
            homeTeamStanding.setLoses(homeTeamStanding.getLoses() + 1);
            awayTeamStanding.setWins(awayTeamStanding.getWins() + 1);
        }
    }
}
