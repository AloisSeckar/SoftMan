package elrh.softman.test;

import elrh.softman.logic.Result;
import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.data.PlayerInfo;
import elrh.softman.logic.core.data.PlayerRecord;
import elrh.softman.logic.enums.PlayerGender;
import elrh.softman.logic.enums.PlayerPosition;
import elrh.softman.utils.Constants;
import elrh.softman.utils.factory.PlayerFactory;
import elrh.softman.test.utils.TestUtils;
import static elrh.softman.test.utils.TestUtils.ELEMENT_NAME;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.CoreMatchers.containsString;

public class LineupTest {

    private final RandomGenerator random = TestUtils.getTestRandom();
    private final PlayerInfo player1 = PlayerFactory.getRandomPlayer(PlayerGender.M, 2022, 1, Constants.START_YEAR, random).getPlayerInfo();
    private final PlayerInfo player2 = PlayerFactory.getRandomPlayer(PlayerGender.M, 2022, 2, Constants.START_YEAR, random).getPlayerInfo();

    private final PlayerRecord playerRecord1 = new PlayerRecord(player1, PlayerPosition.PITCHER);
    private final PlayerRecord playerRecord2 = new PlayerRecord(player2, PlayerPosition.CATCHER);

    private Lineup lineup;
    private Result result;

    @BeforeEach
    void setUp() {
        lineup = new Lineup(java.util.UUID.randomUUID(), ELEMENT_NAME, "E", ELEMENT_NAME);
    }

    @Test
    @DisplayName("initPositionPlayerTest")
    void initPositionPlayerTest() {
        result = lineup.initPositionPlayer(1, playerRecord1);
        assertTrue(result.ok(), "init player 1 should be successful");

        var retrieved = lineup.getPositionPlayers().get(0).get(0);
        assertEquals(1, retrieved.getPlayer().getNumber(), "player should be #1");
        assertEquals(PlayerPosition.PITCHER, retrieved.getPosition(), "position should be P");

        result = lineup.initPositionPlayer(0, playerRecord2);
        assertFalse(result.ok(), "init player 2 shouldn't be successful - out of bounds");
        assertThat(result.message(), containsString("out of bounds"));

        result = lineup.initPositionPlayer(100, playerRecord2);
        assertFalse(result.ok(), "init player 2 shouldn't be successful - out of bounds");
        assertThat(result.message(), containsString("out of bounds"));
    }

    @Test
    @DisplayName("initSubstituteTest")
    void initSubstituteTest() {
        result = lineup.initSubstitute(1, playerRecord2);
        assertTrue(result.ok(), "init sub 1 should be successful");

        var retrieved = lineup.getSubstitutes()[0];
        assertEquals(2, retrieved.getPlayer().getNumber(), "sub 1 should be #2");
        assertEquals(PlayerPosition.CATCHER, retrieved.getPosition(), "position should be C");

        result = lineup.initSubstitute(0, playerRecord1);
        assertFalse(result.ok(), "init sub 2 shouldn't be successful - out of bounds");
        assertThat(result.message(), containsString("out of bounds"));

        result = lineup.initSubstitute(100, playerRecord1);
        assertFalse(result.ok(), "init sub 2 shouldn't be successful - out of bounds");
        assertThat(result.message(), containsString("out of bounds"));
    }

    @Test
    @DisplayName("substitutePlayerTest")
    void substitutePlayerTest() {
        result = lineup.initPositionPlayer(1, playerRecord1);
        result = lineup.substitutePlayer(1, playerRecord2);
        assertTrue(result.ok(), "substitution 1 should be successful");

        var retrieved = lineup.getPositionPlayers().get(0).get(1);
        assertEquals(2, retrieved.getPlayer().getNumber(), "player should be #2");
        assertEquals(PlayerPosition.CATCHER, retrieved.getPosition(), "position should be C");

        result = lineup.substitutePlayer(2, playerRecord1);
        assertFalse(result.ok(), "substitution 2 shouldn't be successful - not initialized");
        assertThat(result.message(), containsString("not initialized"));

        result = lineup.substitutePlayer(0, playerRecord1);
        assertFalse(result.ok(), "substitution 2 shouldn't be successful - out of bounds");
        assertThat(result.message(), containsString("out of bounds"));

        result = lineup.substitutePlayer(100, playerRecord1);
        assertFalse(result.ok(), "substitution 2 shouldn't be successful - out of bounds");
        assertThat(result.message(), containsString("out of bounds"));
    }

