package simu.framework;

import controller.IControllerMtoV;
import simu.model.ServicePoint;

/**
 * Base class for the three-phase simulation engine.
 * Subclasses define the events, service points, and final results.
 */
public abstract class Engine implements IEngine {
	private double simulationTime = 0;
	private volatile long delay = 0;
	private volatile boolean stopRequested;
	private Clock clock;

	/** List of upcoming scheduled events. */
	protected EventList eventList;
	/** Service points handled by the engine. */
	protected ServicePoint[] servicePoints;
	/** Controller used to send updates and results to the UI. */
	protected IControllerMtoV controller;

	/**
	 * Creates the engine with a reference to the controller.
	 *
	 * @param controller controller for sending updates to the UI
	 */
	public Engine(IControllerMtoV controller) {
		this.controller = controller;
		clock = Clock.getInstance();
		eventList = new EventList();
	}

	@Override
	public void setSimulationTime(double time) {
		simulationTime = time;
	}

	@Override
	public void setDelay(long time) {
		this.delay = time;
	}

	@Override
	public long getDelay() {
		return delay;
	}

	@Override
	public void stopSimulation() {
		stopRequested = true;
	}

	@Override
	public boolean isStopped() {
		return stopRequested;
	}

	@Override
	public void run() {
		clock.reset();
		eventList.clear();
		initialization();

		while (!eventList.isEmpty() && !stopRequested) {
			Event nextEvent = eventList.peek();

			if (nextEvent.getTime() > simulationTime) {
				break;
			}

			delay();
			if (stopRequested) {
				break;
			}
			clock.setTime(eventList.getNextTime());
			runBEvents();
			tryCEvents();
			afterStep();
		}
		if (!stopRequested) {
			clock.setTime(simulationTime);
		}
		results();
	}

	private void runBEvents() {
		while (!eventList.isEmpty() && eventList.getNextTime() == clock.getTime()) {
			runEvent(eventList.remove());
		}
	}

	private void tryCEvents() {
		boolean eventExecuted;
		do {
			eventExecuted = false;
			for (ServicePoint point : servicePoints) {
				if (point.hasAvailableServer() && point.isOnQueue() && point.isStartAllowed()) {
					point.beginService();
					eventExecuted = true;
				}
			}
			if (tryAdditionalCEvents()) {
				eventExecuted = true;
			}
		} while (eventExecuted);
	}

	private void delay() {
		Trace.out(Trace.Level.INFO, "Delay " + delay);
		try {
			Thread.sleep(delay);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
	}

	/**
	 * Called after each simulation step.
	 * Subclasses can override this to update statistics or the UI.
	 */
	protected void afterStep() {
	}

	/**
	 * Runs extra conditional events after checking service points.
	 *
	 * @return true if any extra conditional event was executed
	 */
	protected boolean tryAdditionalCEvents() {
		return false;
	}

	/**
	 * Sets up initial state and schedules the first events before the run starts.
	 */
	protected abstract void initialization();

	/**
	 * Handles a single scheduled B-phase event.
	 *
	 * @param t the event to process
	 */
	protected abstract void runEvent(Event t);

	/**
	 * Produces and reports the final simulation results after the run finishes.
	 */
	protected abstract void results();
}
