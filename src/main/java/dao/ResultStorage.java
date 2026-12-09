package dao;

import simu.model.SimulationResults;

public interface ResultStorage {
    void save(SimulationResults results) throws Exception;
}