package simu.model;

/**
 * Represents a single scheduled performance on the festival stage and its attendance stats.
 */
public class Show {
    /** Name of the show. */
    private final String name;
    /** Simulation time when the show starts. */
    private final double start;
    /** Length of the show. */
    private final double duration;

    /** Number of visitors who entered the stage during this show. */
    private int entered;
    /** Number of visitors turned away because the stage was full. */
    private int turnedAway;
    /** Number of visitors who left when the show ended. */
    private int left;
    /** Simulation time when the stage first became full, or -1 if it did not fill up. */
    private double fullAt = -1;

    /**
     * Creates a new stage show.
     *
     * @param name show name
     * @param start simulation time when the show starts
     * @param duration length of the show
     */
    public Show(String name, double start, double duration) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Show name cannot be empty.");
        }
        if (start <= 0 || duration <= 0) {
            throw new IllegalArgumentException("Start and duration of " + name + " must be greater than zero.");
        }
        this.name = name;
        this.start = start;
        this.duration = duration;
    }

    /**
     * Returns the show's name.
     *
     * @return show name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the simulation time when the show starts.
     *
     * @return start time
     */
    public double getStart() {
        return start;
    }

    /**
     * Returns the duration of the show.
     *
     * @return show duration
     */
    public double getDuration() {
        return duration;
    }

    /**
     * Returns the simulation time when the show ends.
     *
     * @return end time (start + duration)
     */
    public double getEnd() {
        return start + duration;
    }

    /**
     * Returns how many visitors entered the stage during this show.
     *
     * @return entered visitor count
     */
    public int getEntered() {
        return entered;
    }

    /**
     * Returns how many visitors were turned away because the stage was full.
     *
     * @return turned away count
     */
    public int getTurnedAway() {
        return turnedAway;
    }

    /**
     * Returns how many visitors left when this show ended.
     *
     * @return departing visitor count
     */
    public int getLeft() {
        return left;
    }

    /**
     * Returns the simulation time when the stage became full, or -1 if it never filled up.
     *
     * @return time stage became full, or -1
     */
    public double getFullAt() {
        return fullAt;
    }

    /**
     * Records one visitor entering the stage for this show.
     */
    void addEntered() {
        entered++;
    }

    /**
     * Records one visitor turned away because the stage was full.
     */
    void addTurnedAway() {
        turnedAway++;
    }

    /**
     * Records the simulation time when the stage reached capacity.
     *
     * @param time simulation time when the stage became full
     */
    void setFullAt(double time) {
        fullAt = time;
    }

    /**
     * Records how many visitors departed when this show ended.
     *
     * @param left departing audience size
     */
    void setLeft(int left) {
        this.left = left;
    }

    /**
     * Resets all attendance and rejection counters for a new simulation run.
     */
    void resetStats() {
        entered = 0;
        turnedAway = 0;
        left = 0;
        fullAt = -1;
    }
}
