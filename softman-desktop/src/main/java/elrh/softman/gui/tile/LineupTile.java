package elrh.softman.gui.tile;

import static elrh.softman.logic.core.Lineup.*;

import atlantafx.base.controls.Card;
import elrh.softman.Softman;
import elrh.softman.gui.kit.Cards;
import elrh.softman.gui.kit.Layouts;
import elrh.softman.gui.kit.Layouts.Space;
import elrh.softman.gui.kit.Tokens;
import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.data.PlayerInfo;
import elrh.softman.logic.core.data.TeamInfo;
import elrh.softman.utils.ErrorUtils;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.Stream;
import javafx.animation.Interpolator;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.input.MouseDragEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

public class LineupTile extends Card {

    private static final Duration DROP_POP_DURATION = Duration.millis(200);
    private static final Duration DROP_FLASH_DURATION = Duration.millis(320);

    private final LineupRowTile[] positionPlayersRows = new LineupRowTile[POSITION_PLAYERS];
    private final LineupRowTile[] substitutesRows = new LineupRowTile[SUBSTITUTES];
    private final Label titleLabel = Cards.title("Lineup");
    private final FlowPane poolPane = new FlowPane(Space.XS.getPx(), Space.XS.getPx());
    private final Pane dragLayer = new Pane();
    private final Map<Node, PauseTransition> activeFlashes = new HashMap<>();
    private final EventHandler<MouseEvent> clearSelectionFilter = this::clearSelectionIfOutside;
    private final EventHandler<MouseEvent> followDragHandler = this::moveDragGhost;
    private final EventHandler<MouseDragEvent> dragDoneHandler = e -> finishDrag();
    private final EventHandler<MouseEvent> dragReleasedHandler = e -> finishDrag();
    private final boolean showPool;
    private List<PlayerInfo> roster = List.of();
    private final SimpleObjectProperty<PlayerInfo> selectedPlayer = new SimpleObjectProperty<>();

    private TeamInfo team;
    private boolean readOnly;
    private PlayerChip selectedChip;
    private Scene selectionFilterScene;
    private PlayerChip draggedChip;
    private PlayerInfo draggedPlayer;
    private Label dragGhost;
    private Scene dragScene;
    private double dragOffsetX;
    private double dragOffsetY;

    public LineupTile(boolean readOnly) {
        this(readOnly, true);
    }

    public LineupTile(boolean readOnly, boolean showPool) {
        this.showPool = showPool;
        setHeader(titleLabel);

        var body = Layouts.column(Space.XS, section("Position players"));
        for (int i = 0; i < POSITION_PLAYERS; i++) {
            var lineupRowTile = new LineupRowTile(this, i + 1, true, readOnly);
            positionPlayersRows[i] = lineupRowTile;
            attachDropTarget(lineupRowTile, () -> !lineupRowTile.isReadOnly(), player -> drop(lineupRowTile, player));
            body.getChildren().add(lineupRowTile);
        }

        body.getChildren().addAll(new Separator(), section("Substitutes"));
        for (int i = 0; i < SUBSTITUTES; i++) {
            var lineupRowTile = new LineupRowTile(this, i + 1, false);
            substitutesRows[i] = lineupRowTile;
            attachDropTarget(lineupRowTile, () -> !lineupRowTile.isReadOnly(), player -> drop(lineupRowTile, player));
            body.getChildren().add(lineupRowTile);
        }

        if (showPool) {
            body.getChildren().addAll(new Separator(), section("Pool"));
            poolPane.setPrefWrapLength(LineupRowTile.ROW_WIDTH);
            attachDropTarget(poolPane, () -> !this.readOnly, this::returnToPool);
            body.getChildren().add(poolPane);
        }

        dragLayer.setMouseTransparent(true);
        dragLayer.setPickOnBounds(false);
        dragLayer.setMinSize(0, 0);
        dragLayer.setPrefSize(0, 0);

        setBody(new StackPane(body, dragLayer));
        setReadOnly(readOnly);
    }

    public void fillLineup(Lineup lineup) {
        if (lineup != null) {
            var lineupTeam = Softman.getWorld().getTeamById(lineup.getLineupInfo().getTeamId());
            this.team = lineupTeam != null ? lineupTeam.getTeamInfo() : null;
            if (team != null) {
                finishDrag();
                selectChip(null);
                titleLabel.setText(lineup.getLineupInfo().getTeamName());
                roster = List.copyOf(lineupTeam.getPlayers());
                for (int i = 0; i < POSITION_PLAYERS; i++) {
                    positionPlayersRows[i].setUp(lineup.getCurrentBatter(i + 1));
                }
                for (int i = 0; i < SUBSTITUTES; i++) {
                    substitutesRows[i].setUp(lineup.getSubstitutes()[i]);
                }
                refreshPool();
            } else {
                ErrorUtils.raise("Team " + lineup.getLineupInfo().getTeamId() + " not found");
            }
        } else {
            ErrorUtils.raise("Illega passing of NULL Lineup object");
        }
    }

