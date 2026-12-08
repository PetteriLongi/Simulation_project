package simu.model;

import java.util.List;


public record SimulationSnapshot(
        double time,
        int arrived, 
        int turnedAway,
        int exited,
        List<VisitorDot> visitors,
        int[] capacity,   
        boolean gateOpen,
        int inside,
        int festivalCapacity,
        boolean showOn,
        String showName,
        double showMinutes,
        List<ProductInfo> products,
        String barSummary) {

    public enum Zone { ENTRANCE, BAR, TOILET, STAGE }

    
    public record VisitorDot(int id, Zone zone, boolean waiting) {}

    public record ProductInfo(String name, int stock, int startStock, int demand, int sold, int unmet,
                              int lost, int substituted, double outOfStockTime, double firstStockout,
                              int deliveries, boolean orderPending) {}
}



