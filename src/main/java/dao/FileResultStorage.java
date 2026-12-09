package dao;

import simu.model.SimulationResults;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class FileResultStorage implements ResultStorage {
    
    private static final String FILE_PATH = "results/simulation_results.csv";
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void save(SimulationResults results) throws IOException {
        File file = new File(FILE_PATH);
        File parentDir = file.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
        }

        boolean isNewFile = !file.exists() || file.length() == 0;

        try (PrintWriter out = new PrintWriter(new FileWriter(file, true))) {
            if (isNewFile) {
                out.println(
                    "timestamp,end_time,total_visitors,avg_visitor_time,bottleneck,"
                    + "stage_admitted,stage_rejected,stage_peak,stage_capacity,"
                    + "bar_initial_stock,bar_sold,bar_remaining,bar_replenishments"
                );
            }

            SimulationResults.StageResults stage = results.stage();
            SimulationResults.BarInventoryResults bar = results.barInventory();

            out.printf(
                Locale.ROOT,
                "%s,%.2f,%d,%.2f,%s,%d,%d,%d,%d,%d,%d,%d,%d%n",
                LocalDateTime.now().format(TIME_FORMAT),
                results.simulationEndTime(),
                results.totalVisitors(),
                results.avgVisitorTimeInFestival(),
                results.bottleneckServicePoint(),
                stage.totalAdmitted(),
                stage.totalRejected(),
                stage.peakAttendance(),
                stage.capacity(),
                bar.initialStock(),
                bar.totalSold(),
                bar.remainingStock(),
                bar.replenishmentCount()
            );
        }
    }
}