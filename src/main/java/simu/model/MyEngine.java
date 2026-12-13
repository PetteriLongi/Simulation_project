package simu.model;

import controller.IControllerMtoV;
import eduni.distributions.Negexp;
import eduni.distributions.Normal;
import eduni.distributions.Uniform;
import simu.framework.ArrivalProcess;
import simu.framework.Clock;
import simu.framework.Engine;
import simu.framework.Event;
import simu.framework.Trace;
import java.util.List;
import java.util.ArrayList;
import simu.report.SimuReportW;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Festival simulation engine that coordinates arrivals, service points, stage shows,
 * bar inventory, and UI updates.
 */
public class MyEngine extends Engine {

	/** Generator scheduling visitor arrival events, or null when zero visitors are expected. */
	private ArrivalProcess arrivalProcess;
	/** Uniform random generator returning values in [0, 1) for bar choices. */
	private final Uniform uniformGenerator = new Uniform(0.0, 1.0);
	/** Maximum number of activities a visitor completes before exiting. */
	private final int maxActivities;
	/** Stage model managing shows and audience capacity. */
	private final Stage stage;
	/** Router selecting each visitor's next destination. */
	private final VisitorRouter visitorRouter;
	/** Bar inventory tracking drinks, sales, and restocking. */
	private final BarInventory barInventory;
	/** Entrance model managing gate hours, queue limit, and festival capacity. */
	private final Entrance entrance;
	/** Number of visitors who have exited the festival. */
	private int exitedCount;

	/**
	 * Pending request for a visitor trying to enter the stage in the C-phase.
	 *
	 * @param visitor visitor requesting stage admission
	 * @param origin location the visitor came from (used if rerouting is needed)
	 */
	private record StageRequest(Customer visitor, RouteOrigin origin) {
	}

	/** Queued stage entry requests processed during C-phase events. */
	private final List<StageRequest> stageRequests = new ArrayList<>();

	/**
	 * Creates the festival simulation engine with the given configuration and user settings.
	 *
	 * @param controller controller for sending snapshots and results to the UI
	 * @param config festival configuration settings
	 * @param duration total simulation duration
	 * @param expectedVisitors expected number of visitors during the run
	 * @param entranceServers number of entrance servers
	 * @param barServers number of bar servers
	 * @param toiletServers number of toilet servers
	 * @param festivalCapacity maximum visitors inside the festival, or 0 for unlimited
	 * @param stageCapacity maximum audience capacity of the stage
	 */
	public MyEngine(IControllerMtoV controller,
			FestivalConfig config,
			double duration,
			int expectedVisitors,
			int entranceServers,
			int barServers,
			int toiletServers,
			int festivalCapacity,
			int stageCapacity) {

		super(controller);
		visitorRouter = new VisitorRouter(config);
		barInventory = BarInventory.fromConfig(config, uniformGenerator::sample);
		maxActivities = config.getPositiveInt("visitor.maxActivities");
		stage = Stage.fromConfig(config, duration, stageCapacity);
		entrance = Entrance.fromConfig(config, festivalCapacity);

		long arrivalSeed = config.getLong("arrival.seed");

		if (expectedVisitors > 0) {
			double meanInterarrival = duration / expectedVisitors;
			arrivalProcess = new ArrivalProcess(new Negexp(meanInterarrival, arrivalSeed), eventList,
					EventType.VISITOR_ARRIVAL);
		}
		servicePoints = new ServicePoint[3];

		servicePoints[0] = new ServicePoint(
				new Normal(config.getPositiveDouble("service.entrance.mean"),
						config.getPositiveDouble("service.entrance.variance")),
				eventList, EventType.ENTRANCE_COMPLETE, entranceServers);
		servicePoints[0].setStartAllowed(() -> entrance.hasRoom(insideFestival()));
		servicePoints[1] = new ServicePoint(
				new Normal(config.getPositiveDouble("service.bar.mean"),
						config.getPositiveDouble("service.bar.variance")),
				eventList, EventType.BAR_COMPLETE, barServers);
		servicePoints[2] = new ServicePoint(
				new Normal(config.getPositiveDouble("service.toilet.mean"),
						config.getPositiveDouble("service.toilet.variance")),
				eventList, EventType.TOILET_COMPLETE, toiletServers);
	}

