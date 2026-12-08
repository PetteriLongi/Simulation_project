package controller;

import simu.model.SimulationResults;

/* interface for the engine */
public interface IControllerMtoV {
		public void showEndTime(double time);
		public void visualiseCustomer();
		public void showSimulationResults(SimulationResults results);
		default void updateView(simu.model.SimulationSnapshot snapshot) {}
}
