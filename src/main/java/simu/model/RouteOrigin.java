package simu.model;

/**
 * Locations a visitor can be leaving from when choosing the next destination.
 */
public enum RouteOrigin {
    /** Visitor just finished at the entrance. */
    ENTRANCE,
    /** Visitor just finished at the bar. */
    BAR,
    /** Visitor just finished at the toilet. */
    TOILET,
    /** Visitor just left the stage. */
    STAGE
}