    @Test
    @DisplayName("getCurrentBatterTest")
    void getCurrentBatterTest() {
        var retrieved = lineup.getCurrentBatter(1);
        assertNull(retrieved, "no batter[1] should be set yet");

        lineup.initPositionPlayer(1, playerRecord1);
        retrieved = lineup.getCurrentBatter(1);
        assertNotNull(retrieved, "batter[1] should be set now");
        assertEquals(1, retrieved.getPlayer().getNumber(), "player should be #1");
        assertEquals(PlayerPosition.PITCHER, retrieved.getPosition(), "position should be P");

        result = lineup.substitutePlayer(1, playerRecord2);
        retrieved = lineup.getCurrentBatter(1);
        assertNotNull(retrieved, "batter[1] should be set now");
        assertEquals(2, retrieved.getPlayer().getNumber(), "player should be #2");
        assertEquals(PlayerPosition.CATCHER, retrieved.getPosition(), "position should be C");
    }

    @Test
    @DisplayName("getCurrentPositionPlayerTest")
    void getCurrentPositionPlayerTest() {
        var retrieved = lineup.getCurrentPositionPlayer(PlayerPosition.PITCHER);
        assertNull(retrieved, "no pitcher should be set yet");

        lineup.initPositionPlayer(1, playerRecord1);
        retrieved = lineup.getCurrentPositionPlayer(PlayerPosition.PITCHER);
        assertNotNull(retrieved, "pitcher should be set now");
        assertEquals(1, retrieved.getPlayer().getNumber(), "player should be #1");
        assertEquals(PlayerPosition.PITCHER, retrieved.getPosition(), "position should be P");

        result = lineup.substitutePlayer(1, playerRecord2);
        retrieved = lineup.getCurrentPositionPlayer(PlayerPosition.CATCHER);
        assertNotNull(retrieved, "catcher should be set now");
        assertEquals(2, retrieved.getPlayer().getNumber(), "player should be #2");
        assertEquals(PlayerPosition.CATCHER, retrieved.getPosition(), "position should be C");

        retrieved = lineup.getCurrentPositionPlayer(PlayerPosition.PITCHER);
        assertNull(retrieved, "no pitcher should be set now");
    }

    @Test
    @DisplayName("getCurrentFieldersTest")
    void getCurrentFieldersTest() {
        lineup.initPositionPlayer(1, playerRecord1);
        lineup.initPositionPlayer(2, playerRecord2);

        var fielders = lineup.getCurrentFielders();
        assertNotNull(fielders[0], "pitcher should be set");
        assertEquals(1, fielders[0].getPlayer().getNumber(), "pitcher should be #1");
        assertNotNull(fielders[1], "catcher should be set");
        assertEquals(2, fielders[1].getPlayer().getNumber(), "catcher should be #2");
        assertNull(fielders[2], "first base shouldn't be set");
    }

    @Test
    @DisplayName("useDPTest")
    void useDPTest() {
        assertFalse(lineup.useDP(), "DP shouldn't be set");
        result = lineup.initPositionPlayer(10, playerRecord1);
        assertTrue(lineup.useDP(), "DP shouldn't be set");
    }

    private PlayerInfo[] fillDefense() {
        var positions = PlayerPosition.getAvailablePositions(false, false);
        var starters = new PlayerInfo[positions.size()];
        for (int i = 0; i < positions.size(); i++) {
            starters[i] = PlayerFactory.getRandomPlayer(PlayerGender.M, 2022, i + 10, Constants.START_YEAR, random).getPlayerInfo();
            lineup.initPositionPlayer(i + 1, new PlayerRecord(starters[i], positions.get(i)));
        }
        return starters;
    }

