package view;

public interface IVisualisation {
	public void clearDisplay();
	default void showSnapshot(simu.model.SimulationSnapshot snapshot) {}
}




