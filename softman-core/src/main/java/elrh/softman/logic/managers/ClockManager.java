package elrh.softman.logic.managers;

import elrh.softman.utils.Constants;
import java.time.LocalDate;
import static java.time.temporal.TemporalAdjusters.lastDayOfYear;
import lombok.Getter;

public class ClockManager {

    @Getter
    private LocalDate currentDate = Constants.START_DATE;
    @Getter
    private LocalDate viewDate = Constants.START_DATE;

    public void reset() {
        currentDate = viewDate = Constants.START_DATE;
    }

    public void restore(LocalDate currentDate, LocalDate viewDate) {
        this.currentDate = currentDate;
        this.viewDate = viewDate;
    }

    public void prevViewDay() {
        viewDate = viewDate.minusDays(1);
    }

    public void nextViewDay() {
        viewDate = viewDate.plusDays(1);
    }

    public void adjustViewDay() {
        viewDate = currentDate;
    }

    public void plusDays(long days) {
        currentDate = currentDate.plusDays(days);
    }

    public LocalDate getNextDate() {
        return currentDate.plusDays(1);
    }

    public int getYear() {
        return currentDate.getYear();
    }

    public void nextYear() {
        currentDate = currentDate.with(lastDayOfYear());
        currentDate = currentDate.plusDays(1);
    }
}
