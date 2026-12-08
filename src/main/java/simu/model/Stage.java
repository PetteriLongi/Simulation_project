package simu.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class Stage {
    private final int capacity;
    private final List<Show> shows;
    private final List<Customer> attendees = new ArrayList<>();
    private final List<Integer> attendancePerPerformance = new ArrayList<>();
    private final List<Integer> rejectedPerPerformance = new ArrayList<>();
    private Show currentShow;
    private boolean performanceActive;
    private int admittedCount;
    private int reroutedCount;
    private int noShowRejections;
    private int peakAttendance;
    private int currentPerformanceRejected;

    public Stage(int capacity) {
        this(capacity, List.of());
    }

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

    public static Stage fromConfig(FestivalConfig config, double simulationTime) {
        int capacity = config.getPositiveInt("stage.capacity");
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

    public void startPerformance() {
        startPerformance(null);
    }

    public void startPerformance(Show show) {
        if (performanceActive) {
            throw new IllegalStateException("Performance is already active.");
        }
        currentShow = show;
        performanceActive = true;
        currentPerformanceRejected = 0;
    }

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

    public boolean admit(Customer visitor) {
        return admit(visitor, 0.0);
    }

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

    public List<Customer> getAttendees() {
        return new ArrayList<>(attendees);
    }

    public boolean isPerformanceActive() {
        return performanceActive;
    }

    public Show getCurrentShow() {
        return currentShow;
    }

    public Show getNextShow(double now) {
        for (Show show : shows) {
            if (show.getStart() > now) {
                return show;
            }
        }
        return null;
    }

    public List<Show> getShows() {
        return List.copyOf(shows);
    }

    public int getAttendance() {
        return attendees.size();
    }

    public int getCapacity() {
        return capacity;
    }

    public int getAdmittedCount() {
        return admittedCount;
    }

    public int getReroutedCount() {
        return reroutedCount;
    }

    public int getNoShowRejections() {
        return noShowRejections;
    }

    public int getPeakAttendance() {
        return peakAttendance;
    }

    public List<Integer> getAttendancePerPerformance() {
        return attendancePerPerformance;
    }

    public List<Integer> getRejectedPerPerformance() {
        return rejectedPerPerformance;
    }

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



