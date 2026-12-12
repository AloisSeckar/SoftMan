package elrh.softman.gui.tile;

import atlantafx.base.controls.Card;
import elrh.softman.Softman;
import elrh.softman.gui.kit.Cards;
import elrh.softman.gui.kit.Layouts;
import elrh.softman.gui.kit.Layouts.Space;
import elrh.softman.gui.kit.Tokens;
import elrh.softman.logic.core.data.PlayerInfo;
import elrh.softman.logic.core.data.PlayerStats;
import elrh.softman.utils.StatsUtils;
import java.util.List;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

// column for the player chip selected in the lineup; shows a placeholder until a chip is selected
public class LineupPlayerTile extends VBox {

    private static final String[] STAT_NAMES = {"G", "PA", "AB", "H", "BB", "HP", "AVG"};

    private final Card placeholder;
    private final PlayerInfoTile info = new PlayerInfoTile(false);
    private final PlayerAttributesTile attributes = new PlayerAttributesTile();
    private final Card seasonStats;
    private final Label[] statValues = new Label[STAT_NAMES.length];

    public LineupPlayerTile() {
        var hint = new Label("Select a player in the lineup");
        hint.getStyleClass().add(Tokens.CAPTION);
        hint.setWrapText(true);
        placeholder = Cards.titled("Player", hint);

        var grid = new GridPane(Space.S.getPx(), Space.XS.getPx());
        for (int i = 0; i < STAT_NAMES.length; i++) {
            var name = new Label(STAT_NAMES[i]);
            name.getStyleClass().add(Tokens.CAPTION);
            statValues[i] = new Label();
            statValues[i].getStyleClass().add(Tokens.MONO);
            grid.add(name, (i % 2) * 2, i / 2);
            grid.add(statValues[i], (i % 2) * 2 + 1, i / 2);
        }
        seasonStats = Cards.titled("Season stats", grid);

        setSpacing(Space.S.getPx());
        setPrefWidth(Layouts.em(34));
        setMaxWidth(Region.USE_PREF_SIZE);
        getChildren().addAll(placeholder, info, attributes, seasonStats);
        reload(null);
    }

    public void reload(PlayerInfo player) {
        boolean empty = player == null;
        for (Node node : List.of(placeholder, info, attributes, seasonStats)) {
            boolean visible = (node == placeholder) == empty;
            node.setVisible(visible);
            node.setManaged(visible);
        }
        if (empty) {
            return;
        }
        info.reload(player);
        attributes.reload(player.getAttributes());
        reloadSeason(player);
    }

    private void reloadSeason(PlayerInfo player) {
        var world = Softman.getWorld();
        var owner = world.getPlayerById(player.getPlayerId());
        var season = owner != null ? owner.getSeasonTotal(world.getClock().getYear()) : new PlayerStats();
        statValues[0].setText(String.valueOf(season.getGames()));
        statValues[1].setText(String.valueOf(season.getBPA()));
        statValues[2].setText(String.valueOf(season.getBAB()));
        statValues[3].setText(String.valueOf(season.getBH()));
        statValues[4].setText(String.valueOf(season.getBBB()));
        statValues[5].setText(String.valueOf(season.getBHP()));
        statValues[6].setText(StatsUtils.getAVG(season.getBAB(), season.getBH()));
    }
}
