package simu.model;

import java.util.Locale;

/**
 * Manages the festival gate, including opening hours, queue limit, capacity, and arrival statistics.
 */
public class Entrance {
    /** Simulation time when the gate opens. */
    private final double opens;
    /** Simulation time when the gate closes, or -1 if it never closes. */
    private final double closes;
    /** Maximum allowed queue length at the gate, or 0 for unlimited. */
    private final int maxQueue;
    /** Maximum visitors allowed inside the festival, or 0 for unlimited. */
    private final int festivalCapacity;

    /** Total visitors who arrived at the gate. */
    private int arrived;
    /** Visitors turned away because the gate was closed. */
    private int turnedAwayClosed;
    /** Visitors turned away because the entrance queue was full. */
    private int turnedAwayQueue;
    /** Visitors admitted into the festival. */
    private int admitted;
    /** Longest entrance queue length recorded during the run. */
    private int peakQueue;
    /** Highest number of visitors inside the festival at once. */
    private int peakInside;

    /**
     * Creates a festival entrance with opening hours and capacity limits.
     *
     * @param opens simulation time when the gate opens
     * @param closes simulation time when the gate closes, or -1 for no closing time
     * @param maxQueue maximum allowed gate queue length, or 0 for no limit
     * @param festivalCapacity maximum visitors allowed inside, or 0 for no limit
     */
    public Entrance(double opens, double closes, int maxQueue, int festivalCapacity) {
        if (!Double.isFinite(opens) || opens < 0) {
            throw new IllegalArgumentException("Entrance opening time must be non-negative.");
        }
        if (!Double.isFinite(closes) || closes < -1 || (closes >= 0 && closes <= opens)) {
            throw new IllegalArgumentException(
                    "Entrance closing time must be after opening time, or -1 for no closing time.");
        }
        if (maxQueue < 0 || festivalCapacity < 0) {
            throw new IllegalArgumentException("Queue limit and festival capacity cannot be negative.");
        }
        this.opens = opens;
        this.closes = closes;
        this.maxQueue = maxQueue;
        this.festivalCapacity = festivalCapacity;
    }

    /**
     * Builds an entrance from configuration settings.
     * All gate settings are optional; without them the gate is always open with no queue limit.
     *
     * @param config festival configuration
     * @param festivalCapacity maximum visitors allowed inside, or 0 for no limit
     * @return configured entrance instance
     */
    public static Entrance fromConfig(FestivalConfig config, int festivalCapacity) {
        double opens = config.has("entrance.opens") ? config.getNonNegativeDouble("entrance.opens") : 0;
        double closes = config.has("entrance.closes") ? config.getPositiveDouble("entrance.closes") : -1;
        int maxQueue = config.has("entrance.maxQueue") ? config.getNonNegativeInt("entrance.maxQueue") : 0;
        return new Entrance(opens, closes, maxQueue, festivalCapacity);
    }

    /**
     * Checks whether the entrance gate is open at the given time.
     *
     * @param now current simulation time
     * @return true if the gate is open
     */
    public boolean isOpen(double now) {
        return now >= opens && (closes < 0 || now < closes);
    }

    /**
     * Records a visitor arriving at the gate and checks if they can join the queue.
     *
     * @param now current simulation time
     * @param queueLength current entrance queue length
     * @return true if the visitor joins the queue, false if turned away
     */
    public boolean arrive(double now, int queueLength) {
        arrived++;
        if (!isOpen(now)) {
            turnedAwayClosed++;
            return false;
        }
        if (maxQueue > 0 && queueLength >= maxQueue) {
            turnedAwayQueue++;
            return false;
        }
        return true;
    }

    /**
     * Checks whether one more visitor fits inside the festival capacity limit.
     *
     * @param inside current number of visitors inside the festival
     * @return true if there is room for another visitor
     */
    public boolean hasRoom(int inside) {
        return festivalCapacity == 0 || inside < festivalCapacity;
    }

