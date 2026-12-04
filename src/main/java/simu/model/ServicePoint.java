package simu.model;

import eduni.distributions.ContinuousGenerator;
import simu.framework.Clock;
import simu.framework.Event;
import simu.framework.EventList;

import java.util.LinkedList;

public class ServicePoint {
	private LinkedList<Customer> jono = new LinkedList<Customer>(); // Data Structure used
	private ContinuousGenerator generator;
	private EventList eventList;
	private EventType eventTypeScheduled;
	private final int serverCapacity;
	//Queuestrategy strategy; // option: ordering of the customer
	private int busyServers = 0; // Number of busy servers

	public ServicePoint(ContinuousGenerator generator, EventList eventList, EventType eventType) {
		this(generator, eventList, eventType, 1); // Default server capacity is 1
	}
	public ServicePoint(ContinuousGenerator generator, EventList eventList, EventType eventType, int serverCapacity) {
		if (serverCapacity <= 0) {
			throw new IllegalArgumentException("Server capacity must be greater than zero");
		}

		this.eventList = eventList;
		this.generator = generator;
		this.eventTypeScheduled = eventType;
		this.serverCapacity = serverCapacity;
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

	public void addQueue(Customer a){   // adds a visitor to the queue
		jono.add(a);
	}

	public void beginService() {  		// Begins a new service
		if (busyServers >= serverCapacity) {
			throw new IllegalStateException("All servers are busy.");
		}
		if (jono.isEmpty()) {
			throw new IllegalStateException("No customers in the queue.");
		}
		
		double serviceTime = samplePositiveServiceTime();
		Customer customer = jono.removeFirst(); // Remove the customer from the queue as they are now being served

		eventList.add(new ServiceCompletion(eventTypeScheduled, Clock.getInstance().getTime() + serviceTime, customer));
		busyServers++;
	}
	public void completeService() {		// Completes a service, customer is no longer on the queue
		if (busyServers <= 0) {
			throw new IllegalStateException("No service in progress.");
		}
		busyServers--;
	}

	public boolean hasAvailableServer(){
		return busyServers < serverCapacity;
	}

	public boolean isOnQueue(){
		return jono.size() != 0;
	}
}
