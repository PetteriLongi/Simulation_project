package simu.model;

import eduni.distributions.ContinuousGenerator;
import simu.framework.Clock;
import simu.framework.EventList;

import java.util.LinkedList;

public class ServicePoint {
    private final LinkedList<Customer> queue = new LinkedList<>();
    private final ContinuousGenerator generator;
    private final EventList eventList;
    private final EventType eventTypeScheduled;
    private final int serverCount;

    private int busyServers = 0;
    private int currentQueueLength = 0;      // customers waiting (not in service)
    private int currentInService = 0;        // customers currently being served

    // Per-customer accumulated times (for Little's Law: W = total / C)
    private double totalQueueTime = 0;       // sum of (serviceStart - queueJoin) for each customer
    private double totalResponseTime = 0;    // sum of (now - queueJoin) for each customer
    private double busyTime = 0;             // sum of (now - serviceStart) for each customer
    private int servedCount = 0;
    private int arrivalCount = 0;
    private int maxQueueLength = 0;

    // Time-integral statistics (for N = integral / T)
    private double queueLengthIntegral = 0;  // integral of queue length over time
    private double systemLengthIntegral = 0; // integral of (queue + in service) over time
    private double lastEventTime = 0;        // last time integrals were updated

    public ServicePoint(ContinuousGenerator generator, EventList eventList, EventType eventType) {
        this(generator, eventList, eventType, 1);
    }

    public ServicePoint(ContinuousGenerator generator, EventList eventlist, EventType eventType, int serverCount) {
        if (serverCount <= 0) {
            throw new IllegalArgumentException("Server count must be positive");
        }
        this.generator = generator;
        this.eventList = eventlist;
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

    /** Update time integrals to current simulation time. */
    private void integrateTime() {
        double now = Clock.getInstance().getTime();
        double dt = now - lastEventTime;
        if (dt > 0) {
            queueLengthIntegral += currentQueueLength * dt;
            systemLengthIntegral += (currentQueueLength + currentInService) * dt;
            lastEventTime = now;
        }
    }

    /** Call when a customer joins the queue (arrival to this service point). */
    public void addQueue(Customer customer) {
        integrateTime();
        customer.setQueueJoinTime(Clock.getInstance().getTime());
        queue.add(customer);
        currentQueueLength++;
        arrivalCount++;
        if (currentQueueLength > maxQueueLength) {
            maxQueueLength = currentQueueLength;
        }
    }

    /** Call when a server starts serving the next customer from the queue. */
    public void beginService() {
        integrateTime();
        if (!hasAvailableServer()) {
            throw new IllegalStateException("No available servers to begin service");
        }
        if (queue.isEmpty()) {
            throw new IllegalStateException("Queue is empty, cannot begin service");
        }

        double startTime = Clock.getInstance().getTime();
        double serviceTime = samplePositiveServiceTime();
        Customer customer = queue.removeFirst();

        currentQueueLength--;
        currentInService++;

        customer.setServiceStartTime(startTime);
        eventList.add(new ServiceCompletion(eventTypeScheduled, startTime + serviceTime, customer));
        busyServers++;
    }

    /** Call when a customer's service completes. */
    public void completeService(Customer customer) {
        integrateTime();
        if (busyServers <= 0) {
            throw new IllegalStateException("No busy servers to complete service");
        }

        double now = Clock.getInstance().getTime();
        double queueJoinTime = customer.getQueueJoinTime();
        double serviceStartTime = customer.getServiceStartTime();

        // Per-customer times
        double queueTime = serviceStartTime - queueJoinTime;
        double responseTime = now - queueJoinTime;
        double serviceDuration = now - serviceStartTime;

        totalQueueTime += queueTime;
        totalResponseTime += responseTime;
        busyTime += serviceDuration;
        servedCount++;

        currentInService--;
        busyServers--;
    }

    /** Reset all statistics for a new simulation run. */
    public void reset() {
        queue.clear();
        busyServers = 0;
        currentQueueLength = 0;
        currentInService = 0;
        totalQueueTime = 0;
        totalResponseTime = 0;
        busyTime = 0;
        servedCount = 0;
        arrivalCount = 0;
        maxQueueLength = 0;
        queueLengthIntegral = 0;
        systemLengthIntegral = 0;
        lastEventTime = 0;
    }

    // --- Getters ---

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

    public int getMaxQueueLength() {
        return maxQueueLength;
    }

    public double getTotalQueueTime() {
        return totalQueueTime;
    }

    public double getTotalResponseTime() {
        return totalResponseTime;
    }

    public double getBusyTime() {
        return busyTime;
    }

    /** Utilization U = busyTime / (servers * T) */
    public double getUtilization(double totalTime) {
        return totalTime > 0 ? busyTime / (serverCount * totalTime) : 0;
    }

    /** Average queue length Nq = integral(queue) / T (waiting customers only) */
    public double getAverageQueueLength(double totalTime) {
        return totalTime > 0 ? queueLengthIntegral / totalTime : 0;
    }

    /** Average system length Ns = integral(queue + in service) / T */
    public double getAverageSystemLength(double totalTime) {
        return totalTime > 0 ? systemLengthIntegral / totalTime : 0;
    }

    /** Average waiting time in queue Wq = totalQueueTime / servedCount */
    public double getAverageWaitTime() {
        return servedCount > 0 ? totalQueueTime / servedCount : 0;
    }

    /** Average response time (wait + service) Ws = totalResponseTime / servedCount */
    public double getAverageResponseTime() {
        return servedCount > 0 ? totalResponseTime / servedCount : 0;
    }

    /** Throughput X = servedCount / T */
    public double getThroughput(double totalTime) {
        return totalTime > 0 ? (double) servedCount / totalTime : 0;
    }
}