    @Test
    @DisplayName("replacementRulesTest")
    void replacementRulesTest() {
        var starters = fillDefense();
        lineup.initSubstitute(1, playerRecord1);

        assertEquals(1, lineup.getAvailableReplacements(1).size(), "only the bench player should be available");

        assertTrue(lineup.replacePlayer(1, player1, PlayerPosition.PINCH_HITTER).ok(), "sub should enter");
        assertFalse(lineup.replacePlayer(2, player1, PlayerPosition.PINCH_HITTER).ok(), "sub cannot enter twice");

        var available = lineup.getAvailableReplacements(1);
        assertEquals(1, available.size(), "only the starter re-entry should be available");
        assertEquals(starters[0], available.get(0), "starter should be able to re-enter");

        assertTrue(lineup.replacePlayer(1, starters[0], PlayerPosition.PITCHER).ok(), "starter should re-enter");
        assertTrue(lineup.getAvailableReplacements(1).isEmpty(), "removed sub and re-entered starter cannot come back");
        assertSame(lineup.getPositionPlayers().get(0).get(0).getStats(), lineup.getCurrentBatter(1).getStats(),
            "re-entered starter keeps one stats line");
    }

    @Test
    @DisplayName("defenseTest")
    void defenseTest() {
        fillDefense();
        lineup.initSubstitute(1, playerRecord1);
        assertTrue(lineup.checkDefense().ok(), "full defense should be valid");

        lineup.replacePlayer(6, player1, PlayerPosition.PINCH_RUNNER);
        assertFalse(lineup.checkDefense().ok(), "PR must get a defensive position");

        var settled = lineup.settleDefense();
        assertEquals(1, settled.size(), "only the PR should be settled");
        assertEquals(PlayerPosition.SHORT_STOP, lineup.getCurrentBatter(6).getPosition(), "PR should take the open position");
        assertTrue(lineup.checkDefense().ok(), "settled defense should be valid");

        assertTrue(lineup.changePosition(1, PlayerPosition.CATCHER).ok(), "position change should be accepted");
        assertFalse(lineup.checkDefense().ok(), "two catchers and no pitcher is invalid");
        assertTrue(lineup.changePosition(2, PlayerPosition.PITCHER).ok(), "position change should be accepted");
        assertTrue(lineup.checkDefense().ok(), "swapped defense should be valid");
        assertEquals(PlayerPosition.PITCHER, lineup.getPositionPlayers().get(0).get(0).getPosition(), "starter record stays untouched");
    }

    @Test
    @DisplayName("defenseUncheckedFlagTest")
    void defenseUncheckedFlagTest() {
        fillDefense();
        lineup.initSubstitute(1, playerRecord1);
        assertTrue(lineup.isDefenseUnchecked(), "new lineup should need a check");
        lineup.markDefenseChecked();
        assertFalse(lineup.isDefenseUnchecked(), "marked lineup should not need a check");

        lineup.replacePlayer(1, player1, PlayerPosition.PINCH_HITTER);
        assertTrue(lineup.isDefenseUnchecked(), "substitution should flag the defense");
        lineup.markDefenseChecked();

        lineup.changePosition(2, PlayerPosition.PITCHER);
        assertTrue(lineup.isDefenseUnchecked(), "position change should flag the defense");
    }

    private PlayerInfo[] fillDpLineup(int dpSpot) {
        var fielding = PlayerPosition.getAvailablePositions(false, false);
        var starters = new PlayerInfo[Lineup.POSITION_PLAYERS];
        int fieldIdx = 0;
        for (int i = 1; i <= Lineup.BATTING_SPOTS; i++) {
            starters[i - 1] = PlayerFactory.getRandomPlayer(PlayerGender.M, 2022, i + 10, Constants.START_YEAR, random).getPlayerInfo();
            var pos = (i == dpSpot) ? PlayerPosition.DESIGNATED_PLAYER : fielding.get(fieldIdx++);
            lineup.initPositionPlayer(i, new PlayerRecord(starters[i - 1], pos));
        }
        starters[Lineup.FLEX_SPOT - 1] = PlayerFactory.getRandomPlayer(PlayerGender.M, 2022, 20, Constants.START_YEAR, random).getPlayerInfo();
        lineup.initPositionPlayer(Lineup.FLEX_SPOT, new PlayerRecord(starters[Lineup.FLEX_SPOT - 1], fielding.get(fieldIdx)));
        return starters;
    }

    private PlayerInfo newSub(int number) {
        return PlayerFactory.getRandomPlayer(PlayerGender.M, 2022, number, Constants.START_YEAR, random).getPlayerInfo();
    }

