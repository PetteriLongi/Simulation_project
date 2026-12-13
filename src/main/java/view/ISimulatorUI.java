package view;

/**
 * Interface representing the simulator user interface used by the controller
 * to read user inputs and display simulation progress and results.
 */
public interface ISimulatorUI {
	/**
	 * Returns the simulation duration entered by the user.
	 *
	 * @return simulation duration in minutes
	 */
	public double getTime();

	/**
	 * Returns the step delay entered by the user.
	 *
	 * @return delay in milliseconds
	 */
	public long getDelay();

	/**
	 * Returns the expected number of visitors entered by the user.
	 *
	 * @return expected visitor count
	 */
	int getExpectedVisitors();

	/**
	 * Returns the number of entrance servers entered by the user.
	 *
	 * @return entrance server count
	 */
	int getEntranceServers();

	/**
	 * Returns the number of bar servers entered by the user.
	 *
	 * @return bar server count
	 */
	int getBarServers();

	/**
	 * Returns the number of toilet servers entered by the user.
	 *
	 * @return toilet server count
	 */
	int getToiletServers();

	/**
	 * Returns the maximum festival capacity entered by the user (0 for unlimited).
	 *
	 * @return festival capacity
	 */
	int getFestivalCapacity();

	/**
	 * Returns the stage audience capacity entered by the user.
	 *
	 * @return stage capacity
	 */
	int getStageCapacity();

	/**
	 * Displays the final simulation end time in the UI.
	 * Must be called on the JavaFX UI thread.
	 *
	 * @param time simulation end time
	 */
	public void setEndingTime(double time);

	/**
	 * Updates buttons and input fields based on whether a simulation is running.
	 * Must be called on the JavaFX UI thread.
	 *
	 * @param running true while a simulation is running, false when idle
	 */
	void setSimulationRunning(boolean running);

	/**
	 * Updates the live festival and bar visualizations with a new snapshot.
	 * Must be called on the JavaFX UI thread.
	 *
	 * @param snapshot current simulation state snapshot
	 */
	void showSnapshot(simu.model.SimulationSnapshot snapshot);

	/**
	 * Opens the final results summary window for a finished run.
	 * Must be called on the JavaFX UI thread.
	 *
	 * @param results final simulation results
	 */
	void showResults(simu.model.SimulationResults results);

	/**
	 * Returns the main festival visualization component.
	 *
	 * @return visualization display
	 */
	public IVisualisation getVisualisation();

	/**
	 * Shows an error dialog to the user with the given message.
	 *
	 * @param message error description to display
	 */
	void showError(String message);
}
