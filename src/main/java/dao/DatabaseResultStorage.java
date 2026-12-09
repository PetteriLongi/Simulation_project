package dao;

import datasource.MariaDbConnection;
import simu.model.SimulationResults;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseResultStorage implements ResultStorage {

    @Override
    public void save(SimulationResults results) throws SQLException {
        Connection conn = MariaDbConnection.getConnection();

        String insertRunSql =
            "INSERT INTO run_result ("
            + "simulation_end_time, total_visitors, avg_visitor_time, bottleneck_service_point, "
            + "stage_admitted, stage_rejected, stage_peak_attendance, stage_capacity, "
            + "bar_initial_stock, bar_total_sold, bar_remaining_stock, "
            + "bar_replenishment_count, bar_replenishment_threshold, bar_replenishment_amount"
            + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        int runId;
        SimulationResults.StageResults stage = results.stage();
        SimulationResults.BarInventoryResults bar = results.barInventory();

        // 1. Insert the overall run into run_result and get its generated id
        try (PreparedStatement ps = conn.prepareStatement(insertRunSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDouble(1, results.simulationEndTime());
            ps.setInt(2, results.totalVisitors());
            ps.setDouble(3, results.avgVisitorTimeInFestival());
            ps.setString(4, results.bottleneckServicePoint());
            ps.setInt(5, stage.totalAdmitted());
            ps.setInt(6, stage.totalRejected());
            ps.setInt(7, stage.peakAttendance());
            ps.setInt(8, stage.capacity());
            ps.setInt(9, bar.initialStock());
            ps.setInt(10, bar.totalSold());
            ps.setInt(11, bar.remainingStock());
            ps.setInt(12, bar.replenishmentCount());
            ps.setInt(13, bar.replenishmentThreshold());
            ps.setInt(14, bar.replenishmentAmount());

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Failed to get generated run ID.");
                }
                runId = keys.getInt(1);
            }
        }

        // 2. Insert Entrance, Bar, and Toilet rows linked to runId
        String insertSpSql =
            "INSERT INTO service_point_result ("
            + "run_id, name, arrivals, served, utilization, throughput, "
            + "avg_wait_time, avg_response_time, avg_queue_length, avg_system_length, max_queue_length"
            + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(insertSpSql)) {
            for (SimulationResults.ServicePointResults sp : results.servicePoints()) {
                ps.setInt(1, runId);
                ps.setString(2, sp.name());
                ps.setInt(3, sp.arrivals());
                ps.setInt(4, sp.served());
                ps.setDouble(5, sp.utilization());
                ps.setDouble(6, sp.throughput());
                ps.setDouble(7, sp.avgWaitTime());
                ps.setDouble(8, sp.avgResponseTime());
                ps.setDouble(9, sp.avgQueueLength());
                ps.setDouble(10, sp.avgSystemLength());
                ps.setInt(11, sp.maxQueueLength());
                ps.executeUpdate();
            }
        }
    }
}