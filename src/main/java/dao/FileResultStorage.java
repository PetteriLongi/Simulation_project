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

    private static final String RUN_FILE_PATH = "results/run_result.csv";
    private static final String SERVICE_POINT_FILE_PATH = "results/service_point_result.csv";
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void save(SimulationResults results) throws IOException {
        String timestamp = LocalDateTime.now().format(TIME_FORMAT);
        saveRun(timestamp, results);
        saveServicePoints(timestamp, results.servicePoints());
    }

    private void saveRun(String timestamp, SimulationResults results) throws IOException {
        File file = prepareFile(RUN_FILE_PATH);

        try (PrintWriter out = new PrintWriter(new FileWriter(file, false))) {
            out.println(
                "run_timestamp,simulation_end_time,total_visitors,avg_visitor_time,bottleneck_service_point,"
                + "stage_admitted,stage_rejected,stage_peak_attendance,stage_capacity,"
                + "bar_initial_stock,bar_total_sold,bar_remaining_stock,"
                + "bar_replenishment_count,bar_replenishment_threshold,bar_replenishment_amount"
            );

            SimulationResults.StageResults stage = results.stage();
            SimulationResults.BarInventoryResults bar = results.barInventory();

            out.printf(
                Locale.ROOT,
                "%s,%.2f,%d,%.2f,%s,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d%n",
                timestamp,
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
                bar.replenishmentCount(),
                bar.replenishmentThreshold(),
                bar.replenishmentAmount()
            );
        }
    }

    private void saveServicePoints(String timestamp, SimulationResults.ServicePointResults[] servicePoints)
            throws IOException {
        File file = prepareFile(SERVICE_POINT_FILE_PATH);

        try (PrintWriter out = new PrintWriter(new FileWriter(file, false))) {
            out.println(
                "run_timestamp,name,arrivals,served,utilization,throughput,"
                + "avg_wait_time,avg_response_time,avg_queue_length,avg_system_length,max_queue_length"
            );

            for (SimulationResults.ServicePointResults sp : servicePoints) {
                out.printf(
                    Locale.ROOT,
                    "%s,%s,%d,%d,%.4f,%.4f,%.2f,%.2f,%.2f,%.2f,%d%n",
                    timestamp,
                    sp.name(),
                    sp.arrivals(),
                    sp.served(),
                    sp.utilization(),
                    sp.throughput(),
                    sp.avgWaitTime(),
                    sp.avgResponseTime(),
                    sp.avgQueueLength(),
                    sp.avgSystemLength(),
                    sp.maxQueueLength()
                );
            }
        }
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