package simu.model;

import simu.framework.Clock;
import simu.framework.Trace;

/**
 * Represents a festival visitor moving through the simulation.
 */
public class Customer {
	/** Simulation time when the visitor arrived. */
	private double arrivalTime;
	/** Simulation time when the visitor left the festival. */
	private double removalTime;
	/** Unique sequential visitor ID. */
	private int id;
	/** Counter for assigning the next visitor ID. */
	private static int i = 1;
	/** Cumulative time spent in the festival by completed visitors. */
	private static double sum = 0;
	/** Number of visitors who have completed their visit. */
	private static int completedCustomerCount = 0;
	/** Current state or destination of the visitor. */
	private VisitorState state = VisitorState.DECISION;
	/** Number of activities the visitor has finished. */
	private int completedActivities = 0;
	/** Time when the visitor joined the queue it is in now. */
	private double queueJoinTime;
	/** Time when the visitor's current service started. */
	private double serviceStartTime;
	/** Drink product the visitor plans to request at the bar. */
	private BarProduct wantedProduct;

	/**
	 * Creates a new visitor with the next sequential ID and records the arrival time.
	 */
	public Customer() {
		id = i++;

		arrivalTime = Clock.getInstance().getTime();
		Trace.out(Trace.Level.INFO, "New customer #" + id + " arrived at  " + arrivalTime);
	}

	/**
	 * Returns the time when the visitor left the festival.
	 *
	 * @return removal time
	 */
	public double getRemovalTime() {
		return removalTime;
	}

	/**
	 * Sets the time when the visitor left the festival.
	 *
	 * @param removalTime removal time
	 */
	public void setRemovalTime(double removalTime) {
		this.removalTime = removalTime;
	}

	/**
	 * Returns the time when the visitor arrived at the festival.
	 *
	 * @return arrival time
	 */
	public double getArrivalTime() {
		return arrivalTime;
	}

	/**
	 * Sets the time when the visitor arrived at the festival.
	 *
	 * @param arrivalTime arrival time
	 */
	public void setArrivalTime(double arrivalTime) {
		this.arrivalTime = arrivalTime;
	}

	/**
	 * Resets static visitor ID and summary counters before a new simulation run.
	 */
	public static void resetForNewRun() {
		i = 1;
		sum = 0;
		completedCustomerCount = 0;
	}

	/**
	 * Returns the visitor's unique ID.
	 *
	 * @return visitor ID
	 */
	public int getId() {
		return id;
	}

	/**
	 * Returns the visitor's current state.
	 *
	 * @return current visitor state
	 */
	public VisitorState getState() {
		return state;
	}

	/**
	 * Sets the visitor's current state.
	 *
	 * @param state new visitor state
	 */
	public void setState(VisitorState state) {
		this.state = state;
	}

	/**
	 * Returns how many activities the visitor has completed so far.
	 *
	 * @return number of completed activities
	 */
	public int getCompletedActivities() {
		return completedActivities;
	}

	/**
	 * Increments the visitor's completed activity count by one.
	 */
	public void recordCompletedActivity() {
		completedActivities++;
	}

	/**
	 * Returns the time when the visitor joined the current queue.
	 *
	 * @return queue join time
	 */
	public double getQueueJoinTime() {
		return queueJoinTime;
	}

	/**
	 * Sets the time when the visitor joined the current queue.
	 *
	 * @param queueJoinTime queue join time
	 */
	public void setQueueJoinTime(double queueJoinTime) {
		this.queueJoinTime = queueJoinTime;
	}

	/**
	 * Returns the time when the visitor's current service started.
	 *
	 * @return service start time
	 */
	public double getServiceStartTime() {
		return serviceStartTime;
	}

	/**
	 * Sets the time when the visitor's current service started.
	 *
	 * @param serviceStartTime service start time
	 */
	public void setServiceStartTime(double serviceStartTime) {
		this.serviceStartTime = serviceStartTime;
	}

	/**
	 * Returns the drink product the visitor wants to buy at the bar.
	 *
	 * @return wanted bar product, or null if none is chosen
	 */
	public BarProduct getWantedProduct() {
		return wantedProduct;
	}

	/**
	 * Sets the drink product the visitor wants to buy at the bar.
	 *
	 * @param wantedProduct wanted bar product
	 */
	public void setWantedProduct(BarProduct wantedProduct) {
		this.wantedProduct = wantedProduct;
	}

	/**
	 * Logs the visitor's visit times and updates the running average stay time.
	 */
	public void reportResults() {
		Trace.out(Trace.Level.INFO, "\nCustomer " + id + " ready! ");
		Trace.out(Trace.Level.INFO, "Customer " + id + " arrived: " + arrivalTime);
		Trace.out(Trace.Level.INFO, "Customer " + id + " removed: " + removalTime);
		Trace.out(Trace.Level.INFO, "Customer " + id + " stayed: " + (removalTime - arrivalTime));

		sum += removalTime - arrivalTime;
		completedCustomerCount++;

		double mean = sum / completedCustomerCount;
		System.out.println("Average time inside festival for completed visitors: " + mean);
	}

}
