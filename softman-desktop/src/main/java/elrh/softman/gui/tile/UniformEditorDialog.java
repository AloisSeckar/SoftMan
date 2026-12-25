package elrh.softman.gui.tile;

import elrh.softman.Softman;
import elrh.softman.gui.kit.Layouts;
import elrh.softman.gui.kit.Uniforms;
import elrh.softman.gui.utils.InfoUtils;
import elrh.softman.logic.commands.Command;
import elrh.softman.logic.core.Club;
import elrh.softman.logic.core.data.Uniform;
import elrh.softman.logic.enums.PlayerGender;
import javafx.event.ActionEvent;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/** Edits a draft; only Save sends an ownership-checked command to the world. */
public class UniformEditorDialog extends Dialog<Void> {

    private final ColorPicker[] colors = new ColorPicker[9];
    private final ComboBox<Uniform.StripeStyle> stripes = new ComboBox<>();
    private final ComboBox<Uniform.ChestStyle> chest = new ComboBox<>();
    private final ComboBox<Uniform.PantsStyle> pants = new ComboBox<>();
    private final VBox preview = Layouts.column(Layouts.Space.S);

    /**
     * Creates an editor for one kit of a club.
     *
     * @param club club whose kit is edited
     * @param gender team's gender
     * @param home true for the home kit, false for away
     * @param onSaved refresh callback after a successful command
     */
    public UniformEditorDialog(Club club, PlayerGender gender, boolean home, Runnable onSaved) {
        initOwner(Softman.getPrimaryStage());
        setTitle((gender == PlayerGender.M ? "Men's " : "Women's ") + (home ? "home" : "away") + " uniform");
        var info = club.getClubInfo();
        var uniform = info.getUniform(gender, home);
        var captions = new String[] {"Cap", "Primary color", "Secondary color", "Pants", "Socks", "Belt",
            "Shoes", "Back number", "Back name / front lettering"};
        var values = new String[] {uniform.capColor(), uniform.jerseyColor(), uniform.stripeColor(),
            uniform.pantsColor(), uniform.socksColor(), uniform.beltColor(), uniform.shoesColor(),
            uniform.numberColor(), uniform.nameColor()};
        var form = new GridPane(Layouts.Space.M.getPx(), Layouts.Space.S.getPx());
        for (int i = 0; i < colors.length; i++) {
            colors[i] = new ColorPicker(Color.web(values[i]));
            form.addRow(i, new Label(captions[i]), colors[i]);
        }
        stripes.getItems().setAll(Uniform.StripeStyle.values());
        stripes.setValue(uniform.stripeStyle());
        chest.getItems().setAll(Uniform.ChestStyle.values());
        chest.setValue(uniform.chestStyle());
        pants.getItems().setAll(Uniform.PantsStyle.LONG, Uniform.PantsStyle.THREE_QUARTER);
        if (gender == PlayerGender.F) {
            pants.getItems().add(Uniform.PantsStyle.SHORT);
        }
        pants.setValue(uniform.pantsStyle());
        form.addRow(9, new Label("Jersey style"), stripes);
        form.addRow(10, new Label("Chest"), chest);
        form.addRow(11, new Label("Pants length"), pants);

        Runnable refresh = () -> {
            colors[2].setDisable(stripes.getValue() == Uniform.StripeStyle.PLAIN);
            colors[4].setDisable(pants.getValue() == Uniform.PantsStyle.LONG);
            preview.getChildren().setAll(Uniforms.preview(draft(), info.getName(), info.getLogo()));
        };
        for (var picker : colors) {
            picker.valueProperty().addListener((obs, oldValue, newValue) -> refresh.run());
        }
        stripes.valueProperty().addListener((obs, oldValue, newValue) -> refresh.run());
        chest.valueProperty().addListener((obs, oldValue, newValue) -> refresh.run());
        pants.valueProperty().addListener((obs, oldValue, newValue) -> refresh.run());
        refresh.run();

        var scroll = new ScrollPane(Layouts.padded(Layouts.row(Layouts.Space.L, preview, form), Layouts.Space.M));
        scroll.setFitToWidth(true);
        getDialogPane().setContent(scroll);
        var save = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().setAll(save, ButtonType.CANCEL);
        getDialogPane().lookupButton(save).addEventFilter(ActionEvent.ACTION, event -> {
            var result = Softman.getWorld().execute(new Command.SetUniform(club.getId(), gender, home, draft()));
            if (!result.ok()) {
                event.consume();
                InfoUtils.showMessage(result.message());
                return;
            }
            onSaved.run();
        });
    }

    private Uniform draft() {
        return new Uniform(rgb(colors[0]), rgb(colors[1]), rgb(colors[2]), rgb(colors[3]), rgb(colors[4]),
            rgb(colors[5]), rgb(colors[6]), rgb(colors[7]), rgb(colors[8]),
            stripes.getValue(), chest.getValue(), pants.getValue());
    }

    private static String rgb(ColorPicker picker) {
        var color = picker.getValue();
        return String.format("#%02X%02X%02X", Math.round(color.getRed() * 255),
            Math.round(color.getGreen() * 255), Math.round(color.getBlue() * 255));
    }
}
