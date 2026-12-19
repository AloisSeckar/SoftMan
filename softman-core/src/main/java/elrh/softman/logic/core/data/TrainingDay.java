package elrh.softman.logic.core.data;

import java.time.LocalDate;

/** A training scheduled for one team on one day. */
public record TrainingDay(Long teamId, LocalDate day) {
}
