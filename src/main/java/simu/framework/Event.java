package simu.framework;

/**
 * Represents a scheduled event in the simulation with a type and timestamp.
 */
public class Event implements Comparable<Event> {
	private IEventType type;
	private double time;

	/**
	 * Creates a new event.
	 *
	 * @param type event type
	 * @param time simulation time when the event happens
	 */
	public Event(IEventType type, double time) {
		this.type = type;
		this.time = time;
	}

	/**
	 * Sets the event type.
	 *
	 * @param type new event type
	 */
	public void setType(IEventType type) {
		this.type = type;
	}

	/**
	 * Returns the event type.
	 *
	 * @return event type
	 */
	public IEventType getType() {
		return type;
	}

	/**
	 * Sets the scheduled time of the event.
	 *
	 * @param time new simulation time
	 */
	public void setTime(double time) {
		this.time = time;
	}

	/**
	 * Returns the scheduled time of the event.
	 *
	 * @return simulation time when the event happens
	 */
	public double getTime() {
		return time;
	}

	/**
	 * Compares this event to another event by their scheduled time.
	 *
	 * @param arg the event to compare with
	 * @return -1 if earlier, 1 if later, or 0 if at the same time
	 */
	@Override
	public int compareTo(Event arg) {
		if (this.time < arg.time)
			return -1;
		else if (this.time > arg.time)
			return 1;
		return 0;
	}
}
