package simu.model;

import eduni.distributions.ContinuousGenerator;
import simu.framework.Clock;
import simu.framework.EventList;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Represents a service point with a queue, one or more servers, and waiting/utilization statistics.
 */
public class ServicePoint {
    /** Waiting customers in FIFO queue order. */
    private final LinkedList<Customer> queue = new LinkedList<>();
    /** Customers currently being served at this service point. */
    private final List<Customer> inService = new ArrayList<>();
    /** Random generator used to sample service durations. */
    private final ContinuousGenerator generator;
    /** Event list where service completion events are scheduled. */
    private final EventList eventList;
    /** Event type scheduled when a service finishes. */
    private final EventType eventTypeScheduled;
    /** Number of parallel servers available at this service point. */
    private final int serverCount;
    /** Condition checked before starting service for the next queued customer. */
    private BooleanSupplier startAllowed = () -> true;

    /** Number of servers currently busy. */
    private int busyServers;
    /** Sum of queue waiting times for all served customers. */
    private double totalQueueTime;
    /** Sum of total response times (wait + service) for all served customers. */
    private double totalResponseTime;
    /** Sum of completed server busy times. */
    private double busyTime;
    /** Total number of customers who finished service. */
    private int servedCount;
    /** Total number of customers who joined the queue. */
    private int arrivalCount;
    /** Longest queue length reached during the run. */
    private int maxQueueLength;

    /** Time-weighted integral of queue length for computing average queue length. */
    private double queueLengthIntegral;
    /** Time-weighted integral of total customers here (queue + in service). */
    private double systemLengthIntegral;
    /** Simulation time of the most recent queue or service change. */
    private double lastEventTime;

    /**
     * Creates a service point with a single server.
     *
     * @param generator generator for service times
     * @param eventList event list for scheduling service completions
     * @param eventType event type scheduled when service finishes
     */
    public ServicePoint(ContinuousGenerator generator, EventList eventList, EventType eventType) {
        this(generator, eventList, eventType, 1);
    }

    /**
     * Creates a service point with the given number of parallel servers.
     *
     * @param generator generator for service times
     * @param eventList event list for scheduling service completions
     * @param eventType event type scheduled when service finishes
     * @param serverCount number of parallel servers (must be positive)
     */
    public ServicePoint(ContinuousGenerator generator, EventList eventList, EventType eventType, int serverCount) {
        if (serverCount <= 0) {
            throw new IllegalArgumentException("Server count must be positive");
        }

        this.generator = generator;
        this.eventList = eventList;
        this.eventTypeScheduled = eventType;
        this.serverCount = serverCount;
    }

    /**
     * Samples the generator until a strictly positive service time is produced.
     *
     * @return positive service duration
     */
    private double samplePositiveServiceTime() {
        for (int attempt = 0; attempt < 1000; attempt++) {
            double sample = generator.sample();
            if (sample > 0) {
                return sample;
            }
        }
        throw new IllegalStateException("Failed to generate a positive service time after 1000 attempts");
    }

    /**
     * Advances the time-weighted queue and system length integrals up to the current clock time.
     */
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

    /**
     * Adds a customer to the end of the waiting queue.
     *
     * @param customer customer joining the queue
     */
    public void addQueue(Customer customer) {
        integrateTime();
        customer.setQueueJoinTime(Clock.getInstance().getTime());
        queue.add(customer);
        arrivalCount++;
        maxQueueLength = Math.max(maxQueueLength, queue.size());
    }

    /**
     * Starts serving the next customer in the queue and schedules their completion event.
     */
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

    /**
     * Finishes service for the given customer and updates service statistics.
     *
     * @param customer customer whose service finished
     */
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

    /**
     * Clears the queue, active services, and all collected statistics for a new run.
     */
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

    /**
     * Sets a condition that must be true before starting service for a queued customer.
     *
     * @param startAllowed condition checked before starting service
     */
    public void setStartAllowed(BooleanSupplier startAllowed) {
        if (startAllowed == null) {
            throw new IllegalArgumentException("Service-start condition cannot be null.");
        }
        this.startAllowed = startAllowed;
    }

    /**
     * Checks whether starting a new service is currently allowed.
     *
     * @return true if service can start
     */
    public boolean isStartAllowed() {
        return startAllowed.getAsBoolean();
    }

    /**
     * Returns the number of customers currently waiting in the queue.
     *
     * @return current queue length
     */
    public int getQueueLength() {
        return queue.size();
    }

