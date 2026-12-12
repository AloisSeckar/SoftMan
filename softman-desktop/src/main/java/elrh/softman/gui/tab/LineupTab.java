package elrh.softman.gui.tab;

import atlantafx.base.theme.Styles;
import elrh.softman.Softman;
import elrh.softman.gui.kit.Icons;
import elrh.softman.gui.kit.Layouts;
import elrh.softman.gui.kit.Layouts.Space;
import elrh.softman.gui.kit.Tokens;
import elrh.softman.gui.tile.DefenseTile;
import elrh.softman.gui.tile.LineupPlayerTile;
import elrh.softman.gui.tile.LineupTile;
import elrh.softman.gui.utils.GUIUtils;
import elrh.softman.logic.commands.Command;
import elrh.softman.logic.core.Club;
import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.Team;
import elrh.softman.logic.interfaces.IFocusedClubListener;
import elrh.softman.logic.interfaces.IFocusedTeamListener;
import javafx.geometry.VPos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import org.kordamp.ikonli.feather.Feather;

public class LineupTab extends GridPane implements IFocusedTeamListener, IFocusedClubListener {

    private final LineupTile lineupTile;

    private final LineupPlayerTile lineupPlayerTile;

    private final DefenseTile defenseTile;

    private final Button saveButton;

    private final Region clubStripe = new Region();

    private static LineupTab INSTANCE;

    public static LineupTab getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new LineupTab();
        }
        return INSTANCE;
    }

    private LineupTab() {
        setPadding(Space.S.insets());
        setHgap(Space.S.getPx());
        setVgap(Space.S.getPx());

        var column1 = new ColumnConstraints();
        var column2 = new ColumnConstraints();
        var column3 = new ColumnConstraints();
        column3.setHgrow(Priority.ALWAYS);
        getColumnConstraints().addAll(column1, column2, column3);

        clubStripe.getStyleClass().add(Tokens.CLUB_STRIPE);
        add(clubStripe, 0, 0, 3, 1);

        saveButton = new Button("Save lineup", Icons.of(Feather.SAVE));
        saveButton.getStyleClass().add(Styles.ACCENT);
        saveButton.setOnAction(e -> saveLineup());

        lineupTile = new LineupTile(false);
        lineupTile.setFooter(saveButton);
        lineupTile.setMaxHeight(Region.USE_PREF_SIZE);
        GridPane.setValignment(lineupTile, VPos.TOP);
        add(lineupTile, 0, 1);

        lineupPlayerTile = new LineupPlayerTile();
        GridPane.setValignment(lineupPlayerTile, VPos.TOP);
        lineupTile.selectedPlayerProperty().addListener((ov, oldValue, newValue) -> lineupPlayerTile.reload(newValue));
        add(lineupPlayerTile, 1, 1);

        defenseTile = new DefenseTile();
        add(Layouts.grow(defenseTile), 2, 1);

        var user = Softman.getWorld().getUser();

        focusedClubChanged(user.getFocusedClub());
        focusedTeamChanged(user.getFocusedTeam());
    }

    @Override
    public void focusedClubChanged(Club newlyFocusedClub) {
        if (newlyFocusedClub != null) {
            GUIUtils.setBackgroundColor(clubStripe, newlyFocusedClub.getColor());
        } else {
            clubStripe.setBackground(null);
        }
    }

    @Override
    public void focusedTeamChanged(Team newlyFocusedTeam) {
        if (newlyFocusedTeam == null) {
            lineupTile.setReadOnly(true);
            saveButton.setDisable(true);
            return;
        }
        lineupTile.fillLineup(newlyFocusedTeam.getDefaultLineup());
        showDefense(newlyFocusedTeam.getDefaultLineup());

        var readOnly = !Softman.getWorld().getUser().userManagesTeam(newlyFocusedTeam.getId());
        lineupTile.setReadOnly(readOnly);
        saveButton.setDisable(readOnly);
    }

    private void saveLineup() {
        var team = Softman.getWorld().getUser().getFocusedTeam();
        var lineup = lineupTile.getLineup();
        var result = Softman.getWorld().execute(new Command.SetLineup(team.getId(), lineup));
        if (result.ok()) {
            showDefense(lineup);
        } else {
            var alert = new Alert(Alert.AlertType.WARNING);
            alert.setContentText(result.message());
            alert.showAndWait();
        }
    }

    private void showDefense(Lineup lineup) {
        defenseTile.clear();
        for (int i = 1; i <= Lineup.POSITION_PLAYERS; i++) {
            var current = lineup.getCurrentBatter(i);
            if (current != null) {
                defenseTile.setPosition(current);
            }
        }
    }
}
