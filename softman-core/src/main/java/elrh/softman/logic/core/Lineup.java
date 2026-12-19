package elrh.softman.logic.core;

import elrh.softman.logic.Result;
import elrh.softman.logic.IdSequence;
import elrh.softman.logic.core.data.LeagueInfo;
import elrh.softman.logic.core.data.LineupInfo;
import elrh.softman.logic.core.data.PlayerInfo;
import elrh.softman.logic.core.data.PlayerRecord;
import elrh.softman.logic.core.data.PlayerStats;
import elrh.softman.logic.enums.PlayerPosition;
import elrh.softman.utils.Constants;
import elrh.softman.utils.Utils;
import java.util.*;
import lombok.Getter;

public class Lineup {

    private final IdSequence ids;

    public static final int BATTING_SPOTS = 9;
    public static final int POSITION_PLAYERS = 10;
    public static final int FLEX_SPOT = POSITION_PLAYERS;
    public static final int SUBSTITUTES = 8;

    private static final List<PlayerPosition> FIELDING_WITH_OPO = List.of(
        PlayerPosition.PITCHER, PlayerPosition.CATCHER, PlayerPosition.FIRST_BASE,
        PlayerPosition.SECOND_BASE, PlayerPosition.THIRD_BASE, PlayerPosition.SHORT_STOP,
        PlayerPosition.LEFT_FIELD, PlayerPosition.CENTER_FIELD, PlayerPosition.RIGHT_FIELD,
        PlayerPosition.OFFENSIVE_ONLY
    );

    @Getter
    private final LineupInfo lineupInfo;

    @Getter
    private final List<List<PlayerRecord>> positionPlayers = new ArrayList<>(POSITION_PLAYERS);

    @Getter
    private final PlayerRecord[] substitutes = new PlayerRecord[SUBSTITUTES];

    // set by every lineup change, cleared once the defense has been checked
    private boolean defenseUnchecked = true;

    public Lineup(IdSequence ids, Long teamId, String teamName, String teamShortName, String teamLogo) {
        this.ids = ids;
        this.lineupInfo = new LineupInfo(teamId, teamName, teamShortName, teamLogo);
        this.lineupInfo.setLineupId(ids.allocate());
        reset();
    }

    // used when reassembling a loaded world, so the stored lineup identity and DP/FLEX flags are kept
    public Lineup(IdSequence ids, LineupInfo lineupInfo) {
        this.ids = ids;
        this.lineupInfo = lineupInfo;
        initEmptySlots();
    }

    /**
     * Creates an unnumbered lineup draft for editing.
     *
     * @param teamId team identifier
     * @param teamName team name
     * @param teamShortName short team name
     * @param teamLogo team logo
     * @return lineup draft that has not changed the world
     */
    public static Lineup draft(Long teamId, String teamName, String teamShortName, String teamLogo) {
        return new Lineup(null, new LineupInfo(teamId, teamName, teamShortName, teamLogo));
    }

    /**
     * Creates a numbered team lineup from this draft.
     *
     * @param ids identifier sequence of the world receiving the lineup
     * @return independent lineup with numbered player records
     */
    public Lineup copyForTeam(IdSequence ids) {
        var copy = new Lineup(ids, lineupInfo.getTeamId(), lineupInfo.getTeamName(),
            lineupInfo.getTeamShortName(), lineupInfo.getTeamLogo());
        copy.copyRecordsFrom(this);
        return copy;
    }

    public boolean isDefenseUnchecked() {
        return defenseUnchecked;
    }

    public void markDefenseChecked() {
        defenseUnchecked = false;
    }

    public void reset() {
        initEmptySlots();
        lineupInfo.setFlexActive(false);
        lineupInfo.setFlexInDpSpot(false);
        lineupInfo.setDpReEntered(false);
        lineupInfo.setFlexReEntered(false);
    }

    private void initEmptySlots() {
        positionPlayers.clear();
        for (int i = 0; i < POSITION_PLAYERS; i++) {
            positionPlayers.add(new ArrayList<>());
        }
        Arrays.fill(substitutes, null);
        defenseUnchecked = true;
    }

    public Result initPositionPlayer(int batOrder, PlayerRecord player) {
        if (batOrder > 0 && batOrder <= POSITION_PLAYERS) {
            var newList = new ArrayList<PlayerRecord>();
            if (player != null) {
                newList.add(player);
            }
            positionPlayers.set(batOrder - 1, newList);
            if (batOrder == FLEX_SPOT) {
                lineupInfo.setFlexActive(player != null);
            }
            defenseUnchecked = true;
            return Constants.RESULT_OK;
        } else {
            return new Result(false, String.format("Batting order %d out of bounds (1 - %d)", batOrder, POSITION_PLAYERS));
        }
    }

    /**
     * Restores a historical record into a batting or FLEX spot during world load without altering DP/FLEX flags.
     *
     * @param batOrder 1-based lineup spot (1-10)
     * @param player   record to append in stored order
     * @return ok result or out-of-bounds failure
     */
    public Result restorePositionPlayer(int batOrder, PlayerRecord player) {
        if (batOrder > 0 && batOrder <= POSITION_PLAYERS) {
            positionPlayers.get(batOrder - 1).add(player);
            return Constants.RESULT_OK;
        } else {
            return new Result(false, String.format("Batting order %d out of bounds (1 - %d)", batOrder, POSITION_PLAYERS));
        }
    }