	/**
	 * Schedules the first visitor arrival after the entrance gate opens.
	 */
	private void scheduleFirstArrival() {
		if (arrivalProcess != null) {
			arrivalProcess.generateNext(entrance.getOpens());
		}
	}

	/**
	 * Schedules the next visitor arrival from the current simulation time.
	 */
	private void scheduleNextArrival() {
		if (arrivalProcess != null) {
			arrivalProcess.generateNext();
		}
	}

	/**
	 * Returns how many visitors are currently inside the festival.
	 * Also counts visitors currently being served at the entrance so festival capacity is not exceeded.
	 *
	 * @return number of visitors inside or entering the festival
	 */
	private int insideFestival() {
		return servicePoints[0].getBusyServers() + entrance.getAdmitted() - exitedCount;
	}

	/**
	 * Processes a visitor arriving at the entrance gate and queues them if admitted to the line.
	 */
	private void arriveAtEntrance() {
		if (entrance.arrive(Clock.getInstance().getTime(), servicePoints[0].getQueueLength())) {
			servicePoints[0].addQueue(new Customer());
		} else {
			Trace.out(Trace.Level.INFO, "A visitor was turned away at the gate at "
					+ Clock.getInstance().getTime());
		}
	}

	/**
	 * Routes a visitor to their next destination, allowing the stage only if a show is active.
	 *
	 * @param visitor visitor to route
	 * @param origin location the visitor is coming from
	 */
	private void routeVisitor(Customer visitor, RouteOrigin origin) {
		routeVisitor(visitor, origin, stage.isPerformanceActive());
	}

	/**
	 * Routes a visitor to the bar, toilet, stage, or exit based on routing weights and activity limits.
	 *
	 * @param visitor visitor to route
	 * @param origin location the visitor is coming from
	 * @param allowStage whether the stage is allowed as a destination
	 */
	private void routeVisitor(Customer visitor, RouteOrigin origin, boolean allowStage) {
		visitor.setState(VisitorState.DECISION);

		if (visitor.getCompletedActivities() >= maxActivities) {
			finishVisit(visitor);
			return;
		}
		VisitorState destination = visitorRouter.chooseDestination(origin, allowStage);
		if (destination == VisitorState.STAGE) {
			stageRequests.add(new StageRequest(visitor, origin));
			return;
		}

		visitor.setState(destination);

		switch (destination) {
			case BAR:
				visitor.setWantedProduct(barInventory.chooseProduct());
				servicePoints[1].addQueue(visitor);
				break;
			case TOILET:
				servicePoints[2].addQueue(visitor);
				break;
			case EXITED:
				finishVisit(visitor);
				break;
			default:
				throw new IllegalArgumentException("Invalid destination: " + destination);
		}
	}

	/**
	 * Marks a visitor as exited, records their exit time, and logs their visit summary.
	 *
	 * @param visitor departing visitor
	 */
	private void finishVisit(Customer visitor) {
		visitor.setState(VisitorState.EXITED);
		visitor.setRemovalTime(Clock.getInstance().getTime());
		exitedCount++;
		visitor.reportResults();
	}

	/**
	 * Completes service at the given service point for a service completion event.
	 *
	 * @param servicePoint service point where service finished
	 * @param event completion event carrying the customer
	 * @return customer whose service finished
	 */
	private Customer finishService(ServicePoint servicePoint, Event event) {
		if (!(event instanceof ServiceCompletion completion)) {
			throw new IllegalStateException("Event is not a ServiceCompletion event.");
		}
		Customer customer = completion.getCustomer();
		servicePoint.completeService(customer);
		return customer;
	}

	/**
	 * Serves the visitor's wanted drink (or a substitute) and triggers a restock order if stock is low.
	 *
	 * @param visitor visitor finishing at the bar
	 */
	private void sellDrink(Customer visitor) {
		BarProduct wanted = visitor.getWantedProduct();
		BarProduct sold = barInventory.serve(wanted, Clock.getInstance().getTime());

		if (sold == null) {
			Trace.out(Trace.Level.INFO, "Customer #" + visitor.getId() + " wanted " + wanted.getName() +
					" but it is out of stock, no sale");
			return;
		}
		if (sold != wanted) {
			Trace.out(Trace.Level.INFO, "Customer #" + visitor.getId() + " wanted " + wanted.getName() +
					" but took " + sold.getName() + " instead");
		}
		orderIfLow(sold);
	}