    /**
     * Returns the number of servers currently busy.
     *
     * @return busy server count
     */
    public int getBusyServers() {
        return busyServers;
    }

    /**
     * Returns a copy of the customers currently waiting in the queue.
     *
     * @return queued customers in queue order
     */
    public List<Customer> getQueuedCustomers() {
        return new ArrayList<>(queue);
    }

    /**
     * Returns a copy of the customers currently being served.
     *
     * @return customers in service
     */
    public List<Customer> getServingCustomers() {
        return new ArrayList<>(inService);
    }

    /**
     * Checks whether at least one server is currently free.
     *
     * @return true if a server is available
     */
    public boolean hasAvailableServer() {
        return busyServers < serverCount;
    }

    /**
     * Checks whether there is at least one customer waiting in the queue.
     *
     * @return true if the queue is not empty
     */
    public boolean isOnQueue() {
        return !queue.isEmpty();
    }

    /**
     * Returns the total number of parallel servers at this service point.
     *
     * @return server count
     */
    public int getServerCount() {
        return serverCount;
    }

    /**
     * Returns how many customers have completed service here.
     *
     * @return number of served customers
     */
    public int getServedCount() {
        return servedCount;
    }

    /**
     * Returns how many customers have joined the queue here.
     *
     * @return total arrivals to this service point
     */
    public int getArrivalCount() {
        return arrivalCount;
    }

    /**
     * Returns the sum of response times (waiting plus service) for completed customers.
     *
     * @return total response time
     */
    public double getTotalResponseTime() {
        return totalResponseTime;
    }

    /**
     * Returns the sum of waiting times in the queue for completed customers.
     *
     * @return total queue wait time
     */
    public double getTotalQueueTime() {
        return totalQueueTime;
    }

    /**
     * Returns the total time servers spent serving completed customers.
     *
     * @return total completed busy time
     */
    public double getBusyTime() {
        return busyTime;
    }

    /**
     * Returns the longest queue length reached during the run.
     *
     * @return maximum queue length
     */
    public int getMaxQueueLength() {
        return maxQueueLength;
    }

    /**
     * Calculates average server utilization over the given simulation time.
     *
     * @param totalTime total simulation time
     * @return utilization ratio (0.0 to 1.0)
     */
    public double getUtilization(double totalTime) {
        validateTotalTime(totalTime);
        double totalBusyTime = busyTime;
        for (Customer customer : inService) {
            totalBusyTime += totalTime - customer.getServiceStartTime();
        }
        return totalBusyTime / (serverCount * totalTime);
    }

    /**
     * Calculates the time-weighted average queue length over the given simulation time.
     *
     * @param totalTime total simulation time
     * @return average number of waiting customers
     */
    public double getAverageQueueLength(double totalTime) {
        validateTotalTime(totalTime);
        return (queueLengthIntegral + queue.size() * (totalTime - lastEventTime)) / totalTime;
    }

    /**
     * Calculates the time-weighted average number of customers at this service point
     * (waiting plus being served).
     *
     * @param totalTime total simulation time
     * @return average number of customers in the system
     */
    public double getAverageSystemLength(double totalTime) {
        validateTotalTime(totalTime);
        int customersInSystem = queue.size() + inService.size();
        return (systemLengthIntegral + customersInSystem * (totalTime - lastEventTime)) / totalTime;
    }

    /**
     * Returns the average queue waiting time per served customer.
     *
     * @return average wait time, or 0 if nobody was served
     */
    public double getAverageWaitTime() {
        return servedCount == 0 ? 0 : totalQueueTime / servedCount;
    }

    /**
     * Returns the average total time spent here (waiting plus service) per served customer.
     *
     * @return average response time, or 0 if nobody was served
     */
    public double getAverageResponseTime() {
        return servedCount == 0 ? 0 : totalResponseTime / servedCount;
    }

    /**
     * Calculates how many customers were served per unit of simulation time.
     *
     * @param totalTime total simulation time
     * @return throughput (served customers per time unit)
     */
    public double getThroughput(double totalTime) {
        validateTotalTime(totalTime);
        return (double) servedCount / totalTime;
    }

    /**
     * Validates that the given total simulation time is finite, positive, and not earlier than the last event.
     *
     * @param totalTime total simulation time to validate
     */
    private void validateTotalTime(double totalTime) {
        if (!Double.isFinite(totalTime) || totalTime <= 0 || totalTime < lastEventTime) {
            throw new IllegalArgumentException(
                    "Total time must be finite, positive, and not before the last service-point event.");
        }
    }
}
