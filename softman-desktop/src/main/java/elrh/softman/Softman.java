package elrh.softman;

import atlantafx.base.theme.NordDark;
import atlantafx.base.theme.NordLight;
import atlantafx.base.theme.Theme;
import elrh.softman.db.SqliteNameSource;
import elrh.softman.db.SqliteGameRepository;
import elrh.softman.gui.MainLayout;
import elrh.softman.gui.sim.SimulationController;
import elrh.softman.gui.utils.InfoUtils;
import elrh.softman.logic.Result;
import elrh.softman.logic.World;
import elrh.softman.logic.interfaces.IGameRepository;
import elrh.softman.utils.Constants;
import elrh.softman.utils.factory.AssociationFactory;
import elrh.softman.utils.factory.PlayerFactory;
import java.util.Objects;
import java.util.prefs.Preferences;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.input.*;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class Softman extends Application {
    
    private static Stage primaryStage;
    private static World world;
    private static IGameRepository gameRepository;
    private static ProgressIndicator spinner;
    private static SimulationController simulation;
    private static String startupWarning;

    /** Returns the active game world for the desktop client. */
    public static World getWorld() {
        return world;
    }

    /** Returns the controller that advances time for the active world in the background. */
    public static SimulationController getSimulation() {
        return simulation;
    }

    /** Replaces the active game world (used by startup, game transitions, and GUI tests). */
    public static void setWorld(World newWorld) {
        world = Objects.requireNonNull(newWorld);
    }

    /** Starts a fresh game in a new World instance and refreshes the UI. */
    public static void newGame() {
        var fresh = new World();
        wireWorld(fresh);
        AssociationFactory.populateAssociation(fresh);
        world = fresh;
        MainLayout.getInstance().setUp();
    }

    /**
     * Loads the saved game into a fresh World instance and switches to it on success.
     *
     * @return result of the load operation; on failure the current world remains untouched
     */
    public static Result loadGame() {
        var fresh = new World();
        fresh.setGameRepository(gameRepository);
        var result = fresh.loadGame(Constants.DEFAULT_GAME_ID);
        if (result.ok()) {
            wireWorld(fresh);
            world = fresh;
            MainLayout.getInstance().setUp();
        }
        return result;
    }

    /**
     * Saves the active world to the default save slot.
     *
     * @return result of the save operation
     */
    public static Result saveGame() {
        return world.saveGame(Constants.DEFAULT_GAME_ID);
    }

    @Override
    public void start(Stage primaryStage) {
        setupGame();
        
        Softman.primaryStage = primaryStage;
        setupStage();
        primaryStage.show();
        if (startupWarning != null) {
            InfoUtils.showMessage(startupWarning);
        }
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void main(String[] args) {
        launch(args);
    }
    
    /** Requests closing the GUI window; the close-request handler may still abort it. */
    public static void requestClose() {
        primaryStage.fireEvent(new WindowEvent(primaryStage, WindowEvent.WINDOW_CLOSE_REQUEST));
    }

    /** Interceptor that can still abort closing the GUI window */
    private static void onCloseRequest(WindowEvent event) {
        /* 
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Really quit?", ButtonType.YES, ButtonType.NO);
        alert.initOwner(primaryStage);
        alert.showAndWait();
        if (alert.getResult() != ButtonType.YES) {
            event.consume();
        }
        */
    }

    /** Runs after the window closed, on every exit path (title bar, Esc, Game → Exit), and saves the game. */
    @Override
    public void stop() {
        tearDownGame();
    }

    ////////////////////////////////////////////////////////////////////////////
    private void setupStage() {
        spinner = new ProgressIndicator();
        spinner.setVisible(false);
        simulation = new SimulationController(spinner);

        var wrappingLayout = new StackPane(MainLayout.getInstance(), spinner);

        var scene = new Scene(wrappingLayout, 0, 0);
        applyTheme(scene);

        wireWorld(world);
        MainLayout.getInstance().setUp();
        
        primaryStage.setTitle("SOFTMAN 0.1");
        primaryStage.setScene(scene);
        primaryStage.setFullScreenExitHint("");
        primaryStage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);

        // primaryStage.setFullScreen(true);
        primaryStage.setMaximized(true);
        primaryStage.setOnCloseRequest(Softman::onCloseRequest);

        primaryStage.addEventHandler(KeyEvent.KEY_RELEASED, (KeyEvent event) -> {
            if (KeyCode.ESCAPE == event.getCode()) {
                requestClose();
            }
        });
    }

    private static final String PREF_DARK_THEME = "darkTheme";
    private static Preferences preferences = Preferences.userNodeForPackage(Softman.class);
    private static boolean darkTheme = preferences.getBoolean(PREF_DARK_THEME, false);

    /**
     * Applies the active theme and the application stylesheet to a scene.
     *
     * @param scene the scene to style
     */
    public static void applyTheme(Scene scene) {
        applyStylesheet(darkTheme);
        scene.getStylesheets().add(Softman.class.getResource("/css/softman.css").toExternalForm());
    }

    /**
     * Returns whether the dark theme is active.
     *
     * @return {@code true} if dark theme is enabled, {@code false} for light theme
     */
    public static boolean isDarkTheme() {
        return darkTheme;
    }

    /**
     * Switches the active theme and persists the choice in user preferences.
     *
     * @param dark {@code true} for dark theme, {@code false} for light theme
     */
    public static void setDarkTheme(boolean dark) {
        darkTheme = dark;
        preferences.putBoolean(PREF_DARK_THEME, dark);
        applyStylesheet(dark);
    }

    /**
     * Replaces the backing preference store and reloads the saved theme choice.
     *
     * @param prefs the preference node to use
     */
    public static void setPreferences(Preferences prefs) {
        preferences = Objects.requireNonNull(prefs);
        darkTheme = preferences.getBoolean(PREF_DARK_THEME, false);
    }

    // the user-agent stylesheet is global, so every open scene switches at once
    private static void applyStylesheet(boolean dark) {
        Theme theme = dark ? new NordDark() : new NordLight();
        Application.setUserAgentStylesheet(theme.getUserAgentStylesheet());
    }

    private static void wireWorld(World target) {
        target.setGameRepository(gameRepository);
        target.setConfirmationPrompt(InfoUtils::confirm);
    }

    private static SqliteNameSource nameSource;

    private static void setupGame() {
        nameSource = new SqliteNameSource();
        PlayerFactory.setNameSource(nameSource);
        gameRepository = new SqliteGameRepository();

        var fresh = new World();
        fresh.setGameRepository(gameRepository);
        if (fresh.hasSaveFile(Constants.DEFAULT_GAME_ID)) {
            var result = fresh.loadGame(Constants.DEFAULT_GAME_ID);
            if (result.ok()) {
                world = fresh;
                return;
            }
            startupWarning = "Could not load the saved game: " + result.message()
                + "\nA new game will start. Saving it will replace an incompatible save;"
                + " other load failures prevent saving to this slot.";
            fresh = new World();
            fresh.setGameRepository(gameRepository);
        }
        AssociationFactory.populateAssociation(fresh);
        world = fresh;
    }
    
    private static void tearDownGame() {
        if (world != null) {
            var result = world.saveGame(Constants.DEFAULT_GAME_ID);
            if (!result.ok()) {
                LOG.error("Could not save game on exit: {}", result.message());
            }
        }
        if (nameSource != null) {
            nameSource.close();
        }
    }
}
