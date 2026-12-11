package elrh.softman.gui.utils;

import elrh.softman.Softman;
import elrh.softman.logic.core.Match;
import javafx.geometry.Insets;
import javafx.scene.image.Image;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;

public class GUIUtils {

    public static Image getImageOrDefault(String src) {
        try {
            return new Image(GUIUtils.class.getResourceAsStream(src));
        } catch (NullPointerException nex) {
            // this image should always exist in resources
            return new Image(GUIUtils.class.getResourceAsStream("/img/ball.png"));
        }
    }

    public static void setBackgroundColor(Region region, Color color) {
        region.setBackground(new Background(new BackgroundFill(color, CornerRadii.EMPTY, Insets.EMPTY)));
    }

    public static void setBackgroundColor(Region region, String webColor) {
        setBackgroundColor(region, Color.web(webColor));
    }

    /**
     * Returns the away or home team name for a match, reading its lineup when started or the world team otherwise.
     *
     * @param match match to inspect
     * @param away  {@code true} for the away team, {@code false} for the home team
     * @return team name, or an empty string if unavailable
     */
    public static String getMatchTeamName(Match match, boolean away) {
        var lineup = away ? match.getAwayLineup() : match.getHomeLineup();
        if (lineup != null) {
            return lineup.getLineupInfo().getTeamName();
        }
        var teamId = away ? match.getMatchInfo().getAwayTeamId() : match.getMatchInfo().getHomeTeamId();
        var team = Softman.getWorld().getTeamById(teamId);
        return team != null ? team.getName() : "";
    }

    /**
     * Returns the away or home team logo path for a match, reading its lineup when started or the world team otherwise.
     *
     * @param match match to inspect
     * @param away  {@code true} for the away team, {@code false} for the home team
     * @return logo resource path, or {@code null} if unavailable
     */
    public static String getMatchTeamLogo(Match match, boolean away) {
        var lineup = away ? match.getAwayLineup() : match.getHomeLineup();
        if (lineup != null) {
            return lineup.getLineupInfo().getTeamLogo();
        }
        var teamId = away ? match.getMatchInfo().getAwayTeamId() : match.getMatchInfo().getHomeTeamId();
        var team = Softman.getWorld().getTeamById(teamId);
        return team != null ? team.getLogo() : null;
    }

}
