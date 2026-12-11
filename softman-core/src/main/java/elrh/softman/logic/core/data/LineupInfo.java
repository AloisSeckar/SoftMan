package elrh.softman.logic.core.data;

import java.util.UUID;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

@Data @EqualsAndHashCode(callSuper=true) @NoArgsConstructor(force = true)
@RequiredArgsConstructor
public class LineupInfo extends AbstractEntity {

    private UUID lineupId = UUID.randomUUID();

    private final UUID teamId;

    @NonNull
    private String teamName;

    @NonNull
    private String teamShortName;

    @NonNull
    private String teamLogo;

    // WBSC 3.2.4 / 3.2.5 DP & FLEX state
    private boolean flexActive;

    private boolean flexInDpSpot;

    private boolean dpReEntered;

    private boolean flexReEntered;

    @Override
    public UUID getId() {
        return lineupId;
    }

}