    /**
     * Clears all lineup rows and displays the given header title (used for matches that have not started yet).
     *
     * @param title header title to display
     */
    public void clear(String title) {
        finishDrag();
        selectChip(null);
        this.team = null;
        titleLabel.setText(title != null && !title.isBlank() ? title : "Lineup");
        Arrays.stream(positionPlayersRows).forEach(LineupRowTile::clear);
        Arrays.stream(substitutesRows).forEach(LineupRowTile::clear);
        refreshPool();
    }

    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
        if (readOnly) {
            finishDrag();
            selectChip(null);
        }
        Arrays.stream(positionPlayersRows).forEach(row -> row.setReadOnly(readOnly));
        Arrays.stream(substitutesRows).forEach(row -> row.setReadOnly(readOnly));
        if (!readOnly && positionPlayersRows[FLEX_SPOT - 1].getCurrentSelection().getPlayer() != null) {
            substitutesRows[SUBSTITUTES - 1].setReadOnly(true);
        }
        refreshPool();
    }

    /** Player of the currently selected chip, or {@code null} when no chip is selected. */
    public ReadOnlyObjectProperty<PlayerInfo> selectedPlayerProperty() {
        return selectedPlayer;
    }

    public Lineup getLineup() {
        var ret = Lineup.draft(team.getTeamId(), team.getName(), team.getClubInfo().getShortName(), team.getClubInfo().getLogo());

        Arrays.stream(positionPlayersRows).filter(LineupRowTile::isFilled).forEach(row -> ret.initPositionPlayer(row.getRow(), row.getCurrentSelection()));
        Arrays.stream(substitutesRows).filter(LineupRowTile::isFilled).forEach(row -> ret.initSubstitute(row.getRow(), row.getCurrentSelection()));

        return ret;
    }

    public void handleFlexChange(PlayerInfo newValue) {
        if (newValue != null) {
            substitutesRows[SUBSTITUTES - 1].clear();
            substitutesRows[SUBSTITUTES - 1].setReadOnly(true);
        } else if (!readOnly) {
            substitutesRows[SUBSTITUTES - 1].setReadOnly(false);
        }
    }

    PlayerChip createChip(PlayerInfo player) {
        return new PlayerChip(player, this::selectChip, this::startDrag);
    }

    private void startDrag(PlayerChip chip, MouseEvent event) {
        if (readOnly || draggedPlayer != null) {
            return;
        }
        draggedChip = chip;
        draggedPlayer = chip.getPlayer();

        // use a styled Label instead of Node.snapshot() so drag start never blocks on the render thread
        var ghost = new Label(chip.getText());
        ghost.getStyleClass().addAll(Tokens.CHIP, Tokens.PLAYER_CHIP, Tokens.DRAG_GHOST);
        ghost.setManaged(false);
        ghost.setMouseTransparent(true);
        double width = chip.getWidth() > 0 ? chip.getWidth() : chip.prefWidth(-1);
        double height = chip.getHeight() > 0 ? chip.getHeight() : chip.prefHeight(-1);
        ghost.resize(width, height);
        dragOffsetX = Math.clamp(event.getX(), 0, width);
        dragOffsetY = Math.clamp(event.getY(), 0, height);
        dragGhost = ghost;
        dragLayer.getChildren().setAll(ghost);
        moveDragGhost(event);

        chip.getStyleClass().add(Tokens.PLAYER_CHIP_DRAGGING);
        chip.addEventHandler(MouseDragEvent.MOUSE_DRAG_DONE, dragDoneHandler);
        dragScene = getScene();
        if (dragScene != null) {
            dragScene.addEventFilter(MouseEvent.MOUSE_DRAGGED, followDragHandler);
            dragScene.addEventHandler(MouseEvent.MOUSE_RELEASED, dragReleasedHandler);
        }
        chip.startFullDrag();
    }

    private void moveDragGhost(MouseEvent event) {
        if (dragGhost == null) {
            return;
        }
        var local = dragLayer.sceneToLocal(event.getSceneX(), event.getSceneY());
        if (local != null) {
            dragGhost.relocate(local.getX() - dragOffsetX, local.getY() - dragOffsetY);
        }
    }

    private void finishDrag() {
        if (dragScene != null) {
            dragScene.removeEventFilter(MouseEvent.MOUSE_DRAGGED, followDragHandler);
            dragScene.removeEventHandler(MouseEvent.MOUSE_RELEASED, dragReleasedHandler);
            dragScene = null;
        }
        if (draggedChip != null) {
            draggedChip.removeEventHandler(MouseDragEvent.MOUSE_DRAG_DONE, dragDoneHandler);
            draggedChip.getStyleClass().remove(Tokens.PLAYER_CHIP_DRAGGING);
            draggedChip = null;
        }
        if (dragGhost != null) {
            dragLayer.getChildren().remove(dragGhost);
            dragGhost = null;
        }
        draggedPlayer = null;
    }

    private void selectChip(PlayerChip chip) {
        if (chip != null && readOnly) {
            return;
        }
        if (selectedChip == chip) {
            return;
        }
        if (selectedChip != null) {
            selectedChip.getStyleClass().remove(Tokens.PLAYER_CHIP_SELECTED);
        }
        if (selectionFilterScene != null) {
            selectionFilterScene.removeEventFilter(MouseEvent.MOUSE_PRESSED, clearSelectionFilter);
            selectionFilterScene = null;
        }
        selectedChip = chip;
        selectedPlayer.set(chip != null ? chip.getPlayer() : null);
        if (selectedChip != null) {
            selectedChip.getStyleClass().add(Tokens.PLAYER_CHIP_SELECTED);
            var scene = getScene();
            if (scene != null) {
                scene.addEventFilter(MouseEvent.MOUSE_PRESSED, clearSelectionFilter);
                selectionFilterScene = scene;
            }
        }
    }

    private void clearSelectionIfOutside(MouseEvent event) {
        if (selectedChip == null) {
            return;
        }
        if (event.getTarget() instanceof Node node) {
            for (Node current = node; current != null; current = current.getParent()) {
                if (current == selectedChip) {
                    return;
                }
            }
        }
        selectChip(null);
    }

    void drop(LineupRowTile target, PlayerInfo player) {
        var origin = findRowHolding(player);
        if (origin == target) {
            return;
        }
        selectChip(null);
        if (origin != null) {
            origin.setPlayer(target.getPlayer());
        }
        target.setPlayer(player);
        refreshPool();
        playDropEffect(target, target.getChip());
        if (origin != null && origin.getChip() != null) {
            pop(origin.getChip());
        }
    }

    void returnToPool(PlayerInfo player) {
        var origin = findRowHolding(player);
        if (origin == null) {
            return;
        }
        selectChip(null);
        origin.setPlayer(null);
        refreshPool();
        var returnedChip = poolPane.getChildren().stream()
            .filter(PlayerChip.class::isInstance)
            .map(PlayerChip.class::cast)
            .filter(chip -> player.equals(chip.getPlayer()))
            .findFirst()
            .orElse(null);
        playDropEffect(poolPane, returnedChip);
    }

    private void refreshPool() {
        if (!showPool) {
            return;
        }
        var assigned = Stream.concat(Arrays.stream(positionPlayersRows), Arrays.stream(substitutesRows))
            .map(LineupRowTile::getPlayer)
            .filter(Objects::nonNull)
            .toList();
        poolPane.getChildren().setAll(roster.stream()
            .filter(player -> !assigned.contains(player))
            .map(this::createChip)
            .toList());
        poolPane.setDisable(readOnly);
    }

    private void playDropEffect(Node spot, Node chip) {
        if (chip != null) {
            pop(chip);
        }
        var previous = activeFlashes.remove(spot);
        if (previous != null) {
            previous.stop();
        }
        if (!spot.getStyleClass().contains(Tokens.DROP_FLASH)) {
            spot.getStyleClass().add(Tokens.DROP_FLASH);
        }
        var flash = new PauseTransition(DROP_FLASH_DURATION);
        flash.setOnFinished(e -> {
            spot.getStyleClass().remove(Tokens.DROP_FLASH);
            activeFlashes.remove(spot, flash);
        });
        activeFlashes.put(spot, flash);
        flash.play();
    }

    private static void pop(Node node) {
        var transition = new ScaleTransition(DROP_POP_DURATION, node);
        transition.setFromX(1.06);
        transition.setFromY(1.06);
        transition.setToX(1.0);
        transition.setToY(1.0);
        transition.setInterpolator(Interpolator.EASE_OUT);
        transition.play();
    }

    private LineupRowTile findRowHolding(PlayerInfo player) {
        return Stream.concat(Arrays.stream(positionPlayersRows), Arrays.stream(substitutesRows))
            .filter(row -> player.equals(row.getPlayer()))
            .findFirst()
            .orElse(null);
    }

    private void attachDropTarget(Node node, BooleanSupplier open, Consumer<PlayerInfo> onDrop) {
        node.setOnMouseDragEntered(event -> {
            if (draggedPlayer != null && open.getAsBoolean() && !node.getStyleClass().contains(Tokens.DROP_TARGET)) {
                node.getStyleClass().add(Tokens.DROP_TARGET);
            }
        });
        node.setOnMouseDragExited(event -> node.getStyleClass().remove(Tokens.DROP_TARGET));
        node.setOnMouseDragReleased(event -> {
            node.getStyleClass().remove(Tokens.DROP_TARGET);
            var player = draggedPlayer;
            if (player != null && open.getAsBoolean()) {
                finishDrag();
                // defer row/pool rebuild until Scene finishes the mouse-release gesture
                Platform.runLater(() -> onDrop.accept(player));
                event.consume();
            }
        });
    }

    private static Label section(String text) {
        var label = new Label(text.toUpperCase());
        label.getStyleClass().add(Tokens.CAPTION);
        return label;
    }
}
