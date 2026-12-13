package simu.model;

import java.util.List;

/**
 * Snapshot of the festival state at a single point in simulation time for live visualization.
 *
 * @param time current simulation time
 * @param arrived total visitors who arrived at the gate
 * @param turnedAway visitors turned away at the gate
 * @param exited visitors who have left the festival
 * @param visitors current visitor positions across all zones
 * @param capacity server counts for entrance, bar, and toilet plus stage capacity
 * @param gateOpen whether the entrance gate is currently open
 * @param inside current number of visitors inside the festival
 * @param festivalCapacity maximum festival capacity, or 0 if unlimited
 * @param showOn whether a stage performance is currently active
 * @param showName name of the current or next show, or empty if none remain
 * @param showMinutes minutes until the current show ends or the next show starts
 * @param products current stock and demand info for each bar product
 * @param barSummary short text summary of bar totals
 */
public record SimulationSnapshot(
        double time,
        int arrived, // Everyone who came to the gate
        int turnedAway,
        int exited,
        List<VisitorDot> visitors,
        int[] capacity, // servers of the entrance, bar and toilet + stage capacity
        boolean gateOpen,
        int inside,
        int festivalCapacity,
        boolean showOn,
        String showName,
        double showMinutes,
        List<ProductInfo> products,
        String barSummary) {

    /**
     * Festival areas shown in the visualization.
     */
    public enum Zone {
        /** Festival entrance gate and check-in area. */
        ENTRANCE,
        /** Festival bar area. */
        BAR,
        /** Festival toilet area. */
        TOILET,
        /** Festival stage audience area. */
        STAGE
    }

    /**
     * Represents one visitor dot to draw in a festival zone (queued visitors are in queue order).
     *
     * @param id visitor ID
     * @param zone area where the visitor currently is
     * @param waiting true if waiting in a queue, false if being served or watching a show
     */
    public record VisitorDot(int id, Zone zone, boolean waiting) {
    }

    /**
     * Snapshot of one bar product's stock and demand metrics.
     *
     * @param name product name
     * @param stock current stock level
     * @param startStock starting stock level
     * @param demand total times requested
     * @param sold total units sold
     * @param unmet times requested while out of stock
     * @param lost visitors who left without a drink
     * @param substituted times sold as a substitute
     * @param outOfStockTime total minutes spent out of stock
     * @param firstStockout time of the first stockout, or -1 if never out of stock
     * @param deliveries number of completed restock deliveries
     * @param orderPending whether a restock delivery is currently on the way
     */
    public record ProductInfo(String name, int stock, int startStock, int demand, int sold, int unmet,
            int lost, int substituted, double outOfStockTime, double firstStockout,
            int deliveries, boolean orderPending) {
    }
}
