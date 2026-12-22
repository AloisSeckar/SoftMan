package elrh.softman.utils.factory;

import elrh.softman.logic.core.Club;

public class ClubFactory {

    public static Club getClub(long id, String name, String shortName, String city, String logo, String stadium, String color) {
        Club newClub = new Club(id, name, shortName, city, stadium);
        newClub.getClubInfo().setLogo("/img/teams/" + logo + ".png");
        newClub.setColor(color);
        return newClub;
    }

}
