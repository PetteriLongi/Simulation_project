package controller;

import javafx.application.Platform;
import simu.framework.IEngine;
import simu.model.MyEngine;
import view.ISimulatorUI;
import simu.model.FestivalConfig;
import simu.model.SimulationSnapshot;
import simu.model.SimulationResults;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import dao.DatabaseResultStorage;
import dao.FileResultStorage;
import dao.ResultStorage;

/**
 * Connects the JavaFX simulator UI with the simulation engine.
 * Validates user inputs, runs the engine on a background thread, saves results to CSV
 * and MariaDB, and forwards UI updates onto the JavaFX Application Thread.
 */
public class Controller implements IControllerVtoM, IControllerMtoV {
	private static final long MAX_DELAY_MILLIS = 5000;

	private IEngine engine;
	private ISimulatorUI ui;
	private final ResultStorage databaseStorage = new DatabaseResultStorage();
	private final ResultStorage fileStorage = new FileResultStorage();
	private final AtomicReference<SimulationSnapshot> latestSnapshot = new AtomicReference<>();
	private final AtomicBoolean updatePending = new AtomicBoolean(false);

	/**
	 * Creates a controller bound to the given simulator UI.
	 *
	 * @param ui the simulator user interface
	 */
	public Controller(ISimulatorUI ui) {
		this.ui = ui;
	}

	@Override
	public boolean startSimulation() {
		try {
			FestivalConfig config = FestivalConfig.load();

			double duration = ui.getTime();
			int expectedVisitors = ui.getExpectedVisitors();
			long delay = ui.getDelay();

			if (!Double.isFinite(duration) || duration <= 0) {
				throw new IllegalArgumentException("Simulation time must be a positive number.");
			}
			if (expectedVisitors < 0) {
				throw new IllegalArgumentException("Expected visitors cannot be negative.");
			}
			if (delay < 0 || delay > MAX_DELAY_MILLIS) {
				throw new IllegalArgumentException("Delay must be between 0 and 5000 milliseconds.");
			}

			int entranceServers;
			int barServers;
			int toiletServers;
			int festivalCapacity;
			int stageCapacity;

			try {
				entranceServers = ui.getEntranceServers();
				barServers = ui.getBarServers();
				toiletServers = ui.getToiletServers();
				festivalCapacity = ui.getFestivalCapacity();
				stageCapacity = ui.getStageCapacity();
			} catch (NumberFormatException e) {
				throw new IllegalArgumentException("Server counts must be valid integers.");
			}
			if (entranceServers <= 0) {
				throw new IllegalArgumentException("Entrance servers must be a positive integer.");
			}
			if (barServers <= 0) {
				throw new IllegalArgumentException("Bar servers must be a positive integer.");
			}
			if (toiletServers <= 0) {
				throw new IllegalArgumentException("Toilet servers must be a positive integer.");
			}
			if (festivalCapacity < 0) {
				throw new IllegalArgumentException("Festival capacity must be a positive integer or a 0 for infinite.");
			}
			if (stageCapacity <= 0) {
				throw new IllegalArgumentException("Stage capacity must be a positive integer.");
			}

			engine = new MyEngine(this,
					config,
					duration,
					expectedVisitors,
					entranceServers,
					barServers,
					toiletServers,
					festivalCapacity,
					stageCapacity);

			engine.setSimulationTime(duration);
			engine.setDelay(delay);
			ui.getVisualisation().clearDisplay();
			ui.setSimulationRunning(true);

			Thread simThread = new Thread(() -> {
				try {
					engine.run();
				} finally {
					Platform.runLater(() -> ui.setSimulationRunning(false));
				}
			});
			simThread.start();
			return true;
		} catch (IOException | IllegalArgumentException e) {
			ui.showError(e.getMessage());
			return false;
		}
	}

	@Override
	public void stopSimulation() {
		if (engine != null) {
			engine.stopSimulation();
		}
	}

	@Override
	public void decreaseSpeed() {
		adjustDelay(5);
	}

	@Override
	public void increaseSpeed() {
		adjustDelay(-5);
	}

	private void adjustDelay(long changeMillis) {
		if (engine == null) {
			return;
		}
		long adjustedDelay = engine.getDelay() + changeMillis;
		engine.setDelay(Math.max(0, Math.min(MAX_DELAY_MILLIS, adjustedDelay)));
	}

	@Override
	public void showEndTime(double time) {
		Platform.runLater(() -> {
			ui.setEndingTime(time);
			ui.setSimulationRunning(false);
		});
	}

	@Override
	public void showResults(SimulationResults results) {
		saveResults(results);
		Platform.runLater(() -> ui.showResults(results));
	}

	private void saveResults(SimulationResults results) {
		try {
			fileStorage.save(results);
			System.out.println(
					"Simulation results saved to results/run_result.csv, results/service_point_result.csv, and results/show_result.csv.");
		} catch (Exception fileError) {
			System.err.println("Could not save results to file: " + fileError.getMessage());
		}
		try {
			databaseStorage.save(results);
			System.out.println("Simulation results saved to MariaDB.");
		} catch (Exception dbError) {
			System.out.println("Database unavailable (" + dbError.getMessage() + "). Skipped database save.");
		}
	}

	@Override
	public void updateView(SimulationSnapshot snapshot) {
		latestSnapshot.set(snapshot);
		if (updatePending.compareAndSet(false, true)) {
			Platform.runLater(() -> {
				updatePending.set(false);
				SimulationSnapshot newest = latestSnapshot.get();
				if (newest != null) {
					ui.showSnapshot(newest);
				}
			});
		}
	}

}
