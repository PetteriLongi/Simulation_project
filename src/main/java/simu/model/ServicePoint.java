package simu.model;

import eduni.distributions.ContinuousGenerator;
import simu.framework.Clock;
import simu.framework.Event;
import simu.framework.EventList;

import java.util.ArrayList;
import java.util.LinkedList;

/** Service point with one queue and one or more servers. */
public class ServicePoint {
	private LinkedList<Customer> queue = new LinkedList<Customer>();
	private ArrayList<Customer> inService = new ArrayList<Customer>();
	private ContinuousGenerator generator;
	private EventList eventList;
	private EventType eventTypeScheduled;
	private int serverCount;

	/** W, total time in queue and service */
	private double totalResponseTime = 0;
	/** Wq, total time in queue */
	private double totalQueueTime = 0;
	private int servedCount = 0;
	private int arrivalCount = 0;
	private double busyTime = 0;

	public ServicePoint(ContinuousGenerator generator, EventList eventList, EventType type, int serverCount) {
		if (serverCount <= 0) {
			throw new IllegalArgumentException("A service point needs at least one server.");
		}
		this.generator = generator;
		this.eventList = eventList;
		this.eventTypeScheduled = type;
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

	public void addQueue(Customer a) {
		a.setQueueJoinTime(Clock.getInstance().getTime());
		queue.add(a);
		arrivalCount++;
	}

	public void beginService() {
		Customer first = queue.poll();
		double now = Clock.getInstance().getTime();
		double endTime = now + samplePositiveServiceTime();

		first.setServiceStartTime(now);
		first.setServiceEndTime(endTime);
		inService.add(first);
		eventList.add(new Event(eventTypeScheduled, endTime));
	}


	public Customer removeQueue() {
		int finishedIndex = 0;
		for (int i = 1; i < inService.size(); i++) {
			if (inService.get(i).getServiceEndTime() < inService.get(finishedIndex).getServiceEndTime()) {
				finishedIndex = i;
			}
		}
		Customer finished = inService.get(finishedIndex);
		inService.remove(finishedIndex);

		double now = Clock.getInstance().getTime();
		totalResponseTime += now - finished.getQueueJoinTime();
		totalQueueTime += finished.getServiceStartTime() - finished.getQueueJoinTime();
		busyTime += now - finished.getServiceStartTime();
		servedCount++;
		return finished;
	}

	/** Returns true when every server is busy. */
	public boolean isReserved() {
		return inService.size() >= serverCount;
	}

	public boolean isOnQueue() {
		return !queue.isEmpty();
	}

	public int getServerCount() {
		return serverCount;
	}

	public double getTotalResponseTime() {
		return totalResponseTime;
	}

	public double getTotalQueueTime() {
		return totalQueueTime;
	}

	public int getServedCount() {
		return servedCount;
	}

	public int getArrivalCount() {
		return arrivalCount;
	}

	public double getBusyTime() {
		return busyTime;
	}
}
