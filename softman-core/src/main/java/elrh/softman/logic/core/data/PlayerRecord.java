package elrh.softman.logic.core.data;

import elrh.softman.logic.IdSequence;
import elrh.softman.logic.enums.PlayerPosition;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data @EqualsAndHashCode(callSuper=true) @NoArgsConstructor
public class PlayerRecord extends AbstractEntity {

    private Long playerRecordId;

    private PlayerInfo player;

    private PlayerPosition position;

    private PlayerStats stats = new PlayerStats();

    public PlayerRecord(IdSequence ids, PlayerInfo player, PlayerPosition position) {
        this.playerRecordId = ids.allocate();
        this.player = player;
        this.position = position;
        this.stats.setPlayerStatsId(ids.allocate());
    }

    @Override
    public String toString() {
        return player.toString();
    }

    @Override
    public Long getId() {
        return playerRecordId;
    }
}
