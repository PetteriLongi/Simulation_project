CREATE DATABASE IF NOT EXISTS festival_simu;
USE festival_simu;

CREATE TABLE IF NOT EXISTS run_result (
    id INT AUTO_INCREMENT PRIMARY KEY,
    run_timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    simulation_end_time DOUBLE NOT NULL,
    total_visitors INT NOT NULL,
    avg_visitor_time DOUBLE NOT NULL,
    bottleneck_service_point VARCHAR(50) NOT NULL,
    stage_admitted INT NOT NULL,
    stage_rejected INT NOT NULL,
    stage_peak_attendance INT NOT NULL,
    stage_capacity INT NOT NULL,
    bar_initial_stock INT NOT NULL,
    bar_total_sold INT NOT NULL,
    bar_remaining_stock INT NOT NULL,
    bar_replenishment_count INT NOT NULL,
    bar_replenishment_threshold INT NOT NULL,
    bar_replenishment_amount INT NOT NULL
);

CREATE TABLE IF NOT EXISTS service_point_result (
    id INT AUTO_INCREMENT PRIMARY KEY,
    run_id INT NOT NULL,
    name VARCHAR(50) NOT NULL,
    arrivals INT NOT NULL,
    served INT NOT NULL,
    utilization DOUBLE NOT NULL,
    throughput DOUBLE NOT NULL,
    avg_wait_time DOUBLE NOT NULL,
    avg_response_time DOUBLE NOT NULL,
    avg_queue_length DOUBLE NOT NULL,
    avg_system_length DOUBLE NOT NULL,
    max_queue_length INT NOT NULL,
    FOREIGN KEY (run_id) REFERENCES run_result(id) ON DELETE CASCADE
);