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

public class MyEngine extends Engine {

	private ArrivalProcess arrivalProcess;
	private final Uniform uniformGenerator = new Uniform(0.0, 1.0);
	private final int maxActivities;
	private final Stage stage;
	private final VisitorRouter visitorRouter;
	private final BarInventory barInventory;
	private final Entrance entrance;
	private int exitedCount;

	private record StageRequest(Customer visitor, RouteOrigin origin) {}
	private final List<StageRequest> stageRequests = new ArrayList<>();

	// Results holder
	private SimulationResults simulationResults;

	public MyEngine(IControllerMtoV controller, FestivalConfig config, double duration, int expectedVisitors, int entranceServers, int barServers, int toiletServers){ // NEW
		super(controller); // NEW
		visitorRouter = new VisitorRouter(config);
		barInventory = BarInventory.fromConfig(config, uniformGenerator::sample);
		maxActivities = config.getPositiveInt("visitor.maxActivities");
		stage = Stage.fromConfig(config, duration);
		entrance = Entrance.fromConfig(config);

		long arrivalSeed = config.getLong("arrival.seed");

		if (expectedVisitors > 0) {
			double meanInterarrival = duration / expectedVisitors;
			arrivalProcess = new ArrivalProcess(new Negexp(meanInterarrival, arrivalSeed), eventList, EventType.VISITOR_ARRIVAL);
		}
		servicePoints = new ServicePoint[3];
	
		servicePoints[0]=new ServicePoint(new Normal(config.getPositiveDouble("service.entrance.mean"), config.getPositiveDouble("service.entrance.variance")), eventList, EventType.ENTRANCE_COMPLETE, entranceServers);
		servicePoints[0].setStartAllowed(() -> entrance.hasRoom(insideFestival()));
		servicePoints[1]=new ServicePoint(new Normal(config.getPositiveDouble("service.bar.mean"), config.getPositiveDouble("service.bar.variance")), eventList, EventType.BAR_COMPLETE, barServers);
		servicePoints[2]=new ServicePoint(new Normal(config.getPositiveDouble("service.toilet.mean"), config.getPositiveDouble("service.toilet.variance")), eventList, EventType.TOILET_COMPLETE, toiletServers);
	}

<<<<<<< HEAD
	// First arrival comes after the gate opens
	private void scheduleFirstArrival() {
		if (arrivalProcess != null) {
			arrivalProcess.generateNext(entrance.getOpens());
		}
=======
	/** Returns the simulation results after a run completes. */
	public SimulationResults getSimulationResults() {
		return simulationResults;
>>>>>>> f2b32c4 (Add SimulationResults DTO and GUI results dialog)
	}

	// Schedules the next visitor arrival if the arrival process is defined
	private void scheduleNextArrival() {
		if (arrivalProcess != null) {
			arrivalProcess.generateNext();
		}
	}

	// visitor inside the festival: being served
	private int insideFestival() {
		return servicePoints[0].getBusyServers() + entrance.getAdmitted() - exitedCount;
	}

	private void arriveAtEntrance() {
		if (entrance.arrive(Clock.getInstance().getTime(), servicePoints[0].getQueueLength())) {
			servicePoints[0].addQueue(new Customer());
		} else {
			Trace.out(Trace.Level.INFO, "A visitor was turned away at the gate at "
					+ Clock.getInstance().getTime());
		}
	}

	// Routes a visitor to the next destination based on the origin and whether stage visits are allowed
	private void routeVisitor(Customer visitor, RouteOrigin origin) {
		routeVisitor(visitor, origin, stage.isPerformanceActive());
	}
	// Routes a visitor to the next destination based on the origin and whether stage visits are allowed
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
	// Completes the visit for a visitor, setting their state to EXITED and recording their removal time
	private void finishVisit(Customer visitor) {
		visitor.setState(VisitorState.EXITED);
		visitor.setRemovalTime(Clock.getInstance().getTime());
		exitedCount++;
		visitor.reportResults();
	}
	// Completes the service for a given service point and event, returning the customer associated with the service completion
	private Customer finishService(ServicePoint servicePoint, Event event) {
		if (!(event instanceof ServiceCompletion completion)) {
			throw new IllegalStateException("Event is not a ServiceCompletion event.");
		}
		Customer customer = completion.getCustomer();
		servicePoint.completeService(customer);
		return customer;
	}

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

	private void orderIfLow(BarProduct product) {
		if (barInventory.needsOrder(product)) {
			barInventory.makeOrder(product);
			double arrival = Clock.getInstance().getTime() + barInventory.getDeliveryTime();
			eventList.add(new RestockEvent(EventType.BAR_RESTOCK, arrival, product));
			Trace.out(Trace.Level.INFO, "Bar ordered " + product.getName() + ", delivery at " + arrival);
		}
	}

	public BarInventory getBarInventory() {
		return barInventory;
	}

	public Entrance getEntrance() {
		return entrance;
	}

	private void publishSnapshot() {
		List<SimulationSnapshot.VisitorDot> dots = new ArrayList<>();
		addDots(dots, servicePoints[0], SimulationSnapshot.Zone.ENTRANCE);
		addDots(dots, servicePoints[1], SimulationSnapshot.Zone.BAR);
		addDots(dots, servicePoints[2], SimulationSnapshot.Zone.TOILET);
		for (Customer visitor : stage.getAttendees()) {
			dots.add(new SimulationSnapshot.VisitorDot(visitor.getId(), SimulationSnapshot.Zone.STAGE, false));
		}

		int[] capacity = {servicePoints[0].getServerCount(), servicePoints[1].getServerCount(),
				servicePoints[2].getServerCount(), stage.getCapacity()};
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
	protected void runEvent(Event event) {  // B phase events

		switch ((EventType)event.getType()){
		case VISITOR_ARRIVAL:
			arriveAtEntrance();
			scheduleNextArrival();
			break;

		case ENTRANCE_COMPLETE: // Entrance service completed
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
			Customer fromToilet = 	finishService(servicePoints[2], event);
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
			Trace.out(Trace.Level.INFO, "Show " + starting.getName() + " started at " + Clock.getInstance().getTime());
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
		List <StageRequest> requests = new ArrayList<>(stageRequests);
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

		// Build service point results
		String[] names = {"Entrance", "Bar", "Toilet"};
		SimulationResults.ServicePointResults[] spResults = new SimulationResults.ServicePointResults[3];
		String bottleneckName = "Entrance";
		double maxAvgQueue = -1;

		for (int i = 0; i < servicePoints.length; i++) {
			ServicePoint point = servicePoints[i];
			int served = point.getServedCount();
			String label = names[i];

			SimulationResults.ServicePointResults spr;
			if (served == 0) {
				spr = new SimulationResults.ServicePointResults(
					label, point.getArrivalCount(), 0,
					0, 0, 0, 0, 0, 0, 0
				);
			} else {
				double avgWait = point.getAverageWaitTime();
				double avgResponse = point.getAverageResponseTime();
				double avgQueueLen = point.getAverageQueueLength(totalTime);
				double avgSystemLen = point.getAverageSystemLength(totalTime);
				double utilization = point.getUtilization(totalTime);
				double throughput = point.getThroughput(totalTime);

				spr = new SimulationResults.ServicePointResults(
					label,
					point.getArrivalCount(),
					served,
					utilization,
					throughput,
					avgWait,
					avgResponse,
					avgQueueLen,
					avgSystemLen,
					point.getMaxQueueLength()
				);
			}
			spResults[i] = spr;

			// Track bottleneck (max average queue length)
			if (spr.avgQueueLength() > maxAvgQueue) {
				maxAvgQueue = spr.avgQueueLength();
				bottleneckName = label;
			}

			// Console output for debugging
			if (served == 0) {
				System.out.println(label + ": no visitors served");
			} else {
				System.out.printf("%s: %d arrived, %d served%n", label, point.getArrivalCount(), served);
				System.out.printf("   Utilization: %.2f | Throughput: %.2f /min%n", spr.utilization(), spr.throughput());
				System.out.printf("   Avg Wait (Wq): %.2f min | Avg Response (Ws): %.2f min%n", spr.avgWaitTime(), spr.avgResponseTime());
				System.out.printf("   Avg Queue Len (Nq): %.2f | Avg System Len (Ns): %.2f | Max Queue: %d%n",
						spr.avgQueueLength(), spr.avgSystemLength(), spr.maxQueueLength());
			}
		}

		// Stage results
		SimulationResults.StageResults stageResults = new SimulationResults.StageResults(
			stage.getAdmittedCount(),
			stage.getReroutedCount(),
			stage.getPeakAttendance(),
			stage.getCapacity(),
			stage.getAttendancePerPerformance(),
			stage.getRejectedPerPerformance()
		);

		System.out.println("Stage: " + stage.getAdmittedCount() + " admitted, " + stage.getReroutedCount() + " rejected");
		System.out.println("   Peak attendance: " + stage.getPeakAttendance() + " / " + stage.getCapacity());
		System.out.println("   Attendance per performance: " + stage.getAttendancePerPerformance());
		System.out.println("   Rejected per performance: " + stage.getRejectedPerPerformance());

		// Bar inventory results - try to get from barInventory if available
		SimulationResults.BarInventoryResults barInventoryResults = new SimulationResults.BarInventoryResults(
			0, 0, 0, 0, 0, 0
		);
		// Note: If BarInventory class exists, extract real data here

		// Visitor stats (from Customer statics)
		int totalVisitors = Customer.getCompletedCustomerCount();
		double avgVisitorTime = totalVisitors > 0 ? Customer.getAverageFestivalTime() : 0;

		// Build final results
		simulationResults = new SimulationResults(
			totalTime,
			totalVisitors,
			avgVisitorTime,
			spResults,
			stageResults,
			barInventoryResults,
			bottleneckName
		);

		// Their reporting (if classes exist)
		try {
			// These may not exist in all versions - use reflection or check
			// System.out.println(entrance.report(...));
			// System.out.println(barInventory.report(...));
		} catch (Exception ignored) {}

		// Pass to controller for GUI
		controller.showSimulationResults(simulationResults);
		
		// Also call their showEndTime for backward compatibility
		controller.showEndTime(totalTime);
	}
}
