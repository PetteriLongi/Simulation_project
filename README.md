# Festival Simulator

This project starts from the course simulation framework. I have adapted it
into a foundation for our festival simulator, adding support for service points
(entrance, bar, toilet, and stage), visitor routing, scheduled stage attendance,
bar inventory, and a live simulation view. It is a framework for the team to
build on, not a finished simulator.

## How a run works

1. In the JavaFX screen, enter the run duration in minutes and the expected
   number of visitors. The default duration is 1,440 minutes (one day). Enter
   a delay in milliseconds to control animation speed; the speed buttons adjust
   it while the run is active.
   See
   [SimulatorGUI](src/main/java/view/SimulatorGUI.java),
   [ISimulatorUI](src/main/java/view/ISimulatorUI.java), and
   [Controller](src/main/java/controller/Controller.java).

2. The [Controller](src/main/java/controller/Controller.java) validates the
   inputs and creates the model. The expected count and duration determine the
   mean arrival interval: `duration / expected visitors`. Arrivals are
   generated randomly over the run, so the actual count can differ. A count of
   zero means no visitors arrive.
   See
   [MyEngine](src/main/java/simu/model/MyEngine.java) and
   [ArrivalProcess](src/main/java/simu/framework/ArrivalProcess.java).

3. Each arriving visitor joins the entrance queue. After the entrance, visitors
   choose the bar, toilet, stage, or exit using configurable routing weights.
   They can repeat activities up to the configured limit.
   See
   [Customer](src/main/java/simu/model/Customer.java),
   [VisitorState](src/main/java/simu/model/VisitorState.java), and
   [RouteOrigin](src/main/java/simu/model/RouteOrigin.java).

4. Performances start and end on a repeating schedule. Visitors can attend only
   during a performance and only while capacity is available. At show end,
   attendees leave and choose their next destination. If the stage is inactive
   or full, selected visitors are rerouted.
   See
   [Stage](src/main/java/simu/model/Stage.java) and
   [EventType](src/main/java/simu/model/EventType.java).

## Simulation engine

The engine follows the course's three phases:

- **A:** advance the simulation clock to the next event.
- **B:** process scheduled events, such as arrivals and service completions.
- **C:** start services or admit stage visitors when their conditions are met;
  start services while a station has both a waiting visitor and an available
  server, and repeat C while an eligible action occurs.

The engine resets the event list and clock for each run. The festival model also
resets stage attendance, pending admissions, visitor IDs, and visitor averages.
See
[Engine](src/main/java/simu/framework/Engine.java),
[EventList](src/main/java/simu/framework/EventList.java), and
[Clock](src/main/java/simu/framework/Clock.java),
[MyEngine](src/main/java/simu/model/MyEngine.java), and
[Customer](src/main/java/simu/model/Customer.java).

## Bar inventory and product demand

The bar sells the products listed in `config/festival.properties`. Each product
has starting stock and a `demandWeight`; products with larger weights are
selected more often when a visitor joins the bar queue.

- A sale reduces the requested product's stock. If it is out of stock, the
  visitor may take another available product according to
  `bar.substitution.probability`; otherwise the sale is lost.
- When stock is at or below `bar.restock.threshold`, the bar orders
  `bar.restock.amount` units. The delivery is scheduled after
  `bar.restock.delay` simulated minutes. Set the amount to 0 to disable
  restocking.
- The model tracks demand, sales, unmet requests, lost sales, substitutions,
  deliveries, and time out of stock.

The implementation is in [BarInventory](src/main/java/simu/model/BarInventory.java)
and [BarProduct](src/main/java/simu/model/BarProduct.java). The final inventory
and demand report is printed to the console after each run.

## Live view

The JavaFX window visualizes visitors moving through the entrance, bar, toilet,
and stage. Queued visitors are orange, visitors being served are green, and
stage attendees are blue. A second panel shows bar stock, demand, sales, and
stockout information. The stage box shows the active show and time until it
ends, or the next show and time until it starts.

The engine publishes a `SimulationSnapshot` after each simulation step. The
controller coalesces pending JavaFX updates so rendering does not queue every
engine update separately. See [SimulationSnapshot](src/main/java/simu/model/SimulationSnapshot.java),
[FestivalVisualisation](src/main/java/view/FestivalVisualisation.java), and
[BarPanel](src/main/java/view/BarPanel.java).

## Settings and tests

Edit [festival.properties](config/festival.properties) to change service-time
distributions, routing weights, visitor activity limit, and stage capacity and
show schedule. The default stage capacity is 100. Shows have configured names,
start times, and durations. Set
`service.entrance.servers`, `service.bar.servers`, and
`service.toilet.servers` for the default number of parallel servers at each
station. These defaults appear in the JavaFX inputs and can be changed before
starting a run; each station has one shared waiting queue. Server counts must
be positive integers. Routing weights are relative values, not percentages.
Bar products, starting stock, demand weights, restocking, and substitution
settings are configured with the `bar.*` properties. The stage is a separate
capacity-limited model
([ServicePoint](src/main/java/simu/model/ServicePoint.java)).

[EngineTest](src/test/java/simu/framework/EngineTest.java) checks a deterministic
arrival-to-exit scenario twice, checks reset behavior and that an arrival after
closing is ignored, checks that an empty event list ends cleanly, and verifies
that two servers can serve visitors in parallel. Service-completion events
carry the visitor whose service finished. Run the tests from VS Code's Testing
view using the Java Test Runner (JUnit 5). The JUnit dependency is declared in
[pom.xml](pom.xml). [BarInventoryTest](src/test/java/simu/model/BarInventoryTest.java)
tests product selection, sales, substitutions, and restocking;
[MyEngineBarInventoryTest](src/test/java/simu/model/MyEngineBarInventoryTest.java)
checks inventory accounting and live visitor snapshots.

The console logs arrivals, stage entry/exit, and completed
visitor times and average stay ([Customer](src/main/java/simu/model/Customer.java),
[MyEngine](src/main/java/simu/model/MyEngine.java)). At the end of a run it also
prints service-point response and queue statistics, stage attendance statistics,
and the bar inventory report.

## Stage schedule

The `stage.shows` property lists the configured shows. Each name needs a
`stage.show.<name>.start` and `stage.show.<name>.duration` setting. Shows cannot
overlap or touch; each show must start after the previous one ends. If
`stage.shows` is absent, `stage.firstShowStart`, `stage.showDuration`, and
`stage.breakDuration` define a repeated schedule. The engine schedules a start
and end event for each show and prints per-show entry, capacity, and turnaway
details after the run.
