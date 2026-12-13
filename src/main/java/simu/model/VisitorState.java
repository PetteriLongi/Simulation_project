package simu.model;

/**
 * Possible states or destinations for a visitor during the festival.
 */
public enum VisitorState {
    /** Visitor is choosing the next destination. */
    DECISION,
    /** Visitor is going to or at the bar. */
    BAR,
    /** Visitor is going to or at the toilet. */
    TOILET,
    /** Visitor is going to or watching a show at the stage. */
    STAGE,
    /** Visitor has left the festival. */
    EXITED
}
