package elrh.softman.gui.table;

import atlantafx.base.theme.Styles;
import elrh.softman.gui.kit.Tables;
import elrh.softman.logic.core.data.PlayerStats;
import elrh.softman.logic.enums.StatsCategory;
import elrh.softman.utils.StatsUtils;
import java.util.Comparator;
import java.util.function.Function;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableView;

/** Shared stat columns for player histories and league totals. */
public final class StatsTable<R> {
    private final TableView<R> table = Tables.table(Styles.DENSE);
    private final Function<R, PlayerStats> stats;

    /** Returns the tab title for a role. */
    public static String title(StatsCategory category) {
        return switch (category) {
            case BATTING -> "Batting";
            case FIELDING -> "Fielding";
            case PITCHING -> "Pitching";
        };
    }

    /** Builds a role table using the supplied function to read each row's totals. */
    public static <R> TableView<R> create(StatsCategory category, Function<R, PlayerStats> stats) {
        return new StatsTable<>(category, stats).table;
    }

    private StatsTable(StatsCategory category, Function<R, PlayerStats> stats) {
        this.stats = stats;
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        stat("G", category::games);
        switch (category) {
            case BATTING -> {
                stat("PA", PlayerStats::getBPA);
                stat("AB", PlayerStats::getBAB);
                stat("R", PlayerStats::getBR);
                stat("H", PlayerStats::getBH);
                stat("2B", PlayerStats::getB2B);
                stat("3B", PlayerStats::getB3B);
                stat("HR", PlayerStats::getBHR);
                stat("SH", PlayerStats::getBSH);
                stat("SF", PlayerStats::getBSF);
                stat("BB", PlayerStats::getBBB);
                stat("HP", PlayerStats::getBHP);
                stat("SB", PlayerStats::getBSB);
                stat("CS", PlayerStats::getBCS);
                stat("K", PlayerStats::getBK);
                stat("RBI", PlayerStats::getBRB);
                rate("AVG", s -> StatsUtils.getAVG(s.getBAB(), s.getBH()));
                rate("SLG", s -> StatsUtils.getSLG(s.getBAB(), s.getBH(), s.getB2B(), s.getB3B(), s.getBHR()));
            }
            case FIELDING -> {
                stat("PO", PlayerStats::getFPO);
                stat("A", PlayerStats::getFA);
                stat("E", PlayerStats::getFE);
                innings(PlayerStats::getFIP);
                rate("FLD", s -> StatsUtils.getFLD(s.getFPO(), s.getFA(), s.getFE()));
                stat("PB", PlayerStats::getCPB);
                stat("SB", PlayerStats::getCSB);
                stat("CS", PlayerStats::getCCS);
            }
            case PITCHING -> {
                stat("W", PlayerStats::getPW);
                stat("L", PlayerStats::getPL);
                stat("S", PlayerStats::getPS);
                innings(PlayerStats::getPIP);
                rate("ERA", s -> StatsUtils.getERA(s.getPER(), s.getPIP()));
                stat("BF", PlayerStats::getPBF);
                stat("AB", PlayerStats::getPAB);
                stat("H", PlayerStats::getPH);
                stat("2B", PlayerStats::getP2B);
                stat("3B", PlayerStats::getP3B);
                stat("HR", PlayerStats::getPHR);
                stat("R", PlayerStats::getPR);
                stat("ER", PlayerStats::getPER);
                stat("SF", PlayerStats::getPSF);
                stat("BB", PlayerStats::getPBB);
                stat("HP", PlayerStats::getPHP);
                stat("K", PlayerStats::getPK);
                stat("WP", PlayerStats::getPWP);
                stat("NP", PlayerStats::getPNP);
                stat("STR", PlayerStats::getPNS);
            }
        }
    }

    private void stat(String title, Function<PlayerStats, Integer> value) {
        table.getColumns().add(Tables.column(title, stats.andThen(value)).numeric().width(3.5).build());
    }

    private void rate(String title, Function<PlayerStats, String> value) {
        var column = Tables.column(title, stats.andThen(value)).numeric().width(4.5).build();
        // ERA can have more than one digit before the decimal point. Other rates have fixed widths.
        if ("ERA".equals(title)) {
            column.setComparator(Comparator.comparingDouble(Double::parseDouble));
        }
        table.getColumns().add(column);
    }

    private void innings(Function<PlayerStats, Integer> value) {
        table.getColumns().add(Tables.column("IP", stats.andThen(value))
            .numeric().width(4.5).cells(c -> new TableCell<>() {
                @Override
                protected void updateItem(Integer outs, boolean empty) {
                    super.updateItem(outs, empty);
                    setText(empty || outs == null ? null : StatsUtils.getIP(outs));
                }
            }).build());
    }
}
