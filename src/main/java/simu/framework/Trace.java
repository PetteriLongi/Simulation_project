package simu.framework;

/**
 * Simple console logger with configurable log levels for the simulation.
 */
public class Trace {
	/**
	 * Log severity levels in increasing order: INFO, WAR (warning), and ERR (error).
	 */
	public enum Level {
		INFO, WAR, ERR
	}

	private static Level traceLevel = Level.ERR;

	/**
	 * Sets the minimum log level to print.
	 *
	 * @param lvl minimum severity level
	 */
	public static void setTraceLevel(Level lvl) {
		traceLevel = lvl;
	}

	/**
	 * Prints a message if its level is at least the current trace level.
	 *
	 * @param lvl severity level of the message
	 * @param txt message to print
	 */
	public static void out(Level lvl, String txt) {
		if (lvl.ordinal() >= traceLevel.ordinal()) {
			System.out.println(txt);
		}
	}
}
