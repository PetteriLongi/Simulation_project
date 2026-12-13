package simu.framework;

/**
 * Singleton clock that tracks the current simulation time.
 */
public class Clock {
	private double time;
	private static Clock instance;

	private Clock() {
		time = 0;
	}

	/**
	 * Returns the single shared Clock instance.
	 *
	 * @return the simulation clock
	 */
	public static Clock getInstance() {
		if (instance == null) {
			instance = new Clock();
		}
		return instance;
	}

	/**
	 * Sets the current simulation time.
	 *
	 * @param time new simulation time
	 */
	public void setTime(double time) {
		this.time = time;
	}

	/**
	 * Returns the current simulation time.
	 *
	 * @return current simulation time
	 */
	public double getTime() {
		return time;
	}

	/**
	 * Resets the simulation time back to zero.
	 */
	public void reset() {
		time = 0;
	}
}
