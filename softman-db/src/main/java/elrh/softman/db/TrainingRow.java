package elrh.softman.db;

import java.time.LocalDate;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// a training scheduled for a team on a day, persisted with the save
@Data @NoArgsConstructor @AllArgsConstructor
public class TrainingRow {

    private UUID trainingRowId = UUID.randomUUID();

    private UUID teamId;

    private LocalDate trainingDay;

    public TrainingRow(UUID teamId, LocalDate trainingDay) {
        this.trainingRowId = UUID.randomUUID();
        this.teamId = teamId;
        this.trainingDay = trainingDay;
    }
}
