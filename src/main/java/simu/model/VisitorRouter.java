package simu.model;

import eduni.distributions.Uniform;
import java.util.Map;

/**
 * Chooses the next destination for a visitor based on configured routing weights.
 */
public class VisitorRouter {
    /** Uniform random generator returning values in [0, 1) for weighted routing. */
    private final Uniform uniformGenerator = new Uniform(0.0, 1.0);
    /** Routing weight table mapping each origin to destination weights. */
    private final Map<RouteOrigin, Map<VisitorState, Integer>> routingWeights;

    /**
     * Loads and validates the routing weights from the festival configuration.
     *
     * @param config festival configuration containing routing weights
     */
    public VisitorRouter(FestivalConfig config) {
        routingWeights = Map.of(
                RouteOrigin.ENTRANCE, Map.of(
                        VisitorState.BAR, config.getNonNegativeInt("routing.entrance.bar"),
                        VisitorState.TOILET, config.getNonNegativeInt("routing.entrance.toilet"),
                        VisitorState.EXITED, config.getNonNegativeInt("routing.entrance.exited"),
                        VisitorState.STAGE, config.getNonNegativeInt("routing.entrance.stage")),
                RouteOrigin.BAR, Map.of(
                        VisitorState.BAR, config.getNonNegativeInt("routing.bar.bar"),
                        VisitorState.TOILET, config.getNonNegativeInt("routing.bar.toilet"),
                        VisitorState.EXITED, config.getNonNegativeInt("routing.bar.exited"),
                        VisitorState.STAGE, config.getNonNegativeInt("routing.bar.stage")),
                RouteOrigin.TOILET, Map.of(
                        VisitorState.BAR, config.getNonNegativeInt("routing.toilet.bar"),
                        VisitorState.TOILET, config.getNonNegativeInt("routing.toilet.toilet"),
                        VisitorState.EXITED, config.getNonNegativeInt("routing.toilet.exited"),
                        VisitorState.STAGE, config.getNonNegativeInt("routing.toilet.stage")),
                RouteOrigin.STAGE, Map.of(
                        VisitorState.BAR, config.getNonNegativeInt("routing.stage.bar"),
                        VisitorState.TOILET, config.getNonNegativeInt("routing.stage.toilet"),
                        VisitorState.EXITED, config.getNonNegativeInt("routing.stage.exited"),
                        VisitorState.STAGE, config.getNonNegativeInt("routing.stage.stage")));

        validateRoutingWeights();
    }

    /**
     * Picks the next destination for a visitor leaving the given location.
     *
     * @param origin location the visitor is coming from
     * @param allowStage whether the stage can be chosen as a destination
     * @return chosen next visitor state
     */
    public VisitorState chooseDestination(RouteOrigin origin, boolean allowStage) {
        Map<VisitorState, Integer> weights = routingWeights.get(origin);

        if (weights == null || weights.isEmpty()) {
            throw new IllegalArgumentException("No routing weights defined for origin: " + origin);
        }

        long totalWeight = 0;
        for (Map.Entry<VisitorState, Integer> entry : weights.entrySet()) {
            if (allowStage || entry.getKey() != VisitorState.STAGE) {
                totalWeight += entry.getValue();
            }
        }
        if (totalWeight <= 0) {
            throw new IllegalStateException("Total routing weight must be greater than zero for origin: " + origin);
        }

        double ticket = uniformGenerator.sample() * totalWeight;
        VisitorState lastPositiveDestination = null;

        for (Map.Entry<VisitorState, Integer> entry : weights.entrySet()) {
            if (!allowStage && entry.getKey() == VisitorState.STAGE) {
                continue;
            }

            int weight = entry.getValue();
            if (weight == 0) {
                continue;
            }

            lastPositiveDestination = entry.getKey();
            ticket -= weight;
            if (ticket < 0) {
                return entry.getKey();
            }
        }
        if (lastPositiveDestination == null) {
            throw new IllegalStateException("No valid routing destination found for origin: " + origin);
        }
        return lastPositiveDestination;
    }

    /**
     * Checks that every origin has a positive total weight and a positive non-stage weight.
     */
    private void validateRoutingWeights() {
        for (Map.Entry<RouteOrigin, Map<VisitorState, Integer>> row : routingWeights.entrySet()) {
            long totalWeight = 0;
            long nonStageWeight = 0;

            for (Map.Entry<VisitorState, Integer> destination : row.getValue().entrySet()) {
                int weight = destination.getValue();
                totalWeight += weight;

                if (destination.getKey() != VisitorState.STAGE) {
                    nonStageWeight += weight;
                }
            }
            if (totalWeight <= 0) {
                throw new IllegalStateException(
                        "Total routing weight must be greater than zero for origin: " + row.getKey());
            }
            if (nonStageWeight <= 0) {
                throw new IllegalStateException(
                        "Non-stage routing weight must be greater than zero for origin: " + row.getKey());
            }
        }
    }
}
