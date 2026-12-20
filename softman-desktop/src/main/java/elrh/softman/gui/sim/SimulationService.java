package elrh.softman.gui.sim;

import elrh.softman.gui.frame.ActionFrame;
import elrh.softman.gui.frame.FocusFrame;
import elrh.softman.gui.tab.ClubTab;
import elrh.softman.gui.tab.StandingsTab;
import elrh.softman.gui.tab.StatsTab;
import elrh.softman.gui.tab.TeamTab;
import elrh.softman.logic.AdvanceResult;
import elrh.softman.logic.World;
import java.time.LocalDate;
import javafx.application.Platform;
import javafx.concurrent.Service;
import javafx.concurrent.Task;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Runs `World.advanceTo` on a background thread and refreshes the UI afterwards. */
@Slf4j
@RequiredArgsConstructor
public class SimulationService extends Service<AdvanceResult> {

    @NonNull
    private final World world;

    @NonNull
    private final LocalDate until;

    @Override
    protected Task<AdvanceResult> createTask() {
        return new SimulationTask(world, until);
    }

    private static class SimulationTask extends Task<AdvanceResult> {

        private final World world;
        private final LocalDate until;

        public SimulationTask(World world, LocalDate until) {
            this.world = world;
            this.until = until;
        }

        @Override
        protected AdvanceResult call() {
            var outcome = world.advanceTo(until);
            LOG.info(outcome.message());
            refreshUIComponents();
            return outcome;
        }

        private void refreshUIComponents() {
            var clock = world.getClock();
            Platform.runLater(() -> {
                ActionFrame.getInstance().updateDateValue(clock.getCurrentDate());
                FocusFrame.getInstance().refresh();
                ClubTab.getInstance().setDailySchedule();
                StandingsTab.getInstance().refresh();
                StatsTab.getInstance().refresh();
                TeamTab.getInstance().focusCurrentMonth();
            });
        }
    }
}
