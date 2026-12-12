package elrh.softman.gui.tile;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import elrh.softman.Softman;
import elrh.softman.gui.kit.Tokens;
import elrh.softman.logic.World;
import elrh.softman.utils.factory.AssociationFactory;
import java.util.Comparator;
import java.util.concurrent.TimeUnit;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseDragEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.api.FxToolkit;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

@ExtendWith(ApplicationExtension.class)
class LineupTileTest {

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
        stage.setScene(new Scene(new VBox(), 640, 640));
        stage.show();
    }

    @Test
    void dropFlashesTargetAndClearsAfterAnimation() throws Throwable {
        var team = Softman.getWorld().getUser().getFocusedTeam();
        var tile = new LineupTile(false);

        FxToolkit.setupFixture(() -> {
            tile.fillLineup(team.getDefaultLineup());
            var holder = new VBox(tile);
            var scene = new Scene(holder);
            Softman.applyTheme(scene);
            scene.getRoot().applyCss();
            holder.layout();
        });
        WaitForAsyncUtils.checkException();

        var rows = tile.lookupAll("." + Tokens.POSITION_COMBO).stream()
            .map(Node::getParent)
            .filter(LineupRowTile.class::isInstance)
            .map(LineupRowTile.class::cast)
            .toList();
        var firstRow = rows.get(0);
        var secondRow = rows.get(1);
        var firstPlayer = firstRow.getPlayer();
        var secondPlayer = secondRow.getPlayer();

        // dropping onto the same row is a no-op with no flash
        FxToolkit.setupFixture(() -> tile.drop(firstRow, firstPlayer));
        assertThat(firstRow.getStyleClass().contains(Tokens.DROP_FLASH), is(false));

        // dropping onto another row swaps players and flashes the target spot
        FxToolkit.setupFixture(() -> tile.drop(secondRow, firstPlayer));
        assertThat(secondRow.getPlayer(), is(firstPlayer));
        assertThat(firstRow.getPlayer(), is(secondPlayer));
        assertThat(secondRow.getStyleClass().contains(Tokens.DROP_FLASH), is(true));

        WaitForAsyncUtils.sleep(400, TimeUnit.MILLISECONDS);
        WaitForAsyncUtils.waitForFxEvents();
        assertThat(secondRow.getStyleClass().contains(Tokens.DROP_FLASH), is(false));

        // returning a player to the pool flashes the pool container and clears afterwards
        var bodyBox = (VBox) ((StackPane) tile.getBody()).getChildren().getFirst();
        var pool = (FlowPane) bodyBox.getChildren().stream()
            .filter(FlowPane.class::isInstance)
            .findFirst()
            .orElseThrow();
        FxToolkit.setupFixture(() -> tile.returnToPool(firstPlayer));
        assertThat(secondRow.getPlayer(), is(nullValue()));
        assertThat(pool.getStyleClass().contains(Tokens.DROP_FLASH), is(true));

        WaitForAsyncUtils.sleep(400, TimeUnit.MILLISECONDS);
        WaitForAsyncUtils.waitForFxEvents();
        assertThat(pool.getStyleClass().contains(Tokens.DROP_FLASH), is(false));
        WaitForAsyncUtils.checkException();
    }

    @Test
    void dragShowsGhostSwapsOnDropCancelsCleanlyAndKeepsGuiClickable(FxRobot robot) throws Throwable {
        var team = Softman.getWorld().getUser().getFocusedTeam();
        var tile = new LineupTile(false);

        FxToolkit.setupFixture(() -> {
            tile.fillLineup(team.getDefaultLineup());
            var scroller = new ScrollPane(new VBox(tile));
            scroller.setFitToWidth(true);
            scroller.getStyleClass().add(Tokens.COMPACT);
            var scene = new Scene(scroller, 500, 640);
            Softman.applyTheme(scene);
            stage.setX(0);
            stage.setY(0);
            stage.setScene(scene);
            scene.getRoot().applyCss();
            scene.getRoot().layout();
        });
        WaitForAsyncUtils.waitForFxEvents();

        var rows = tile.lookupAll("." + Tokens.POSITION_COMBO).stream()
            .map(Node::getParent)
            .filter(LineupRowTile.class::isInstance)
            .map(LineupRowTile.class::cast)
            .sorted(Comparator.comparingInt(LineupRowTile::getRow))
            .toList();
        var row0 = rows.get(0);
        var row1 = rows.get(1);
        var row2 = rows.get(2);
        var p0 = row0.getPlayer();
        var p1 = row1.getPlayer();
        var p2 = row2.getPlayer();

        // mid-drag: floating ghost is visible and source chip is dimmed
        // (keep the initial drag move inside sourceChip so HeadlessRobot's modifiers=0 quirk still detects on sourceChip)
        var sourceChip = row0.getChip();
        robot.moveTo(sourceChip).press(MouseButton.PRIMARY).moveBy(40, 0);
        WaitForAsyncUtils.waitForFxEvents();
        assertThat(tile.lookup("." + Tokens.DRAG_GHOST), is(notNullValue()));
        assertThat(sourceChip.getStyleClass().contains(Tokens.PLAYER_CHIP_DRAGGING), is(true));

        // hovering and releasing on row1 highlights target, swaps players, and clears ghost
        FxToolkit.setupFixture(() -> Event.fireEvent(row1, dragEvent(MouseDragEvent.MOUSE_DRAG_ENTERED, sourceChip, row1)));
        assertThat(row1.getStyleClass().contains(Tokens.DROP_TARGET), is(true));

        FxToolkit.setupFixture(() -> Event.fireEvent(row1, dragEvent(MouseDragEvent.MOUSE_DRAG_RELEASED, sourceChip, row1)));
        robot.release(MouseButton.PRIMARY);
        WaitForAsyncUtils.waitForFxEvents();
        assertThat(row1.getPlayer(), is(p0));
        assertThat(row0.getPlayer(), is(p1));
        assertThat(tile.lookup("." + Tokens.DRAG_GHOST), is(nullValue()));
        assertThat(row1.getStyleClass().contains(Tokens.DROP_TARGET), is(false));

        // GUI stays clickable after drop
        robot.clickOn(row2.getChip());
        WaitForAsyncUtils.waitForFxEvents();
        assertThat(row2.getChip().getStyleClass().contains(Tokens.PLAYER_CHIP_SELECTED), is(true));

        // a second drag-and-drop works as well
        var secondSource = row1.getChip();
        robot.moveTo(secondSource).press(MouseButton.PRIMARY).moveBy(40, 0);
        WaitForAsyncUtils.waitForFxEvents();
        FxToolkit.setupFixture(() -> Event.fireEvent(row2, dragEvent(MouseDragEvent.MOUSE_DRAG_RELEASED, secondSource, row2)));
        robot.release(MouseButton.PRIMARY);
        WaitForAsyncUtils.waitForFxEvents();
        assertThat(row2.getPlayer(), is(p0));
        assertThat(row1.getPlayer(), is(p2));

        // releasing outside any drop target cancels cleanly without swapping
        var cancelChip = row0.getChip();
        robot.moveTo(cancelChip).press(MouseButton.PRIMARY).moveBy(40, 0);
        WaitForAsyncUtils.waitForFxEvents();
        assertThat(tile.lookup("." + Tokens.DRAG_GHOST), is(notNullValue()));
        robot.release(MouseButton.PRIMARY);
        WaitForAsyncUtils.waitForFxEvents();
        assertThat(row0.getPlayer(), is(p1));
        assertThat(tile.lookup("." + Tokens.DRAG_GHOST), is(nullValue()));
        assertThat(cancelChip.getStyleClass().contains(Tokens.PLAYER_CHIP_DRAGGING), is(false));

        // still clickable after cancelled drag
        robot.clickOn(row1.getChip());
        WaitForAsyncUtils.waitForFxEvents();
        assertThat(row1.getChip().getStyleClass().contains(Tokens.PLAYER_CHIP_SELECTED), is(true));
        WaitForAsyncUtils.checkException();
    }

    private static MouseDragEvent dragEvent(javafx.event.EventType<MouseDragEvent> type, Node source, Node target) {
        return new MouseDragEvent(target, target, type, 0, 0, 0, 0, MouseButton.PRIMARY, 1,
            false, false, false, false, true, false, false, false, false, null, source);
    }
}
