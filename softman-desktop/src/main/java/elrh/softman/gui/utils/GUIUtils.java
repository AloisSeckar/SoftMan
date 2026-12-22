package elrh.softman.gui.utils;

import elrh.softman.Softman;
import elrh.softman.logic.core.Match;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import javafx.geometry.Insets;
import javafx.scene.image.Image;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GUIUtils {

    private record ImageKey(String path, int width, int height) {}

    private static final Map<ImageKey, Image> SCALED_IMAGES = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<ImageKey, Image> eldest) {
            return size() > 256;
        }
    };

    public static Image getImageOrDefault(String src) {
        try {
            return new Image(GUIUtils.class.getResourceAsStream(src));
        } catch (NullPointerException nex) {
            // this image should always exist in resources
            return new Image(GUIUtils.class.getResourceAsStream("/img/ball.png"));
        }
    }

    /**
     * Loads a smoothly resized resource image, or the default image if it is missing, and caches the result.
     *
     * @param src resource path, or {@code null} to use the default
     * @param width requested bounding width
     * @param height requested bounding height
     * @return the resized image
     */
    public static Image getImageOrDefault(String src, double width, double height) {
        if (!Double.isFinite(width) || !Double.isFinite(height) || width <= 0 || height <= 0
                || width > Integer.MAX_VALUE || height > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Image dimensions must be positive finite pixel values");
        }
        var key = new ImageKey(src, (int) Math.ceil(width), (int) Math.ceil(height));
        return SCALED_IMAGES.computeIfAbsent(key, k -> {
            var resource = k.path() == null ? null : GUIUtils.class.getResource(k.path());
            if (resource == null) {
                LOG.warn("Image resource not found: {}", k.path());
                resource = Objects.requireNonNull(GUIUtils.class.getResource("/img/ball.png"), "Default image missing");
            }
            var image = new Image(resource.toExternalForm(), k.width(), k.height(), true, true);
            if (image.isError()) {
                throw new IllegalStateException("Could not load image resource: " + resource, image.getException());
            }
            return image;
        });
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
