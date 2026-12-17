package elrh.softman.logic.strategy;

import elrh.softman.logic.MatchSimulator;
import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.data.PlayerInfo;
import elrh.softman.logic.enums.PlayerPosition;
import elrh.softman.logic.interfaces.ISubstitutionStrategy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;

public class RandomSubstitutionStrategy implements ISubstitutionStrategy {

    protected final RandomGenerator random;

    private static final int FIRST_INNING = 3;

    // "1 in N" chances
    private static final int PINCH_HITTER_ODDS = 30;
    private static final int PINCH_RUNNER_ODDS = 20;
    private static final int DEFENSE_HALF_START_ODDS = 6;
    private static final int DEFENSE_ODDS = 40;
    private static final int REPLACE_UNSETTLED_ODDS = 2;
    private static final int DP_DEFENSE_FOR_OTHER_ODDS = 12;
    private static final int DP_RETURN_OFFENSE_ONLY_ODDS = 8;
    private static final int DP_DEFENSE_FOR_FLEX_ODDS = 16;
    private static final int EXPAND_TO_TEN_ODDS = 10;

    public RandomSubstitutionStrategy(RandomGenerator random) {
        this.random = random;
    }

    @Override
    public List<PlayerInfo> rankCandidates(MatchSimulator sim, List<PlayerInfo> candidates) {
        var ranked = new ArrayList<>(candidates);
        for (int i = ranked.size() - 1; i > 0; i--) {
            Collections.swap(ranked, i, random.nextInt(i + 1));
        }
        return ranked;
    }

    @Override
    public void evaluate(MatchSimulator sim, Lineup lineup) {
        if (sim.getInning() < FIRST_INNING) {
            return;
        }
        if (sim.isBatting(lineup)) {
            evaluateOffense(sim, lineup);
        } else {
            evaluateDefense(sim, lineup);
        }
    }

    protected void evaluateOffense(MatchSimulator sim, Lineup lineup) {
        evaluatePinchHitter(sim, lineup);
        for (int batOrder = 1; batOrder <= Lineup.BATTING_SPOTS; batOrder++) {
            if (sim.getOffensiveRole(lineup, batOrder) == PlayerPosition.PINCH_RUNNER && chance(PINCH_RUNNER_ODDS)) {
                tryOffensiveSubstitute(sim, lineup, batOrder);
            }
        }
    }

    private void evaluateDefense(MatchSimulator sim, Lineup lineup) {
        if (sim.isHalfInningStart()) {
            // PH/PR or invalid OPO left unreplaced here get settled by the simulator's fallback
            for (int batOrder = 1; batOrder <= Lineup.POSITION_PLAYERS; batOrder++) {
                var current = lineup.getCurrentBatter(batOrder);
                if (current != null && !lineup.getDefensivePositions(batOrder).contains(current.getPosition())
                    && chance(REPLACE_UNSETTLED_ODDS)) {
                    tryDefensiveSubstitute(sim, lineup, batOrder, lastDefensivePosition(lineup, batOrder));
                }
            }
            evaluateDpFlexDefense(sim, lineup);
        }
        if (chance(sim.isHalfInningStart() ? DEFENSE_HALF_START_ODDS : DEFENSE_ODDS)) {
            int activeSpots = lineup.isFlexActive() ? Lineup.POSITION_PLAYERS : Lineup.BATTING_SPOTS;
            var batOrder = 1 + random.nextInt(activeSpots);
            var current = lineup.getCurrentBatter(batOrder);
            if (current != null && lineup.getDefensivePositions(batOrder).contains(current.getPosition())) {
                tryDefensiveSubstitute(sim, lineup, batOrder, current.getPosition());
            }
        }
    }