    public Result initSubstitute(int subOrder, PlayerRecord player) {
        if (subOrder > 0 && subOrder <= SUBSTITUTES) {
            substitutes[subOrder - 1] = player;
            return Constants.RESULT_OK;
        } else {
            return new Result(false, String.format("Substitute position %d out of bounds (1 - %d)", subOrder, SUBSTITUTES));
        }
    }

    public Result substitutePlayer(int batOrder, PlayerRecord player) {
        if (batOrder > 0 && batOrder <= POSITION_PLAYERS) {
            var records = positionPlayers.get(batOrder - 1);
            if (Utils.listNotEmpty(records)) {
                records.add(player);
                defenseUnchecked = true;
                return Constants.RESULT_OK;
            } else {
                return new Result(false, String.format("Batting order %d not initialized", batOrder));
            }
        } else {
            return new Result(false, String.format("Batting order %d out of bounds (1 - %d)", batOrder, POSITION_PLAYERS));
        }
    }

    /**
     * Returns the 1-based batting order (1-9) that started as the Designated Player, or 0 if no DP was declared.
     *
     * @return DP batting spot (1-9) or 0
     */
    public int getDpSpot() {
        for (int i = 0; i < BATTING_SPOTS; i++) {
            var spot = positionPlayers.get(i);
            if (Utils.listNotEmpty(spot) && spot.getFirst().getPosition() == PlayerPosition.DESIGNATED_PLAYER) {
                return i + 1;
            }
        }
        return 0;
    }

    /**
     * Checks whether this lineup declared a DP and FLEX at the start of the game.
     *
     * @return true when a DP in spots 1-9 and a FLEX in spot 10 were initialized
     */
    public boolean startedWithDP() {
        return getDpSpot() > 0 && Utils.listNotEmpty(positionPlayers.get(FLEX_SPOT - 1));
    }

    /**
     * Checks whether the FLEX spot (10) is currently active (10-player lineup).
     *
     * @return true when 10 players are active
     */
    public boolean isFlexActive() {
        return lineupInfo.isFlexActive() && Utils.listNotEmpty(positionPlayers.get(FLEX_SPOT - 1));
    }

    /**
     * Checks whether the FLEX is currently batting in the DP spot (9-player lineup under WBSC 3.2.5(c)).
     *
     * @return true when the FLEX occupies the DP spot
     */
    public boolean isFlexInDpSpot() {
        return lineupInfo.isFlexInDpSpot();
    }

    /**
     * Returns the current number of active players in the lineup (10 with active FLEX, 9 otherwise).
     *
     * @return 10 or 9
     */
    public int getActivePlayerCount() {
        return isFlexActive() ? POSITION_PLAYERS : BATTING_SPOTS;
    }

    /**
     * Checks whether the DP can currently play defense for the FLEX (WBSC 3.2.4(b)(ii)).
     *
     * @return true when the lineup started with DP/FLEX and FLEX is currently active
     */
    public boolean canDpPlayDefenseForFlex() {
        return startedWithDP() && isFlexActive();
    }

    /**
     * Checks whether the given player is the original starting DP.
     *
     * @param player player to check
     * @return true if the player started in the DP spot
     */
    public boolean isStartingDp(PlayerInfo player) {
        int dpSpot = getDpSpot();
        return dpSpot > 0 && samePlayer(positionPlayers.get(dpSpot - 1).getFirst().getPlayer(), player);
    }

    /**
     * Checks whether the given player is the original starting FLEX.
     *
     * @param player player to check
     * @return true if the player started in spot 10 (FLEX)
     */
    public boolean isStartingFlex(PlayerInfo player) {
        return startedWithDP() && samePlayer(positionPlayers.get(FLEX_SPOT - 1).getFirst().getPlayer(), player);
    }

    /**
     * Checks whether the given player is the currently active FLEX in spot 10.
     *
     * @param player player to check
     * @return true if the player currently occupies active spot 10
     */
    public boolean isCurrentFlex(PlayerInfo player) {
        var flex = getCurrentBatter(FLEX_SPOT);
        return flex != null && samePlayer(flex.getPlayer(), player);
    }

    /**
     * Checks whether the given player can enter the DP spot to return the FLEX to spot 10 (WBSC 3.2.5(c)(iii)).
     *
     * @param player candidate player
     * @return true if the player is an eligible starting DP re-entry or unused substitute while FLEX is in the DP spot
     */
    public boolean canEnterAsDp(PlayerInfo player) {
        if (player == null || !startedWithDP() || !isFlexInDpSpot()) {
            return false;
        }
        return (isStartingDp(player) && !lineupInfo.isDpReEntered()) || isUnusedSubstitute(player);
    }

    // fastpitch rules: a starter may re-enter once into their own spot, a substitute never re-enters;
    // on offense, the active FLEX may enter the DP spot any number of times (WBSC 3.2.5(c))
    public List<PlayerInfo> getAvailableReplacements(int batOrder) {
        return getAvailableReplacements(batOrder, false);
    }

