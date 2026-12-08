package simu.model;

import java.util.List;


public record SimulationResults(
    
    double simulationEndTime,
    int totalVisitors,
    double avgVisitorTimeInFestival,

    
    ServicePointResults[] servicePoints,

    
    StageResults stage,

    
    BarInventoryResults barInventory,

    
    String bottleneckServicePoint
) {

    
    public record ServicePointResults(
        String name,
        int arrivals,
        int served,
        double utilization,          
        double throughput,           
        double avgWaitTime,          
        double avgResponseTime,      
        double avgQueueLength,       
        double avgSystemLength,      
        int maxQueueLength
    ) {}

    
    public record StageResults(
        int totalAdmitted,
        int totalRejected,
        int peakAttendance,
        int capacity,
        List<Integer> attendancePerPerformance,
        List<Integer> rejectedPerPerformance
    ) {}

    
    public record BarInventoryResults(
        int initialStock,
        int totalSold,
        int remainingStock,
        int replenishmentCount,
        int replenishmentThreshold,
        int replenishmentAmount
    ) {}
}


