package simu.model;

import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FestivalConfigTest {

    @Test
    void fromPropertiesSupportsOptionalSettingsAndStringLists() {
        Properties properties = new Properties();
        properties.setProperty("stage.shows", "opening, band");
        properties.setProperty("optional.blank", " ");

        FestivalConfig config = FestivalConfig.fromProperties(properties);

        assertTrue(config.has("stage.shows"));
        assertFalse(config.has("optional.blank"));
        assertFalse(config.has("missing"));
        assertEquals(java.util.List.of("opening", "band"), config.getStringList("stage.shows"));
    }
}
