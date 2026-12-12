package elrh.softman.gui.tile;

import elrh.softman.gui.kit.Tokens;
import elrh.softman.logic.core.data.PlayerInfo;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import lombok.Getter;

public class PlayerChip extends Label {

    @Getter
    private final PlayerInfo player;

    /**
     * Creates a draggable chip displaying a player's name.
     *
     * @param player player represented by this chip
     */
    public PlayerChip(PlayerInfo player) {
        this(player, chip -> {}, (chip, event) -> {});
    }

    PlayerChip(PlayerInfo player, Consumer<PlayerChip> onSelect, BiConsumer<PlayerChip, MouseEvent> onDragStart) {
        super(player.getName());
        this.player = player;
        getStyleClass().addAll(Tokens.CHIP, Tokens.PLAYER_CHIP);
        setMaxWidth(Double.MAX_VALUE);

        setOnMousePressed(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                onSelect.accept(this);
            }
        });

        setOnDragDetected(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                onDragStart.accept(this, event);
                event.consume();
            }
        });
    }
}
