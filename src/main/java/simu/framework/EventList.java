package simu.framework;

import java.util.PriorityQueue;

/**
 * Stores upcoming simulation events ordered by their scheduled time.
 */
public class EventList {
	private PriorityQueue<Event> lista = new PriorityQueue<Event>();

	/**
	 * Creates an empty event list.
	 */
	public EventList() {
	}

	/**
	 * Removes and returns the earliest scheduled event.
	 *
	 * @return the next event in the list
	 */
	public Event remove() {
		return lista.remove();
	}

	/**
	 * Adds an event to the list.
	 *
	 * @param t the event to add
	 */
	public void add(Event t) {
		lista.add(t);
	}

	/**
	 * Returns the scheduled time of the next event without removing it.
	 *
	 * @return time of the earliest event
	 */
	public double getNextTime() {
		return lista.peek().getTime();
	}

	/**
	 * Checks whether the event list has no events.
	 *
	 * @return true if the list is empty
	 */
	public boolean isEmpty() {
		return lista.isEmpty();
	}

	/**
	 * Returns the earliest scheduled event without removing it.
	 *
	 * @return the next event, or null if the list is empty
	 */
	public Event peek() {
		return lista.peek();
	}

	/**
	 * Removes all events from the list.
	 */
	public void clear() {
		lista.clear();
	}

}
