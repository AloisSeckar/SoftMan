package elrh.softman.logic.core;

import elrh.softman.logic.Result;
import elrh.softman.logic.World;
import elrh.softman.logic.IdSequence;

import static elrh.softman.logic.enums.PlayerPosition.*;
import java.util.*;
import java.util.random.RandomGenerator;
import elrh.softman.logic.core.data.PlayerRecord;
import elrh.softman.logic.core.data.PlayerInfo;
import elrh.softman.logic.core.data.TeamInfo;
import elrh.softman.logic.enums.PlayerGender;
import elrh.softman.logic.enums.PlayerLevel;
import elrh.softman.logic.enums.PlayerPosition;
import elrh.softman.utils.Constants;
import elrh.softman.utils.ErrorUtils;
import lombok.Getter;

public class Team {
    
    @Getter
    private final TeamInfo teamInfo;
    
    @Getter
    private final List<PlayerInfo> players = new ArrayList<>();

    @Getter
    private Lineup defaultLineup;

    public Team(IdSequence ids, PlayerLevel level, String name, Club club) {
        this.teamInfo = new TeamInfo(level, name, club.getClubInfo());
        this.teamInfo.setTeamId(ids.allocate());
        defaultLineup = new Lineup(ids, getId(), getName(), club.getClubInfo().getShortName(), getLogo());
    }

    // used when reassembling a loaded world
    public Team(TeamInfo teamInfo, Lineup defaultLineup) {
        this.teamInfo = teamInfo;
        this.defaultLineup = defaultLineup;
    }

    @Override
    public String toString() {
        return getName();
    }

    public Long getId() {
        return teamInfo.getTeamId();
    }

    public String getName() {
        return teamInfo.getName();
    }

    public String getLogo() {
        return teamInfo.getClubInfo().getLogo();
    }

    public League getCurrentLeague(World world) {
        if (teamInfo.getLeagueInfo() != null) {
            return world.getLeagueById(teamInfo.getLeagueInfo().getLeagueId());
        } else {
            return null;
        }
    }
    
    public Result addPlayer(PlayerInfo player, int currentYear) {
        try {
            if (eligibleByGender(player.getGender()) && eligibleByAge(player.getAge(currentYear))) {
                players.add(player);
                return Constants.RESULT_OK;
            } else {
                return new Result(false, "Player is not eligible");
            }
        } catch (Exception ex) {
            return ErrorUtils.handleException("League.saveMatch", ex);
        }
    }

    private boolean eligibleByAge(int age) {
        int ageLimit = teamInfo.getLevel().getAgeLimit();
        if (ageLimit > 0) {
            return age <= ageLimit;
        } else {
            return age >= 16;
        }
    }

    private boolean eligibleByGender(PlayerGender gender) {
        return gender == teamInfo.getLevel().getGender();
    }

    public PlayerRecord getBatter(int order) {
        return defaultLineup.getCurrentBatter(order);
    }
    
    public PlayerInfo getFielder(int order) {
        PlayerInfo ret = null;
        
        var pos = getBatter(order);
        if (pos != null) {
            ret = pos.getPlayer();
        }
        
        return ret;
    }
    
    public PlayerInfo getFielder(PlayerPosition position) {
        var record = defaultLineup.getCurrentPositionPlayer(position);
        return record != null ? record.getPlayer() : null;
    }

    public void randomizeLineup(IdSequence ids, RandomGenerator rand) {
        defaultLineup.reset();
        var useDP = rand.nextBoolean() && players.size() >= Lineup.POSITION_PLAYERS;

        var availablePlayers = new ArrayList<>(players);
        var availablePositions = new ArrayList<>(Arrays.asList(
            PITCHER, CATCHER, FIRST_BASE, SECOND_BASE, THIRD_BASE, SHORT_STOP, LEFT_FIELD, CENTER_FIELD, RIGHT_FIELD));

        if (useDP) {
            // 3.2.5(b): FLEX is placed in spot 10 and plays one of the 9 defensive positions
            var flexPlayer = availablePlayers.remove(rand.nextInt(availablePlayers.size()));
            var flexPosition = availablePositions.remove(rand.nextInt(availablePositions.size()));
            defaultLineup.initPositionPlayer(Lineup.FLEX_SPOT, new PlayerRecord(ids, flexPlayer, flexPosition));
            availablePositions.add(DESIGNATED_PLAYER);
        }

        for (int i = 1; i <= Lineup.BATTING_SPOTS && !availablePlayers.isEmpty() && !availablePositions.isEmpty(); i++) {
            var player = availablePlayers.remove(rand.nextInt(availablePlayers.size()));
            var position = availablePositions.remove(rand.nextInt(availablePositions.size()));
            defaultLineup.initPositionPlayer(i, new PlayerRecord(ids, player, position));
        }

        int maxSubs = useDP ? Lineup.SUBSTITUTES - 1 : Lineup.SUBSTITUTES;
        for (int i = 1; i <= maxSubs && !availablePlayers.isEmpty(); i++) {
            var player = availablePlayers.remove(rand.nextInt(availablePlayers.size()));
            defaultLineup.initSubstitute(i, new PlayerRecord(ids, player, null));
        }
    }

    public void setLineup(Lineup lineup) {
        if (lineup != null) {
            this.defaultLineup = lineup;
        } else {
            ErrorUtils.raise("Default team lineup can't be NULL");
        }
    }
}
