package elrh.softman.logic;

import java.time.LocalDate;

/**
 * Outcome of advancing the clock.
 *
 * @param result           ok when no match failed, with a summary message
 * @param fromDate         clock date before advancing
 * @param toDate           clock date after advancing
 * @param daysAdvanced     number of days the clock moved
 * @param matchesSimulated matches played during the advance
 * @param matchesFailed    matches that raised an error and stay unfinished
 */
public record AdvanceResult(Result result, LocalDate fromDate, LocalDate toDate, int daysAdvanced, int matchesSimulated, int matchesFailed) {

    /** Returns whether every match was simulated. */
    public boolean ok() {
        return result.ok();
    }

    /** Returns the summary message. */
    public String message() {
        return result.message();
    }
}