    @Test
    @DisplayName("checkCompleteDpFlexValidationTest")
    void checkCompleteDpFlexValidationTest() {
        fillDpLineup(4);
        assertTrue(lineup.checkComplete().ok(), "valid 10-player DP/FLEX lineup should pass");

        // 3.2.5(a): DP without FLEX must be rejected
        lineup.initPositionPlayer(Lineup.FLEX_SPOT, null);
        assertFalse(lineup.checkComplete().ok(), "DP without FLEX must be rejected");

        // 3.2.5(a): FLEX without DP must be rejected
        fillDefense();
        lineup.initPositionPlayer(Lineup.FLEX_SPOT, new PlayerRecord(newSub(30), PlayerPosition.PITCHER));
        assertFalse(lineup.checkComplete().ok(), "FLEX without DP must be rejected");

        // 3.2.5(b): FLEX cannot hold DP position
        fillDpLineup(4);
        lineup.initPositionPlayer(4, new PlayerRecord(newSub(31), PlayerPosition.RIGHT_FIELD));
        lineup.initPositionPlayer(Lineup.FLEX_SPOT, new PlayerRecord(newSub(32), PlayerPosition.DESIGNATED_PLAYER));
        assertFalse(lineup.checkComplete().ok(), "DP in spot 10 must be rejected");

        // OPO is not allowed in starting lineup
        fillDpLineup(4);
        lineup.initPositionPlayer(4, new PlayerRecord(newSub(33), PlayerPosition.OFFENSIVE_ONLY));
        assertFalse(lineup.checkComplete().ok(), "OPO in starting lineup must be rejected");

        // 17-player lineup card cap: 8th substitute rejected when FLEX is filled
        fillDpLineup(4);
        lineup.initSubstitute(Lineup.SUBSTITUTES, new PlayerRecord(newSub(34), null));
        assertFalse(lineup.checkComplete().ok(), "8th substitute must be rejected when DP/FLEX is used");
    }

    @Test
    @DisplayName("checkCompleteBenchDuplicatesTest")
    void checkCompleteBenchDuplicatesTest() {
        var starters = fillDpLineup(4);
        var bench = newSub(40);
        lineup.initSubstitute(1, new PlayerRecord(bench, null));
        lineup.initSubstitute(2, new PlayerRecord(newSub(41), null));
        assertTrue(lineup.checkComplete().ok(), "distinct substitutes should pass");

        lineup.initSubstitute(2, new PlayerRecord(bench, null));
        assertFalse(lineup.checkComplete().ok(), "same substitute twice must be rejected");

        lineup.initSubstitute(2, new PlayerRecord(starters[0], null));
        assertFalse(lineup.checkComplete().ok(), "starter listed as substitute must be rejected");
    }

    @Test
    @DisplayName("dpPlaysDefenseForOtherPlayerOpoTest")
    void dpPlaysDefenseForOtherPlayerOpoTest() {
        var starters = fillDpLineup(4);
        assertTrue(lineup.checkDefense().ok(), "starting DP/FLEX defense should be valid");

        // 3.2.4(b)(i): DP moves to spot 1's position (P) -> spot 1 automatically becomes OPO
        assertTrue(lineup.changePosition(4, PlayerPosition.PITCHER).ok(), "DP should be allowed to take P");
        assertEquals(PlayerPosition.PITCHER, lineup.getCurrentBatter(4).getPosition(), "DP should play P");
        assertEquals(PlayerPosition.OFFENSIVE_ONLY, lineup.getCurrentBatter(1).getPosition(), "displaced player becomes OPO");
        assertTrue(lineup.checkDefense().ok(), "defense with DP at P and spot 1 as OPO should be valid");
        assertEquals(10, lineup.getActivePlayerCount(), "lineup stays at 10 players");

        // OPO is NOT considered to have left the game; spot 1 is still active and not offered as re-entry
        assertFalse(lineup.getAvailableReplacements(1).contains(starters[0]), "OPO never left the game");

        // Moving DP back to DP auto-restores OPO to P
        assertTrue(lineup.changePosition(4, PlayerPosition.DESIGNATED_PLAYER).ok(), "DP should return to DP");
        assertEquals(PlayerPosition.DESIGNATED_PLAYER, lineup.getCurrentBatter(4).getPosition(), "DP back to DP");
        assertEquals(PlayerPosition.PITCHER, lineup.getCurrentBatter(1).getPosition(), "OPO restored to P");
        assertTrue(lineup.checkDefense().ok(), "defense restored to valid");

        // Reverse direction: setting spot 2 (C) to OPO auto-moves DP to C
        assertTrue(lineup.changePosition(2, PlayerPosition.OFFENSIVE_ONLY).ok(), "fielder should move to OPO");
        assertEquals(PlayerPosition.OFFENSIVE_ONLY, lineup.getCurrentBatter(2).getPosition(), "spot 2 becomes OPO");
        assertEquals(PlayerPosition.CATCHER, lineup.getCurrentBatter(4).getPosition(), "DP auto-takes C");
        assertTrue(lineup.checkDefense().ok(), "defense valid after reverse OPO swap");

        // FLEX (spot 10) can never be set to OPO or DP
        assertFalse(lineup.changePosition(Lineup.FLEX_SPOT, PlayerPosition.OFFENSIVE_ONLY).ok(), "FLEX cannot be OPO");
        assertFalse(lineup.changePosition(Lineup.FLEX_SPOT, PlayerPosition.DESIGNATED_PLAYER).ok(), "FLEX cannot be DP");
    }

