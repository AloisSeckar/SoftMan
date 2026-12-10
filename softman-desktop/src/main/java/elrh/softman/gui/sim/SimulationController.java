package elrh.softman.gui.sim;

import elrh.softman.Softman;
import elrh.softman.gui.utils.InfoUtils;
import elrh.softman.utils.ErrorUtils;
import java.time.LocalDate;
import javafx.scene.control.ProgressIndicator;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

/** Advances time of the active world in the background and shows the progress spinner meanwhile. */
@RequiredArgsConstructor
public class SimulationController {

    @NonNull
    private final ProgressIndicator progressIndicator;

    /**
     * Advances the active world to the given date; reports the outcome when it is not fully successful.
     *
     * @param until date to advance to
     */
    public void advance(LocalDate until) {
        var simulationService = new SimulationService(Softman.getWorld(), until);
        progressIndicator.visibleProperty().bind(simulationService.runningProperty());
        simulationService.setOnSucceeded(workerStateEvent -> {
            var outcome = simulationService.getValue();
            if (!outcome.ok()) {
                InfoUtils.showMessage(outcome.message());
            }
        });
        simulationService.setOnFailed(workerStateEvent -> {
            var ex = new Exception("SimulationService task failed");
            ErrorUtils.handleException("SimulationController", ex);
        });
        simulationService.restart();
    }

    /** Advances the active world by one day, after the confirmation of unfinished matches. */
    public void nextDay() {
        var world = Softman.getWorld();
        if (world.confirmNextDay().ok()) {
            advance(world.getClock().getNextDate());
        }
    }
}
