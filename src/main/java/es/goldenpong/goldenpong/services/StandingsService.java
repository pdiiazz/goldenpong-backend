package es.goldenpong.goldenpong.services;

import es.goldenpong.goldenpong.models.Player;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

// Builds the CSV standings from the statistics already stored in each player
@Service
public class StandingsService {

    private static final String[] POINTS_HEADERS = {"position", "name", "total_points"};
    private static final String[] WINS_HEADERS = {"position", "name", "games_won", "games_lost"};

    private final PlayerService playerService;
    private final int standingsLimit;

    public StandingsService(PlayerService playerService,
                            @Value("${goldenpong.standings-limit:20}") int standingsLimit) {
        this.playerService = playerService;
        this.standingsLimit = standingsLimit;
    }

    // Standings by total points. Ties are ordered by games won and then by name
    public String pointsCsv() {
        Comparator<Player> order = Comparator
                .comparingInt(Player::getTotalPoints).reversed()
                .thenComparing(Comparator.comparingInt(Player::getGamesWon).reversed())
                .thenComparing(Player::getName);

        return toCsv(POINTS_HEADERS, ranking(order),
                player -> new Object[]{player.getName(), player.getTotalPoints()});
    }

    // Standings by games won. Ties are ordered by total points and then by name
    public String winsCsv() {
        Comparator<Player> order = Comparator
                .comparingInt(Player::getGamesWon).reversed()
                .thenComparing(Comparator.comparingInt(Player::getTotalPoints).reversed())
                .thenComparing(Player::getName);

        return toCsv(WINS_HEADERS, ranking(order),
                player -> new Object[]{player.getName(), player.getGamesWon(), player.getGamesLost()});
    }

    // Strict top N. At the cutoff, the name decides which tied player is left out
    private List<Player> ranking(Comparator<Player> order) {
        return playerService.getPlayers().stream()
                .sorted(order)
                .limit(standingsLimit)
                .toList();
    }

    private String toCsv(String[] headers, List<Player> ranking,
                         Function<Player, Object[]> columns) {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setRecordSeparator("\r\n")
                .get();

        try (StringWriter writer = new StringWriter();
             CSVPrinter printer = new CSVPrinter(writer, format)) {
            printer.printRecord((Object[]) headers);

            Player previous = null;
            int position = 0;
            for (int i = 0; i < ranking.size(); i++) {
                Player player = ranking.get(i);
                if (previous == null || !sameRankingStats(previous, player)) {
                    position = i + 1;
                }
                printer.printRecord(record(position, columns.apply(player)));
                previous = player;
            }

            printer.flush();
            return writer.toString();
        } catch (IOException e) {
            throw new UncheckedIOException("Error al generar el CSV de clasificación", e);
        }
    }

    // Two players tie when their ranking statistics are equal. The name only orders rows
    private boolean sameRankingStats(Player first, Player second) {
        return first.getTotalPoints() == second.getTotalPoints()
                && first.getGamesWon() == second.getGamesWon();
    }

    private Object[] record(int position, Object[] columns) {
        Object[] record = new Object[columns.length + 1];
        record[0] = position;
        System.arraycopy(columns, 0, record, 1, columns.length);
        return record;
    }
}
