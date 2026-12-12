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
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.Stream;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.FlowPane;

public class LineupTile extends Card {

    private final LineupRowTile[] positionPlayersRows = new LineupRowTile[POSITION_PLAYERS];
    private final LineupRowTile[] substitutesRows = new LineupRowTile[SUBSTITUTES];
    private final Label titleLabel = Cards.title("Lineup");
    private final FlowPane poolPane = new FlowPane(Space.XS.getPx(), Space.XS.getPx());
    private List<PlayerInfo> roster = List.of();

    private TeamInfo team;
    private boolean readOnly;

    public LineupTile(boolean readOnly) {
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

        body.getChildren().addAll(new Separator(), section("Pool"));
        poolPane.setPrefWrapLength(LineupRowTile.ROW_WIDTH);
        attachDropTarget(poolPane, () -> !this.readOnly, this::returnToPool);
        body.getChildren().add(poolPane);

        setBody(body);
        setReadOnly(readOnly);
    }

    public void fillLineup(Lineup lineup) {
        if (lineup != null) {
            var lineupTeam = Softman.getWorld().getTeamById(lineup.getLineupInfo().getTeamId());
            this.team = lineupTeam != null ? lineupTeam.getTeamInfo() : null;
            if (team != null) {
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
        this.team = null;
        titleLabel.setText(title != null && !title.isBlank() ? title : "Lineup");
        Arrays.stream(positionPlayersRows).forEach(LineupRowTile::clear);
        Arrays.stream(substitutesRows).forEach(LineupRowTile::clear);
        refreshPool();
    }

    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
        Arrays.stream(positionPlayersRows).forEach(row -> row.setReadOnly(readOnly));
        Arrays.stream(substitutesRows).forEach(row -> row.setReadOnly(readOnly));
        if (!readOnly && positionPlayersRows[FLEX_SPOT - 1].getCurrentSelection().getPlayer() != null) {
            substitutesRows[SUBSTITUTES - 1].setReadOnly(true);
        }
        refreshPool();
    }

    public Lineup getLineup() {
        var ret = new Lineup(team.getTeamId(), team.getName(), team.getClubInfo().getShortName(), team.getClubInfo().getLogo());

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

    private void drop(LineupRowTile target, PlayerInfo player) {
        var origin = findRowHolding(player);
        if (origin == target) {
            return;
        }
        if (origin != null) {
            origin.setPlayer(target.getPlayer());
        }
        target.setPlayer(player);
        refreshPool();
    }

    private void returnToPool(PlayerInfo player) {
        var origin = findRowHolding(player);
        if (origin != null) {
            origin.setPlayer(null);
        }
        refreshPool();
    }

    private void refreshPool() {
        var assigned = Stream.concat(Arrays.stream(positionPlayersRows), Arrays.stream(substitutesRows))
            .map(LineupRowTile::getPlayer)
            .filter(Objects::nonNull)
            .toList();
        poolPane.getChildren().setAll(roster.stream()
            .filter(player -> !assigned.contains(player))
            .map(PlayerChip::new)
            .toList());
        poolPane.setDisable(readOnly);
    }

    private LineupRowTile findRowHolding(PlayerInfo player) {
        return Stream.concat(Arrays.stream(positionPlayersRows), Arrays.stream(substitutesRows))
            .filter(row -> player.equals(row.getPlayer()))
            .findFirst()
            .orElse(null);
    }

    private PlayerInfo findPlayer(String id) {
        return roster.stream()
            .filter(player -> player.getId().toString().equals(id))
            .findFirst()
            .orElse(null);
    }

    private void attachDropTarget(Node node, BooleanSupplier open, Consumer<PlayerInfo> onDrop) {
        node.setOnDragOver(event -> {
            if (open.getAsBoolean() && event.getDragboard().hasString()) {
                event.acceptTransferModes(TransferMode.MOVE);
            }
            event.consume();
        });
        node.setOnDragEntered(event -> {
            if (open.getAsBoolean()) {
                node.getStyleClass().add(Tokens.DROP_TARGET);
            }
        });
        node.setOnDragExited(event -> node.getStyleClass().remove(Tokens.DROP_TARGET));
        node.setOnDragDropped(event -> {
            var player = event.getDragboard().hasString() ? findPlayer(event.getDragboard().getString()) : null;
            boolean done = player != null && open.getAsBoolean();
            if (done) {
                onDrop.accept(player);
            }
            event.setDropCompleted(done);
            event.consume();
        });
    }

    private static Label section(String text) {
        var label = new Label(text.toUpperCase());
        label.getStyleClass().add(Tokens.CAPTION);
        return label;
    }
}
