package simu.model;

import java.util.List;

/**
 * Immutable container for all simulation results.
 * Returned by MyEngine after a simulation run.
 */
public record SimulationResults(
    // Global
    double simulationEndTime,
    int totalVisitors,
    double avgVisitorTimeInFestival,

    // Service points
    ServicePointResults[] servicePoints,

    // Stage
    StageResults stage,

    // Bar inventory
    BarInventoryResults barInventory,

    // Derived
    String bottleneckServicePoint
) {

    /** Results for a single service point (Entrance, Bar, Toilet). */
    public record ServicePointResults(
        String name,
        int arrivals,
        int served,
        double utilization,          // U = B / (c * T)
        double throughput,           // X = C / T
        double avgWaitTime,          // Wq
        double avgResponseTime,      // Ws
        double avgQueueLength,       // Nq (waiting only)
        double avgSystemLength,      // Ns (waiting + in service)
        int maxQueueLength
    ) {}

    /** Stage performance results. */
    public record StageResults(
        int totalAdmitted,
        int totalRejected,
        int peakAttendance,
        int capacity,
        List<Integer> attendancePerPerformance,
        List<Integer> rejectedPerPerformance
    ) {}

    /** Bar inventory results. */
    public record BarInventoryResults(
        int initialStock,
        int totalSold,
        int remainingStock,
        int replenishmentCount,
        int replenishmentThreshold,
        int replenishmentAmount
    ) {}
}