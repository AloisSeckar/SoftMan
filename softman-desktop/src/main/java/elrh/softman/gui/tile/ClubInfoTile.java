package elrh.softman.gui.tile;

import atlantafx.base.controls.Card;
import atlantafx.base.theme.Styles;
import elrh.softman.Softman;
import elrh.softman.gui.kit.Icons;
import elrh.softman.gui.kit.Images;
import elrh.softman.gui.kit.Layouts;
import elrh.softman.gui.kit.Layouts.Space;
import elrh.softman.gui.kit.Tokens;
import elrh.softman.gui.kit.Uniforms;
import elrh.softman.gui.utils.GUIUtils;
import elrh.softman.logic.core.Club;
import elrh.softman.logic.enums.PlayerGender;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;

public class ClubInfoTile extends Card {

    private final ImageView logoView = Images.rounded(4);
    private final Label nameLabel = new Label();
    private final Label ownerChip = new Label();
    private final Region colorStripe = new Region();
    private final Label stadiumValue = new Label();
    private final Label moneyValue = new Label();
    private final Label teamsValue = new Label();
    private final Label statusValue = new Label();
    private final ToggleButton homeKit = new ToggleButton("Home");
    private final ToggleButton womenKit = new ToggleButton("Women");
    private final Button editUniform = new Button("Edit uniform");
    private final VBox uniformPreview = Layouts.column(Space.S);
    private final VBox uniforms;
    private Club displayedClub;

    public ClubInfoTile() {
        nameLabel.getStyleClass().add(Tokens.DISPLAY);
        nameLabel.setWrapText(true);
        ownerChip.getStyleClass().add(Tokens.CHIP);

        setHeader(Layouts.row(Space.M, logoView, Layouts.column(Space.XS, nameLabel, ownerChip)));

        colorStripe.getStyleClass().add(Tokens.CLUB_STRIPE);

        var banner = new Region();
        banner.getStyleClass().add(Tokens.CLUB_BANNER);

        var facts = new GridPane(Space.M.getPx(), Space.S.getPx());
        facts.getStyleClass().add(Tokens.CLUB_FACTS);
        addFact(facts, 0, Feather.MAP_PIN, "Stadium", stadiumValue);
        addFact(facts, 1, Feather.DOLLAR_SIGN, "Budget", moneyValue);
        addFact(facts, 2, Feather.USERS, "Teams", teamsValue);
        addFact(facts, 3, Feather.CHECK_CIRCLE, "Status", statusValue);

        var awayKit = new ToggleButton("Away");
        var menKit = new ToggleButton("Men");
        var kitGroup = new ToggleGroup();
        var genderGroup = new ToggleGroup();
        var kitSelector = selector(kitGroup, homeKit, awayKit);
        var genderSelector = selector(genderGroup, menKit, womenKit);
        editUniform.setOnAction(event -> {
            if (displayedClub != null) {
                new UniformEditorDialog(displayedClub, selectedGender(), isHomeKit(), this::refreshUniform).showAndWait();
            }
        });
        uniforms = Layouts.column(Space.S,
            Layouts.row(Space.S, new Label("Uniform"), kitSelector, genderSelector, editUniform),
            uniformPreview);
        kitGroup.selectedToggleProperty().addListener((obs, previous, selected) -> {
            if (selected == null) {
                previous.setSelected(true);
            } else {
                refreshUniform();
            }
        });
        genderGroup.selectedToggleProperty().addListener((obs, previous, selected) -> {
            if (selected == null) {
                previous.setSelected(true);
            } else {
                refreshUniform();
            }
        });
        setBody(Layouts.column(Space.M, colorStripe, banner, facts, uniforms));
    }

    public void reload(Club club) {
        displayedClub = club;
        if (club != null) {
            var info = club.getClubInfo();
            nameLabel.setText(info.getName());
            stadiumValue.setText(info.getStadium());
            moneyValue.setText(String.format("$ %,d", info.getMoney()));
            teamsValue.setText(String.valueOf(club.getTeams().size()));
            var world = Softman.getWorld();
            statusValue.setText(club.isActive(world.getClock().getYear()) ? "Active" : "Inactive");
            setOwner(world.getUser().getActiveClub() == club);
            Images.setScaledImage(logoView, info.getLogo());
            GUIUtils.setBackgroundColor(colorStripe, club.getColor());
        } else {
            nameLabel.setText("No club selected");
            stadiumValue.setText("");
            moneyValue.setText("");
            teamsValue.setText("");
            statusValue.setText("");
            ownerChip.setVisible(false);
            Images.setScaledImage(logoView, "/img/ball.png");
            colorStripe.setBackground(null);
        }
        refreshUniform();
    }

    private boolean isHomeKit() {
        return homeKit.isSelected();
    }

    private PlayerGender selectedGender() {
        return womenKit.isSelected() ? PlayerGender.F : PlayerGender.M;
    }

    private static HBox selector(ToggleGroup group, ToggleButton first, ToggleButton second) {
        first.getStyleClass().add(Styles.LEFT_PILL);
        second.getStyleClass().add(Styles.RIGHT_PILL);
        first.setToggleGroup(group);
        second.setToggleGroup(group);
        first.setSelected(true);
        return new HBox(first, second);
    }

    private void refreshUniform() {
        uniforms.setVisible(displayedClub != null);
        uniforms.setManaged(displayedClub != null);
        uniformPreview.getChildren().clear();
        editUniform.setVisible(displayedClub != null && Softman.getWorld().getUser().getActiveClub() == displayedClub);
        editUniform.setManaged(editUniform.isVisible());
        if (displayedClub != null) {
            var info = displayedClub.getClubInfo();
            uniformPreview.getChildren().add(Uniforms.preview(
                info.getUniform(selectedGender(), isHomeKit()), info.getName(), info.getLogo()));
        }
    }

    private void setOwner(boolean managedByUser) {
        ownerChip.setVisible(true);
        ownerChip.setText(managedByUser ? "Your club" : "Computer");
        ownerChip.getStyleClass().remove(Styles.ACCENT);
        if (managedByUser) {
            ownerChip.getStyleClass().add(Styles.ACCENT);
        }
    }

    private static void addFact(GridPane grid, int row, Ikon icon, String caption, Label value) {
        var captionLabel = new Label(caption);
        captionLabel.getStyleClass().add(Tokens.CAPTION);
        value.getStyleClass().add(Styles.TEXT_BOLD);
        grid.addRow(row, Icons.of(icon), captionLabel, value);
    }

}
