package dao;

import simu.model.SimulationResults;
import simu.model.SimulationSnapshot;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Saves simulation results as CSV files in the {@code results/} folder
 * ({@code run_result.csv}, {@code service_point_result.csv}, and {@code show_result.csv}).
 */
public class FileResultStorage implements ResultStorage {

    private static final String RUN_FILE_PATH = "results/run_result.csv";
    private static final String SERVICE_POINT_FILE_PATH = "results/service_point_result.csv";
    private static final String SHOW_FILE_PATH = "results/show_result.csv";
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void save(SimulationResults results) throws IOException {
        String timestamp = LocalDateTime.now().format(TIME_FORMAT);
        saveRun(timestamp, results);
        saveServicePoints(timestamp, results.services());
        saveShows(timestamp, results.shows());
    }

    private void saveRun(String timestamp, SimulationResults results) throws IOException {
        File file = prepareFile(RUN_FILE_PATH);

        int barInitialStock = 0;
        int barDemand = 0;
        int barTotalSold = 0;
        int barRemainingStock = 0;
        int barDeliveries = 0;

        for (SimulationSnapshot.ProductInfo product : results.products()) {
            barInitialStock += product.startStock();
            barDemand += product.demand();
            barTotalSold += product.sold();
            barRemainingStock += product.stock();
            barDeliveries += product.deliveries();
        }

        try (PrintWriter out = new PrintWriter(new FileWriter(file, false))) {
            out.println(
                    "run_timestamp,simulation_end_time,stopped,"
                            + "arrived,admitted,turned_away,exited,peak_queue,peak_inside,stage_capacity,"
                            + "bar_initial_stock,bar_demand,bar_total_sold,bar_remaining_stock,bar_deliveries");

            out.printf(
                    Locale.ROOT,
                    "%s,%.2f,%b,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d%n",
                    timestamp,
                    results.time(),
                    results.stopped(),
                    results.arrived(),
                    results.admitted(),
                    results.turnedAway(),
                    results.exited(),
                    results.peakQueue(),
                    results.peakInside(),
                    results.stageCapacity(),
                    barInitialStock,
                    barDemand,
                    barTotalSold,
                    barRemainingStock,
                    barDeliveries);
        }
    }

    private void saveServicePoints(String timestamp, List<SimulationResults.ServiceStat> services)
            throws IOException {
        File file = prepareFile(SERVICE_POINT_FILE_PATH);

        try (PrintWriter out = new PrintWriter(new FileWriter(file, false))) {
            out.println("run_timestamp,name,servers,served,avg_time,avg_wait");

            for (SimulationResults.ServiceStat sp : services) {
                out.printf(
                        Locale.ROOT,
                        "%s,%s,%d,%d,%.2f,%.2f%n",
                        timestamp,
                        escapeCsv(sp.name()),
                        sp.servers(),
                        sp.served(),
                        sp.avgTime(),
                        sp.avgWait());
            }
        }
    }

    private void saveShows(String timestamp, List<SimulationResults.ShowStat> shows) throws IOException {
        File file = prepareFile(SHOW_FILE_PATH);

        try (PrintWriter out = new PrintWriter(new FileWriter(file, false))) {
            out.println("run_timestamp,name,entered,turned_away,full_at,finished");

            for (SimulationResults.ShowStat show : shows) {
                String fullAt = show.fullAt() >= 0
                        ? String.format(Locale.ROOT, "%.2f", show.fullAt())
                        : "";

                out.printf(
                        Locale.ROOT,
                        "%s,%s,%d,%d,%s,%b%n",
                        timestamp,
                        escapeCsv(show.name()),
                        show.entered(),
                        show.turnedAway(),
                        fullAt,
                        show.finished());
            }
        }
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private File prepareFile(String path) {
        File file = new File(path);
        File parentDir = file.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
        }
        return file;
    }
}
