package simu.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Manages the festival stage, scheduled shows, active audience, and attendance statistics.
 */
public class Stage {
    /** Maximum number of visitors allowed at the stage at once. */
    private final int capacity;
    /** Chronologically sorted list of scheduled shows. */
    private final List<Show> shows;
    /** Visitors currently watching at the stage. */
    private final List<Customer> attendees = new ArrayList<>();
    /** Final audience count recorded for each completed performance. */
    private final List<Integer> attendancePerPerformance = new ArrayList<>();
    /** Full-stage rejection count recorded for each completed performance. */
    private final List<Integer> rejectedPerPerformance = new ArrayList<>();
    /** Currently active show, or null when no show is playing. */
    private Show currentShow;
    /** True while a performance is currently active on the stage. */
    private boolean performanceActive;
    /** Total visitors admitted to the stage across all performances. */
    private int admittedCount;
    /** Total visitors turned away from the stage and rerouted. */
    private int reroutedCount;
    /** Visitors rejected because no show was playing at the time. */
    private int noShowRejections;
    /** Highest audience size reached at the stage. */
    private int peakAttendance;
    /** Number of full-stage rejections during the currently active performance. */
    private int currentPerformanceRejected;

    /**
     * Creates a stage with the given audience capacity and no scheduled shows.
     *
     * @param capacity maximum number of visitors allowed at the stage
     */
    public Stage(int capacity) {
        this(capacity, List.of());
    }

