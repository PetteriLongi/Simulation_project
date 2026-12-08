package simu.model;

import controller.IControllerMtoV;
import org.junit.jupiter.api.Test;
import simu.framework.Trace;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MyEngineStageTest {

    private static class CapturingController implements IControllerMtoV {
        private final List<SimulationSnapshot> snapshots = new ArrayList<>();

        @Override
        public void showEndTime(double time) {}

        @Override
        public void visualiseCustomer() {}

        @Override
        public void updateView(SimulationSnapshot snapshot) {
            snapshots.add(snapshot);
        }
    }

    @Test
    void configuredShowsStartAndEndAtTheirScheduledTimes() throws Exception {
        Trace.setTraceLevel(Trace.Level.ERR);
        CapturingController controller = new CapturingController();
        MyEngine engine = new MyEngine(controller, FestivalConfig.load(), 1000.0, 0, 2, 2, 3);
        engine.setSimulationTime(1000.0);
        engine.setDelay(0);

        engine.run();

        assertShowState(controller.snapshots, 15.0, true);
        assertShowState(controller.snapshots, 60.0, false);
        assertShowState(controller.snapshots, 120.0, true);
        assertShowState(controller.snapshots, 180.0, false);
        assertShowDetails(controller.snapshots, 15.0, true, "opening", 45.0);
        assertShowDetails(controller.snapshots, 60.0, false, "band", 60.0);
        assertShowDetails(controller.snapshots, 990.0, false, "", 0.0);
    }

    private static void assertShowState(List<SimulationSnapshot> snapshots, double time, boolean expectedState) {
        assertTrue(snapshots.stream().anyMatch(snapshot ->
                Math.abs(snapshot.time() - time) < 1e-9 && snapshot.showOn() == expectedState));
    }

    private static void assertShowDetails(List<SimulationSnapshot> snapshots, double time, boolean showOn,
                                          String showName, double showMinutes) {
        assertTrue(snapshots.stream().anyMatch(snapshot ->
                Math.abs(snapshot.time() - time) < 1e-9
                        && snapshot.showOn() == showOn
                        && snapshot.showName().equals(showName)
                        && Math.abs(snapshot.showMinutes() - showMinutes) < 1e-9));
    }
}