    /**
     * Returns players eligible to enter the given lineup spot.
     *
     * @param batOrder 1-based lineup spot (1-10)
     * @param offense  true when the team is batting (allows active FLEX to enter the DP spot)
     * @return list of eligible replacement players
     */
    public List<PlayerInfo> getAvailableReplacements(int batOrder, boolean offense) {
        var ret = new ArrayList<PlayerInfo>();
        if (batOrder < 1 || batOrder > POSITION_PLAYERS) {
            return ret;
        }
        int dpSpot = getDpSpot();
        if (batOrder == FLEX_SPOT) {
            // FLEX is defense-only; while FLEX bats in the DP spot, reverting to 10 happens via the DP spot
            if (offense || !startedWithDP() || isFlexInDpSpot()) {
                return ret;
            }
            var startingFlex = positionPlayers.get(FLEX_SPOT - 1).getFirst().getPlayer();
            if (!lineupInfo.isFlexReEntered() && !isCurrentlyActive(startingFlex)) {
                ret.add(startingFlex);
            }
            addUnusedSubstitutes(ret);
            return ret;
        }

        var spot = getSpot(batOrder);
        if (spot == null) {
            return ret;
        }

        if (startedWithDP() && batOrder == dpSpot) {
            var startingDp = spot.getFirst().getPlayer();
            if (!lineupInfo.isDpReEntered() && !isCurrentlyActive(startingDp)) {
                ret.add(startingDp);
            }
            if (isFlexInDpSpot()) {
                var startingFlex = positionPlayers.get(FLEX_SPOT - 1).getFirst().getPlayer();
                if (!lineupInfo.isFlexReEntered() && !isCurrentlyActive(startingFlex)) {
                    ret.add(startingFlex);
                }
            } else if (offense && isFlexActive()) {
                ret.add(getCurrentBatter(FLEX_SPOT).getPlayer());
            }
            addUnusedSubstitutes(ret);
            return ret;
        }

        var starter = spot.getFirst().getPlayer();
        if (!samePlayer(spot.getLast().getPlayer(), starter) && !hasReEntered(spot)) {
            ret.add(starter);
        }
        addUnusedSubstitutes(ret);
        return ret;
    }

    /**
     * Returns the defensive (or offense-only DP/OPO) positions valid for the given spot in the current lineup state.
     *
     * @param batOrder 1-based lineup spot (1-10)
     * @return allowed positions for defense
     */
    public List<PlayerPosition> getDefensivePositions(int batOrder) {
        if (batOrder < 1 || batOrder > POSITION_PLAYERS) {
            return List.of();
        }
        var fielding = PlayerPosition.getAvailablePositions(false, false);
        if (batOrder == FLEX_SPOT) {
            return (isFlexActive() || (startedWithDP() && !isFlexInDpSpot())) ? fielding : List.of();
        }
        if (getSpot(batOrder) == null) {
            return List.of();
        }
        if (isFlexActive()) {
            return batOrder == getDpSpot() ? PlayerPosition.getAvailablePositions(true, false) : FIELDING_WITH_OPO;
        }
        return fielding;
    }

    public Result replacePlayer(int batOrder, PlayerInfo player, PlayerPosition position) {
        return replacePlayer(batOrder, player, position, false, false, null);
    }

