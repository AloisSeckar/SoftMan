package elrh.softman.logic.core;

import elrh.softman.logic.Result;
import elrh.softman.logic.World;
import elrh.softman.logic.core.data.ClubInfo;
import elrh.softman.logic.enums.PlayerLevel;
import elrh.softman.utils.Constants;
import elrh.softman.utils.ErrorUtils;
import elrh.softman.utils.factory.TeamFactory;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class Club {

    @Getter
    private final ClubInfo clubInfo;

    // Keep insertion order stable independently of identifier allocation.
    private final Map<Long, Team> teams = new LinkedHashMap<>();

    public Club(long id, String name, String shortName, String city, String stadium) {
        clubInfo = new ClubInfo();
        clubInfo.setClubId(id);
        clubInfo.setName(name);
        clubInfo.setShortName(shortName);
        clubInfo.setCity(city);
        clubInfo.setStadium(stadium);
        clubInfo.setMoney(Constants.START_FUNDS);
        clubInfo.setLogo("softman.jpg");
    }

    public Club(ClubInfo clubInfo) {
        this.clubInfo = clubInfo;
    }

    public String getColor() {
        return clubInfo.getColor();
    }

    public void setColor(String color) {
        clubInfo.setColor(color);
    }

    @Override
    public String toString() {
        return clubInfo.getName();
    }

    public Long getId() {
        return clubInfo.getClubId();
    }

    public List<Team> getTeams() {
        return teams.values().stream().toList();
    }
    public List<Long> getTeamIds() {
        return teams.values().stream().map(Team::getId).toList();
    }

    public Team getTeamById(Long teamId) {
        return teams.get(teamId);
    }

    // used when reassembling a loaded world
    public void restoreTeam(Team team) {
        teams.put(team.getId(), team);
    }

    public boolean isActive(int year) {
        return getClubInfo().getRegistered() == year;
    }

    public Result formTeam(PlayerLevel level, World world) {
        try {
            var existingTeams = teams.values().stream().filter(t -> t.getTeamInfo().getLevel() == level).count();
            var squad = getSquadCode(existingTeams);
            var name = clubInfo.getName() + " " + level.getCode() + " " + squad;

            var newTeam = TeamFactory.getTeam(level, name, this, world);
            teams.put(newTeam.getId(), newTeam);

            LOG.debug("New team " + newTeam.getId() + "('" + name + "') was formed");
            return new Result(true, String.valueOf(newTeam.getId()));
        } catch (Exception ex) {
            return ErrorUtils.handleException("Club.formTeam", ex);
        }
    }

    private String getSquadCode(long existingTeams) throws ErrorUtils.ReportedException {
        String squad;
        if (existingTeams == 0) {
            squad = "A";
        } else if (existingTeams == 1) {
            squad = "B";
        } else if (existingTeams == 2) {
            squad = "C";
        } else {
            throw new ErrorUtils.ReportedException("Max 3 teams allowed for each level");
        }
        return squad;
    }
}
