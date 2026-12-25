package elrh.softman.db;

import java.time.LocalDate;
import lombok.Data;
import lombok.NoArgsConstructor;

// save-file header; purely a persistence concept, so it lives here rather than in softman-core
@Data @NoArgsConstructor
public class GameMeta {

    // 16: clubs store gender-specific home and away uniforms with belt and shoe colours
    // 15: clubs store home and away uniforms
    // 14: active matches store earned-run reconstructions
    // 13: match play-by-play records pitcher entries, run responsibility and pitcher decisions
    // 12: player stats record role-specific appearances and pitching outs
    // 11: integer identifiers and the next world identifier
    // 10: active match simulation state is stored on the match
    // 9: play-by-play is stored in one compressed block per match
    // 8: team info stores the substitution strategy of each team
    // 7: lineup info stores WBSC DP/FLEX state (flexActive, flexInDpSpot, dpReEntered, flexReEntered)
    // 6: play-by-play rows store the event type next to the rendered text
    // 5: world seed is stored so simulations replay from the saved seed
    // 4: player stats lines carry leagueLevel and leagueTier
    static final int SCHEMA_VERSION = 16;

    private Long gameMetaId;

    private int schemaVersion = SCHEMA_VERSION;

    private String gameId;

    private LocalDate savedAt;

    private LocalDate currentDate;

    private LocalDate viewDate;

    private Long activeClubId;

    private Long focusedClubId;

    private Long focusedTeamId;

    private long worldSeed;

    private long nextId;

}