	/**
	 * Schedules a restock delivery event if the product's stock has reached the reorder threshold.
	 *
	 * @param product bar product to check
	 */
	private void orderIfLow(BarProduct product) {
		if (barInventory.needsOrder(product)) {
			barInventory.makeOrder(product);
			double arrival = Clock.getInstance().getTime() + barInventory.getDeliveryTime();
			eventList.add(new RestockEvent(EventType.BAR_RESTOCK, arrival, product));
			Trace.out(Trace.Level.INFO, "Bar ordered " + product.getName() + ", delivery at " + arrival);
		}
	}

	/**
	 * Returns the bar inventory used in this simulation.
	 *
	 * @return bar inventory
	 */
	public BarInventory getBarInventory() {
		return barInventory;
	}

	/**
	 * Returns the festival entrance model used in this simulation.
	 *
	 * @return festival entrance
	 */
	public Entrance getEntrance() {
		return entrance;
	}

	/**
	 * Builds a snapshot of the current festival state and sends it to the controller.
	 */
	private void publishSnapshot() {
		List<SimulationSnapshot.VisitorDot> dots = new ArrayList<>();
		addDots(dots, servicePoints[0], SimulationSnapshot.Zone.ENTRANCE);
		addDots(dots, servicePoints[1], SimulationSnapshot.Zone.BAR);
		addDots(dots, servicePoints[2], SimulationSnapshot.Zone.TOILET);
		for (Customer visitor : stage.getAttendees()) {
			dots.add(new SimulationSnapshot.VisitorDot(visitor.getId(), SimulationSnapshot.Zone.STAGE, false));
		}

		int[] capacity = { servicePoints[0].getServerCount(), servicePoints[1].getServerCount(),
				servicePoints[2].getServerCount(), stage.getCapacity() };
		double now = Clock.getInstance().getTime();

		String showName = "";
		double showMinutes = 0;
		Show currentShow = stage.getCurrentShow();
		if (currentShow != null) {
			showName = currentShow.getName();
			showMinutes = currentShow.getEnd() - now;
		} else {
			Show nextShow = stage.getNextShow(now);
			if (nextShow != null) {
				showName = nextShow.getName();
				showMinutes = nextShow.getStart() - now;
			}
		}

		controller.updateView(new SimulationSnapshot(now, entrance.getArrived(), entrance.getTurnedAway(),
				exitedCount, dots, capacity, entrance.isOpen(now), insideFestival(),
				entrance.getFestivalCapacity(), stage.isPerformanceActive(), showName, showMinutes,
				barInventory.getInfo(now), barInventory.summary()));
	}

	/**
	 * Adds serving and queued visitor dots from a service point to the snapshot list.
	 *
	 * @param dots target list of visitor dots
	 * @param point service point to read customers from
	 * @param zone visualization zone corresponding to the service point
	 */
	private void addDots(List<SimulationSnapshot.VisitorDot> dots, ServicePoint point, SimulationSnapshot.Zone zone) {
		for (Customer visitor : point.getServingCustomers()) {
			dots.add(new SimulationSnapshot.VisitorDot(visitor.getId(), zone, false));
		}
		for (Customer visitor : point.getQueuedCustomers()) {
			dots.add(new SimulationSnapshot.VisitorDot(visitor.getId(), zone, true));
		}
	}

	@Override
	protected void afterStep() {
		entrance.updatePeaks(servicePoints[0].getQueueLength(), insideFestival());
		publishSnapshot();
	}

