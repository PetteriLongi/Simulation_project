package simu.model;

import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntranceTest {

    @Test
    void appliesOpeningClosingAndQueueLimits() {
        Entrance entrance = new Entrance(10, 100, 2, 0);

        assertFalse(entrance.isOpen(9.9));
        assertTrue(entrance.isOpen(10));
        assertFalse(entrance.isOpen(100));
        assertFalse(entrance.arrive(5, 0));
        assertTrue(entrance.arrive(20, 1));
        assertFalse(entrance.arrive(20, 2));
        assertFalse(entrance.arrive(100, 0));
        assertEquals(4, entrance.getArrived());
        assertEquals(3, entrance.getTurnedAway());
        assertEquals(2, entrance.getTurnedAwayClosed());
        assertEquals(1, entrance.getTurnedAwayQueue());
    }

    @Test
    void optionalSettingsDefaultToAlwaysOpenAndUnlimited() {
        Entrance entrance = Entrance.fromConfig(FestivalConfig.fromProperties(new Properties()), 0);

        assertTrue(entrance.isOpen(0));
        assertTrue(entrance.isOpen(100000));
        assertTrue(entrance.hasRoom(100000));
        assertEquals(-1, entrance.getCloses());
    }

    @Test
    void readsAndValidatesGateSettings() {
        Properties properties = new Properties();
        properties.setProperty("entrance.opens", "30");
        properties.setProperty("entrance.closes", "900");
        properties.setProperty("entrance.maxQueue", "40");
        properties.setProperty("festival.capacity", "250");
        Entrance entrance = Entrance.fromConfig(FestivalConfig.fromProperties(properties), 250);

        assertEquals(30, entrance.getOpens(), 1e-9);
        assertEquals(900, entrance.getCloses(), 1e-9);
        assertEquals(40, entrance.getMaxQueue());
        assertEquals(250, entrance.getFestivalCapacity());
        assertTrue(entrance.hasRoom(249));
        assertFalse(entrance.hasRoom(250));

        properties.setProperty("entrance.opens", "-1");
        assertThrows(IllegalArgumentException.class,
                () -> Entrance.fromConfig(FestivalConfig.fromProperties(properties), 250));
    }
}
