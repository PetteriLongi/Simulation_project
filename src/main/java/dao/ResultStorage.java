package dao;

import simu.model.SimulationResults;

/**
 * Interface for saving final simulation results to a storage backend.
 */
public interface ResultStorage {
    /**
     * Saves the results of a completed simulation run.
     *
     * @param results final simulation results to store
     * @throws Exception if saving fails
     */
    void save(SimulationResults results) throws Exception;
}
