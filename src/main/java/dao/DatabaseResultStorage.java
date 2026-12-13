package dao;

import datasource.MariaDbConnection;
import simu.model.SimulationResults;
import simu.model.SimulationSnapshot;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;

/**
 * Saves simulation results into the MariaDB tables ({@code run_result},
 * {@code service_point_result}, and {@code show_result}).
 */
public class DatabaseResultStorage implements ResultStorage {

    @Override
    public void save(SimulationResults results) throws SQLException {
        Connection conn = MariaDbConnection.getConnection();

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

        String insertRunSql =
            "INSERT INTO run_result ("
            + "simulation_end_time, stopped, arrived, admitted, turned_away, exited, "
            + "peak_queue, peak_inside, stage_capacity, "
            + "bar_initial_stock, bar_demand, bar_total_sold, bar_remaining_stock, bar_deliveries"
            + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        int runId;

        try (PreparedStatement ps = conn.prepareStatement(insertRunSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDouble(1, results.time());
            ps.setBoolean(2, results.stopped());
            ps.setInt(3, results.arrived());
            ps.setInt(4, results.admitted());
            ps.setInt(5, results.turnedAway());
            ps.setInt(6, results.exited());
            ps.setInt(7, results.peakQueue());
            ps.setInt(8, results.peakInside());
            ps.setInt(9, results.stageCapacity());
            ps.setInt(10, barInitialStock);
            ps.setInt(11, barDemand);
            ps.setInt(12, barTotalSold);
            ps.setInt(13, barRemainingStock);
            ps.setInt(14, barDeliveries);

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Failed to get generated run ID.");
                }
                runId = keys.getInt(1);
            }
        }

        String insertSpSql =
            "INSERT INTO service_point_result ("
            + "run_id, name, servers, served, avg_time, avg_wait"
            + ") VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(insertSpSql)) {
            for (SimulationResults.ServiceStat sp : results.services()) {
                ps.setInt(1, runId);
                ps.setString(2, sp.name());
                ps.setInt(3, sp.servers());
                ps.setInt(4, sp.served());
                ps.setDouble(5, sp.avgTime());
                ps.setDouble(6, sp.avgWait());
                ps.executeUpdate();
            }
        }

        String insertShowSql =
            "INSERT INTO show_result ("
            + "run_id, name, entered, turned_away, full_at, finished"
            + ") VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(insertShowSql)) {
            for (SimulationResults.ShowStat show : results.shows()) {
                ps.setInt(1, runId);
                ps.setString(2, show.name());
                ps.setInt(3, show.entered());
                ps.setInt(4, show.turnedAway());
                if (show.fullAt() >= 0) {
                    ps.setDouble(5, show.fullAt());
                } else {
                    ps.setNull(5, Types.DOUBLE);
                }
                ps.setBoolean(6, show.finished());
                ps.executeUpdate();
            }
        }
    }
}
