package simu.model;

import java.util.List;

/**
 * Final results of a completed or stopped simulation run, used for display and storage.
 *
 * @param time simulation end time
 * @param stopped true if the run was stopped early by the user
 * @param arrived total visitors who arrived at the gate
 * @param admitted total visitors admitted into the festival
 * @param turnedAway total visitors turned away at the gate
 * @param exited total visitors who exited the festival
 * @param peakQueue longest entrance queue length
 * @param peakInside most visitors inside the festival at once
 * @param services summary statistics for each service point
 * @param products final stock and demand stats for each bar product
 * @param stageCapacity audience capacity of the stage
 * @param shows summary statistics for each show that started
 * @param consoleReport full formatted text report of the run
 */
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

    /**
     * Summary statistics for a single service point.
     *
     * @param name service point name
     * @param servers number of servers
     * @param served total customers served
     * @param avgTime average total time spent at the service point
     * @param avgWait average waiting time in the queue
     */
    public record ServiceStat(String name, int servers, int served, double avgTime, double avgWait) {
    }

    /**
     * Summary statistics for a single stage show.
     *
     * @param name show name
     * @param entered visitors who entered for the show
     * @param turnedAway visitors turned away because the stage was full
     * @param fullAt time when the stage became full, or -1 if it did not fill up
     * @param finished true if the show finished before the simulation ended
     */
    public record ShowStat(String name, int entered, int turnedAway, double fullAt, boolean finished) {
    }
}
