CREATE DATABASE IF NOT EXISTS festival_simu;
USE festival_simu;

CREATE TABLE IF NOT EXISTS run_result (
    id INT AUTO_INCREMENT PRIMARY KEY,
    run_timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    simulation_end_time DOUBLE NOT NULL,
    stopped BOOLEAN NOT NULL,
    arrived INT NOT NULL,
    admitted INT NOT NULL,
    turned_away INT NOT NULL,
    exited INT NOT NULL,
    peak_queue INT NOT NULL,
    peak_inside INT NOT NULL,
    stage_capacity INT NOT NULL,
    bar_initial_stock INT NOT NULL,
    bar_demand INT NOT NULL,
    bar_total_sold INT NOT NULL,
    bar_remaining_stock INT NOT NULL,
    bar_deliveries INT NOT NULL
);

CREATE TABLE IF NOT EXISTS service_point_result (
    id INT AUTO_INCREMENT PRIMARY KEY,
    run_id INT NOT NULL,
    name VARCHAR(50) NOT NULL,
    servers INT NOT NULL,
    served INT NOT NULL,
    avg_time DOUBLE NOT NULL,
    avg_wait DOUBLE NOT NULL,
    FOREIGN KEY (run_id) REFERENCES run_result(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS show_result (
    id INT AUTO_INCREMENT PRIMARY KEY,
    run_id INT NOT NULL,
    name VARCHAR(50) NOT NULL,
    entered INT NOT NULL,
    turned_away INT NOT NULL,
    full_at DOUBLE NULL,
    finished BOOLEAN NOT NULL,
    FOREIGN KEY (run_id) REFERENCES run_result(id) ON DELETE CASCADE
);