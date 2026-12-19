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
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

public class LineupRowTile extends HBox {

    private static final double LABEL_WIDTH = Layouts.em(3);
    private static final double SLOT_WIDTH = Layouts.em(14);
    private static final double POSITION_WIDTH = Layouts.em(4.5);
    static final double ROW_WIDTH = LABEL_WIDTH + SLOT_WIDTH + POSITION_WIDTH + 2 * Space.S.getPx();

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
        rowLabel.setMinWidth(LABEL_WIDTH);
        super.getChildren().add(rowLabel);

        emptyLabel.getStyleClass().add(Tokens.CAPTION);
        slot.setPrefWidth(SLOT_WIDTH);
        slot.setAlignment(Pos.CENTER_LEFT);
        slot.getChildren().add(emptyLabel);
        if (selectPosition) {
            HBox.setHgrow(slot, Priority.ALWAYS);
        }
        super.getChildren().add(slot);

        if (selectPosition) {
            boolean battingSpot = row < Lineup.FLEX_SPOT;
            positionCB = new ComboBox<>(FXCollections.observableArrayList(
                PlayerPosition.getAvailablePositions(battingSpot, battingSpot && includeInGame)));
            super.getChildren().add(positionCB);
        } else {
            positionCB = new ComboBox<>();
        }
        positionCB.getStyleClass().addAll(Tokens.READONLY, Tokens.POSITION_COMBO);
        positionCB.setPrefWidth(POSITION_WIDTH);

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
        slot.getChildren().setAll(newPlayer != null ? parent.createChip(newPlayer) : emptyLabel);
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

    PlayerChip getChip() {
        return slot.getChildren().size() == 1 && slot.getChildren().getFirst() instanceof PlayerChip chip ? chip : null;
    }

    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
        slot.setDisable(readOnly);
        positionCB.setDisable(readOnly);
    }

    public PlayerRecord getCurrentSelection() {
        var record = new PlayerRecord();
        record.setPlayer(player);
        record.setPosition(positionCB.getValue());
        return record;
    }

    public boolean isFilled() {
        return player != null && (positionCB.getValue() != null || !selectPosition);
    }

}
