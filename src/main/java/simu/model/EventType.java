package simu.model;

import simu.framework.IEventType;

/**
 * Event types used in the festival simulation.
 */
public enum EventType implements IEventType {
	/** A new visitor arrives at the festival entrance. */
	VISITOR_ARRIVAL,
	/** A visitor finishes service at the entrance. */
	ENTRANCE_COMPLETE,
	/** A visitor finishes service at the bar. */
	BAR_COMPLETE,
	/** A visitor finishes service at the toilet. */
	TOILET_COMPLETE,
	/** A stage performance starts. */
	PERFORMANCE_START,
	/** A stage performance ends. */
	PERFORMANCE_END,
	/** A restock delivery arrives at the bar. */
	BAR_RESTOCK
}
