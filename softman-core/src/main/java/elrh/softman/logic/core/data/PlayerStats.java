package elrh.softman.logic.core.data;

import elrh.softman.logic.enums.PlayerLevel;
import elrh.softman.logic.enums.StatsType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.NonNull;

@Data @EqualsAndHashCode(callSuper=true) @NoArgsConstructor
public class PlayerStats extends AbstractEntity {

    private Long playerStatsId;

    private Long matchId;

    @NonNull
    private String matchStr = "";

    private Long playerId;

    @NonNull
    private String playerStr = "";

    // season (match year), league and team the line was played for; copied onto season and career totals
    private int seasonYear = 0;

    private Long leagueId;

    @NonNull
    private String leagueStr = "";

    // level and tier identify the league across seasons, since each season creates new league IDs
    private PlayerLevel leagueLevel;

    private int leagueTier = 0;

    private Long teamId;

    @NonNull
    private String teamStr = "";

    // always "1" for single-game stats
    // sum of "n" for season and career stats
    private int games = 0;

    // batter
    private int bG = 0;
    private int bPA = 0;
    private int bAB = 0;
    private int bR = 0;
    private int bH = 0;
    private int b2B = 0;
    private int b3B = 0;
    private int bHR = 0;
    private int bSH = 0;
    private int bSF = 0;
    private int bBB = 0;
    private int bHP = 0;
    private int bSB = 0;
    private int bCS = 0;
    private int bK = 0;
    private int bRB = 0;

    // fielder
    private int fG = 0;
    private int fPO = 0;
    private int fA = 0;
    private int fE = 0;
    private int fDP = 0;
    private int fIP = 0;

    // pitcher
    private int pG = 0;
    private int pIP = 0;
    private int pW = 0;
    private int pL = 0;
    private int pS = 0;
    private int pBF = 0;
    private int pAB = 0;
    private int pR = 0;
    private int pER = 0;
    private int pH = 0;
    private int p2B = 0;
    private int p3B = 0;
    private int pHR = 0;
    private int pSH = 0;
    private int pSF = 0;
    private int pBB = 0;
    private int pHP = 0;
    private int pK = 0;
    private int pWP = 0;
    private int pNP = 0;
    private int pNS = 0;

    // catcher
    private int cPB = 0;
    private int cSB = 0;
    private int cCS = 0;


    // helpers

    public void init(Long matchId, String matchStr, Long playerId, String playerStr) {
        this.matchId = matchId;
        this.matchStr = matchStr;
        this.playerId = playerId;
        this.playerStr = playerStr;
    }

    public void initContext(int seasonYear, Long leagueId, String leagueStr, PlayerLevel leagueLevel, int leagueTier,
                            Long teamId, String teamStr) {
        this.seasonYear = seasonYear;
        this.leagueId = leagueId;
        this.leagueStr = leagueStr;
        this.leagueLevel = leagueLevel;
        this.leagueTier = leagueTier;
        this.teamId = teamId;
        this.teamStr = teamStr;
    }

    public void initFrom(PlayerStats from) {
        this.matchId = from.getMatchId();
        this.matchStr = from.getMatchStr();
        this.playerId = from.getPlayerId();
        this.playerStr = from.getPlayerStr();
    }

    public void inc(StatsType stat) {
        switch (stat) {
            case G -> setGames(getGames() + 1);
            // batter
            case BPA -> setBPA(getBPA() + 1);
            case BAB -> setBAB(getBAB() + 1);
            case BR  -> setBR(getBR() + 1);
            case BH  -> setBH(getBH() + 1);
            case B2B -> setB2B(getB2B() + 1);
            case B3B -> setB3B(getB3B() + 1);
            case BHR -> setBHR(getBHR() + 1);
            case BSH -> setBSH(getBSH() + 1);
            case BSF -> setBSF(getBSF() + 1);
            case BBB -> setBBB(getBBB() + 1);
            case BHP -> setBHP(getBHP() + 1);
            case BSB -> setBSB(getBSB() + 1);
            case BCS -> setBCS(getBCS() + 1);
            case BK  -> setBK(getBK() + 1);
            case BRB -> setBRB(getBRB() + 1);
            // fielder
            case FPO -> setFPO(getFPO() + 1);
            case FA  -> setFA(getFA() + 1);
            case FE  -> setFE(getFE() + 1);
            case FDP -> setFDP(getFDP() + 1);
            case FIP -> setFIP(getFIP() + 1);
            // pitcher
            case PIP -> setPIP(getPIP() + 1);
            case PW  -> setPW(getPW() + 1);
            case PL  -> setPL(getPL() + 1);
            case PS  -> setPS(getPS() + 1);
            case PBF -> setPBF(getPBF() + 1);
            case PAB -> setPAB(getPAB() + 1);
            case PR  -> setPR(getPR() + 1);
            case PER -> setPER(getPER() + 1);
            case PH  -> setPH(getPH() + 1);
            case P2B -> setP2B(getP2B() + 1);
            case P3B -> setP3B(getP3B() + 1);
            case PHR -> setPHR(getPHR() + 1);
            case PSH -> setPSH(getPSH() + 1);
            case PSF -> setPSF(getPSF() + 1);
            case PBB -> setPBB(getPBB() + 1);
            case PHP -> setPHP(getPHP() + 1);
            case PK  -> setPK(getPK() + 1);
            case PWP -> setPWP(getPWP() + 1);
            case PNP -> setPNP(getPNP() + 1);
            case PNS -> setPNS(getPNS() + 1);
            // catcher
            case CPB -> setCPB(getCPB() + 1);
            case CSB -> setCSB(getCSB() + 1);
            case CCS -> setCCS(getCCS() + 1);
        }
    }

    public void include(PlayerStats stats) {
        games += 1;
        bG += stats.getBG();
        bPA += stats.getBPA();
        bAB += stats.getBAB();
        bR += stats.getBR();
        bH += stats.getBH();
        b2B += stats.getB2B();
        b3B += stats.getB3B();
        bHR += stats.getBHR();
        bSH += stats.getBSH();
        bSF += stats.getBSF();
        bBB += stats.getBBB();
        bHP += stats.getBHP();
        bSB += stats.getBSB();
        bCS += stats.getBCS();
        bK += stats.getBK();
        bRB += stats.getBRB();

        fG += stats.getFG();
        fPO += stats.getFPO();
        fA += stats.getFA();
        fE += stats.getFE();
        fDP += stats.getFDP();
        fIP += stats.getFIP();

        pG += stats.getPG();
        pIP += stats.getPIP();
        pW += stats.getPW();
        pL += stats.getPL();
        pS += stats.getPS();
        pBF += stats.getPBF();
        pAB += stats.getPAB();
        pR += stats.getPR();
        pER += stats.getPER();
        pH += stats.getPH();
        p2B += stats.getP2B();
        p3B += stats.getP3B();
        pHR += stats.getPHR();
        pSH += stats.getPSH();
        pSF += stats.getPSF();
        pBB += stats.getPBB();
        pHP += stats.getPHP();
        pK += stats.getPK();
        pWP += stats.getPWP();
        pNP += stats.getPNP();
        pNS += stats.getPNS();

        cPB += stats.getCPB();
        cSB += stats.getCSB();
        cCS += stats.getCCS();
    }

    @Override
    public Long getId() {
        return getPlayerStatsId();
    }

}