	@Override
	protected void initialization() {
		Customer.resetForNewRun();
		for (ServicePoint point : servicePoints) {
			point.reset();
		}
		stage.reset();
		stageRequests.clear();
		entrance.reset();
		exitedCount = 0;

		for (BarProduct product : barInventory.getProducts()) {
			orderIfLow(product);
		}

		for (Show show : stage.getShows()) {
			eventList.add(new ShowEvent(EventType.PERFORMANCE_START, show.getStart(), show));
			eventList.add(new ShowEvent(EventType.PERFORMANCE_END, show.getEnd(), show));
		}
		scheduleFirstArrival();
		publishSnapshot();
	}

	@Override
	protected void runEvent(Event event) {

		switch ((EventType) event.getType()) {
			case VISITOR_ARRIVAL:
				arriveAtEntrance();
				scheduleNextArrival();
				break;

			case ENTRANCE_COMPLETE:
				Customer admitted = finishService(servicePoints[0], event);
				entrance.admit();
				routeVisitor(admitted, RouteOrigin.ENTRANCE);
				break;

			case BAR_COMPLETE:
				Customer fromBar = finishService(servicePoints[1], event);
				sellDrink(fromBar);
				fromBar.recordCompletedActivity();
				routeVisitor(fromBar, RouteOrigin.BAR);
				break;

			case TOILET_COMPLETE:
				Customer fromToilet = finishService(servicePoints[2], event);
				fromToilet.recordCompletedActivity();
				routeVisitor(fromToilet, RouteOrigin.TOILET);
				break;

			case BAR_RESTOCK:
				BarProduct delivered = ((RestockEvent) event).getProduct();
				barInventory.deliver(delivered, Clock.getInstance().getTime());
				Trace.out(Trace.Level.INFO, "Bar got a delivery of " + delivered.getName() +
						" (stock: " + delivered.getStock() + ")");
				break;

			case PERFORMANCE_START:
				Show starting = ((ShowEvent) event).getShow();
				stage.startPerformance(starting);
				Trace.out(Trace.Level.INFO,
						"Show " + starting.getName() + " started at " + Clock.getInstance().getTime());
				break;

			case PERFORMANCE_END:
				Show ending = stage.getCurrentShow();
				List<Customer> departingVisitors = stage.endPerformance();
				for (Customer departingVisitor : departingVisitors) {
					departingVisitor.recordCompletedActivity();

					Trace.out(Trace.Level.INFO, "Customer #" +
							departingVisitor.getId() +
							" left the stage at " + Clock.getInstance().getTime() +
							" (attendance: " + departingVisitors.size() + "/" + stage.getCapacity() + ")");

					routeVisitor(departingVisitor, RouteOrigin.STAGE);
				}
				Trace.out(Trace.Level.INFO, "Show " + ending.getName() + " ended at " + Clock.getInstance().getTime());
				break;
		}
	}

	@Override
	protected boolean tryAdditionalCEvents() {
		if (stageRequests.isEmpty()) {
			return false;
		}
		List<StageRequest> requests = new ArrayList<>(stageRequests);
		stageRequests.clear();
		for (StageRequest request : requests) {
			Customer visitor = request.visitor();

			if (stage.admit(visitor, Clock.getInstance().getTime())) {
				Trace.out(Trace.Level.INFO, "Customer #" +
						visitor.getId() +
						" entered the stage at " + Clock.getInstance().getTime() +
						" (attendance: " + stage.getAttendance() + "/" + stage.getCapacity() + ")");
			} else {
				Trace.out(Trace.Level.INFO, "Customer #" +
						visitor.getId() +
						" could not enter the stage at " + Clock.getInstance().getTime() +
						"; rerouting");

				routeVisitor(visitor, request.origin(), false);
			}
		}
		return true;
	}

	@Override
	protected void results() {
		double totalTime = Clock.getInstance().getTime();
		publishSnapshot();

		SimulationReporter reporter = new SimulationReporter(servicePoints, entrance, stage, barInventory);
		SimulationResults results = reporter.buildResults(totalTime, isStopped(), exitedCount);

		try {
			Path savedFile = new SimuReportW(Path.of("results")).write(results.consoleReport());
			System.out.println("Report saved to: " + savedFile.toAbsolutePath());
		} catch (IOException e) {
			System.err.println("Failed to save report: " + e.getMessage());
		}

		controller.showEndTime(totalTime);
		controller.showResults(results);

	}
}
