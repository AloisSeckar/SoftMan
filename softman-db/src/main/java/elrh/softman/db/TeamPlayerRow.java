package elrh.softman.db;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// team roster membership; the domain models this as Team.players, which has no table of its own
@Data @NoArgsConstructor @AllArgsConstructor
public class TeamPlayerRow {

    private Long teamPlayerId;

    private Long teamId;

    private Long playerId;

    private int ord;

    public TeamPlayerRow(Long teamId, Long playerId, int ord) {
        this.teamId = teamId;
        this.playerId = playerId;
        this.ord = ord;
    }
}
