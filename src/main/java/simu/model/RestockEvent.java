package simu.model;

import simu.framework.Event;

/**
 * Event representing a restock delivery arriving for a bar product.
 */
public final class RestockEvent extends Event {
    /** Bar product being restocked by this event. */
    private final BarProduct product;

    /**
     * Creates a new bar restock event.
     *
     * @param type restock event type
     * @param time simulation time when the delivery arrives
     * @param product bar product being restocked
     */
    public RestockEvent(EventType type, double time, BarProduct product) {
        super(type, time);
        this.product = product;
    }

    /**
     * Returns the bar product being restocked.
     *
     * @return the restocked product
     */
    public BarProduct getProduct() {
        return product;
    }
}
