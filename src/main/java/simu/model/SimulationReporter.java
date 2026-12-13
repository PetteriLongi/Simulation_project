package simu.model;

import java.util.ArrayList;
import java.util.List;

/** Builds the console report and result data for a completed simulation. */
public final class SimulationReporter {
    /** Display names corresponding to the three service points. */
    private static final String[] SERVICE_NAMES = { "Entrance", "Bar", "Toilet" };

    /** Service points included in the report (entrance, bar, toilet). */
    private final ServicePoint[] servicePoints;
    /** Festival entrance model. */
    private final Entrance entrance;
    /** Festival stage model. */
    private final Stage stage;
    /** Bar inventory model. */
    private final BarInventory barInventory;

    /**
     * Creates a reporter for the given simulation components.
     *
     * @param servicePoints array of service points (entrance, bar, toilet)
     * @param entrance festival entrance model
     * @param stage festival stage model
     * @param barInventory bar inventory model
     */
    public SimulationReporter(ServicePoint[] servicePoints, Entrance entrance, Stage stage,
            BarInventory barInventory) {
        this.servicePoints = servicePoints;
        this.entrance = entrance;
        this.stage = stage;
        this.barInventory = barInventory;
    }

    /**
     * Prints the console report and builds the final simulation results object.
     *
     * @param totalTime simulation end time
     * @param stopped true if the simulation was stopped early
     * @param exitedCount number of visitors who left the festival
     * @return collected simulation results
     */
    public SimulationResults buildResults(double totalTime, boolean stopped, int exitedCount) {
        String report = buildConsoleReport(totalTime);
        System.out.print(report);

        List<SimulationResults.ServiceStat> services = buildServiceStats();
        List<SimulationResults.ShowStat> shows = buildShowStats(totalTime);

        return new SimulationResults(totalTime, stopped, entrance.getArrived(), entrance.getAdmitted(),
                entrance.getTurnedAway(), exitedCount, entrance.getPeakQueue(), entrance.getPeakInside(),
                services, barInventory.getInfo(totalTime), stage.getCapacity(), shows, report);
    }

    /**
     * Formats the full text report for console output and file saving.
     *
     * @param totalTime simulation end time
     * @return formatted report text
     */
    private String buildConsoleReport(double totalTime) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < servicePoints.length; i++) {
            ServicePoint point = servicePoints[i];
            int served = point.getServedCount();
            String label = i == 1 ? "Bar (staff: " + point.getServerCount() + ")" : SERVICE_NAMES[i];
            if (served == 0) {
                text.append(label).append(": no visitors served").append(System.lineSeparator());
            } else {
                double avgWait = point.getAverageWaitTime();
                double avgResponse = point.getAverageResponseTime();
                double avgQueueLen = point.getAverageQueueLength(totalTime);
                double avgSystemLen = point.getAverageSystemLength(totalTime);
                double utilization = point.getUtilization(totalTime);
                double throughput = point.getThroughput(totalTime);

                text.append(String.format("%s: %d arrived, %d served%n", label, point.getArrivalCount(), served));
                text.append(String.format("   Utilization: %.2f | Throughput: %.2f /min%n", utilization, throughput));
                text.append(String.format("   Avg Wait (Wq): %.2f min | Avg Response (Ws): %.2f min%n",
                        avgWait, avgResponse));
                text.append(String.format("   Avg Queue Len (Nq): %.2f | Avg System Len (Ns): %.2f | Max Queue: %d%n",
                        avgQueueLen, avgSystemLen, point.getMaxQueueLength()));
            }
        }

        text.append(String.format("Stage: %d admitted, %d rejected%n", stage.getAdmittedCount(),
                stage.getReroutedCount()));
        text.append(String.format("   Peak attendance: %d / %d%n", stage.getPeakAttendance(), stage.getCapacity()));
        text.append("   Attendance per performance: ").append(stage.getAttendancePerPerformance())
                .append(System.lineSeparator());
        int atGate = servicePoints[0].getQueueLength() + servicePoints[0].getBusyServers();
        text.append(entrance.report(totalTime, atGate)).append(System.lineSeparator());
        text.append(stage.report(totalTime)).append(System.lineSeparator());
        text.append(barInventory.report(totalTime)).append(System.lineSeparator());
        return text.toString();
    }

    /**
     * Builds summary statistics for each service point.
     *
     * @return list of service point stats
     */
    private List<SimulationResults.ServiceStat> buildServiceStats() {
        List<SimulationResults.ServiceStat> services = new ArrayList<>();
        for (int i = 0; i < servicePoints.length; i++) {
            ServicePoint point = servicePoints[i];
            int served = point.getServedCount();
            double avgTime = served == 0 ? 0 : point.getTotalResponseTime() / served;
            double avgWait = served == 0 ? 0 : point.getTotalQueueTime() / served;
            services.add(new SimulationResults.ServiceStat(SERVICE_NAMES[i], point.getServerCount(), served,
                    avgTime, avgWait));
        }
        return services;
    }

    /**
     * Builds summary statistics for every show that started before the simulation ended.
     *
     * @param totalTime simulation end time
     * @return list of show stats
     */
    private List<SimulationResults.ShowStat> buildShowStats(double totalTime) {
        List<SimulationResults.ShowStat> shows = new ArrayList<>();
        for (Show show : stage.getShows()) {
            if (show.getStart() > totalTime) {
                continue;
            }
            shows.add(new SimulationResults.ShowStat(show.getName(), show.getEntered(), show.getTurnedAway(),
                    show.getFullAt(), show.getEnd() <= totalTime));
        }
        return shows;
    }
}
