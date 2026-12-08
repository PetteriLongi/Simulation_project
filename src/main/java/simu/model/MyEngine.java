package simu.model;

import controller.IControllerMtoV;
import eduni.distributions.Negexp;
import eduni.distributions.Normal;
import simu.framework.ArrivalProcess;
import simu.framework.Clock;
import simu.framework.Engine;
import simu.framework.Event;
import simu.framework.Trace;
import java.util.List;
import java.util.ArrayList;

public class MyEngine extends Engine {

	private ArrivalProcess arrivalProcess;
	private final int maxActivities;
	private final Stage stage;
	private final double firstShowStart;
	private final VisitorRouter visitorRouter;
	private double showDuration;
	private double breakDuration;

	private record StageRequest(Customer visitor, RouteOrigin origin) {}
	private final List<StageRequest> stageRequests = new ArrayList<>();

	public MyEngine(IControllerMtoV controller, FestivalConfig config, double duration, int expectedVisitors, int entranceServers, int barServers, int toiletServers){ // NEW
		super(controller); // NEW
		visitorRouter = new VisitorRouter(config);
		maxActivities = config.getPositiveInt("visitor.maxActivities");
		stage = new Stage(config.getPositiveInt("stage.capacity"));
		firstShowStart = config.getPositiveDouble("stage.firstShowStart");
		showDuration = config.getPositiveDouble("stage.showDuration");
		breakDuration = config.getPositiveDouble("stage.breakDuration");

		long arrivalSeed = config.getLong("arrival.seed");

		if (expectedVisitors > 0) {
			double meanInterarrival = duration / expectedVisitors;
			arrivalProcess = new ArrivalProcess(new Negexp(meanInterarrival, arrivalSeed), eventList, EventType.VISITOR_ARRIVAL);
		}
		servicePoints = new ServicePoint[3];
	
		servicePoints[0]=new ServicePoint(new Normal(config.getPositiveDouble("service.entrance.mean"), config.getPositiveDouble("service.entrance.variance")), eventList, EventType.ENTRANCE_COMPLETE, entranceServers);
		servicePoints[1]=new ServicePoint(new Normal(config.getPositiveDouble("service.bar.mean"), config.getPositiveDouble("service.bar.variance")), eventList, EventType.BAR_COMPLETE, barServers);
		servicePoints[2]=new ServicePoint(new Normal(config.getPositiveDouble("service.toilet.mean"), config.getPositiveDouble("service.toilet.variance")), eventList, EventType.TOILET_COMPLETE, toiletServers);
	}

	// Schedules the next visitor arrival if the arrival process is defined
	private void scheduleNextArrival() {
		if (arrivalProcess != null) {
			arrivalProcess.generateNext();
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
	
		@Override
	protected void initialization() {
		Customer.resetForNewRun();
		stage.reset();
		stageRequests.clear();
		for (ServicePoint point : servicePoints) {
			point.reset();
		}

		eventList.add(new Event(EventType.PERFORMANCE_START, firstShowStart));
		scheduleNextArrival();	 // First arrival in the system
	}

	@Override
	protected void runEvent(Event event) {  // B phase events

		switch ((EventType)event.getType()){
		case VISITOR_ARRIVAL:
			Customer visitor = new Customer(); // Starts in DECISION
			servicePoints[0].addQueue(visitor); // Entrance
			scheduleNextArrival();
			controller.visualiseCustomer(); // NEW
			break;

		case ENTRANCE_COMPLETE: // Entrance service completed
			Customer admitted = finishService(servicePoints[0], event);
			routeVisitor(admitted, RouteOrigin.ENTRANCE);
			break;

		case BAR_COMPLETE:
			Customer fromBar = finishService(servicePoints[1], event);
			fromBar.recordCompletedActivity();
			routeVisitor(fromBar, RouteOrigin.BAR);
			break;

		case TOILET_COMPLETE:
			Customer fromToilet = 	finishService(servicePoints[2], event);
			fromToilet.recordCompletedActivity();
			routeVisitor(fromToilet, RouteOrigin.TOILET);
			break;
		
		case PERFORMANCE_START:
			stage.startPerformance();
			eventList.add(new Event(EventType.PERFORMANCE_END, Clock.getInstance().getTime() + showDuration));
			break;

		case PERFORMANCE_END:
			List<Customer> departingVisitors = stage.endPerformance();
			for (Customer departingVisitor : departingVisitors) {
				departingVisitor.recordCompletedActivity();

				Trace.out(Trace.Level.INFO, "Customer #" + 
					departingVisitor.getId() + 
					" left the stage at " + Clock.getInstance().getTime() +
					" (attendance: " + departingVisitors.size() + "/" + stage.getCapacity() + ")");
					
				routeVisitor(departingVisitor, RouteOrigin.STAGE);
			}
			eventList.add(new Event(EventType.PERFORMANCE_START, Clock.getInstance().getTime() + breakDuration));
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

			if (stage.admit(visitor)) {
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
		controller.showEndTime(Clock.getInstance().getTime());
		double totalTime = Clock.getInstance().getTime();

		String[] names = {"Entrance", "Bar", "Toilet"};
		for (int i = 0; i < servicePoints.length; i++) {
			ServicePoint point = servicePoints[i];
			int served = point.getServedCount();
			String label = names[i];
			if (i == 1) { // only the bar shows its staff count
				label = "Bar (staff: " + point.getServerCount() + ")";
			}
			if (served == 0) {
				System.out.println(label + ": no visitors served");
			} else {
				double avgWait = point.getAverageWaitTime();        // Wq
				double avgResponse = point.getAverageResponseTime(); // Ws
				double avgQueueLen = point.getAverageQueueLength(totalTime);     // Nq
				double avgSystemLen = point.getAverageSystemLength(totalTime);   // Ns
				double utilization = point.getUtilization(totalTime);
				double throughput = point.getThroughput(totalTime);

				System.out.printf("%s: %d arrived, %d served%n", label, point.getArrivalCount(), served);
				System.out.printf("   Utilization: %.2f | Throughput: %.2f /min%n", utilization, throughput);
				System.out.printf("   Avg Wait (Wq): %.2f min | Avg Response (Ws): %.2f min%n", avgWait, avgResponse);
				System.out.printf("   Avg Queue Len (Nq): %.2f | Avg System Len (Ns): %.2f | Max Queue: %d%n",
						avgQueueLen, avgSystemLen, point.getMaxQueueLength());
			}
		}

		System.out.println("Stage: " + stage.getAdmittedCount() + " admitted, " + stage.getReroutedCount() + " rejected");
		System.out.println("   Peak attendance: " + stage.getPeakAttendance() + " / " + stage.getCapacity());
		System.out.println("   Attendance per performance: " + stage.getAttendancePerPerformance());
		System.out.println("   Rejected per performance: " + stage.getRejectedPerPerformance());
	}
}