    // exercises WBSC 3.2.4 / 3.2.5 moves on defense: DP -> OPO, OPO -> DP, DP -> FLEX (drop to 9), and 9 -> 10 reverts
    private void evaluateDpFlexDefense(MatchSimulator sim, Lineup lineup) {
        if (!lineup.startedWithDP()) {
            return;
        }
        int dpSpot = lineup.getDpSpot();
        if (lineup.isFlexActive()) {
            var dpCurrent = lineup.getCurrentBatter(dpSpot);
            if (dpCurrent != null && dpCurrent.getPosition() == PlayerPosition.DESIGNATED_PLAYER) {
                if (chance(DP_DEFENSE_FOR_OTHER_ODDS)) {
                    int target = pickOtherFieldingSpot(lineup, dpSpot);
                    if (target > 0) {
                        sim.changePosition(lineup, dpSpot, lineup.getCurrentBatter(target).getPosition());
                        return;
                    }
                }
            } else if (dpCurrent != null && dpCurrent.getPosition().isFielding() && chance(DP_RETURN_OFFENSE_ONLY_ODDS)) {
                sim.changePosition(lineup, dpSpot, PlayerPosition.DESIGNATED_PLAYER);
                return;
            }
            if (chance(DP_DEFENSE_FOR_FLEX_ODDS)) {
                sim.dpPlayDefenseForFlex(lineup);
            }
        } else if (!lineup.isFlexInDpSpot()) {
            // 3.2.4(b)(iv): revert to 10 by entering a substitute or original FLEX into spot 10
            if (chance(EXPAND_TO_TEN_ODDS)) {
                var candidates = lineup.getAvailableReplacements(Lineup.FLEX_SPOT, false);
                var dpCurrent = lineup.getCurrentBatter(dpSpot);
                if (!candidates.isEmpty() && dpCurrent != null && dpCurrent.getPosition().isFielding()) {
                    var player = candidates.get(random.nextInt(candidates.size()));
                    sim.substitute(lineup, Lineup.FLEX_SPOT, player, dpCurrent.getPosition(), false);
                }
            }
        } else if (chance(EXPAND_TO_TEN_ODDS)) {
            // 3.2.5(c)(iii): revert to 10 by entering a DP substitute or original DP, returning FLEX to spot 10
            var candidates = lineup.getAvailableReplacements(dpSpot, false).stream()
                .filter(lineup::canEnterAsDp)
                .toList();
            if (!candidates.isEmpty()) {
                var player = candidates.get(random.nextInt(candidates.size()));
                sim.substitute(lineup, dpSpot, player, PlayerPosition.DESIGNATED_PLAYER, true);
            }
        }
    }

    protected void evaluatePinchHitter(MatchSimulator sim, Lineup lineup) {
        if (chance(PINCH_HITTER_ODDS)) {
            tryOffensiveSubstitute(sim, lineup, sim.getUpcomingBatOrder(lineup));
        }
    }

    protected void tryOffensiveSubstitute(MatchSimulator sim, Lineup lineup, int batOrder) {
        var candidates = lineup.getAvailableReplacements(batOrder, true);
        if (lineup.getCurrentBatter(batOrder) != null && !candidates.isEmpty()) {
            substituteOffensive(sim, lineup, batOrder, candidates.get(random.nextInt(candidates.size())));
        }
    }

    protected void substituteOffensive(MatchSimulator sim, Lineup lineup, int batOrder, PlayerInfo player) {
        boolean returnFlex = lineup.isFlexInDpSpot() && batOrder == lineup.getDpSpot()
            && lineup.canEnterAsDp(player) && (lineup.isStartingDp(player) || random.nextBoolean());
        sim.substitute(lineup, batOrder, player, null, returnFlex);
    }

    private void tryDefensiveSubstitute(MatchSimulator sim, Lineup lineup, int batOrder, PlayerPosition defensivePosition) {
        var candidates = lineup.getAvailableReplacements(batOrder, false);
        if (lineup.getCurrentBatter(batOrder) != null && !candidates.isEmpty()) {
            var player = candidates.get(random.nextInt(candidates.size()));
            boolean returnFlex = lineup.isFlexInDpSpot() && batOrder == lineup.getDpSpot() && lineup.isStartingDp(player);
            var pos = returnFlex ? PlayerPosition.DESIGNATED_PLAYER : defensivePosition;
            sim.substitute(lineup, batOrder, player, pos, returnFlex);
        }
    }

    private int pickOtherFieldingSpot(Lineup lineup, int dpSpot) {
        int start = 1 + random.nextInt(Lineup.BATTING_SPOTS);
        for (int offset = 0; offset < Lineup.BATTING_SPOTS; offset++) {
            int spot = ((start - 1 + offset) % Lineup.BATTING_SPOTS) + 1;
            if (spot != dpSpot) {
                var rec = lineup.getCurrentBatter(spot);
                if (rec != null && rec.getPosition().isFielding()) {
                    return spot;
                }
            }
        }
        return 0;
    }

    // the position the spot held before PH/PR came in
    private PlayerPosition lastDefensivePosition(Lineup lineup, int batOrder) {
        var allowed = lineup.getDefensivePositions(batOrder);
        var spot = lineup.getPositionPlayers().get(batOrder - 1);
        for (int i = spot.size() - 1; i >= 0; i--) {
            var position = spot.get(i).getPosition();
            if (allowed.contains(position)) {
                return position;
            }
        }
        return allowed.getFirst();
    }

    protected boolean chance(int odds) {
        return random.nextInt(odds) == 0;
    }

}
