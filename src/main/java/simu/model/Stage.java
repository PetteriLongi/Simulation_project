package simu.model;

import java.util.ArrayList;
import java.util.List;

public class Stage {
    private final int capacity;
    private final List<Customer> attendees = new ArrayList<>();
    private final List<Integer> attendancePerPerformance = new ArrayList<>();
    private final List<Integer> rejectedPerPerformance = new ArrayList<>();
    private boolean performanceActive;
    private int admittedCount;
    private int reroutedCount;
    private int peakAttendance;
    private int currentPerformanceRejected;

    public Stage(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Stage capacity must be greater than zero.");
        }
        this.capacity = capacity;
    }

    public void startPerformance() {
        if (performanceActive) {
            throw new IllegalStateException("Performance is already active.");
        }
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
        if (attendance > peakAttendance) {
            peakAttendance = attendance;
        }
        List<Customer> departingVisitors = new ArrayList<>(attendees);
        attendees.clear();
        return departingVisitors;
    }

    public boolean admit(Customer visitor) {
        if (!performanceActive || attendees.size() >= capacity) {
            reroutedCount++;
            currentPerformanceRejected++;
            return false;
        }

        attendees.add(visitor);
        admittedCount++;
        visitor.setState(VisitorState.STAGE);
        return true;
    }

    public boolean isPerformanceActive() {
        return performanceActive;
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
        performanceActive = false;
        admittedCount = 0;
        reroutedCount = 0;
        peakAttendance = 0;
        currentPerformanceRejected = 0;
    }
}