    @Test
    @DisplayName("dpPlaysDefenseForFlexAndRevertsToTenTest")
    void dpPlaysDefenseForFlexAndRevertsToTenTest() {
        var starters = fillDpLineup(4);
        var flexStarter = starters[Lineup.FLEX_SPOT - 1];
        var sub1 = newSub(41);
        lineup.initSubstitute(1, new PlayerRecord(sub1, null));

        // 3.2.4(b)(ii)-(iii): DP plays defense for FLEX (RF) -> FLEX leaves game, lineup drops to 9
        assertTrue(lineup.dpPlayDefenseForFlex(null).ok(), "DP should play defense for FLEX");
        assertFalse(lineup.isFlexActive(), "FLEX spot should be inactive");
        assertNull(lineup.getCurrentBatter(Lineup.FLEX_SPOT), "vacant FLEX spot returns null");
        assertEquals(9, lineup.getActivePlayerCount(), "lineup reverts to 9 players");
        assertEquals(PlayerPosition.RIGHT_FIELD, lineup.getCurrentBatter(4).getPosition(), "DP takes FLEX's defensive position");
        assertTrue(lineup.checkDefense().ok(), "9-player defense should be valid");
        assertFalse(lineup.getDefensivePositions(1).contains(PlayerPosition.OFFENSIVE_ONLY), "OPO not allowed at 9 players");

        // 3.2.4(b)(iv)(2): original starting FLEX re-enters spot 10 -> reverts to 10 players, DP returns to DP
        var flexReplacements = lineup.getAvailableReplacements(Lineup.FLEX_SPOT, false);
        assertTrue(flexReplacements.contains(flexStarter), "original FLEX should be eligible to re-enter");
        assertTrue(flexReplacements.contains(sub1), "unused bench sub should be eligible for FLEX");
        assertTrue(lineup.replacePlayer(Lineup.FLEX_SPOT, flexStarter, PlayerPosition.RIGHT_FIELD, false, false, null).ok(),
            "original FLEX should re-enter spot 10");
        assertTrue(lineup.isFlexActive(), "lineup reverts to 10 players");
        assertEquals(PlayerPosition.DESIGNATED_PLAYER, lineup.getCurrentBatter(4).getPosition(), "DP returns to DP");
        assertTrue(lineup.checkDefense().ok(), "10-player defense should be valid");

        // 3.2.4(b)(ii): DP plays defense for FLEX a 2nd time -> original FLEX has used re-entry and cannot return
        assertTrue(lineup.dpPlayDefenseForFlex(null).ok(), "DP may play defense for FLEX any number of times");
        assertFalse(lineup.getAvailableReplacements(Lineup.FLEX_SPOT, false).contains(flexStarter),
            "original FLEX cannot re-enter a second time");

        // 3.2.4(b)(iv)(1): bench substitute enters spot 10 -> reverts to 10 players
        assertTrue(lineup.replacePlayer(Lineup.FLEX_SPOT, sub1, PlayerPosition.RIGHT_FIELD, false, false, null).ok(),
            "substitute should enter spot 10");
        assertTrue(lineup.isFlexActive(), "lineup reverts to 10 with sub FLEX");
        assertTrue(lineup.checkDefense().ok(), "10-player defense valid");
    }

