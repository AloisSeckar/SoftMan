package elrh.softman.logic.core.data;

import elrh.softman.logic.enums.MatchStatus;
import elrh.softman.utils.ErrorUtils;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Data @EqualsAndHashCode(callSuper=true) @NoArgsConstructor
public class MatchInfo extends AbstractEntity {

    private Long matchId;

    private int matchNumber;

    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private LocalDate matchDay;

    private String stadium;

    private Long leagueId;
    private int leagueRound;

    private Long awayTeamId;
    private Long homeTeamId;

    private Long awayLineupId;
    private Long homeLineupId;

    private MatchStatus status;
    private boolean homeTeamFinishedBatting;

    private boolean simulationStatePresent;
    private long simulationRandomState;
    private int simulationInning;
    private boolean simulationTop;
    private boolean simulationInningStart;
    private boolean simulationHalfInningStart;
    private int simulationOuts;
    private int simulationBalls;
    private int simulationStrikes;
    private int simulationAwayBatter;
    private int simulationHomeBatter;
    private boolean simulationPlateAppearanceInProgress;
    private Long simulationBase1;
    private Long simulationBase2;
    private Long simulationBase3;
    private Long simulationBase1Pitcher;
    private Long simulationBase2Pitcher;
    private Long simulationBase3Pitcher;
    private String simulationEarnedRuns;

    public void setMatchDay(LocalDate matchDay) {
        if (matchDay != null) {
            this.matchDay = matchDay;
        } else {
            ErrorUtils.raise("Illegal attempt to set NULL 'matchDay'");
        }
    }

    public LocalDate getMatchDay() {
        if (matchDay == null) {
            ErrorUtils.raise("Illegal attempt to read 'matchDay' before it was set-up");
        }
        return matchDay;
    }

    @Override
    public Long getId() {
        return getMatchId();
    }

}