    /**
     * Substitutes a player into the given lineup spot, enforcing WBSC 3.2.4 and 3.2.5 DP/FLEX rules.
     *
     * @param batOrder          1-based lineup spot (1-10)
     * @param player            entering player
     * @param position          target position (fielding, DP, OPO, PH, or PR)
     * @param offense           true when substituting on offense
     * @param returnFlexToSpot10 when FLEX occupies the DP spot, true enters a substitute as DP and returns FLEX to spot 10
     * @param extraChanges      optional collector for automatic companion position changes (e.g. DP/OPO adjustment)
     * @return ok result or validation error
     */
    public Result replacePlayer(int batOrder, PlayerInfo player, PlayerPosition position,
                                boolean offense, boolean returnFlexToSpot10, List<PlayerRecord> extraChanges) {
        if (batOrder < 1 || batOrder > POSITION_PLAYERS) {
            return new Result(false, String.format("Batting order %d out of bounds (1 - %d)", batOrder, POSITION_PLAYERS));
        }
        int dpSpot = getDpSpot();
        if (offense && isCurrentFlex(player) && batOrder != dpSpot) {
            return new Result(false, "FLEX may enter on offense only for the DP (illegal re-entry)");
        }
        if (batOrder != FLEX_SPOT && getSpot(batOrder) == null) {
            return new Result(false, String.format("Batting order %d not initialized", batOrder));
        }
        if (player == null || getAvailableReplacements(batOrder, offense).stream().noneMatch(p -> samePlayer(p, player))) {
            return new Result(false, String.format("%s cannot enter the game at batting order %d", player, batOrder));
        }

        // 3.2.5(c): FLEX enters on offense for DP; carries defensive position into DP spot, lineup drops to 9
        if (startedWithDP() && batOrder == dpSpot && isFlexActive() && isCurrentFlex(player)) {
            var flexPos = getCurrentBatter(FLEX_SPOT).getPosition();
            appendRecord(positionPlayers.get(dpSpot - 1), player, flexPos);
            lineupInfo.setFlexActive(false);
            lineupInfo.setFlexInDpSpot(true);
            defenseUnchecked = true;
            return Constants.RESULT_OK;
        }

        // 3.2.5(c)(iii) or direct replacement of FLEX while FLEX is in the DP spot (9-player lineup)
        if (startedWithDP() && batOrder == dpSpot && isFlexInDpSpot()) {
            boolean revertToTen = isStartingDp(player) || (returnFlexToSpot10 && !isStartingFlex(player));
            if (isStartingFlex(player) && (returnFlexToSpot10 || position == PlayerPosition.DESIGNATED_PLAYER)) {
                return new Result(false, "Starting FLEX cannot enter as DP");
            }
            if (!offense && position == PlayerPosition.DESIGNATED_PLAYER) {
                revertToTen = true;
            }
            if (revertToTen) {
                if (!offense && position != PlayerPosition.DESIGNATED_PLAYER) {
                    return new Result(false, "Select DP position to return FLEX to the FLEX spot");
                }
                var currentFlex = getCurrentBatter(dpSpot);
                if (isStartingDp(player)) {
                    lineupInfo.setDpReEntered(true);
                }
                appendRecord(positionPlayers.get(dpSpot - 1), player, PlayerPosition.DESIGNATED_PLAYER);
                appendRecord(positionPlayers.get(FLEX_SPOT - 1), currentFlex.getPlayer(), currentFlex.getPosition());
                lineupInfo.setFlexActive(true);
                lineupInfo.setFlexInDpSpot(false);
                defenseUnchecked = true;
                return Constants.RESULT_OK;
            }
            if (position == null || !isAllowedPosition(batOrder, position, offense)) {
                return new Result(false, String.format("Position %s is not allowed at batting order %d", position, batOrder));
            }
            if (isStartingFlex(player)) {
                lineupInfo.setFlexReEntered(true);
            }
            appendRecord(positionPlayers.get(dpSpot - 1), player, position);
            defenseUnchecked = true;
            return Constants.RESULT_OK;
        }

        // 3.2.4(b)(iv): FLEX re-enters or substitute enters vacant spot 10, lineup reverts to 10
        if (batOrder == FLEX_SPOT && startedWithDP() && !isFlexActive() && !isFlexInDpSpot()) {
            if (position == null || !position.isFielding()) {
                return new Result(false, String.format("Position %s is not allowed at FLEX", position));
            }
            int holderOrder = findActiveSpotAtPosition(position, BATTING_SPOTS);
            if (isStartingFlex(player)) {
                lineupInfo.setFlexReEntered(true);
            }
            appendRecord(positionPlayers.get(FLEX_SPOT - 1), player, position);
            lineupInfo.setFlexActive(true);
            if (holderOrder == dpSpot) {
                var changed = appendRecord(positionPlayers.get(dpSpot - 1), getCurrentBatter(dpSpot).getPlayer(), PlayerPosition.DESIGNATED_PLAYER);
                recordChange(extraChanges, changed);
            } else if (holderOrder > 0 && dpSpot > 0 && getCurrentBatter(dpSpot).getPosition().isFielding()) {
                var changed = appendRecord(positionPlayers.get(holderOrder - 1), getCurrentBatter(holderOrder).getPlayer(), PlayerPosition.OFFENSIVE_ONLY);
                recordChange(extraChanges, changed);
            }
            defenseUnchecked = true;
            return Constants.RESULT_OK;
        }

        // Standard substitution into an active spot (1-9 or active FLEX)
        if (position == null || !isAllowedPosition(batOrder, position, offense)) {
            return new Result(false, String.format("Position %s is not allowed at batting order %d", position, batOrder));
        }
        if (startedWithDP() && batOrder == dpSpot && isStartingDp(player)) {
            lineupInfo.setDpReEntered(true);
        } else if (batOrder == FLEX_SPOT && isStartingFlex(player)) {
            lineupInfo.setFlexReEntered(true);
        }
        appendRecord(positionPlayers.get(batOrder - 1), player, position);
        defenseUnchecked = true;
        return Constants.RESULT_OK;
    }

    /**
     * Moves the DP onto defense for the FLEX (WBSC 3.2.4(b)(ii)-(iii)): the FLEX leaves the game and the lineup reverts to 9.
     *
     * @param extraChanges optional collector for automatic defensive position updates (DP or former OPO taking the FLEX's position)
     * @return ok result or validation error
     */
    public Result dpPlayDefenseForFlex(List<PlayerRecord> extraChanges) {
        if (!canDpPlayDefenseForFlex()) {
            return new Result(false, "DP can play defense for FLEX only when DP and FLEX are both active");
        }
        var flexRecord = getCurrentBatter(FLEX_SPOT);
        var flexPos = flexRecord.getPosition();
        int dpSpot = getDpSpot();
        var dpRecord = getCurrentBatter(dpSpot);

        lineupInfo.setFlexActive(false);
        if (flexPos != null && flexPos.isFielding()) {
            if (dpRecord != null && dpRecord.getPosition() == PlayerPosition.DESIGNATED_PLAYER) {
                var changed = appendRecord(positionPlayers.get(dpSpot - 1), dpRecord.getPlayer(), flexPos);
                recordChange(extraChanges, changed);
            } else {
                int opoSpot = findActiveSpotAtPosition(PlayerPosition.OFFENSIVE_ONLY, BATTING_SPOTS);
                if (opoSpot > 0) {
                    var changed = appendRecord(positionPlayers.get(opoSpot - 1), getCurrentBatter(opoSpot).getPlayer(), flexPos);
                    recordChange(extraChanges, changed);
                }
            }
        }
        defenseUnchecked = true;
        return Constants.RESULT_OK;
    }

