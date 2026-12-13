package elrh.softman.gui.tile;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;

import elrh.softman.Softman;
import elrh.softman.logic.World;
import elrh.softman.utils.factory.AssociationFactory;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxToolkit;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

@ExtendWith(ApplicationExtension.class)
class MonthCalendarTileTest {

    private Stage stage;

    @BeforeAll
    static void ensureWorld() {
        if (Softman.getWorld() == null) {
            var world = new World();
            AssociationFactory.populateAssociation(world);
            Softman.setWorld(world);
        }
    }

    @Start
    void start(Stage stage) {
        this.stage = stage;
        stage.setScene(new Scene(new VBox(), 900, 600));
        stage.show();
    }

    @Test
    void trainingButtonsSitBelowGridOnFirstLayout() throws Throwable {
        var team = Softman.getWorld().getUser().getFocusedTeam();
        var tile = new MonthCalendarTile();

        FxToolkit.setupFixture(() -> {
            tile.setTeam(team);
            var scene = new Scene(new VBox(tile), 900, 600);
            Softman.applyTheme(scene);
            stage.setScene(scene);
        });
        // no interaction: the layout of the first frame must already place the buttons under the grid
        WaitForAsyncUtils.waitForFxEvents();
        WaitForAsyncUtils.checkException();

        var nodes = tile.lookupAll("*");
        Node grid = nodes.stream().filter(GridPane.class::isInstance).findFirst().orElse(null);
        Node schedule = nodes.stream()
            .filter(n -> n instanceof Button b && "Schedule training".equals(b.getText()))
            .findFirst().orElse(null);
        assertThat(grid, is(notNullValue()));
        assertThat(schedule, is(notNullValue()));

        var gridBottom = grid.localToScene(grid.getBoundsInLocal()).getMaxY();
        var buttonTop = schedule.localToScene(schedule.getBoundsInLocal()).getMinY();
        assertThat(buttonTop, greaterThanOrEqualTo(gridBottom));
    }
}
