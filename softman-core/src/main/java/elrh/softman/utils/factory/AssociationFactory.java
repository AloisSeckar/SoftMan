package elrh.softman.utils.factory;

import elrh.softman.logic.World;
import elrh.softman.logic.core.*;
import elrh.softman.logic.enums.PlayerLevel;

import java.util.*;

public class AssociationFactory {

    private record ClubSpec(String name, String shortName, String city, String logo, String stadium, String color) {
        Club create() {
            return ClubFactory.getClub(name, shortName, city, logo, stadium, color);
        }
    }

    private static final List<ClubSpec> CLUB_SPECS = List.of(
        new ClubSpec("PALADINS", "PAL", "Dalton", "paladins", "The Arena", "#ADD8E6"),
        new ClubSpec("SMOKIN' COWBOYS", "COW", "Oxnard", "smokin-cowboys", "Smokin' Range", "#800080"),
        new ClubSpec("GREEN MARES", "GMR", "Willburn", "green-mares", "Horse pen", "#228B22"),
        new ClubSpec("KING COBRAS", "CBR", "Turlock", "king-cobras", "The Nest", "#FFFF00"),
        new ClubSpec("MINOTAURS", "MIN", "Cape Horn", "minotaurs", "Labyrinth", "#EE82EE"),
        new ClubSpec("PIRATES", "PIR", "Blackwell", "pirates", "Black Pearl Cove", "#FFA500"),
        new ClubSpec("SPARTANS", "SPA", "Cliff Rose", "spartans", "Sparta Field", "#8B0000"),
        new ClubSpec("STEEL FALCONS", "FAL", "Nampa", "steel-falcons", "Steelwings Stadium", "#FFD700"),
        new ClubSpec("SHARX", "SHX", "Lawton", "sharx", "Sharx Bay", "#000080"),
        new ClubSpec("ASSASSINS", "ASA", "Melstone", "assassins", "Dark House", "#006400"),
        new ClubSpec("RAGING BULLS", "BUL", "Barling", "raging-bulls", "Bull Ridge", "#D3D3D3"),
        new ClubSpec("RAVENS", "RAV", "Andrews", "ravens", "Black Feather Field", "#A9A9A9"),
        new ClubSpec("TOMCATS", "TOM", "Carrizo", "tomcats", "Cat Palace", "#2F4F4F"),
        new ClubSpec("VIKINGS", "VIK", "Gillroy", "vikings", "Valhalla", "#AFEEEE"),
        new ClubSpec("WHITE RABBITS", "RAB", "Drummond", "white-rabbits", "Rabbit Hole", "#008080"),
        new ClubSpec("WIZARDS", "WIZ", "Gallup", "wizards", "The Tower", "#FFF8DC"),
        new ClubSpec("FOXES", "FOX", "Redmond", "foxes", "Den Grounds", "#FF8C00"),
        new ClubSpec("BADGERS", "BAD", "Hobbs", "badgers", "Burrow Park", "#696969"),
        new ClubSpec("WOLVES", "WLF", "Kingsford", "wolves", "Timber Hollow", "#4682B4"),
        new ClubSpec("FIRE LIONS", "FLI", "Ardmore", "fire-lions", "Blaze Coliseum", "#DC143C"),
        new ClubSpec("POLAR BEARS", "PBE", "Fairbanks", "polar-bears", "Glacier Dome", "#F0F8FF"),
        new ClubSpec("NIGHT OWLS", "NOW", "Rayne", "night-owls", "Moonlight Field", "#191970"),
        new ClubSpec("GATORS", "GAT", "Bayou Vista", "gators", "Swamp Grounds", "#556B2F"),
        new ClubSpec("RHINOS", "RHI", "Kearney", "rhinos", "Iron Ridge", "#708090"),
        new ClubSpec("ANGRY DUCKS", "DUC", "Rockport", "angry-ducks", "Duck Pond", "#32CD32"),
        new ClubSpec("DAEMONS", "DMN", "Ashford", "daemons", "Demon Gate", "#FF3B3B"),
        new ClubSpec("RED BEARS", "RDB", "Kodiak Ridge", "red-bears", "Bear Den", "#B22222"),
        new ClubSpec("SKULLS", "SKL", "Dunmore", "skulls", "Skull Crypt", "#00BFFF"),
        new ClubSpec("MIGHTY APES", "MAP", "Bamboo Creek", "mighty-apes", "Jungle Arena", "#E67E22"),
        new ClubSpec("ROARING DRAGONS", "RDR", "Ember Hollow", "roaring-dragons", "Dragon Lair", "#FFC107")
    );

