package elrh.softman.db;

import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import com.j256.ormlite.jdbc.JdbcPooledConnectionSource;
import com.j256.ormlite.support.ConnectionSource;
import com.j256.ormlite.table.DatabaseTableConfig;
import com.j256.ormlite.table.TableUtils;
import elrh.softman.logic.core.data.*;
import elrh.softman.logic.core.stats.Standing;
import elrh.softman.utils.ErrorUtils;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

// owns the save-file connection and one DAO per table; not touched during simulation, only on save/load
@Slf4j
class GameDatabase implements AutoCloseable {

    static final String SAVE_DIR = "sav";

    private final JdbcPooledConnectionSource conn;
    private final boolean createTables;

    final Dao<ClubInfo, UUID> clubInfos;
    final Dao<LeagueInfo, UUID> leagueInfos;
    final Dao<TeamInfo, UUID> teamInfos;
    final Dao<LineupInfo, UUID> lineupInfos;
    final Dao<MatchInfo, UUID> matchInfos;
    final Dao<PlayByPlayBlock, UUID> matchPlayByPlays;
    final Dao<PlayerInfo, UUID> playerInfos;
    final Dao<PlayerAttributes, UUID> playerAttributes;
    final Dao<PlayerRecord, UUID> playerRecords;
    final Dao<PlayerStats, UUID> playerStats;
    final Dao<Standing, UUID> standings;
    final Dao<TeamPlayerRow, UUID> teamPlayerRows;
    final Dao<LineupSpotRow, UUID> lineupSpotRows;
    final Dao<BoxScoreRow, UUID> boxScoreRows;
    final Dao<TrainingRow, UUID> trainingRows;
    final Dao<GameMeta, UUID> gameMetas;

    private GameDatabase(JdbcPooledConnectionSource conn, boolean createTables) throws Exception {
        this.conn = conn;
        this.createTables = createTables;
        this.clubInfos = initTable(TableConfigs.CLUB_INFO);
        this.leagueInfos = initTable(TableConfigs.LEAGUE_INFO);
        this.teamInfos = initTable(TableConfigs.TEAM_INFO);
        this.lineupInfos = initTable(TableConfigs.LINEUP_INFO);
        this.matchInfos = initTable(TableConfigs.MATCH_INFO);
        this.matchPlayByPlays = initTable(TableConfigs.MATCH_PLAY_BY_PLAY);
        this.playerInfos = initTable(TableConfigs.PLAYER_INFO);
        this.playerAttributes = initTable(TableConfigs.PLAYER_ATTRIBUTES);
        this.playerRecords = initTable(TableConfigs.PLAYER_RECORD);
        this.playerStats = initTable(TableConfigs.PLAYER_STATS);
        this.standings = initTable(TableConfigs.STANDING);
        this.teamPlayerRows = initTable(TableConfigs.TEAM_PLAYER_ROW);
        this.lineupSpotRows = initTable(TableConfigs.LINEUP_SPOT_ROW);
        this.boxScoreRows = initTable(TableConfigs.BOX_SCORE_ROW);
        this.trainingRows = initTable(TableConfigs.TRAINING_ROW);
        this.gameMetas = initTable(TableConfigs.GAME_META);
    }

    static GameDatabase open(String gameId) throws Exception {
        if (StringUtils.isBlank(gameId) || !gameId.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid game ID");
        }
        var file = saveFile(gameId).toAbsolutePath().normalize();
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException("Save file does not exist");
        }
        if (!file.getParent().toRealPath().equals(file.getParent())) {
            throw new IllegalArgumentException("Save directory must not be a symbolic link");
        }
        var url = "jdbc:sqlite:" + file.toUri() + "?mode=ro";
        var conn = new JdbcPooledConnectionSource(url);
        try {
            var database = new GameDatabase(conn, false);
            LOG.info("Save file for game '{}' opened", gameId);
            return database;
        } catch (Exception ex) {
            conn.close();
            throw ex;
        }
    }

    static GameDatabase openFresh(Path file) throws Exception {
        var conn = new JdbcPooledConnectionSource("jdbc:sqlite:" + file);
        try {
            return new GameDatabase(conn, true);
        } catch (Exception ex) {
            conn.close();
            throw ex;
        }
    }

    static boolean saveExists(String gameId) {
        return Files.exists(saveFile(gameId), LinkOption.NOFOLLOW_LINKS);
    }

    static Path saveFile(String gameId) {
        return Path.of(SAVE_DIR, "game-" + gameId + ".db");
    }

    ConnectionSource getConnectionSource() {
        return conn;
    }

    @Override
    public void close() {
        try {
            conn.close();
        } catch (Exception ex) {
            ErrorUtils.handleException("GameDatabase.close", ex);
        }
    }

    ////////////////////////////////////////////////////////////////////////////

    private <T> Dao<T, UUID> initTable(DatabaseTableConfig<T> config) throws Exception {
        if (createTables) {
            TableUtils.createTableIfNotExists(conn, config);
        }
        return DaoManager.createDao(conn, config);
    }
}
