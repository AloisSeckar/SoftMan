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
import javafx.scene.control.ComboBox;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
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
    private final ComboBox<String> uniformKit = new ComboBox<>();
    private final ComboBox<String> uniformGender = new ComboBox<>();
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

        uniformKit.getItems().setAll("Home", "Away");
        uniformKit.setValue("Home");
        uniformKit.setOnAction(event -> refreshUniform());
        uniformGender.getItems().setAll("Men", "Women");
        uniformGender.setValue("Men");
        uniformGender.setOnAction(event -> refreshUniform());
        editUniform.setOnAction(event -> {
            if (displayedClub != null) {
                new UniformEditorDialog(displayedClub, selectedGender(), isHomeKit(), this::refreshUniform).showAndWait();
            }
        });
        uniforms = Layouts.column(Space.S,
            Layouts.row(Space.S, new Label("Uniform"), uniformKit, uniformGender),
            editUniform, uniformPreview);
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
        return "Home".equals(uniformKit.getValue());
    }

    private PlayerGender selectedGender() {
        return "Women".equals(uniformGender.getValue()) ? PlayerGender.F : PlayerGender.M;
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