    /**
     * Records that one visitor was admitted through the entrance.
     */
    public void admit() {
        admitted++;
    }

    /**
     * Updates the peak queue length and peak visitors-inside counts.
     *
     * @param queueLength current entrance queue length
     * @param inside current number of visitors inside
     */
    public void updatePeaks(int queueLength, int inside) {
        peakQueue = Math.max(peakQueue, queueLength);
        peakInside = Math.max(peakInside, inside);
    }

    /**
     * Resets all arrival, admission, and peak statistics for a new run.
     */
    public void reset() {
        arrived = 0;
        turnedAwayClosed = 0;
        turnedAwayQueue = 0;
        admitted = 0;
        peakQueue = 0;
        peakInside = 0;
    }

    /**
     * Returns the simulation time when the gate opens.
     *
     * @return opening time
     */
    public double getOpens() {
        return opens;
    }

    /**
     * Returns the simulation time when the gate closes, or -1 if it never closes.
     *
     * @return closing time, or -1
     */
    public double getCloses() {
        return closes;
    }

    /**
     * Returns the maximum entrance queue length, or 0 if unlimited.
     *
     * @return queue limit, or 0
     */
    public int getMaxQueue() {
        return maxQueue;
    }

    /**
     * Returns the maximum festival capacity, or 0 if unlimited.
     *
     * @return festival capacity, or 0
     */
    public int getFestivalCapacity() {
        return festivalCapacity;
    }

    /**
     * Returns the total number of visitors who arrived at the gate.
     *
     * @return arrived visitor count
     */
    public int getArrived() {
        return arrived;
    }

    /**
     * Returns how many visitors were turned away because the gate was closed.
     *
     * @return closed-gate rejection count
     */
    public int getTurnedAwayClosed() {
        return turnedAwayClosed;
    }

    /**
     * Returns how many visitors were turned away because the queue was full.
     *
     * @return full-queue rejection count
     */
    public int getTurnedAwayQueue() {
        return turnedAwayQueue;
    }

    /**
     * Returns the total number of visitors turned away at the gate.
     *
     * @return total turned away count
     */
    public int getTurnedAway() {
        return turnedAwayClosed + turnedAwayQueue;
    }

    /**
     * Returns how many visitors have been admitted into the festival.
     *
     * @return admitted visitor count
     */
    public int getAdmitted() {
        return admitted;
    }

    /**
     * Returns the longest entrance queue length recorded during the run.
     *
     * @return peak queue length
     */
    public int getPeakQueue() {
        return peakQueue;
    }

    /**
     * Returns the highest number of visitors inside the festival at once.
     *
     * @return peak visitors inside
     */
    public int getPeakInside() {
        return peakInside;
    }

    /**
     * Builds a text summary report of entrance and arrival statistics.
     *
     * @param now simulation end time
     * @param waiting visitors still at the gate (in the queue or being served)
     * @return formatted entrance report
     */
    public String report(double now, int waiting) {
        StringBuilder text = new StringBuilder();
        text.append(String.format(Locale.ROOT, "Entrance and arrivals (%.0f min)\n", now));

        String closing = closes < 0 ? "never closes" : String.format(Locale.ROOT, "closes at %.0f", closes);
        text.append(String.format(Locale.ROOT, "Gate: opens at %.0f, %s\n", opens, closing));
        text.append("Queue limit: " + (maxQueue == 0 ? "none" : maxQueue)
                + ", festival capacity: " + (festivalCapacity == 0 ? "none" : festivalCapacity) + "\n");
        text.append("Arrived: " + arrived + "\n");
        text.append("Turned away: " + getTurnedAway() + " (gate closed " + turnedAwayClosed
                + ", queue full " + turnedAwayQueue + ")\n");
        text.append("Admitted: " + admitted + ", still at the gate: " + waiting + "\n");
        text.append("Longest queue: " + peakQueue + ", most visitors inside at once: " + peakInside + "\n");
        return text.toString();
    }
}
