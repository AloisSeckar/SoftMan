package elrh.softman.utils.factory;

import elrh.softman.logic.World;
import elrh.softman.logic.core.Club;
import elrh.softman.logic.core.Team;
import elrh.softman.logic.enums.PlayerLevel;
import elrh.softman.logic.enums.SubstitutionStrategyType;
import elrh.softman.utils.Constants;
import java.util.ArrayList;
import java.util.random.RandomGenerator;

public class TeamFactory {

    public static Team getTeam(PlayerLevel level, String name, Club club, World world) {

        var team = new Team(world.getIds(), level, name, club);
        var currentYear = world.getClock().getYear();

        var random = world.getRandom();
        var usedNumbers = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            int number;
            do {
                number = random.nextInt(99) + 1;
            } while (usedNumbers.contains(number));
            usedNumbers.add(number);

            var player = PlayerFactory.getRandomPlayer(world.getIds(), level.getGender(), getRandomBirth(level, random), number, currentYear, random);
            world.registerPlayer(player);

            team.addPlayer(player.getPlayerInfo(), currentYear);
        }

        team.randomizeLineup(world.getIds(), random);

        var strategies = SubstitutionStrategyType.values();
        team.getTeamInfo().setSubstitutionStrategy(strategies[random.nextInt(strategies.length)]);

        return team;
    }

    private static int getRandomBirth(PlayerLevel level, RandomGenerator random) {
        if (level == PlayerLevel.MSEN || level == PlayerLevel.FSEN) {
            return Constants.START_YEAR - 16 - random.nextInt(25);
        } else {
            return Constants.START_YEAR - 12 - random.nextInt(6);
        }
    }

}
