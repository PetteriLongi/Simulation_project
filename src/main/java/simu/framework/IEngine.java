package simu.framework;

/**
 * Interface for controlling the simulation engine.
 */
public interface IEngine {
	/**
	 * Sets how long the simulation runs.
	 *
	 * @param time simulation duration
	 */
	public void setSimulationTime(double time);

	/**
	 * Sets the delay between simulation steps.
	 *
	 * @param time delay in milliseconds
	 */
	public void setDelay(long time);

	/**
	 * Returns the current delay between simulation steps.
	 *
	 * @return delay in milliseconds
	 */
	public long getDelay();

	/**
	 * Requests the simulation to stop.
	 */
	public void stopSimulation();

	/**
	 * Returns whether the simulation has been requested to stop.
	 *
	 * @return true if the simulation is stopping or stopped
	 */
	public boolean isStopped();

	/**
	 * Runs the simulation until the end time is reached or it is stopped.
	 */
	public void run();
}
