package elrh.softman.logic.interfaces;

import elrh.softman.logic.MatchSimulator;
import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.data.PlayerInfo;
import java.util.List;

public interface ISubstitutionStrategy {

    // called before every play for each lineup the computer manages; acts via sim.substitute / sim.changePosition
    void evaluate(MatchSimulator sim, Lineup lineup);

    /**
     * Orders roster candidates for a starting lineup and bench.
     *
     * @param sim match context
     * @param candidates available roster players
     * @return players ordered by preference, with random ties
     */
    List<PlayerInfo> rankCandidates(MatchSimulator sim, List<PlayerInfo> candidates);

}
