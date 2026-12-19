package elrh.softman.logic.core.data;

import elrh.softman.logic.enums.PlayerLevel;
import elrh.softman.logic.enums.SubstitutionStrategyType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

@Data @EqualsAndHashCode(callSuper=true) @NoArgsConstructor @RequiredArgsConstructor
public class TeamInfo extends AbstractEntity {

    private Long teamId;

    @NonNull
    private PlayerLevel level;

    @NonNull
    private String name;

    @NonNull
    private ClubInfo clubInfo;

    private LeagueInfo leagueInfo;

    // decides in-game substitutions for this team whenever the computer manages it
    private SubstitutionStrategyType substitutionStrategy = SubstitutionStrategyType.RANDOM;

    @Override
    public Long getId() {
        return getTeamId();
    }

}