    public Result changePosition(int batOrder, PlayerPosition position) {
        return changePosition(batOrder, position, null);
    }

    /**
     * Changes the defensive position of an active player, auto-swapping DP and OPO when applicable (WBSC 3.2.4(b)(i)).
     *
     * @param batOrder 1-based lineup spot (1-10)
     * @param position target position
     * @param changes  optional collector receiving every changed player record
     * @return ok result or validation error
     */
    public Result changePosition(int batOrder, PlayerPosition position, List<PlayerRecord> changes) {
        var current = getCurrentBatter(batOrder);
        if (current == null) {
            return new Result(false, String.format("Batting order %d not initialized", batOrder));
        }
        if (position == null || !getDefensivePositions(batOrder).contains(position)) {
            return new Result(false, String.format("Position %s is not allowed at batting order %d", position, batOrder));
        }
        var oldPos = current.getPosition();
        if (oldPos == position) {
            return new Result(false, String.format("%s already plays %s", current, position));
        }

        int dpSpot = getDpSpot();
        if (isFlexActive() && dpSpot > 0 && batOrder <= BATTING_SPOTS) {
            if (batOrder == dpSpot && oldPos == PlayerPosition.DESIGNATED_PLAYER && position.isFielding()) {
                int displaced = findActiveSpotAtPosition(position, BATTING_SPOTS, dpSpot);
                recordChange(changes, appendRecord(positionPlayers.get(dpSpot - 1), current.getPlayer(), position));
                if (displaced > 0) {
                    recordChange(changes, appendRecord(positionPlayers.get(displaced - 1),
                        getCurrentBatter(displaced).getPlayer(), PlayerPosition.OFFENSIVE_ONLY));
                }
                defenseUnchecked = true;
                return Constants.RESULT_OK;
            }
            if (batOrder == dpSpot && position == PlayerPosition.DESIGNATED_PLAYER && oldPos != null && oldPos.isFielding()) {
                int opoSpot = findActiveSpotAtPosition(PlayerPosition.OFFENSIVE_ONLY, BATTING_SPOTS, dpSpot);
                recordChange(changes, appendRecord(positionPlayers.get(dpSpot - 1), current.getPlayer(), position));
                if (opoSpot > 0) {
                    recordChange(changes, appendRecord(positionPlayers.get(opoSpot - 1),
                        getCurrentBatter(opoSpot).getPlayer(), oldPos));
                }
                defenseUnchecked = true;
                return Constants.RESULT_OK;
            }
            if (batOrder != dpSpot && position == PlayerPosition.OFFENSIVE_ONLY && oldPos != null && oldPos.isFielding()) {
                var dpCurrent = getCurrentBatter(dpSpot);
                int prevOpo = findActiveSpotAtPosition(PlayerPosition.OFFENSIVE_ONLY, BATTING_SPOTS, batOrder);
                recordChange(changes, appendRecord(positionPlayers.get(batOrder - 1), current.getPlayer(), position));
                if (dpCurrent != null && dpCurrent.getPosition() == PlayerPosition.DESIGNATED_PLAYER) {
                    recordChange(changes, appendRecord(positionPlayers.get(dpSpot - 1), dpCurrent.getPlayer(), oldPos));
                } else if (prevOpo > 0) {
                    recordChange(changes, appendRecord(positionPlayers.get(prevOpo - 1),
                        getCurrentBatter(prevOpo).getPlayer(), oldPos));
                }
                defenseUnchecked = true;
                return Constants.RESULT_OK;
            }
            if (batOrder != dpSpot && oldPos == PlayerPosition.OFFENSIVE_ONLY && position.isFielding()) {
                var dpCurrent = getCurrentBatter(dpSpot);
                int displaced = findActiveSpotAtPosition(position, BATTING_SPOTS, batOrder);
                recordChange(changes, appendRecord(positionPlayers.get(batOrder - 1), current.getPlayer(), position));
                if (dpCurrent != null && dpCurrent.getPosition() == position) {
                    recordChange(changes, appendRecord(positionPlayers.get(dpSpot - 1),
                        dpCurrent.getPlayer(), PlayerPosition.DESIGNATED_PLAYER));
                } else if (displaced > 0 && displaced != dpSpot) {
                    recordChange(changes, appendRecord(positionPlayers.get(displaced - 1),
                        getCurrentBatter(displaced).getPlayer(), PlayerPosition.OFFENSIVE_ONLY));
                }
                defenseUnchecked = true;
                return Constants.RESULT_OK;
            }
        }

        recordChange(changes, appendRecord(positionPlayers.get(batOrder - 1), current.getPlayer(), position));
        defenseUnchecked = true;
        return Constants.RESULT_OK;
    }

