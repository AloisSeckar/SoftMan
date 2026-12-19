package elrh.softman.db;

import java.time.LocalDate;
import java.util.UUID;
import lombok.Data;
import lombok.NoArgsConstructor;

// save-file header; purely a persistence concept, so it lives here rather than in softman-core
@Data @NoArgsConstructor
public class GameMeta {

    // 10: active match simulation state is stored on the match
    // 9: play-by-play is stored in one compressed block per match
    // 8: team info stores the substitution strategy of each team
    // 7: lineup info stores WBSC DP/FLEX state (flexActive, flexInDpSpot, dpReEntered, flexReEntered)
    // 6: play-by-play rows store the event type next to the rendered text
    // 5: world seed is stored so simulations replay from the saved seed
    // 4: player stats lines carry leagueLevel and leagueTier
    static final int SCHEMA_VERSION = 10;

    private UUID gameMetaId = UUID.randomUUID();

    private int schemaVersion = SCHEMA_VERSION;

    private String gameId;

    private LocalDate savedAt;

    private LocalDate currentDate;

    private LocalDate viewDate;

    private UUID activeClubId;

    private UUID focusedClubId;

    private UUID focusedTeamId;

    private long worldSeed;

}