    /**
     * Creates a stage with the given audience capacity and show schedule.
     *
     * @param capacity maximum number of visitors allowed at the stage
     * @param shows list of non-overlapping shows with unique names
     */
    public Stage(int capacity, List<Show> shows) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Stage capacity must be greater than zero.");
        }

        List<Show> sorted = new ArrayList<>(shows);
        sorted.sort(Comparator.comparingDouble(Show::getStart));

        Set<String> names = new HashSet<>();
        for (int i = 0; i < sorted.size(); i++) {
            Show show = sorted.get(i);
            if (!names.add(show.getName())) {
                throw new IllegalArgumentException("Same show twice: " + show.getName());
            }
            if (i > 0 && show.getStart() <= sorted.get(i - 1).getEnd()) {
                throw new IllegalArgumentException("Shows " + sorted.get(i - 1).getName() + " and "
                        + show.getName() + " overlap.");
            }
        }

        this.capacity = capacity;
        this.shows = sorted;
    }

    /**
     * Builds a stage and its show schedule from the festival configuration.
     *
     * @param config festival configuration
     * @param simulationTime total simulation duration
     * @param capacity maximum stage audience capacity
     * @return configured stage instance
     */
    public static Stage fromConfig(FestivalConfig config, double simulationTime, int capacity) {
        List<Show> shows = new ArrayList<>();

        if (config.has("stage.shows")) {
            for (String name : config.getStringList("stage.shows")) {
                shows.add(new Show(name,
                        config.getPositiveDouble("stage.show." + name + ".start"),
                        config.getPositiveDouble("stage.show." + name + ".duration")));
            }
        } else {
            double start = config.getPositiveDouble("stage.firstShowStart");
            double duration = config.getPositiveDouble("stage.showDuration");
            double breakTime = config.getPositiveDouble("stage.breakDuration");
            int number = 1;
            while (start < simulationTime) {
                shows.add(new Show("show" + number, start, duration));
                start += duration + breakTime;
                number++;
            }
        }

        return new Stage(capacity, shows);
    }

    /**
     * Starts an unnamed performance on the stage.
     */
    public void startPerformance() {
        startPerformance(null);
    }

    /**
     * Starts a performance for the given show on the stage.
     *
     * @param show the show starting now, or null if unnamed
     */
    public void startPerformance(Show show) {
        if (performanceActive) {
            throw new IllegalStateException("Performance is already active.");
        }
        currentShow = show;
        performanceActive = true;
        currentPerformanceRejected = 0;
    }

    /**
     * Ends the current performance, records its statistics, and returns the departing audience.
     *
     * @return list of visitors leaving the stage
     */
    public List<Customer> endPerformance() {
        if (!performanceActive) {
            throw new IllegalStateException("No performance is active");
        }

        performanceActive = false;
        int attendance = attendees.size();
        attendancePerPerformance.add(attendance);
        rejectedPerPerformance.add(currentPerformanceRejected);
        peakAttendance = Math.max(peakAttendance, attendance);

        List<Customer> departingVisitors = new ArrayList<>(attendees);
        attendees.clear();
        if (currentShow != null) {
            currentShow.setLeft(departingVisitors.size());
            currentShow = null;
        }
        currentPerformanceRejected = 0;
        return departingVisitors;
    }

    /**
     * Tries to admit a visitor to the stage at time 0.
     *
     * @param visitor visitor trying to enter the stage
     * @return true if admitted, false if rejected
     */
    public boolean admit(Customer visitor) {
        return admit(visitor, 0.0);
    }

    /**
     * Tries to admit a visitor to the stage if a performance is active and capacity allows.
     *
     * @param visitor visitor trying to enter the stage
     * @param now current simulation time
     * @return true if admitted, false if no show is active or the stage is full
     */
    public boolean admit(Customer visitor, double now) {
        if (!performanceActive) {
            reroutedCount++;
            noShowRejections++;
            return false;
        }
        if (attendees.size() >= capacity) {
            reroutedCount++;
            currentPerformanceRejected++;
            if (currentShow != null) {
                currentShow.addTurnedAway();
            }
            return false;
        }

        attendees.add(visitor);
        admittedCount++;
        peakAttendance = Math.max(peakAttendance, attendees.size());
        visitor.setState(VisitorState.STAGE);
        if (currentShow != null) {
            currentShow.addEntered();
            if (attendees.size() == capacity) {
                currentShow.setFullAt(now);
            }
        }
        return true;
    }

    /**
     * Returns a copy of the visitors currently watching at the stage.
     *
     * @return current stage attendees
     */
    public List<Customer> getAttendees() {
        return new ArrayList<>(attendees);
    }

    /**
     * Checks whether a performance is currently active on the stage.
     *
     * @return true if a show is active
     */
    public boolean isPerformanceActive() {
        return performanceActive;
    }

    /**
     * Returns the show currently playing, or null during a break.
     *
     * @return current show, or null
     */
    public Show getCurrentShow() {
        return currentShow;
    }

    /**
     * Returns the next show scheduled to start after the given time, or null if none remain.
     *
     * @param now current simulation time
     * @return next upcoming show, or null
     */
    public Show getNextShow(double now) {
        for (Show show : shows) {
            if (show.getStart() > now) {
                return show;
            }
        }
        return null;
    }

    /**
     * Returns an unmodifiable list of all scheduled shows in chronological order.
     *
     * @return scheduled shows
     */
    public List<Show> getShows() {
        return List.copyOf(shows);
    }

    /**
     * Returns the number of visitors currently at the stage.
     *
     * @return current attendance
     */
    public int getAttendance() {
        return attendees.size();
    }

    /**
     * Returns the maximum audience capacity of the stage.
     *
     * @return stage capacity
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * Returns the total number of visitors admitted to the stage across all shows.
     *
     * @return total admitted count
     */
    public int getAdmittedCount() {
        return admittedCount;
    }

    /**
     * Returns the total number of stage visitors who could not enter and were rerouted.
     *
     * @return total rerouted count
     */
    public int getReroutedCount() {
        return reroutedCount;
    }

    /**
     * Returns how many visitors were rejected because no show was playing.
     *
     * @return no-show rejection count
     */
    public int getNoShowRejections() {
        return noShowRejections;
    }

    /**
     * Returns the highest audience size reached at the stage.
     *
     * @return peak stage attendance
     */
    public int getPeakAttendance() {
        return peakAttendance;
    }

    /**
     * Returns the final attendance count for each completed performance.
     *
     * @return attendance counts per finished performance
     */
    public List<Integer> getAttendancePerPerformance() {
        return attendancePerPerformance;
    }

    /**
     * Returns the full-stage rejection count for each completed performance.
     *
     * @return rejection counts per finished performance
     */
    public List<Integer> getRejectedPerPerformance() {
        return rejectedPerPerformance;
    }

    /**
     * Clears the active audience and resets all stage and show statistics for a new run.
     */
    public void reset() {
        attendees.clear();
        attendancePerPerformance.clear();
        rejectedPerPerformance.clear();
        currentShow = null;
        performanceActive = false;
        admittedCount = 0;
        reroutedCount = 0;
        noShowRejections = 0;
        peakAttendance = 0;
        currentPerformanceRejected = 0;
        for (Show show : shows) {
            show.resetStats();
        }
    }

    /**
     * Builds a formatted text report summarizing show attendance and rejections.
     *
     * @param now simulation end time
     * @return formatted stage report
     */
    public String report(double now) {
        StringBuilder text = new StringBuilder();
        text.append(String.format(Locale.ROOT, "Stage shows and audience (%.0f min, capacity %d)\n", now, capacity));
        text.append(String.format(Locale.ROOT, "%-10s %6s %6s %6s %8s %5s %8s %7s\n",
                "Show", "Start", "End", "Tried", "Entered", "Full", "Full at", "Fill %"));

        int tried = 0;
        int entered = 0;
        int turnedAway = 0;
        boolean stillOn = false;

        for (Show show : shows) {
            if (show.getStart() > now) {
                continue;
            }

            String end = String.format(Locale.ROOT, "%.0f", show.getEnd());
            if (show.getEnd() > now) {
                end += "*";
                stillOn = true;
            }
            String fullAt = "-";
            if (show.getFullAt() >= 0) {
                fullAt = String.format(Locale.ROOT, "%.0f", show.getFullAt());
            }
            int showTried = show.getEntered() + show.getTurnedAway();

            text.append(String.format(Locale.ROOT, "%-10s %6.0f %6s %6d %8d %5d %8s %7.1f\n",
                    show.getName(), show.getStart(), end, showTried, show.getEntered(),
                    show.getTurnedAway(), fullAt, 100.0 * show.getEntered() / capacity));

            tried += showTried;
            entered += show.getEntered();
            turnedAway += show.getTurnedAway();
        }

        text.append(String.format(Locale.ROOT, "%-10s %6s %6s %6d %8d %5d\n",
                "Total", "", "", tried, entered, turnedAway));
        text.append("Turned away when no show was on: " + noShowRejections + "\n");
        text.append("Tried = visitors who came to the stage, Full = turned away because the stage was full\n");
        text.append("Full at = time the stage became full, Fill % = entered / capacity\n");
        if (stillOn) {
            text.append("* = the show was still on when the run ended\n");
        }
        return text.toString();
    }
}
