package elrh.softman.logic.core.data;

import java.time.LocalDate;
import java.util.UUID;

/** A training scheduled for one team on one day. */
public record TrainingDay(UUID teamId, LocalDate day) {
}