    public Result checkDefense() {
        var counts = new EnumMap<PlayerPosition, Integer>(PlayerPosition.class);
        for (int i = 1; i <= POSITION_PLAYERS; i++) {
            var current = getCurrentBatter(i);
            if (current != null) {
                if (!getDefensivePositions(i).contains(current.getPosition())) {
                    return new Result(false, String.format("%s (%s) needs a defensive position", current, current.getPosition()));
                }
                counts.merge(current.getPosition(), 1, Integer::sum);
            } else if (i <= BATTING_SPOTS) {
                return new Result(false, String.format("Batting order %d is empty", i));
            }
        }
        for (var position : PlayerPosition.getAvailablePositions(false, false)) {
            int count = counts.getOrDefault(position, 0);
            if (count == 0) {
                return new Result(false, String.format("Nobody plays %s", position));
            } else if (count > 1) {
                return new Result(false, String.format("%s is assigned more than once", position));
            }
        }
        return Constants.RESULT_OK;
    }

    // starting lineup validation (WBSC 3.2.5): spots 1-9 filled, no duplicate players/positions,
    // DP in spots 1-9 requires FLEX in spot 10 (with a fielding position) and vice versa
    public Result checkComplete() {
        var players = new ArrayList<PlayerInfo>();
        var positions = new ArrayList<PlayerPosition>();
        boolean hasDP = false;
        boolean hasFlex = false;

        for (int i = 1; i <= POSITION_PLAYERS; i++) {
            var current = getCurrentBatter(i);
            if (current == null || current.getPlayer() == null || current.getPosition() == null) {
                if (i <= BATTING_SPOTS) {
                    return new Result(false, "Positions 1-9 must be filled");
                }
                continue;
            }
            var pos = current.getPosition();
            if (i <= BATTING_SPOTS) {
                if (!pos.isFielding() && pos != PlayerPosition.DESIGNATED_PLAYER) {
                    return new Result(false, String.format("%s is not a valid starting position", pos));
                }
                if (pos == PlayerPosition.DESIGNATED_PLAYER) {
                    hasDP = true;
                }
            } else {
                if (!pos.isFielding()) {
                    return new Result(false, "FLEX must play a defensive position");
                }
                hasFlex = true;
            }
            if (players.contains(current.getPlayer())) {
                return new Result(false, String.format("%s is already filled", current.getPlayer().getName()));
            }
            if (positions.contains(pos)) {
                return new Result(false, String.format("%s is already filled", pos.name()));
            }
            players.add(current.getPlayer());
            positions.add(pos);
        }

        if (hasDP && !hasFlex) {
            return new Result(false, "A FLEX player must be named in spot 10 when using a DP");
        }
        if (hasFlex && !hasDP) {
            return new Result(false, "A DP must be named in spots 1-9 when using a FLEX player");
        }
        if (hasFlex && substitutes[SUBSTITUTES - 1] != null) {
            return new Result(false, "Maximum 7 substitutes allowed when using a DP/FLEX");
        }
        var bench = new ArrayList<PlayerInfo>();
        for (var sub : substitutes) {
            if (sub == null || sub.getPlayer() == null) {
                continue;
            }
            var subPlayer = sub.getPlayer();
            if (players.contains(subPlayer) || bench.contains(subPlayer)) {
                return new Result(false, String.format("%s is already filled", subPlayer.getName()));
            }
            bench.add(subPlayer);
        }
        return Constants.RESULT_OK;
    }

    // fallback for AI and full simulation: unsettled or duplicated players take the uncovered positions
    public List<PlayerRecord> settleDefense() {
        var changed = new ArrayList<PlayerRecord>();
        var missing = new ArrayList<>(PlayerPosition.getAvailablePositions(false, false));
        var unsettled = new ArrayList<Integer>();
        int dpSpot = getDpSpot();
        boolean flexActive = isFlexActive();
        boolean offenseOnlyClaimed = false;

        for (int i = 1; i <= POSITION_PLAYERS; i++) {
            var current = getCurrentBatter(i);
            if (current == null) {
                continue;
            }
            var pos = current.getPosition();
            if (pos != null && pos.isFielding() && missing.remove(pos)) {
                continue;
            }
            if (flexActive && !offenseOnlyClaimed
                && ((i == dpSpot && pos == PlayerPosition.DESIGNATED_PLAYER)
                    || (i != dpSpot && i <= BATTING_SPOTS && pos == PlayerPosition.OFFENSIVE_ONLY))) {
                offenseOnlyClaimed = true;
                continue;
            }
            unsettled.add(i);
        }

        // FLEX must always get a fielding position first if unsettled
        if (unsettled.remove(Integer.valueOf(FLEX_SPOT)) && !missing.isEmpty()) {
            changed.add(appendRecord(positionPlayers.get(FLEX_SPOT - 1),
                getCurrentBatter(FLEX_SPOT).getPlayer(), missing.removeFirst()));
        }
        // prefer putting an unsettled DP spot back to DP when no offense-only role is claimed
        if (flexActive && !offenseOnlyClaimed && unsettled.remove(Integer.valueOf(dpSpot))) {
            changed.add(appendRecord(positionPlayers.get(dpSpot - 1),
                getCurrentBatter(dpSpot).getPlayer(), PlayerPosition.DESIGNATED_PLAYER));
            offenseOnlyClaimed = true;
        }
        for (int batOrder : unsettled) {
            PlayerPosition position;
            if (!missing.isEmpty()) {
                position = missing.removeFirst();
            } else if (flexActive && !offenseOnlyClaimed) {
                position = batOrder == dpSpot ? PlayerPosition.DESIGNATED_PLAYER : PlayerPosition.OFFENSIVE_ONLY;
                offenseOnlyClaimed = true;
            } else {
                position = null;
            }
            if (position != null) {
                changed.add(appendRecord(positionPlayers.get(batOrder - 1), getCurrentBatter(batOrder).getPlayer(), position));
            }
        }
        return changed;
    }

