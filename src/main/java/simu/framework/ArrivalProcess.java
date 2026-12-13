package simu.framework;

import eduni.distributions.*;
import simu.model.EventType;

/**
 * Generates arrival events for the simulation using a random time generator.
 */
public class ArrivalProcess {
	private ContinuousGenerator generator;
	private EventList eventList;
	private EventType type;

	/**
	 * Creates a new arrival process.
	 *
	 * @param g generator for time between arrivals
	 * @param tl event list where new arrival events are added
	 * @param type type of event to create
	 */
	public ArrivalProcess(ContinuousGenerator g, EventList tl, EventType type) {
		this.generator = g;
		this.eventList = tl;
		this.type = type;
	}

	/**
	 * Schedules the next arrival after the given time instead of the current clock time.
	 *
	 * @param from starting simulation time
	 */
	public void generateNext(double from) {
		eventList.add(new Event(type, from + generator.sample()));
	}

	/**
	 * Schedules the next arrival starting from the current simulation clock time.
	 */
	public void generateNext() {
		Event t = new Event(type, Clock.getInstance().getTime() + generator.sample());
		eventList.add(t);
	}

}
