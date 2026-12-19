package elrh.softman.db;

import lombok.Data;
import lombok.NoArgsConstructor;

// per-inning runs are an int[] in BoxScore; stored as one row per inning to keep the save file readable
@Data @NoArgsConstructor
public class BoxScoreRow {

    private Long boxScoreId;

    private Long matchId;

    private int inning;

    private int awayRuns;

    private int homeRuns;

    // totals repeated on every row would be wasteful; only the first inning row carries them
    private int awayHits;

    private int homeHits;

    private int awayErrors;

    private int homeErrors;

    public BoxScoreRow(Long matchId, int inning, int awayRuns, int homeRuns) {
        this.matchId = matchId;
        this.inning = inning;
        this.awayRuns = awayRuns;
        this.homeRuns = homeRuns;
    }
}