    @Test
    @DisplayName("dpPlaysDefenseForFlexWhileOpoActiveTest")
    void dpPlaysDefenseForFlexWhileOpoActiveTest() {
        fillDpLineup(4);
        // DP takes P (spot 1 becomes OPO), FLEX plays RF
        assertTrue(lineup.changePosition(4, PlayerPosition.PITCHER).ok());
        assertEquals(PlayerPosition.OFFENSIVE_ONLY, lineup.getCurrentBatter(1).getPosition());

        // Now DP plays defense for FLEX -> FLEX leaves, former OPO (spot 1) returns to defense at RF
        assertTrue(lineup.dpPlayDefenseForFlex(null).ok());
        assertEquals(9, lineup.getActivePlayerCount());
        assertEquals(PlayerPosition.PITCHER, lineup.getCurrentBatter(4).getPosition());
        assertEquals(PlayerPosition.RIGHT_FIELD, lineup.getCurrentBatter(1).getPosition());
        assertTrue(lineup.checkDefense().ok(), "all 9 spots cover defense after OPO returns");
    }

    @Test
    @DisplayName("flexEntersOffenseForDpAndRevertsToTenTest")
    void flexEntersOffenseForDpAndRevertsToTenTest() {
        var starters = fillDpLineup(4);
        var dpStarter = starters[3];
        var flexStarter = starters[Lineup.FLEX_SPOT - 1];
        var flexOriginalStats = lineup.getCurrentBatter(Lineup.FLEX_SPOT).getStats();
        var sub1 = newSub(51);
        lineup.initSubstitute(1, new PlayerRecord(sub1, null));

        // 3.2.5(d): FLEX entering on offense for non-DP spot is illegal
        assertFalse(lineup.getAvailableReplacements(1, true).contains(flexStarter), "FLEX not available for non-DP spot");
        assertFalse(lineup.replacePlayer(1, flexStarter, PlayerPosition.PINCH_HITTER, true, false, null).ok(),
            "FLEX for non-DP spot must be rejected");

        // FLEX cannot enter DP spot on defense
        assertFalse(lineup.getAvailableReplacements(4, false).contains(flexStarter), "FLEX only enters DP spot on offense");

        // 3.2.5(c): FLEX enters on offense for DP -> carries defensive position (RF), spot 10 vacated, drops to 9
        assertTrue(lineup.getAvailableReplacements(4, true).contains(flexStarter), "FLEX available for DP on offense");
        assertTrue(lineup.replacePlayer(4, flexStarter, PlayerPosition.RIGHT_FIELD, true, false, null).ok(),
            "FLEX should enter DP spot on offense");
        assertFalse(lineup.isFlexActive(), "spot 10 vacated");
        assertTrue(lineup.isFlexInDpSpot(), "FLEX now occupies DP spot");
        assertNull(lineup.getCurrentBatter(Lineup.FLEX_SPOT), "spot 10 returns null");
        assertEquals(flexStarter, lineup.getCurrentBatter(4).getPlayer(), "FLEX bats in DP spot");
        assertEquals(PlayerPosition.RIGHT_FIELD, lineup.getCurrentBatter(4).getPosition(), "FLEX carries RF position");
        assertSame(flexOriginalStats, lineup.getCurrentBatter(4).getStats(), "FLEX keeps unified stats across spots");
        assertTrue(lineup.checkDefense().ok(), "9-player defense is immediately valid");

        // 3.2.5(c)(iii)(2): original DP re-enters DP spot -> FLEX returns to spot 10 (10 players)
        assertTrue(lineup.getAvailableReplacements(4, true).contains(dpStarter), "original DP can re-enter");
        assertTrue(lineup.replacePlayer(4, dpStarter, PlayerPosition.DESIGNATED_PLAYER, true, true, null).ok(),
            "original DP re-enters and returns FLEX to spot 10");
        assertTrue(lineup.isFlexActive(), "lineup reverts to 10");
        assertFalse(lineup.isFlexInDpSpot(), "FLEX back in spot 10");
        assertEquals(dpStarter, lineup.getCurrentBatter(4).getPlayer());
        assertEquals(flexStarter, lineup.getCurrentBatter(Lineup.FLEX_SPOT).getPlayer());
        assertSame(flexOriginalStats, lineup.getCurrentBatter(Lineup.FLEX_SPOT).getStats(), "FLEX still shares same stats");
        assertTrue(lineup.checkDefense().ok());

        // 3.2.5(c)(ii): FLEX enters DP spot a 2nd time (unlimited) -> original DP cannot re-enter again
        assertTrue(lineup.replacePlayer(4, flexStarter, PlayerPosition.RIGHT_FIELD, true, false, null).ok(),
            "FLEX may enter DP spot any number of times");
        assertFalse(lineup.getAvailableReplacements(4, true).contains(dpStarter), "original DP already used re-entry");

        // 3.2.5(c)(iii)(1): bench sub enters DP spot and returns FLEX to spot 10
        assertTrue(lineup.replacePlayer(4, sub1, PlayerPosition.DESIGNATED_PLAYER, false, true, null).ok(),
            "bench sub enters as DP and returns FLEX to spot 10");
        assertTrue(lineup.isFlexActive(), "lineup reverts to 10");
        assertEquals(sub1, lineup.getCurrentBatter(4).getPlayer());
        assertEquals(flexStarter, lineup.getCurrentBatter(Lineup.FLEX_SPOT).getPlayer());
        assertTrue(lineup.checkDefense().ok());
    }

