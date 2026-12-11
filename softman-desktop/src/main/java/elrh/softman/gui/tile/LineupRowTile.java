package elrh.softman.gui.tile;

import elrh.softman.gui.kit.Layouts;
import elrh.softman.gui.kit.Layouts.Space;
import elrh.softman.gui.kit.Tokens;
import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.data.PlayerInfo;
import elrh.softman.logic.core.data.PlayerRecord;
import elrh.softman.logic.enums.PlayerPosition;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

public class LineupRowTile extends HBox {

    private final LineupTile parent;
    private final StackPane slot = new StackPane();
    private final Label emptyLabel = new Label("Empty");
    private final ComboBox<PlayerPosition> positionCB;

    @Getter
    private final int row;
    private final boolean selectPosition;

    @Getter
    private boolean readOnly;

    private PlayerInfo player;

    public LineupRowTile(LineupTile parent, int row, boolean selectPosition) {
        this(parent, row, selectPosition, false);
    }

    public LineupRowTile(LineupTile parent, int row, boolean selectPosition, boolean includeInGame) {
        this.parent = parent;
        this.row = row;
        this.selectPosition = selectPosition;

        super.setSpacing(Space.S.getPx());
        super.setAlignment(Pos.CENTER_LEFT);

        var labelText = selectPosition && row == Lineup.FLEX_SPOT ? "FLEX" : StringUtils.leftPad(row + ".", 3, "0");
        var rowLabel = new Label(labelText);
        rowLabel.getStyleClass().addAll(Tokens.CAPTION, Tokens.MONO);
        rowLabel.setMinWidth(Layouts.em(3));
        super.getChildren().add(rowLabel);

        emptyLabel.getStyleClass().add(Tokens.CAPTION);
        slot.setPrefWidth(Layouts.em(14));
        slot.setAlignment(Pos.CENTER_LEFT);
        slot.getChildren().add(emptyLabel);
        super.getChildren().add(slot);

        if (selectPosition) {
            boolean battingSpot = row < Lineup.FLEX_SPOT;
            positionCB = new ComboBox<>(FXCollections.observableArrayList(
                PlayerPosition.getAvailablePositions(battingSpot, battingSpot && includeInGame)));
            super.getChildren().add(positionCB);
        } else {
            positionCB = new ComboBox<>();
        }
        positionCB.getStyleClass().add(Tokens.READONLY);
        positionCB.setPrefWidth(Layouts.em(6));

    }

    public void setUp(PlayerRecord current) {
        setPlayer(current != null ? current.getPlayer() : null);
        if (selectPosition) {
            positionCB.setValue(current != null ? current.getPosition() : null);
        }
    }

    public void clear() {
        setPlayer(null);
    }

    void setPlayer(PlayerInfo newPlayer) {
        player = newPlayer;
        slot.getChildren().setAll(newPlayer != null ? new PlayerChip(newPlayer) : emptyLabel);
        if (newPlayer == null) {
            positionCB.setValue(null);
        }
        if (selectPosition && row == Lineup.FLEX_SPOT) {
            parent.handleFlexChange(newPlayer);
        }
    }

    PlayerInfo getPlayer() {
        return player;
    }

    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
        slot.setDisable(readOnly);
        positionCB.setDisable(readOnly);
    }

    public PlayerRecord getCurrentSelection() {
        return new PlayerRecord(player, positionCB.getValue());
    }

    public boolean isFilled() {
        return player != null && (positionCB.getValue() != null || !selectPosition);
    }

}
