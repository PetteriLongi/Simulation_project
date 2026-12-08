package view;

import simu.model.SimulationResults;

public interface ISimulatorUI {
	
	public double getTime();
	public long getDelay();
	int getExpectedVisitors();
	int getEntranceServers();
	int getBarServers();
	int getToiletServers();
	
	
	public void setEndingTime(double time);
	void setSimulationRunning(boolean running);
	void showSnapshot(simu.model.SimulationSnapshot snapshot);
	
	
	public IVisualisation getVisualisation();

	void showError(String message);

	
	void showSimulationResults(SimulationResults results);
}



