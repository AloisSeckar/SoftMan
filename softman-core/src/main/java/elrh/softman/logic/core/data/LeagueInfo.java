package elrh.softman.logic.core.data;

import elrh.softman.logic.enums.PlayerLevel;
import java.util.Objects;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

@Data @NoArgsConstructor(force = true) @RequiredArgsConstructor
public class LeagueInfo extends AbstractEntity {

    private Long leagueId;

    private Long leagueAbove;
    private Long leagueBelow;

    @NonNull
    private String leagueName;

    @NonNull
    private PlayerLevel level;

    private final int year;

    private final int tier;

    private final int matchNumber;

    @Override
    public int hashCode() {
        return leagueName != null ? leagueName.hashCode() : 0;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        final LeagueInfo other = (LeagueInfo) obj;
        return (Objects.equals(this.leagueName, other.leagueName));
    }

    @Override
    public Long getId() {
        return getLeagueId();
    }

}