    public static void populateAssociation(World world) {
        var clubs = CLUB_SPECS.stream().map(ClubSpec::create).toList();
        clubs.forEach(world::registerClub);

        // create leagues for the initial year
        createLeagues(world, clubs);

        var userClub = clubs.getFirst();

        world.getUser().setActiveClub(userClub);
        world.getUser().setFocusedClub(userClub);
        world.getUser().setFocusedTeam(userClub.getTeams().getFirst());
    }

    // this is being called when the association is initialized for the first time
    public static void createLeagues(World world, List<Club> clubs) {
        int year = world.getClock().getYear();

        world.createNewLeague("1st League Men", PlayerLevel.MSEN, 1);
        world.createNewLeague("2nd League Men", PlayerLevel.MSEN, 2);
        world.createNewLeague("3rd League Men", PlayerLevel.MSEN, 3);
        /*
        world.createNewLeague("1st League Women", PlayerLevel.FSEN, 1);
        world.createNewLeague("2nd League Women", PlayerLevel.FSEN, 2);
        world.createNewLeague("League Junior Boys", PlayerLevel.MU18, 1);
        world.createNewLeague("League Junior Girls", PlayerLevel.FU18, 1);
         */

        var leagueMen1 = world.getLeagues(year).get(0);
        var leagueMenTeams1 = createTeams(world, PlayerLevel.MSEN, clubs.subList(0, 10));
        leagueMenTeams1.forEach(team -> world.registerTeamIntoLeague(leagueMen1.getId(), team));
        leagueMen1.scheduleMatches(world);

        // "B" teams must be formed after 1st league teams so that the 1st league teams are the "A" teams
        var leagueMen2 = world.getLeagues(year).get(1);
        var leagueMenTeams2 = new ArrayList<Team>();
        leagueMenTeams2.addAll(createTeams(world, PlayerLevel.MSEN, clubs.subList(0, 4)));
        leagueMenTeams2.addAll(createTeams(world, PlayerLevel.MSEN, clubs.subList(10, 16)));
        leagueMenTeams2.forEach(team -> world.registerTeamIntoLeague(leagueMen2.getId(), team));
        leagueMen2.scheduleMatches(world);

        leagueMen1.getLeagueInfo().setLeagueBelow(leagueMen2.getId());
        leagueMen2.getLeagueInfo().setLeagueAbove(leagueMen1.getId());

        // "A" teams of the 8 new clubs and "B" teams of clubs 5-6 (their "A" teams play in 1st league)
        var leagueMen3 = world.getLeagues(year).get(2);
        var leagueMenTeams3 = new ArrayList<Team>();
        leagueMenTeams3.addAll(createTeams(world, PlayerLevel.MSEN, clubs.subList(16, 24)));
        leagueMenTeams3.addAll(createTeams(world, PlayerLevel.MSEN, clubs.subList(4, 6)));
        leagueMenTeams3.forEach(team -> world.registerTeamIntoLeague(leagueMen3.getId(), team));
        leagueMen3.scheduleMatches(world);

        leagueMen2.getLeagueInfo().setLeagueBelow(leagueMen3.getId());
        leagueMen3.getLeagueInfo().setLeagueAbove(leagueMen2.getId());

        /*
        var leagueWomen1 = world.getLeagues(year).get(2);
        var leagueWomenTeams1 = createTeams(world, PlayerLevel.FSEN, List.of(clubs.get(0), clubs.get(1), clubs.get(2), clubs.get(3), clubs.get(4), clubs.get(5), clubs.get(8), clubs.get(9)));
        leagueWomenTeams1.forEach(team -> world.registerTeamIntoLeague(leagueWomen1.getId(), team));
        leagueWomen1.scheduleMatches(world);

        var leagueWomen2 = world.getLeagues(year).get(3);
        var leagueWomenTeams2 = createTeams(world, PlayerLevel.FSEN, List.of(clubs.get(6), clubs.get(7), clubs.get(10), clubs.get(11), clubs.get(12), clubs.get(13), clubs.get(14), clubs.get(15)));
        leagueWomenTeams2.forEach(team -> world.registerTeamIntoLeague(leagueWomen2.getId(), team));
        leagueWomen2.scheduleMatches(world);

        leagueWomen1.getLeagueInfo().setLeagueBelow(leagueWomen2.getId());
        leagueWomen2.getLeagueInfo().setLeagueAbove(leagueWomen1.getId());

        var leagueJuniorBoys = world.getLeagues(year).get(4);
        var leagueJuniorBoysTeams = createTeams(world, PlayerLevel.MU18, List.of(clubs.get(0), clubs.get(1), clubs.get(3), clubs.get(4), clubs.get(5), clubs.get(7)));
        leagueJuniorBoysTeams.forEach(team -> world.registerTeamIntoLeague(leagueJuniorBoys.getId(), team));
        leagueJuniorBoys.scheduleMatches(world);

        var leagueJuniorGirls = world.getLeagues(year).get(5);
        var leagueJuniorGirlsTeams = createTeams(world, PlayerLevel.FU18, List.of(clubs.get(0), clubs.get(3), clubs.get(4), clubs.get(7), clubs.get(8), clubs.get(9)));
        leagueJuniorGirlsTeams.forEach(team -> world.registerTeamIntoLeague(leagueJuniorGirls.getId(), team));
        leagueJuniorGirls.scheduleMatches(world);
         */
    }

