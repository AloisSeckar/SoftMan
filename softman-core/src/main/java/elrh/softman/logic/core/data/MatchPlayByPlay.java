package elrh.softman.logic.core.data;

import elrh.softman.logic.events.MatchEvent;
import java.util.UUID;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data @EqualsAndHashCode(callSuper=true) @NoArgsConstructor
public class MatchPlayByPlay extends AbstractEntity {

    private UUID matchPlayByPlayId = UUID.randomUUID();

    private UUID matchId;

    private int ord;

    // simple name of the MatchEvent record, e.g. "Hit"
    private String eventType;

    // rendered text of the event, shown in the match overview
    private String play;

    public MatchPlayByPlay(UUID matchId, int ord, MatchEvent event) {
        this.matchId = matchId;
        this.ord = ord;
        this.eventType = event.getClass().getSimpleName();
        this.play = event.text();
    }

    @Override
    public UUID getId() {
        return getMatchPlayByPlayId();
    }

}
