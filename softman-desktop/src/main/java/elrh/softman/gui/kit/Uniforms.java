package elrh.softman.gui.kit;

import elrh.softman.gui.utils.GUIUtils;
import elrh.softman.logic.core.data.Uniform;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** Front and back vector garment previews using stored uniform colours. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Uniforms {

    /**
     * Builds a side-by-side front and back preview.
     *
     * @param uniform garment choices
     * @param clubName lettering shown for the name chest style
     * @param logo club logo resource
     * @return labelled front and back views with sample NAME / 27 lettering
     */
    public static HBox preview(Uniform uniform, String clubName, String logo) {
        var front = Layouts.column(Layouts.Space.XS, drawing(uniform, clubName, logo, false), new Label("Front"));
        var back = Layouts.column(Layouts.Space.XS, drawing(uniform, clubName, logo, true), new Label("Back"));
        front.setAlignment(Pos.CENTER);
        back.setAlignment(Pos.CENTER);
        var views = Layouts.row(Layouts.Space.S, front, back);
        views.setAlignment(Pos.CENTER);
        views.getStyleClass().add(Tokens.UNIFORM_PREVIEW);
        return views;
    }

    private static Canvas drawing(Uniform uniform, String clubName, String logo, boolean back) {
        var canvas = new Canvas(Layouts.em(9), Layouts.em(19));
        var g = canvas.getGraphicsContext2D();
        // Coordinates describe the garment, not the UI layout; the canvas scales in ems.
        g.scale(canvas.getWidth() / 100, canvas.getHeight() / 210);
        g.setLineWidth(0.8);

        var jersey = Color.web(uniform.jerseyColor());
        var pants = Color.web(uniform.pantsColor());
        var cap = Color.web(uniform.capColor());
        var outline = cap.darker();

        g.setFill(cap);
        g.setStroke(cap.darker());
        g.beginPath();
        g.moveTo(37, 20);
        g.bezierCurveTo(35, 1, 65, 1, 63, 20);
        g.closePath();
        g.fill();
        g.stroke();
        g.fillOval(back ? 37 : 35, 17, back ? 26 : 35, 6);
        if (!back) {
            g.drawImage(GUIUtils.getImageOrDefault(logo, Layouts.em(1), Layouts.em(1)), 46, 7, 8, 10);
        } else {
            g.strokeLine(50, 6, 50, 18);
        }

        var xs = new double[] {14, 33, 42, 58, 67, 86, 78, 68, 67, 33, 32, 22};
        var ys = new double[] {40, 30, 33, 33, 30, 40, 66, 61, 108, 108, 61, 66};
        g.setFill(jersey);
        g.fillPolygon(xs, ys, xs.length);
        g.save();
        g.beginPath();
        g.moveTo(xs[0], ys[0]);
        for (int i = 1; i < xs.length; i++) {
            g.lineTo(xs[i], ys[i]);
        }
        g.closePath();
        g.clip();
        g.setFill(Color.web(uniform.stripeColor()));
        switch (uniform.stripeStyle()) {
            case PLAIN -> { }
            case PINSTRIPES -> {
                for (int x = 18; x < 86; x += 5) {
                    g.fillRect(x, 30, 0.8, 80);
                }
            }
            case SIDE_PANELS -> {
                g.fillRect(29, 30, 8, 80);
                g.fillRect(63, 30, 8, 80);
            }
            case CHEST_STRIPE -> g.fillRect(14, 58, 72, 7);
        }
        g.restore();
        g.setStroke(jersey.darker());
        g.strokePolygon(xs, ys, xs.length);
        g.setStroke(outline);
        g.strokeLine(16, 43, 24, 64);
        g.strokeLine(84, 43, 76, 64);
        g.strokeArc(42, 29, 16, back ? 9 : 14, 180, 180, javafx.scene.shape.ArcType.OPEN);

        g.setTextAlign(TextAlignment.CENTER);
        if (back) {
            g.setFill(Color.web(uniform.nameColor()));
            g.setFont(Font.font("System", FontWeight.BOLD, 6));
            g.fillText("NAME", 50, 53, 29);
            g.setFill(Color.web(uniform.numberColor()));
            g.setFont(Font.font("System", FontWeight.BOLD, 25));
            g.fillText("27", 50, 83, 30);
        } else if (uniform.chestStyle() == Uniform.ChestStyle.LOGO) {
            g.drawImage(GUIUtils.getImageOrDefault(logo, Layouts.em(2), Layouts.em(2)), 55, 48, 11, 13);
        } else {
            g.setFill(Color.web(uniform.nameColor()));
            g.setFont(Font.font("System", FontWeight.BOLD, 7));
            g.fillText(clubName, 50, 56, 44);
        }
        if (!back) {
            g.setStroke(jersey.darker());
            g.strokeLine(50, 65, 50, 107);
            g.setFill(outline);
            for (int y = 68; y < 104; y += 10) {
                g.fillOval(49.5, y, 1, 1);
            }
        }

        boolean shortPants = uniform.pantsStyle() == Uniform.PantsStyle.SHORT;
        if (shortPants) {
            g.setFill(Color.web(uniform.socksColor()));
            g.fillRect(34, 143, 12, 50);
            g.fillRect(54, 143, 12, 50);
        }
        double hem = shortPants ? 146 : 192;
        var px = new double[] {33, 67, 67, 53, 50, 47, 33};
        var py = new double[] {108, 108, hem, hem, 128, hem, hem};
        g.setFill(pants);
        g.fillPolygon(px, py, px.length);
        g.setStroke(pants.darker());
        g.strokePolygon(px, py, px.length);
        g.setFill(cap);
        g.fillRect(33, 108, 34, 3);
        g.setFill(outline);
        g.fillRoundRect(28, 191, 19, 8, 3, 3);
        g.fillRoundRect(53, 191, 19, 8, 3, 3);
        return canvas;
    }
}
