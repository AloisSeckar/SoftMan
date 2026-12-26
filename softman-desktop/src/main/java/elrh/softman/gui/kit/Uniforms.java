package elrh.softman.gui.kit;

import elrh.softman.gui.utils.GUIUtils;
import elrh.softman.logic.core.data.Uniform;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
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

    /**
     * Draws the front of a jersey using the same artwork as the uniform preview.
     *
     * @param uniform garment choices
     * @param clubName lettering shown for the name chest style
     * @param logo club logo resource
     * @return jersey artwork sized for a match header
     */
    public static Canvas jerseyFront(Uniform uniform, String clubName, String logo) {
        var canvas = new Canvas(Layouts.em(6), Layouts.em(6));
        var g = canvas.getGraphicsContext2D();
        double scale = canvas.getWidth() / 82;
        g.scale(scale, scale);
        g.translate(-9, -28);
        drawJersey(g, uniform, clubName, logo, false);
        return canvas;
    }

    private static Canvas drawing(Uniform uniform, String clubName, String logo, boolean back) {
        var canvas = new Canvas(Layouts.em(9), Layouts.em(21));
        var g = canvas.getGraphicsContext2D();
        g.scale(canvas.getWidth() / 100, Layouts.em(19) / 210);
        drawCap(g, Color.web(uniform.capColor()), logo, back);
        drawJersey(g, uniform, clubName, logo, back);
        g.save();
        g.translate(50, 112);
        g.scale(1.25, 1.25);
        g.translate(-50, -112);
        drawPants(g, uniform, back);
        g.restore();
        return canvas;
    }

    // The garment coordinates use a shared 100 x 210 canvas; they are not UI layout positions.
    private static void drawCap(GraphicsContext g, Color color, String logo, boolean back) {
        g.setFill(fabric(color, 31, 69));
        g.setStroke(shade(color, 0.65));
        g.setLineWidth(0.45);
        g.beginPath();
        g.moveTo(34, 19);
        g.bezierCurveTo(34, 7, 40, 3, 50, 3);
        g.bezierCurveTo(60, 3, 66, 7, 66, 19);
        g.bezierCurveTo(60, 21, 40, 21, 34, 19);
        g.closePath();
        g.fill();
        g.stroke();
        g.setStroke(shade(color, 0.78));
        g.beginPath();
        g.moveTo(50, 3);
        g.bezierCurveTo(45, 5, 43, 11, 43, 19);
        g.moveTo(50, 3);
        g.bezierCurveTo(55, 5, 57, 11, 57, 19);
        g.stroke();
        g.setFill(shade(color, 1.12));
        g.fillOval(49, 2.5, 2, 1.2);
        g.setFill(fabric(color, 33, 67));
        g.beginPath();
        g.moveTo(35, 19);
        g.bezierCurveTo(42, 17, 58, 17, 65, 19);
        if (back) {
            g.bezierCurveTo(62, 22, 38, 22, 35, 19);
        } else {
            g.bezierCurveTo(70, 21, 69, 24, 65, 24);
            g.bezierCurveTo(57, 22, 43, 22, 35, 24);
            g.bezierCurveTo(31, 24, 30, 21, 35, 19);
        }
        g.closePath();
        g.fill();
        g.stroke();
        if (!back) {
            g.drawImage(GUIUtils.getImageOrDefault(logo, Layouts.em(1), Layouts.em(1)), 46, 7, 8, 10);
        }
    }

    private static void drawJersey(GraphicsContext g, Uniform uniform, String clubName, String logo, boolean back) {
        var color = Color.web(uniform.jerseyColor());
        var stripe = Color.web(uniform.stripeColor());
        g.setFill(fabric(color, 16, 84));
        jerseyPath(g);
        g.fill();
        g.save();
        jerseyPath(g);
        g.clip();
        g.setFill(stripe);
        switch (uniform.stripeStyle()) {
            case PLAIN, OUTLINES -> { }
            case PINSTRIPES -> {
                for (int x = 12; x < 90; x += 5) {
                    g.fillRect(x, 29, 0.55, 82);
                }
            }
            case SIDE_PANELS -> {
                g.beginPath();
                g.moveTo(27, 61);
                g.bezierCurveTo(29, 73, 29, 87, 27, 103);
                g.lineTo(27, 115);
                g.lineTo(32.33, 115);
                g.lineTo(32.33, 103);
                g.bezierCurveTo(34.33, 87, 34.33, 73, 32.33, 61);
                g.closePath();
                g.fill();
                g.beginPath();
                g.moveTo(73, 61);
                g.bezierCurveTo(71, 73, 71, 87, 73, 103);
                g.lineTo(73, 115);
                g.lineTo(67.67, 115);
                g.lineTo(67.67, 103);
                g.bezierCurveTo(65.67, 87, 65.67, 73, 67.67, 61);
                g.closePath();
                g.fill();
            }
            case SLEEVES -> {
                g.setFill(fabric(stripe, 11, 35));
                g.beginPath();
                g.moveTo(20, 36);
                g.quadraticCurveTo(25, 33, 30, 32);
                g.bezierCurveTo(27, 40, 26, 51, 27, 61);
                g.lineTo(10, 64);
                g.lineTo(10, 37);
                g.closePath();
                g.fill();
                g.setFill(fabric(stripe, 65, 89));
                g.beginPath();
                g.moveTo(80, 36);
                g.quadraticCurveTo(75, 33, 70, 32);
                g.bezierCurveTo(73, 40, 74, 51, 73, 61);
                g.lineTo(90, 64);
                g.lineTo(90, 37);
                g.closePath();
                g.fill();
            }
        }
        g.setGlobalAlpha(0.24);
        g.setStroke(shade(color, 0.55));
        g.setLineWidth(1.7);
        curve(g, 27, 57, 31, 73, 27, 93, 30, 102);
        curve(g, 73, 57, 69, 73, 73, 93, 70, 102);
        curve(g, 35, 91, 37, 100, 40, 102, 45, 104);
        curve(g, 65, 91, 63, 100, 60, 102, 55, 104);
        g.restore();

        g.setStroke(shade(color, 0.65));
        g.setLineWidth(0.5);
        jerseyPath(g);
        g.stroke();
        boolean outlines = uniform.stripeStyle() == Uniform.StripeStyle.OUTLINES;
        g.setStroke(outlines ? stripe : shade(color, 0.65));
        g.setLineWidth(outlines ? 1.2 : 0.5);
        curve(g, 13, 57, 17, 61, 22, 62, 27, 60);
        curve(g, 73, 60, 78, 62, 83, 61, 87, 57);
        curve(g, 28, 103, 37, 109, 63, 109, 72, 103);
        g.setStroke(shade(color, 0.8));
        curve(g, 27, 44, 26, 51, 27, 57, 29, 60);
        curve(g, 73, 44, 74, 51, 73, 57, 71, 60);

        if (back) {
            g.setFill(outlines ? stripe : shade(color, 0.7));
            g.beginPath();
            g.moveTo(40, 30);
            g.quadraticCurveTo(50, 34, 60, 30);
            g.quadraticCurveTo(50, 37, 40, 30);
            g.fill();
        } else {
            g.setFill(shade(color, 0.65));
            g.beginPath();
            g.moveTo(39, 30);
            g.quadraticCurveTo(50, 25, 61, 30);
            g.quadraticCurveTo(58, 38, 50, 44);
            g.quadraticCurveTo(42, 38, 39, 30);
            g.fill();
            g.setStroke(outlines ? stripe : shade(color, 0.78));
            g.setLineWidth(0.7);
            curve(g, 39, 30, 38, 36, 46, 40, 47, 47);
            curve(g, 61, 30, 62, 36, 54, 40, 53, 47);
            g.strokeLine(47, 47, 47, 105);
            g.strokeLine(53, 47, 53, 105);
            g.setFill(outlines ? stripe : shade(color, 0.65));
            for (int y = 49; y <= 97; y += 12) {
                g.fillOval(49.3, y, 1.4, 1.4);
            }
        }

        g.setTextAlign(TextAlignment.CENTER);
        if (back) {
            g.setFill(Color.web(uniform.nameColor()));
            g.setFont(Font.font("System", FontWeight.BOLD, 9));
            g.fillText("NAME", 50, 52, 30);
            g.setFill(Color.web(uniform.numberColor()));
            g.setFont(Font.font("System", FontWeight.BOLD, 24));
            g.fillText("27", 50, 80, 32);
        } else if (uniform.chestStyle() == Uniform.ChestStyle.LOGO) {
            g.drawImage(GUIUtils.getImageOrDefault(logo, Layouts.em(4.5), Layouts.em(4.5)), 30.5, 48.2, 39, 39);
        } else {
            g.setFill(Color.web(uniform.nameColor()));
            g.setFont(Font.font("System", FontWeight.BOLD, 7));
            g.setTextBaseline(VPos.CENTER);
            var words = clubName.strip().split("\\s+");
            if (words.length == 2) {
                g.fillText(words[0], 50, 64.2, 44);
                g.fillText(words[1], 50, 71.2, 44);
            } else {
                g.fillText(clubName, 50, 67.7, 44);
            }
        }
    }

    private static void jerseyPath(GraphicsContext g) {
        g.beginPath();
        g.moveTo(39, 30);
        g.bezierCurveTo(30, 30, 24, 32, 20, 36);
        g.bezierCurveTo(16, 40, 13, 49, 11, 57);
        g.bezierCurveTo(14, 61, 21, 64, 27, 61);
        g.bezierCurveTo(29, 73, 29, 87, 27, 103);
        g.bezierCurveTo(34, 110, 66, 110, 73, 103);
        g.bezierCurveTo(71, 87, 71, 73, 73, 61);
        g.bezierCurveTo(79, 64, 86, 61, 89, 57);
        g.bezierCurveTo(87, 49, 84, 40, 80, 36);
        g.bezierCurveTo(76, 32, 70, 30, 61, 30);
        g.quadraticCurveTo(50, 34, 39, 30);
        g.closePath();
    }

    private static void drawPants(GraphicsContext g, Uniform uniform, boolean back) {
        var color = Color.web(uniform.pantsColor());
        var belt = Color.web(uniform.beltColor());
        var shoes = Color.web(uniform.shoesColor());
        if (uniform.pantsStyle() == Uniform.PantsStyle.SHORT) {
            drawLeg(g, shade(color.desaturate(), 1.4), 32);
            drawLeg(g, shade(color.desaturate(), 1.4), 54);
        }
        if (uniform.pantsStyle() != Uniform.PantsStyle.LONG) {
            double sockTop = uniform.pantsStyle() == Uniform.PantsStyle.SHORT ? 161 : 145;
            drawSock(g, Color.web(uniform.socksColor()), 32, sockTop);
            drawSock(g, Color.web(uniform.socksColor()), 54, sockTop);
        }
        double hem = switch (uniform.pantsStyle()) {
            case LONG -> 192;
            case THREE_QUARTER -> 171;
            case SHORT -> 143;
        };
        g.setFill(fabric(color, 29, 71));
        g.setStroke(shade(color, 0.65));
        g.setLineWidth(0.55);
        g.beginPath();
        g.moveTo(33, 112);
        g.quadraticCurveTo(50, 115, 67, 112);
        g.bezierCurveTo(72, 125, 70, 136, 68, hem - 3);
        g.quadraticCurveTo(67, hem + 2, 55, hem);
        g.bezierCurveTo(53, hem - 2, 53, 139, 50, 132);
        g.bezierCurveTo(47, 139, 47, hem - 2, 45, hem);
        g.quadraticCurveTo(33, hem + 2, 32, hem - 3);
        g.bezierCurveTo(30, 136, 28, 125, 33, 112);
        g.closePath();
        g.fill();
        g.stroke();
        g.setStroke(shade(color, 0.76));
        g.setLineWidth(0.55);
        curve(g, 34, 122, 35, 127, 43, 130, 48, 132);
        curve(g, 66, 122, 65, 127, 57, 130, 52, 132);
        curve(g, 34, hem - 7, 36, hem - 3, 41, hem - 3, 45, hem - 5);
        curve(g, 55, hem - 5, 59, hem - 3, 64, hem - 3, 66, hem - 7);
        if (!back) {
            g.strokeLine(50, 115, 50, 128);
        }
        g.setFill(shade(belt, 0.8));
        g.beginPath();
        g.moveTo(33, 112);
        g.quadraticCurveTo(50, 115, 67, 112);
        g.lineTo(67, 116);
        g.quadraticCurveTo(50, 119, 33, 116);
        g.closePath();
        g.fill();
        g.setStroke(shade(color, 1.1));
        g.setLineWidth(1);
        g.strokeLine(39, 113, 39, 117);
        g.strokeLine(61, 113, 61, 117);
        if (!back) {
            g.strokeRect(48, 114, 4, 3);
        }
        drawShoe(g, shoes, 30, back, true);
        drawShoe(g, shoes, 52, back, false);
    }

    private static void drawLeg(GraphicsContext g, Color color, double x) {
        g.setFill(fabric(color, x, x + 14));
        g.beginPath();
        g.moveTo(x + 1, 140);
        g.lineTo(x + 13, 140);
        g.quadraticCurveTo(x + 14, 153, x + 12, 165);
        g.lineTo(x + 2, 165);
        g.quadraticCurveTo(x, 153, x + 1, 140);
        g.closePath();
        g.fill();
    }

    private static void drawSock(GraphicsContext g, Color color, double x, double top) {
        g.setFill(fabric(color, x, x + 15));
        g.setStroke(shade(color, 0.7));
        g.setLineWidth(0.45);
        g.beginPath();
        g.moveTo(x, top);
        g.quadraticCurveTo(x + 7, top + 3, x + 14, top);
        g.bezierCurveTo(x + 15, top + 13, x + 11, 176, x + 12, 192);
        g.quadraticCurveTo(x + 7, 195, x + 2, 192);
        g.bezierCurveTo(x + 3, 176, x - 1, top + 13, x, top);
        g.closePath();
        g.fill();
        g.stroke();
        curve(g, x + 1, top + 2, x + 5, top + 4, x + 10, top + 4, x + 13, top + 2);
    }

    private static void drawShoe(GraphicsContext g, Color color, double x, boolean back, boolean left) {
        g.save();
        if (left) {
            g.translate(2 * x + 19, 0);
            g.scale(-1, 1);
        }
        g.setFill(fabric(color, x, x + 19));
        g.setStroke(shade(color, 0.65));
        g.setLineWidth(0.5);
        g.beginPath();
        g.moveTo(x + 3, 190);
        g.quadraticCurveTo(x + 9, 193, x + 14, 190);
        g.quadraticCurveTo(x + 15, 194, x + 18, 196);
        g.quadraticCurveTo(x + 22, 199, x + 20, 201);
        g.quadraticCurveTo(x + 11, 204, x + 1, 201);
        g.quadraticCurveTo(x - 1, 200, x + 1, 196);
        g.closePath();
        g.fill();
        g.stroke();
        g.setStroke(shade(color, 1.3));
        g.setLineWidth(0.7);
        curve(g, x + 1, 200, x + 5, 202, x + 16, 202, x + 20, 200);
        if (!back) {
            g.setStroke(shade(color, 0.7));
            curve(g, x + 3, 191, x + 5, 195, x + 7, 198, x + 9, 199);
            curve(g, x + 14, 191, x + 12, 194, x + 13, 197, x + 16, 199);
            curve(g, x + 9, 199, x + 12, 197, x + 16, 197, x + 19, 199);
            g.setStroke(shade(color, 1.4));
            g.strokeLine(x + 5, 193, x + 12, 195);
            g.strokeLine(x + 12, 193, x + 6, 195);
            g.strokeLine(x + 6, 195, x + 13, 197);
            g.strokeLine(x + 13, 195, x + 7, 197);
        } else {
            g.setStroke(shade(color, 0.7));
            curve(g, x + 3, 194, x + 7, 197, x + 12, 197, x + 16, 194);
            g.strokeLine(x + 9, 196, x + 9, 200);
        }
        g.restore();
    }

    private static LinearGradient fabric(Color color, double left, double right) {
        return new LinearGradient(left, 0, right, 0, false, CycleMethod.NO_CYCLE,
            new Stop(0, shade(color, 0.7)), new Stop(0.22, shade(color, 0.94)),
            new Stop(0.5, shade(color, 1.08)), new Stop(0.78, shade(color, 0.94)),
            new Stop(1, shade(color, 0.7)));
    }

    private static Color shade(Color color, double brightness) {
        double highlight = brightness > 1 ? (brightness - 1) * 0.35 : 0;
        double value = Math.min(1, color.getBrightness() * brightness + highlight);
        return Color.hsb(color.getHue(), color.getSaturation(), value, color.getOpacity());
    }

    private static void curve(GraphicsContext g, double x1, double y1, double x2, double y2,
                              double x3, double y3, double x4, double y4) {
        g.beginPath();
        g.moveTo(x1, y1);
        g.bezierCurveTo(x2, y2, x3, y3, x4, y4);
        g.stroke();
    }
}
