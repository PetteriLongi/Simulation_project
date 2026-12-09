package controller;

/* interface for the engine */
public interface IControllerMtoV {
		public void showEndTime(double time);
		default void showResults(simu.model.SimulationResults results) {}
		default void updateView(simu.model.SimulationSnapshot snapshot) {}
}
