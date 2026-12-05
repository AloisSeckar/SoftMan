package elrh.softman.utils.factory;

import elrh.softman.logic.World;
import elrh.softman.logic.core.Club;
import elrh.softman.logic.core.Team;
import elrh.softman.logic.enums.PlayerLevel;
import elrh.softman.utils.Constants;
import java.util.ArrayList;
import java.util.Random;

public class TeamFactory {

    public static Team getTeam(PlayerLevel level, String name, Club club, World world) {

        var team = new Team(level, name, club);
        var currentYear = world.getClock().getYear();

        var rand = new Random();
        var usedNumbers = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            int number;
            do {
                number = rand.nextInt(99) + 1;
            } while (usedNumbers.contains(number));
            usedNumbers.add(number);

            var player = PlayerFactory.getRandomPlayer(level.getGender(), getRandomBirth(level), number, currentYear);
            world.registerPlayer(player);

            team.addPlayer(player.getPlayerInfo(), currentYear);
        }

        team.randomizeLineup();

        return team;
    }

    private static int getRandomBirth(PlayerLevel level) {
        if (level == PlayerLevel.MSEN || level == PlayerLevel.FSEN) {
            return Constants.START_YEAR - 16 - new Random().nextInt(25);
        } else {
            return Constants.START_YEAR - 12 - new Random().nextInt(6);
        }
    }

}
