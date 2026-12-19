package elrh.softman.logic.core.data;

import elrh.softman.logic.events.MatchEvent;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data @EqualsAndHashCode(callSuper=true) @NoArgsConstructor
public class MatchPlayByPlay extends AbstractEntity {

    private Long matchPlayByPlayId;

    private Long matchId;

    private int ord;

    private String eventType;

    private List<String> data = new ArrayList<>();

    public MatchPlayByPlay(Long matchId, int ord, MatchEvent event) {
        this.matchId = matchId;
        this.ord = ord;
        this.eventType = event.type().name();
        this.data = new ArrayList<>(event.data());
    }

    public MatchEvent event() {
        return new MatchEvent(MatchEvent.Type.valueOf(eventType), data);
    }

    @Override
    public Long getId() {
        return getMatchPlayByPlayId();
    }

}
