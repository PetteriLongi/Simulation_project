package controller;

/**
 * Controller interface used by the UI (View to Model) to control the simulation.
 */
public interface IControllerVtoM {
		/**
		 * Reads settings from the UI, validates them, and starts a new simulation run.
		 *
		 * @return true if the simulation started, false if loading config or validation failed
		 */
		public boolean startSimulation();

		/**
		 * Stops the currently running simulation, if any.
		 */
		public void stopSimulation();

		/**
		 * Speeds up the simulation by reducing the delay between steps.
		 */
		public void increaseSpeed();

		/**
		 * Slows down the simulation by increasing the delay between steps.
		 */
		public void decreaseSpeed();
}
