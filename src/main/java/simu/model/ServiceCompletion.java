package simu.model;

import simu.framework.Event;

/**
 * Event representing a customer finishing service at a service point.
 */
public final class ServiceCompletion extends Event {
    /** Customer whose service has finished. */
    private final Customer customer;

    /**
     * Creates a new service completion event.
     *
     * @param type completion event type
     * @param time simulation time when service finishes
     * @param customer customer whose service finished
     */
    public ServiceCompletion(EventType type, double time, Customer customer) {
        super(type, time);
        this.customer = customer;
    }

    /**
     * Returns the customer whose service finished.
     *
     * @return the completed customer
     */
    public Customer getCustomer() {
        return customer;
    }

}
