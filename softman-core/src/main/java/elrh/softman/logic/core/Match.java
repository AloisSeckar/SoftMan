package elrh.softman.logic.core;

import elrh.softman.logic.core.data.MatchInfo;
import elrh.softman.logic.core.data.MatchPlayByPlay;
import elrh.softman.logic.enums.MatchStatus;
import elrh.softman.logic.core.stats.*;
import elrh.softman.utils.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

@Getter
@EqualsAndHashCode
public class Match {

    private final MatchInfo matchInfo;

    private Lineup awayLineup;

    private Lineup homeLineup;

    private final BoxScore boxScore = new BoxScore();

    private static final String STATS_HEADER = "\n\nSTATS\n";

    @Setter
    private List<MatchPlayByPlay> playByPlay = new ArrayList<>();

    /**
     * Creates a scheduled match with no populated lineups; lineups are initialized when the match starts.
     *
     * @param matchInfo  match schedule metadata
     * @param awayTeamId away team ID
     * @param homeTeamId home team ID
     */
    public Match(MatchInfo matchInfo, UUID awayTeamId, UUID homeTeamId) {
        if (matchInfo != null) {
            this.matchInfo = matchInfo;
            this.matchInfo.setStatus(MatchStatus.SCHEDULED);
        } else {
            this.matchInfo = new MatchInfo();
            ErrorUtils.raise("Illegal 'Match' constructor call with NULL 'matchInfo'");
        }

        if (awayTeamId != null) {
            this.matchInfo.setAwayTeamId(awayTeamId);
        } else {
            ErrorUtils.raise("Illegal 'Match' constructor call with NULL 'awayTeamId'");
        }

        if (homeTeamId != null) {
            this.matchInfo.setHomeTeamId(homeTeamId);
        } else {
            ErrorUtils.raise("Illegal 'Match' constructor call with NULL 'homeTeamId'");
        }

        this.matchInfo.setAwayLineupId(null);
        this.matchInfo.setHomeLineupId(null);
    }

    private Match(MatchInfo matchInfo, Lineup awayLineup, Lineup homeLineup) {
        this.matchInfo = matchInfo;
        this.awayLineup = awayLineup;
        this.homeLineup = homeLineup;
        this.matchInfo.setAwayLineupId(awayLineup != null ? awayLineup.getLineupInfo().getLineupId() : null);
        this.matchInfo.setHomeLineupId(homeLineup != null ? homeLineup.getLineupInfo().getLineupId() : null);
    }

    /**
     * Restores a persisted match with its saved status and optional lineups.
     *
     * @param matchInfo  persisted match metadata
     * @param awayLineup persisted away lineup, or {@code null} when scheduled
     * @param homeLineup persisted home lineup, or {@code null} when scheduled
     * @return restored match
     */
    public static Match restore(MatchInfo matchInfo, Lineup awayLineup, Lineup homeLineup) {
        if (matchInfo == null) {
            ErrorUtils.raise("Illegal 'Match.restore' call with NULL 'matchInfo'");
            return new Match(new MatchInfo(), (Lineup) null, null);
        }
        return new Match(matchInfo, awayLineup, homeLineup);
    }

    /**
     * Attaches match-owned lineups and marks the match as active.
     *
     * @param awayLineup away team lineup for this match
     * @param homeLineup home team lineup for this match
     */
    public void start(Lineup awayLineup, Lineup homeLineup) {
        if (awayLineup == null || homeLineup == null) {
            ErrorUtils.raise("Illegal 'Match.start' call with NULL lineup");
            return;
        }
        this.awayLineup = awayLineup;
        this.homeLineup = homeLineup;
        this.matchInfo.setAwayTeamId(awayLineup.getLineupInfo().getTeamId());
        this.matchInfo.setAwayLineupId(awayLineup.getLineupInfo().getLineupId());
        this.matchInfo.setHomeTeamId(homeLineup.getLineupInfo().getTeamId());
        this.matchInfo.setHomeLineupId(homeLineup.getLineupInfo().getLineupId());
        this.matchInfo.setStatus(MatchStatus.ACTIVE);
    }

    public UUID getId() {
        return matchInfo.getMatchId();
    }

    @Override
    public String toString() {
        var away = awayLineup != null ? awayLineup.getLineupInfo().getTeamName() : String.valueOf(matchInfo.getAwayTeamId());
        var home = homeLineup != null ? homeLineup.getLineupInfo().getTeamName() : String.valueOf(matchInfo.getHomeTeamId());
        return "Match{" + getId()
                + " - " + away
                + " @ " + home
                + " (" + matchInfo.getMatchDay() + ")}";
    }

    public String getPlayByPlayText() {
        var text = new StringBuilder();
        playByPlay.forEach(pbp -> text.append(pbp.getPlay()));
        if (matchInfo.getStatus() == MatchStatus.FINISHED && !hasStoredStats() && awayLineup != null && homeLineup != null) {
            text.append(STATS_HEADER).append(StatsUtils.getLineupStatsText(awayLineup)).append(StatsUtils.getLineupStatsText(homeLineup));
        }
        return text.toString();
    }

    // matches saved before stats were computed on demand keep the printout as a play-by-play entry
    private boolean hasStoredStats() {
        return playByPlay.stream().anyMatch(pbp -> pbp.getPlay().startsWith(STATS_HEADER));
    }

    public boolean isScheduled() {
        return matchInfo.getStatus() == MatchStatus.SCHEDULED;
    }

    public boolean isActive() {
        return matchInfo.getStatus() == MatchStatus.ACTIVE;
    }

    public boolean isFinished() {
        return matchInfo.getStatus() == MatchStatus.FINISHED;
    }

    public boolean belongsToLeagueAndDate(UUID leagueId, LocalDate date) {
        return matchInfo.getLeagueId().equals(leagueId) && matchInfo.getMatchDay().compareTo(date) == 0;
    }
    public boolean belongsToLeagueAndRound(UUID leagueId, int round) {
        return matchInfo.getLeagueId().equals(leagueId) && matchInfo.getLeagueRound() == round;
    }

}
