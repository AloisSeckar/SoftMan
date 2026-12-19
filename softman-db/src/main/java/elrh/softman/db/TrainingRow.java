package elrh.softman.db;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// a training scheduled for a team on a day, persisted with the save
@Data @NoArgsConstructor @AllArgsConstructor
public class TrainingRow {

    private Long trainingRowId;

    private Long teamId;

    private LocalDate trainingDay;

    public TrainingRow(Long teamId, LocalDate trainingDay) {
        this.teamId = teamId;
        this.trainingDay = trainingDay;
    }
}