    public PlayerRecord getCurrentBatter(int batOrder) {
        if (batOrder == FLEX_SPOT && !isFlexActive()) {
            return null;
        }
        if (batOrder > 0 && batOrder <= POSITION_PLAYERS) {
            var lineupSpot = positionPlayers.get(batOrder - 1);
            if (Utils.listNotEmpty(lineupSpot)) {
                return lineupSpot.get(lineupSpot.size() - 1);
            }
        }
        return null;
    }

    public PlayerRecord getCurrentPositionPlayer(PlayerPosition position) {
        if (position != null) {
            for (int i = 1; i <= POSITION_PLAYERS; i++) {
                var player = getCurrentBatter(i);
                if (player != null && position == player.getPosition()) {
                    return player;
                }
            }
        }
        return null;
    }

    public PlayerRecord[] getCurrentFielders() {
        var ret = new PlayerRecord[9];
        ret[0] = getCurrentPositionPlayer(PlayerPosition.PITCHER);
        ret[1] = getCurrentPositionPlayer(PlayerPosition.CATCHER);
        ret[2] = getCurrentPositionPlayer(PlayerPosition.FIRST_BASE);
        ret[3] = getCurrentPositionPlayer(PlayerPosition.SECOND_BASE);
        ret[4] = getCurrentPositionPlayer(PlayerPosition.THIRD_BASE);
        ret[5] = getCurrentPositionPlayer(PlayerPosition.SHORT_STOP);
        ret[6] = getCurrentPositionPlayer(PlayerPosition.LEFT_FIELD);
        ret[7] = getCurrentPositionPlayer(PlayerPosition.CENTER_FIELD);
        ret[8] = getCurrentPositionPlayer(PlayerPosition.RIGHT_FIELD);
        return ret;
    }

    public boolean useDP() {
        return isFlexActive();
    }

    /**
     * Builds a match-owned copy of a team's default lineup with fresh player records and initialized match stats.
     *
     * @param defaultLineup team's current default lineup
     * @param matchId       ID of the started match
     * @param matchStr      display label of the match
     * @param seasonYear    season year for stats context
     * @param league        league metadata for stats context
     * @return match-owned lineup isolated from the team's default lineup
     */
    public static Lineup forMatch(Lineup defaultLineup, Long matchId, String matchStr, int seasonYear, LeagueInfo league) {
        var info = defaultLineup.lineupInfo;
        var copy = new Lineup(defaultLineup.ids, info.getTeamId(), info.getTeamName(), info.getTeamShortName(), info.getTeamLogo());
        copy.copyRecordsFrom(defaultLineup);

        for (int i = 0; i < POSITION_PLAYERS; i++) {
            var lineupSpot = copy.positionPlayers.get(i);
            if (Utils.listNotEmpty(lineupSpot)) {
                var first = lineupSpot.getFirst();
                var stats = first.getStats();
                var playerString = String.format("%s, %s", first, first.getPosition());
                stats.init(matchId, matchStr, first.getPlayer().getPlayerId(), playerString);
                stats.initContext(seasonYear, league.getLeagueId(), league.getLeagueName(), league.getLevel(), league.getTier(),
                    copy.lineupInfo.getTeamId(), copy.lineupInfo.getTeamName());
                if (i < BATTING_SPOTS) {
                    stats.setBG(1);
                }
                first.setStats(stats);
            }
        }
        copy.defenseUnchecked = true;
        return copy;
    }

    private void copyRecordsFrom(Lineup source) {
        var starters = new PlayerRecord[POSITION_PLAYERS];
        for (int i = 0; i < POSITION_PLAYERS; i++) {
            var spot = source.positionPlayers.get(i);
            if (Utils.listNotEmpty(spot)) {
                var first = spot.getFirst();
                starters[i] = new PlayerRecord(ids, first.getPlayer(), first.getPosition());
            }
        }
        var bench = new PlayerRecord[SUBSTITUTES];
        for (int i = 0; i < SUBSTITUTES; i++) {
            var substitute = source.substitutes[i];
            if (substitute != null) {
                bench[i] = new PlayerRecord(ids, substitute.getPlayer(), substitute.getPosition());
            }
        }
        reset();
        for (int i = 0; i < POSITION_PLAYERS; i++) {
            if (starters[i] != null) {
                positionPlayers.get(i).add(starters[i]);
            }
        }
        lineupInfo.setFlexActive(starters[FLEX_SPOT - 1] != null);
        System.arraycopy(bench, 0, substitutes, 0, SUBSTITUTES);
    }