    @Test
    @DisplayName("replaceFlexDirectlyWhileInDpSpotTest")
    void replaceFlexDirectlyWhileInDpSpotTest() {
        var starters = fillDpLineup(4);
        var dpStarter = starters[3];
        var flexStarter = starters[Lineup.FLEX_SPOT - 1];
        var sub1 = newSub(61);
        lineup.initSubstitute(1, new PlayerRecord(sub1, null));

        // FLEX enters DP spot (9 players)
        assertTrue(lineup.replacePlayer(4, flexStarter, PlayerPosition.RIGHT_FIELD, true, false, null).ok());

        // Bench sub replaces FLEX directly at 9 players (returnFlexToSpot10 = false)
        assertTrue(lineup.replacePlayer(4, sub1, PlayerPosition.RIGHT_FIELD, false, false, null).ok(),
            "bench sub should replace FLEX directly at 9 players");
        assertFalse(lineup.isFlexActive(), "lineup stays at 9 players");
        assertTrue(lineup.isFlexInDpSpot(), "sub holds FLEX role in DP spot");
        assertEquals(sub1, lineup.getCurrentBatter(4).getPlayer());

        // Original FLEX cannot enter as DP, but CAN re-enter directly for sub1 at 9 players
        assertFalse(lineup.replacePlayer(4, flexStarter, PlayerPosition.DESIGNATED_PLAYER, false, true, null).ok(),
            "starting FLEX cannot enter as DP");
        assertTrue(lineup.replacePlayer(4, flexStarter, PlayerPosition.RIGHT_FIELD, false, false, null).ok(),
            "starting FLEX can re-enter for FLEX sub at 9 players");
        assertFalse(lineup.isFlexActive(), "still 9 players");

        // Original DP can still re-enter and push FLEX back to spot 10
        assertTrue(lineup.replacePlayer(4, dpStarter, PlayerPosition.DESIGNATED_PLAYER, false, true, null).ok(),
            "starting DP returns FLEX to spot 10");
        assertTrue(lineup.isFlexActive(), "reverted to 10 players");
        assertEquals(flexStarter, lineup.getCurrentBatter(Lineup.FLEX_SPOT).getPlayer());
        assertTrue(lineup.checkDefense().ok());
    }

    @Test
    @DisplayName("settleDefenseWithDpFlexOpoTest")
    void settleDefenseWithDpFlexOpoTest() {
        var starters = fillDpLineup(4);
        var flexStarter = starters[Lineup.FLEX_SPOT - 1];

        // DP plays P (spot 1 is OPO), then FLEX enters on offense for DP -> drops to 9, spot 1 still OPO and P is open
        assertTrue(lineup.changePosition(4, PlayerPosition.PITCHER).ok());
        assertTrue(lineup.replacePlayer(4, flexStarter, PlayerPosition.RIGHT_FIELD, true, false, null).ok());
        assertFalse(lineup.checkDefense().ok(), "OPO invalid once lineup drops to 9");

        var settled = lineup.settleDefense();
        assertEquals(1, settled.size(), "OPO should be settled to open fielding position");
        assertEquals(PlayerPosition.PITCHER, lineup.getCurrentBatter(1).getPosition(), "former OPO takes open P");
        assertTrue(lineup.checkDefense().ok(), "settled 9-player defense is valid");
    }

}
