package simu.model;

import simu.framework.Event;

/**
 * Event representing the start or end of a stage show.
 */
public final class ShowEvent extends Event {
    /** Stage show associated with this event. */
    private final Show show;

    /**
     * Creates a new show event.
     *
     * @param type event type (performance start or end)
     * @param time simulation time when the event happens
     * @param show the show associated with this event
     */
    public ShowEvent(EventType type, double time, Show show) {
        super(type, time);
        this.show = show;
    }

    /**
     * Returns the show associated with this event.
     *
     * @return the show
     */
    public Show getShow() {
        return show;
    }
}