    private List<PlayerRecord> getSpot(int batOrder) {
        if (batOrder > 0 && batOrder <= POSITION_PLAYERS && Utils.listNotEmpty(positionPlayers.get(batOrder - 1))) {
            return positionPlayers.get(batOrder - 1);
        }
        return null;
    }

    private boolean isAllowedPosition(int batOrder, PlayerPosition position, boolean offense) {
        if (offense) {
            return batOrder != FLEX_SPOT && (position == PlayerPosition.PINCH_HITTER || position == PlayerPosition.PINCH_RUNNER);
        }
        return position == PlayerPosition.PINCH_HITTER || position == PlayerPosition.PINCH_RUNNER
            || getDefensivePositions(batOrder).contains(position);
    }

    // new record per change keeps the starter record intact; the same player keeps one stats line across spots
    private PlayerRecord appendRecord(List<PlayerRecord> spot, PlayerInfo player, PlayerPosition position) {
        var record = new PlayerRecord(ids, player, position);
        var previous = findPreviousRecord(player);
        if (previous != null) {
            record.setStats(previous.getStats());
        } else {
            var matchStats = findMatchStatsTemplate(spot);
            record.getStats().init(matchStats.getMatchId(), matchStats.getMatchStr(), player.getPlayerId(),
                String.format("%s, %s", player, position));
            record.getStats().initContext(matchStats.getSeasonYear(), matchStats.getLeagueId(), matchStats.getLeagueStr(),
                matchStats.getLeagueLevel(), matchStats.getLeagueTier(), matchStats.getTeamId(), matchStats.getTeamStr());
        }
        if (spot != positionPlayers.get(FLEX_SPOT - 1) && record.getStats().getMatchId() != null) {
            record.getStats().setBG(1);
        }
        spot.add(record);
        return record;
    }

    private PlayerRecord findPreviousRecord(PlayerInfo player) {
        for (var spot : positionPlayers) {
            if (spot != null) {
                for (var record : spot) {
                    if (samePlayer(record.getPlayer(), player)) {
                        return record;
                    }
                }
            }
        }
        return null;
    }

    private PlayerStats findMatchStatsTemplate(List<PlayerRecord> spot) {
        if (Utils.listNotEmpty(spot)) {
            return spot.getFirst().getStats();
        }
        for (var s : positionPlayers) {
            if (Utils.listNotEmpty(s)) {
                return s.getFirst().getStats();
            }
        }
        return new PlayerStats();
    }

    private int findActiveSpotAtPosition(PlayerPosition position, int maxOrder) {
        return findActiveSpotAtPosition(position, maxOrder, 0);
    }

    private int findActiveSpotAtPosition(PlayerPosition position, int maxOrder, int excludeOrder) {
        for (int i = 1; i <= maxOrder; i++) {
            if (i == excludeOrder) {
                continue;
            }
            var current = getCurrentBatter(i);
            if (current != null && current.getPosition() == position) {
                return i;
            }
        }
        return 0;
    }

    private void addUnusedSubstitutes(List<PlayerInfo> target) {
        for (var substitute : substitutes) {
            if (substitute != null && !hasAppeared(substitute.getPlayer())) {
                target.add(substitute.getPlayer());
            }
        }
    }

    private boolean isUnusedSubstitute(PlayerInfo player) {
        for (var substitute : substitutes) {
            if (substitute != null && samePlayer(substitute.getPlayer(), player) && !hasAppeared(player)) {
                return true;
            }
        }
        return false;
    }

    private boolean isCurrentlyActive(PlayerInfo player) {
        for (int i = 1; i <= POSITION_PLAYERS; i++) {
            var current = getCurrentBatter(i);
            if (current != null && samePlayer(current.getPlayer(), player)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasReEntered(List<PlayerRecord> spot) {
        var starter = spot.getFirst().getPlayer();
        boolean left = false;
        for (var record : spot) {
            boolean isStarter = samePlayer(record.getPlayer(), starter);
            if (!isStarter) {
                left = true;
            } else if (left) {
                return true;
            }
        }
        return false;
    }

    private boolean hasAppeared(PlayerInfo player) {
        for (var spot : positionPlayers) {
            if (spot != null && spot.stream().anyMatch(r -> samePlayer(r.getPlayer(), player))) {
                return true;
            }
        }
        return false;
    }

    private static void recordChange(List<PlayerRecord> changes, PlayerRecord record) {
        if (changes != null && record != null) {
            changes.add(record);
        }
    }

    private static boolean samePlayer(PlayerInfo a, PlayerInfo b) {
        return a != null && b != null && a.getPlayerId().equals(b.getPlayerId());
    }

}
