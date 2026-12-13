package view;

/**
 * Interface for the live festival visualization display.
 */
public interface IVisualisation {
	/**
	 * Clears the visualization and prepares it for a new simulation run.
	 */
	public void clearDisplay();

	/**
	 * Updates the visualization using the latest simulation snapshot.
	 *
	 * @param snapshot current simulation state snapshot
	 */
	default void showSnapshot(simu.model.SimulationSnapshot snapshot) {
	}
}
