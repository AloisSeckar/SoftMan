package elrh.softman.gui.tile;

import atlantafx.base.controls.Card;
import elrh.softman.Softman;
import elrh.softman.gui.kit.Images;
import elrh.softman.gui.kit.Layouts;
import elrh.softman.gui.kit.Layouts.Space;
import elrh.softman.gui.kit.Tokens;
import elrh.softman.gui.kit.Uniforms;
import elrh.softman.gui.utils.FormatUtils;
import elrh.softman.gui.utils.GUIUtils;
import elrh.softman.logic.core.Match;
import java.util.Objects;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;

public class MatchHeaderTile extends Card {

    private final ImageView awayImage = Images.rounded(4);
    private final ImageView homeImage = Images.rounded(4);
    private final Label awayName = new Label();
    private final Label homeName = new Label();
    private final Label detailLabel = new Label();
    private final StackPane awayJersey = new StackPane();
    private final StackPane homeJersey = new StackPane();

    public MatchHeaderTile() {
        awayName.getStyleClass().add(Tokens.TITLE);
        homeName.getStyleClass().add(Tokens.TITLE);
        detailLabel.getStyleClass().add(Tokens.CAPTION);

        var awayText = Layouts.column(Space.XS, awayName, caption("Away"));
        var away = Layouts.row(Space.M, awayImage, awayText, awayJersey);

        var homeText = Layouts.column(Space.XS, homeName, caption("Home"));
        homeText.setAlignment(Pos.CENTER_RIGHT);
        var home = Layouts.row(Space.M, homeJersey, homeText, homeImage);
        home.setAlignment(Pos.CENTER_RIGHT);

        // zero pref width + grow on both sides keeps the centre block centred
        for (var side : new HBox[] {away, home}) {
            Layouts.grow(side);
            side.setPrefWidth(0);
        }

        var atLabel = new Label("@");
        atLabel.getStyleClass().add(Tokens.DISPLAY);
        var center = Layouts.column(Space.XS, atLabel, detailLabel);
        center.setAlignment(Pos.CENTER);

        setHeader(Layouts.row(Space.L, away, center, home));
    }

    public void setMatch(Match match) {
        if (match != null) {
            Images.setScaledImage(awayImage, GUIUtils.getMatchTeamLogo(match, true));
            awayName.setText(GUIUtils.getMatchTeamName(match, true));
            Images.setScaledImage(homeImage, GUIUtils.getMatchTeamLogo(match, false));
            homeName.setText(GUIUtils.getMatchTeamName(match, false));
            var matchInfo = match.getMatchInfo();
            setJersey(awayJersey, matchInfo.getAwayTeamId(), false);
            setJersey(homeJersey, matchInfo.getHomeTeamId(), true);
            detailLabel.setText(matchInfo.getMatchDay().format(FormatUtils.DF) + ", " + matchInfo.getStadium());
        }
    }

    private static void setJersey(StackPane holder, Long teamId, boolean home) {
        var team = Objects.requireNonNull(Softman.getWorld().getTeamById(teamId), "Match team not found: " + teamId);
        var teamInfo = team.getTeamInfo();
        var club = teamInfo.getClubInfo();
        var uniform = club.getUniform(teamInfo.getLevel().getGender(), home);
        holder.getChildren().setAll(Uniforms.jerseyFront(uniform, club.getName(), club.getLogo()));
    }

    private static Label caption(String text) {
        var label = new Label(text);
        label.getStyleClass().add(Tokens.CAPTION);
        return label;
    }

}
