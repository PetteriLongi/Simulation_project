package controller;

/**
 * Controller interface used by the simulation engine (Model to View) to send updates to the UI.
 */
public interface IControllerMtoV {
		/**
		 * Sends the final simulation end time to the UI.
		 *
		 * @param time simulation end time
		 */
		public void showEndTime(double time);

		/**
		 * Handles and displays the final simulation results.
		 *
		 * @param results final simulation results
		 */
		default void showResults(simu.model.SimulationResults results) {}

		/**
		 * Sends a live simulation snapshot to update the UI visualization.
		 *
		 * @param snapshot current simulation state snapshot
		 */
		default void updateView(simu.model.SimulationSnapshot snapshot) {}
}