    // this is being called at the beginning of every year
    public static void recreateLeagues(World world) {
        var year = world.getClock().getYear();
        var previousLeagues = world.getLeagues(year - 1);

        // previous league ID -> previous league, team ID -> team, team ID -> previous league ID the team plays in next season
        var leaguesById = new HashMap<UUID, League>();
        var teamById = new HashMap<UUID, Team>();
        var destination = new HashMap<UUID, UUID>();
        previousLeagues.forEach(league -> {
            leaguesById.put(league.getId(), league);
            league.getTeams().forEach(team -> {
                teamById.put(team.getId(), team);
                destination.put(team.getId(), league.getId());
            });
        });

        // promotion/relegation is decided top-down, so the league above is settled before the league below
        var depths = new HashMap<UUID, Integer>();
        previousLeagues.forEach(league -> depths.put(league.getId(), leagueDepth(league, leaguesById)));
        var topDown = new ArrayList<>(previousLeagues);
        topDown.sort((a, b) -> Integer.compare(depths.get(a.getId()), depths.get(b.getId())));

        for (var upper : topDown) {
            var lowerId = upper.getLeagueInfo().getLeagueBelow();
            if (lowerId == null || !leaguesById.containsKey(lowerId)) {
                continue;
            }
            var lower = leaguesById.get(lowerId);
            var upperDepth = depths.get(upper.getId());

            // relegation: the last 2 teams go down; a team is skipped if its club's other team plays in the lower league
            var relegated = new ArrayList<UUID>();
            var upperStandings = upper.getStandings();
            for (int i = upperStandings.size() - 1; i >= 0 && relegated.size() < 2; i--) {
                var teamId = upperStandings.get(i).getTeamId();
                var partner = findPartner(teamById.get(teamId), teamById);
                if (partner != null && lowerId.equals(destination.get(partner.getId()))) {
                    continue;
                }
                relegated.add(teamId);
                destination.put(teamId, lowerId);
            }

            // promotion: the best teams of the lower league fill the free places; a team is skipped if its club's
            // other team plays in the upper league or higher
            var free = relegated.size();
            for (var standing : lower.getStandings()) {
                if (free == 0) {
                    break;
                }
                var teamId = standing.getTeamId();
                var partner = findPartner(teamById.get(teamId), teamById);
                if (partner != null && depths.get(destination.get(partner.getId())) <= upperDepth) {
                    continue;
                }
                destination.put(teamId, upper.getId());
                free--;
            }
        }

        // setup all new leagues, then relink promotion/relegation between them
        var recreated = new HashMap<UUID, League>(); // previous league ID -> new league
        previousLeagues.forEach(league -> {
            var info = league.getLeagueInfo();
            world.createNewLeague(info.getLeagueName(), info.getLevel(), info.getTier());
            recreated.put(league.getId(), world.getLeagues(year).getLast());
        });
        previousLeagues.forEach(league -> {
            var info = league.getLeagueInfo();
            var newLeague = recreated.get(league.getId());
            newLeague.getLeagueInfo().setLeagueAbove(linkedLeagueId(recreated, info.getLeagueAbove()));
            newLeague.getLeagueInfo().setLeagueBelow(linkedLeagueId(recreated, info.getLeagueBelow()));
        });

        // register teams into their new leagues and create new schedules
        teamById.forEach((teamId, team) -> world.registerTeamIntoLeague(recreated.get(destination.get(teamId)).getId(), team));
        recreated.values().forEach(league -> league.scheduleMatches(world));

        // Club.isActive() compares the registration year, so clubs taking part in the new season must be renewed
        teamById.values().stream()
            .map(team -> team.getTeamInfo().getClubInfo().getClubId())
            .distinct()
            .map(world::getClubById)
            .filter(Objects::nonNull)
            .forEach(world::registerClub);

        world.getUser().refreshFocusedLeague();
    }

