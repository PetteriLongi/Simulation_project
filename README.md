# Festival Simulator

This JavaFX application simulates visitors at a festival. Visitors enter through a gate, use the bar or toilet, attend scheduled stage performances, and eventually leave. The simulation also tracks service queues, stage attendance, and bar inventory.

The project is based on the course simulation framework and is intended as a foundation for further development.

## Launch the simulator

### Requirements

- JDK 21
- Visual Studio Code with the **Extension Pack for Java** installed
- Maven dependencies resolved for this project (VS Code's Java extension normally imports the Maven project automatically)

### Start it in VS Code

1. Open the project root folder in VS Code. It is the folder containing `pom.xml`, `config`, and `src`.
2. Open [Main.java](src/main/java/Main.java).
3. Use the **Run** action above the `main` method. If VS Code asks to configure or import the Java project, allow it to finish first.
4. The Festival Simulator window opens. Keep the project root as the working directory: the app reads `config/festival.properties` using a path relative to that folder.

The simulator's messages and final report appear in the console used by the Java runner. The JavaFX window shows the live visualization.

## Run a simulation

1. Set **Simulation time in minutes**. It must be a positive number. The default is `1440` minutes which corresponds a day.
2. Set **Expected visitors** to a whole number greater than or equal to zero. This controls the mean arrival interval: `simulation time / expected visitors`. Arrivals are random, so the actual count can differ.
3. Set **Delay** in milliseconds. This controls the pause between simulation steps for display pacing, not the simulated minutes. `0` runs as fast as possible; the allowed range is 0 to 5000 ms.
4. Set the number of **Entrance**, **Bar**, and **Toilet servers**. Each must be a positive whole number. Each service point has one shared waiting queue for its servers.
5. Set **Festival capacity** and **Stage capacity**. Festival capacity must be zero or a positive whole number; `0` means unlimited. Stage capacity must be a positive whole number.
6. Select **Start simulation**. The settings are disabled while the run is active. Use **Speed up** and **Slow down** to change the delay during a run.
7. Watch the visitor and bar panels. When the run finishes, the time field is re-enabled and the final simulation time is shown beside **Total time**.

The visitor view uses orange for queued visitors, green for visitors being served, and blue for stage attendees. It also shows the gate state, visitor counts, current or next show, and service capacities. The bar panel shows stock, demand, sales, stockouts, and deliveries.

## How a run works

The controller reads the UI settings, validates them, loads the configuration, creates a fresh model engine, and runs it on a background thread so the JavaFX window stays responsive. The engine is an ordinary object; the controller owns the thread that calls `run()`.

The engine processes a discrete-event simulation in three phases:

- **A:** Move the simulation clock to the next scheduled event.
- **B:** Process all events at that time, such as arrivals, service completions, restock deliveries, and show starts or ends.
- **C:** Start services where a visitor is waiting and a server is free; admit stage visitors when the performance is active and capacity permits. Repeat C while another action can begin.

After each event step, the engine publishes a `SimulationSnapshot` containing the current visitors, queue states, gate and show information, capacities, and bar data. The controller coalesces pending JavaFX updates so the view can display the latest state without scheduling one UI task for every arrival. The engine resets the event list and clock at the start of a run; model state is initialized for the new engine.

## User configuration

Change these settings in the simulator window before starting a run. They apply to that run only:

- **Simulation time** sets how long the model runs, in minutes.
- **Expected visitors** controls the mean arrival interval. Arrivals are random, so the actual count can differ.
- **Delay** controls how quickly simulation steps are shown, not simulated time. Set it to `0` to run as fast as possible.
- **Entrance, Bar, and Toilet servers** set the number of servers at each service point. Each service point has one shared queue.
- **Festival capacity** limits the number of visitors inside the festival. Set it to `0` for unlimited capacity.
- **Stage capacity** limits the audience size and must be a positive whole number.

The initial values for server counts and capacities come from the developer configuration below. Changing a value in the app does not edit the configuration file.

## Dev configuration

Developers can edit [festival.properties](config/festival.properties) to change defaults and simulation behavior that is not exposed as a user input:

- `service.*.servers` sets the initial server counts shown in the app. `service.*.mean` and `service.*.variance` set service-time distributions.
- `festival.capacity` and `stage.capacity` set the initial capacity values shown in the app. Users can override them for each run. Festival capacity `0` means unlimited; stage capacity must be positive.
- `entrance.opens`, `entrance.closes`, and `entrance.maxQueue` set gate hours and the entrance queue limit. A queue limit of `0` means unlimited. The gate rejects arrivals outside its opening hours.
- `routing.*` sets relative destination weights; weights are not percentages. `visitor.maxActivities` limits how many activities a visitor can complete.
- `stage.shows` lists named performances; each needs `stage.show.<name>.start` and `.duration` settings. Shows cannot overlap or touch. If `stage.shows` is absent, `stage.firstShowStart`, `stage.showDuration`, and `stage.breakDuration` define a repeated schedule.
- `bar.products` lists products. Each needs `bar.product.<name>.stock` and `.demandWeight` settings. Larger demand weights make a product more likely to be requested. `bar.restock.*` controls automatic restocking; set `bar.restock.amount=0` to disable it. `bar.substitution.probability` sets the chance that someone whose chosen product is out of stock accepts another available product.
- `arrival.seed` seeds the visitor-arrival generator. Routing and product selection use separate random generators and are not currently seeded from this setting, so it does not make the entire run repeatable.

## Output and tracing

The console shows detailed trace messages during a run, including event delays, visitor arrivals, and stage activity. Each visitor who leaves also produces a line with the running average visit time. The GUI sets the trace level to `INFO`; the default level in the `Trace` helper is `ERR` for callers that do not configure tracing. The engine prints a final report with service-point queue and response statistics, stage attendance and turnaways, entrance counts, and bar demand and stock information.

## Saving results and database setup

When a simulation finishes, the latest run is saved to `results/simulation_report.txt` and as CSV files in `results/run_result.csv`, `results/service_point_result.csv`, and `results/show_result.csv` (overwritten on each run). If MariaDB is configured and running, results are also saved to the database so runs can be inspected and compared over time; otherwise, the database save is skipped without affecting the simulation.

To enable MariaDB storage locally:

1. Run [schema.sql](database/schema.sql) once using a MariaDB admin/root account (this creates the `festival_simu` database and the `run_result`, `service_point_result`, and `show_result` tables):
    ```sh
    mariadb -u root -p < database/schema.sql
    ```
2. Create a database user (for example `simu_user`) with `SELECT, INSERT, UPDATE, DELETE` privileges on `festival_simu.*`.
3. Copy [db.properties.example](config/db.properties.example) to `config/db.properties` and fill in your MariaDB username and password.
    - `config/db.properties` and `results/` are gitignored so credentials and local runs are not committed.

## Tests

The project uses JUnit 5. The unit tests do not require a running MariaDB server.

- **Command line:** run `mvn test` from the project root (`Simulation_project`).
- **VS Code:** open the **Testing** view and run the suite with the Java Test Runner.

Tests cover engine event processing and reset behavior, entrance rules, stage schedules and capacity, configuration validation, and bar inventory and restocking. The test dependency is declared in [pom.xml](pom.xml).
