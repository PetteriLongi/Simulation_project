package simu.model;

import java.util.List;

// Final numbers of one run, shown in the results window
public record SimulationResults(
        double time,
        boolean stopped,
        int arrived,
        int admitted,
        int turnedAway,
        int exited,
        int peakQueue,
        int peakInside,
        List<ServiceStat> services,
        List<SimulationSnapshot.ProductInfo> products,
        int stageCapacity,
        List<ShowStat> shows,
        String consoleReport) {

    public record ServiceStat(String name, int servers, int served, double avgTime, double avgWait) {
    }

    public record ShowStat(String name, int entered, int turnedAway, double fullAt, boolean finished) {
    }
}