    private static int leagueDepth(League league, Map<UUID, League> leaguesById) {
        int depth = 0;
        var above = league.getLeagueInfo().getLeagueAbove();
        while (above != null && leaguesById.containsKey(above)) {
            depth++;
            above = leaguesById.get(above).getLeagueInfo().getLeagueAbove();
        }
        return depth;
    }

    /**
     * Returns the other team of the same club on the same level (the "A"/"B" pair), or null if there is none.
     */
    private static Team findPartner(Team team, Map<UUID, Team> teamById) {
        var clubId = team.getTeamInfo().getClubInfo().getClubId();
        var level = team.getTeamInfo().getLevel();
        return teamById.values().stream()
                .filter(other -> !other.getId().equals(team.getId()))
                .filter(other -> other.getTeamInfo().getClubInfo().getClubId().equals(clubId))
                .filter(other -> other.getTeamInfo().getLevel() == level)
                .findFirst()
                .orElse(null);
    }

    private static UUID linkedLeagueId(Map<UUID, League> recreated, UUID previousLeagueId) {
        if (previousLeagueId == null || !recreated.containsKey(previousLeagueId)) {
            return null;
        }
        return recreated.get(previousLeagueId).getId();
    }

    private static ArrayList<Team> createTeams(World world, PlayerLevel level, List<Club> participants) {
        ArrayList<Team> ret = new ArrayList<>();
        participants.forEach(club -> {
            var result = club.formTeam(level, world);
            if (result.ok()) {
                var newTeam = club.getTeamById(UUID.fromString(result.message()));
                ret.add(newTeam);
            } else {
                throw new RuntimeException("Failed to create a team");
            }
        });
        return ret;
    }

}
