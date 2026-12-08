package simu.model;

import eduni.distributions.ContinuousGenerator;
import simu.framework.Clock;
import simu.framework.EventList;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.function.BooleanSupplier;

public class ServicePoint {
    private final LinkedList<Customer> queue = new LinkedList<>();
    private final List<Customer> inService = new ArrayList<>();
    private final ContinuousGenerator generator;
    private final EventList eventList;
    private final EventType eventTypeScheduled;
    private final int serverCount;
    private BooleanSupplier startAllowed = () -> true;

    private int busyServers;
    private double totalQueueTime;
    private double totalResponseTime;
    private double busyTime;
    private int servedCount;
    private int arrivalCount;
    private int maxQueueLength;

    private double queueLengthIntegral;
    private double systemLengthIntegral;
    private double lastEventTime;

    public ServicePoint(ContinuousGenerator generator, EventList eventList, EventType eventType) {
        this(generator, eventList, eventType, 1);
    }

    public ServicePoint(ContinuousGenerator generator, EventList eventList, EventType eventType, int serverCount) {
        if (serverCount <= 0) {
            throw new IllegalArgumentException("Server count must be positive");
        }

        this.generator = generator;
        this.eventList = eventList;
        this.eventTypeScheduled = eventType;
        this.serverCount = serverCount;
    }

    private double samplePositiveServiceTime() {
        for (int attempt = 0; attempt < 1000; attempt++) {
            double sample = generator.sample();
            if (sample > 0) {
                return sample;
            }
        }
        throw new IllegalStateException("Failed to generate a positive service time after 1000 attempts");
    }

    private void integrateTime() {
        double now = Clock.getInstance().getTime();
        double elapsed = now - lastEventTime;
        if (elapsed < 0) {
            throw new IllegalStateException("Simulation time moved backwards.");
        }

        queueLengthIntegral += queue.size() * elapsed;
        systemLengthIntegral += (queue.size() + inService.size()) * elapsed;
        lastEventTime = now;
    }

    public void addQueue(Customer customer) {
        integrateTime();
        customer.setQueueJoinTime(Clock.getInstance().getTime());
        queue.add(customer);
        arrivalCount++;
        maxQueueLength = Math.max(maxQueueLength, queue.size());
    }

    public void beginService() {
        if (!hasAvailableServer()) {
            throw new IllegalStateException("No available servers to begin service");
        }
        if (queue.isEmpty()) {
            throw new IllegalStateException("Queue is empty, cannot begin service");
        }

        integrateTime();
        double startTime = Clock.getInstance().getTime();
        double serviceTime = samplePositiveServiceTime();
        Customer customer = queue.removeFirst();

        customer.setServiceStartTime(startTime);
        inService.add(customer);
        busyServers++;
        eventList.add(new ServiceCompletion(eventTypeScheduled, startTime + serviceTime, customer));
    }

    public void completeService(Customer customer) {
        if (busyServers <= 0 || !inService.contains(customer)) {
            throw new IllegalStateException("Customer is not being served.");
        }

        integrateTime();
        inService.remove(customer);

        double now = Clock.getInstance().getTime();
        double queueJoinTime = customer.getQueueJoinTime();
        double serviceStartTime = customer.getServiceStartTime();

        totalQueueTime += serviceStartTime - queueJoinTime;
        totalResponseTime += now - queueJoinTime;
        busyTime += now - serviceStartTime;
        servedCount++;
        busyServers--;
    }

    public void reset() {
        queue.clear();
        inService.clear();
        busyServers = 0;
        totalQueueTime = 0;
        totalResponseTime = 0;
        busyTime = 0;
        servedCount = 0;
        arrivalCount = 0;
        maxQueueLength = 0;
        queueLengthIntegral = 0;
        systemLengthIntegral = 0;
        lastEventTime = Clock.getInstance().getTime();
    }

    public void setStartAllowed(BooleanSupplier startAllowed) {
        if (startAllowed == null) {
            throw new IllegalArgumentException("Service-start condition cannot be null.");
        }
        this.startAllowed = startAllowed;
    }

    public boolean isStartAllowed() {
        return startAllowed.getAsBoolean();
    }

    public int getQueueLength() {
        return queue.size();
    }

    public int getBusyServers() {
        return busyServers;
    }

    public List<Customer> getQueuedCustomers() {
        return new ArrayList<>(queue);
    }

    public List<Customer> getServingCustomers() {
        return new ArrayList<>(inService);
    }

    public boolean hasAvailableServer() {
        return busyServers < serverCount;
    }

    public boolean isOnQueue() {
        return !queue.isEmpty();
    }

    public int getServerCount() {
        return serverCount;
    }

    public int getServedCount() {
        return servedCount;
    }

    public int getArrivalCount() {
        return arrivalCount;
    }

    public double getTotalResponseTime() {
        return totalResponseTime;
    }

    public double getTotalQueueTime() {
        return totalQueueTime;
    }

    public double getBusyTime() {
        return busyTime;
    }

    public int getMaxQueueLength() {
        return maxQueueLength;
    }

    public double getUtilization(double totalTime) {
        validateTotalTime(totalTime);
        double totalBusyTime = busyTime;
        for (Customer customer : inService) {
            totalBusyTime += totalTime - customer.getServiceStartTime();
        }
        return totalBusyTime / (serverCount * totalTime);
    }

    public double getAverageQueueLength(double totalTime) {
        validateTotalTime(totalTime);
        return (queueLengthIntegral + queue.size() * (totalTime - lastEventTime)) / totalTime;
    }

    public double getAverageSystemLength(double totalTime) {
        validateTotalTime(totalTime);
        int customersInSystem = queue.size() + inService.size();
        return (systemLengthIntegral + customersInSystem * (totalTime - lastEventTime)) / totalTime;
    }

    public double getAverageWaitTime() {
        return servedCount == 0 ? 0 : totalQueueTime / servedCount;
    }

    public double getAverageResponseTime() {
        return servedCount == 0 ? 0 : totalResponseTime / servedCount;
    }

    public double getThroughput(double totalTime) {
        validateTotalTime(totalTime);
        return (double) servedCount / totalTime;
    }

    private void validateTotalTime(double totalTime) {
        if (!Double.isFinite(totalTime) || totalTime <= 0 || totalTime < lastEventTime) {
            throw new IllegalArgumentException(
                    "Total time must be finite, positive, and not before the last service-point event.");
        }
    }
}



