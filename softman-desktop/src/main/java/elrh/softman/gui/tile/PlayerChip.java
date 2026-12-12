package elrh.softman.gui.tile;

import elrh.softman.gui.kit.Tokens;
import elrh.softman.logic.core.data.PlayerInfo;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.TransferMode;
import javafx.scene.control.Label;

public class PlayerChip extends Label {

    public PlayerChip(PlayerInfo player) {
        super(player.getName());
        getStyleClass().addAll(Tokens.CHIP, Tokens.PLAYER_CHIP);
        setMaxWidth(Double.MAX_VALUE);
        setOnDragDetected(event -> {
            var dragboard = startDragAndDrop(TransferMode.MOVE);
            var content = new ClipboardContent();
            content.putString(player.getId().toString());
            dragboard.setContent(content);
            event.consume();
        });
    }
}
