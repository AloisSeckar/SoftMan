package elrh.softman.logic.core.data;

import elrh.softman.logic.enums.MatchStatus;
import elrh.softman.utils.ErrorUtils;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Data @EqualsAndHashCode(callSuper=true) @NoArgsConstructor
public class MatchInfo extends AbstractEntity {

    private UUID matchId = UUID.randomUUID();

    private int matchNumber;

    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private LocalDate matchDay;

    private String stadium;

    private UUID leagueId;
    private int leagueRound;

    private UUID awayTeamId;
    private UUID homeTeamId;

    private UUID awayLineupId;
    private UUID homeLineupId;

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
    private UUID simulationBase1;
    private UUID simulationBase2;
    private UUID simulationBase3;
    private UUID simulationBase1Pitcher;
    private UUID simulationBase2Pitcher;
    private UUID simulationBase3Pitcher;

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
    public UUID getId() {
        return getMatchId();
    }

}
