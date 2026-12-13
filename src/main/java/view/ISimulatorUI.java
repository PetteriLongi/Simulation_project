package view;

public interface ISimulatorUI {
	public double getTime();

	public long getDelay();

	int getExpectedVisitors();

	int getEntranceServers();

	int getBarServers();

	int getToiletServers();

	int getFestivalCapacity();

	int getStageCapacity();

	public void setEndingTime(double time);

	void setSimulationRunning(boolean running);

	void showSnapshot(simu.model.SimulationSnapshot snapshot);

	void showResults(simu.model.SimulationResults results);

	public IVisualisation getVisualisation();

	void showError(String message);
}
