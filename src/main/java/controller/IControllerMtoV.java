package controller;

import simu.model.SimulationResults;


public interface IControllerMtoV {
		public void showEndTime(double time);
		default void showSimulationResults(SimulationResults results) {}
		default void updateView(simu.model.SimulationSnapshot snapshot) {}
}
