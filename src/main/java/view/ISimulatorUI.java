package view;

public interface ISimulatorUI {
	// The Controller needs input which is passed to the Engine
	public double getTime();

	public long getDelay();

	int getExpectedVisitors();

	int getEntranceServers();

	int getBarServers();

	int getToiletServers();

	int getFestivalCapacity();

	int getStageCapacity();

	// Controller gives Engine produced results to the UI
	public void setEndingTime(double time);

	void setSimulationRunning(boolean running);

	void showSnapshot(simu.model.SimulationSnapshot snapshot);

	void showResults(simu.model.SimulationResults results);

	// Controller requires
	public IVisualisation getVisualisation();

	void showError(String message);
}
