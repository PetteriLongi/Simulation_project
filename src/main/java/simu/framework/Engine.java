package simu.framework;

import controller.IControllerMtoV;
import simu.model.ServicePoint;

public abstract class Engine implements IEngine {
	private double simulationTime = 0;
	private volatile long delay = 0;
	private volatile boolean stopRequested;
	private Clock clock;

	protected EventList eventList;
	protected ServicePoint[] servicePoints;
	protected IControllerMtoV controller;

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

	protected void afterStep() {
	}

	protected boolean tryAdditionalCEvents() {
		return false;
	}

	protected abstract void initialization();

	protected abstract void runEvent(Event t);

	protected abstract void results();
}
