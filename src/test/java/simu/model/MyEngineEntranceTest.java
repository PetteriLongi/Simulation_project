package simu.model;

import controller.IControllerMtoV;
import org.junit.jupiter.api.Test;
import simu.framework.Trace;

import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MyEngineEntranceTest {

    private static class CapturingController implements IControllerMtoV {
        final List<SimulationSnapshot> snapshots = new ArrayList<>();

        @Override
        public void showEndTime(double time) {}

        @Override
        public void updateView(SimulationSnapshot snapshot) {
            snapshots.add(snapshot);
        }
    }

    private static FestivalConfig config(String... keysAndValues) throws Exception {
        Properties properties = new Properties();
        try (FileReader reader = new FileReader("config/festival.properties")) {
            properties.load(reader);
        }
        for (int i = 0; i < keysAndValues.length; i += 2) {
            properties.setProperty(keysAndValues[i], keysAndValues[i + 1]);
        }
        return FestivalConfig.fromProperties(properties);
    }

    private static MyEngine run(CapturingController controller, FestivalConfig config, double time,
                                int visitors, int entranceServers) {
        Trace.setTraceLevel(Trace.Level.ERR);
        MyEngine engine = new MyEngine(controller, config, time, visitors, entranceServers, 3, 3, config.has("festival.capacity") ? config.getNonNegativeInt("festival.capacity") : 0, config.getPositiveInt("stage.capacity"));
        engine.setSimulationTime(time);
        engine.setDelay(0);
        engine.run();
        return engine;
    }

    private static int atGate(SimulationSnapshot snapshot) {
        return (int) snapshot.visitors().stream()
                .filter(visitor -> visitor.zone() == SimulationSnapshot.Zone.ENTRANCE)
                .count();
    }

    @Test
    void firstArrivalIsScheduledAfterTheGateOpens() throws Exception {
        CapturingController controller = new CapturingController();
        run(controller, config("entrance.opens", "100", "entrance.closes", "5000"), 600, 300, 2);

        for (SimulationSnapshot snapshot : controller.snapshots) {
            if (snapshot.time() < 100) {
                assertEquals(0, snapshot.arrived());
            }
        }
        assertTrue(controller.snapshots.get(controller.snapshots.size() - 1).arrived() > 0);
    }

    @Test
    void queueAndFestivalCapacityAreEnforcedAndArrivalsAccountForEveryVisitor() throws Exception {
        CapturingController controller = new CapturingController();
        MyEngine engine = run(controller,
                config("entrance.maxQueue", "3", "festival.capacity", "15", "entrance.closes", "5000"),
                600, 600, 1);

        for (SimulationSnapshot snapshot : controller.snapshots) {
            assertTrue(snapshot.inside() <= 15);
            long waiting = snapshot.visitors().stream()
                    .filter(visitor -> visitor.zone() == SimulationSnapshot.Zone.ENTRANCE && visitor.waiting())
                    .count();
            assertEquals(snapshot.inside(), snapshot.visitors().size() - waiting);
            assertTrue(waiting <= 3);
        }

        Entrance entrance = engine.getEntrance();
        assertTrue(entrance.getTurnedAwayQueue() > 0);
        assertTrue(entrance.getPeakInside() <= 15);
        assertEquals(entrance.getArrived(),
                entrance.getTurnedAway() + entrance.getAdmitted() + atGate(
                        controller.snapshots.get(controller.snapshots.size() - 1)));
    }

    @Test
    void visitorsAfterClosingAreCountedAsTurnedAway() throws Exception {
        CapturingController controller = new CapturingController();
        MyEngine engine = run(controller, config("entrance.closes", "200"), 600, 400, 2);

        assertTrue(engine.getEntrance().getTurnedAwayClosed() > 0);
        assertEquals(0, engine.getEntrance().getTurnedAwayQueue());
    }
}
