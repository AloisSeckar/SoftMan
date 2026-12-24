package elrh.softman.gui.kit;

import java.util.List;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

// Style classes defined in softman.css; keep both in sync
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Tokens {

    public static final String CAPTION = "sm-caption";
    public static final String BODY = "sm-body";
    public static final String TITLE = "sm-title";
    public static final String DISPLAY = "sm-display";
    public static final String MONO = "sm-mono";

    public static final String COMPACT = "sm-compact";

    public static final String CHIP = "sm-chip";
    public static final String RESULT_WIN = "sm-result-win";
    public static final String RESULT_LOSS = "sm-result-loss";
    public static final String RESULT_DRAW = "sm-result-draw";

    public static final String CARD_TITLE = "sm-card-title";

    public static final String RATING = "sm-rating";
    public static final String RATING_VALUE = "sm-rating-value";
    public static final String RATING_LOW = "sm-rating-low";
    public static final String RATING_MID = "sm-rating-mid";
    public static final String RATING_GOOD = "sm-rating-good";
    public static final String RATING_ELITE = "sm-rating-elite";
    public static final List<String> RATING_TIERS = List.of(RATING_LOW, RATING_MID, RATING_GOOD, RATING_ELITE);
    public static final String RATING_CELL = "sm-rating-cell";

    public static final String CLUB_BANNER = "sm-club-banner";
    public static final String CLUB_STRIPE = "sm-club-stripe";
    public static final String CLUB_FACTS = "sm-club-facts";
    public static final String SWATCH = "sm-swatch";
    /** Theme-aware backing for data-coloured uniform drawings. */
    public static final String UNIFORM_PREVIEW = "sm-uniform-preview";

    public static final String APP_BAR = "sm-app-bar";
    public static final String STATUS_BAR = "sm-status-bar";
    public static final String LIST_ROW = "sm-list-row";
    public static final String READONLY = "sm-readonly";
    public static final String PLACEHOLDER = "sm-placeholder";

    public static final String BOX_SCORE = "sm-box-score";
    public static final String BOX_CELL = "sm-box-cell";
    public static final String BOX_HEAD = "sm-box-head";
    public static final String BOX_TEAM = "sm-box-team";
    public static final String BOX_TOTAL = "sm-box-total";

    public static final String FIELD_POSITION = "sm-field-position";

    public static final String PLAYER_CHIP = "sm-player-chip";
    /** Highlighted state of a clicked player chip. */
    public static final String PLAYER_CHIP_SELECTED = "sm-player-chip-selected";
    /** Dimmed state of a player chip while it is being dragged. */
    public static final String PLAYER_CHIP_DRAGGING = "sm-player-chip-dragging";
    /** Floating snapshot of a player chip that follows the cursor during a drag. */
    public static final String DRAG_GHOST = "sm-drag-ghost";
    public static final String POSITION_COMBO = "sm-position-combo";
    public static final String DROP_TARGET = "sm-drop-target";
    /** Brief highlight flashed on a lineup spot when a chip lands on it. */
    public static final String DROP_FLASH = "sm-drop-flash";

    public static final String CAL_CELL = "sm-cal-cell";
    public static final String CAL_WEEKDAY = "sm-cal-weekday";
    public static final String CAL_PAST = "sm-cal-past";
    public static final String CAL_TODAY = "sm-cal-today";
    /** Contrasting backing for day numbers and live captions on club colours. */
    public static final String CAL_BADGE = "sm-cal-badge";
    /** Large W/L score or Live caption over a match logo. */
    public static final String CAL_RESULT = "sm-cal-result";
    /** Today's ring on a cell with a light club colour. */
    public static final String CAL_ON_LIGHT = "sm-cal-on-light";
    /** Today's ring on a cell with a dark club colour. */
    public static final String CAL_ON_DARK = "sm-cal-on-dark";
    public static final String CAL_TRAINING = "sm-cal-training";
    public static final String CAL_CLICKABLE = "sm-cal-clickable";
    public static final String CAL_SELECTED = "sm-cal-selected";
}
