package com.transit.engine;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.transit.model.CityMap;
import com.transit.model.TestMaps;
import com.transit.settings.Settings;

public class CustomersWaitedTooLongAbandon {
    @Test
    void CustomersWaitedTooLongAbandon() {
        CityMap map = TestMaps.defaultCity();
        Settings d = Settings.defaults();
        Settings.Fleet fleet = new Settings.Fleet(d.fleet().busesPerLine(), 2, d.fleet().ubers());
        Settings.Customers c = d.customers();
        Settings.Customers customers = new Settings.Customers(c.perMinute(), c.spawnEveryTicks(), c.rushHourFactor(), c.terminusShare(), c.offNetworkShare(), c.transferMinutes(), 10);
        Settings settings = new Settings(d.seed(), d.city(), fleet, customers, d.fares(), d.ticksPerSecond());
        Simulation simulation = new Simulation(map, settings);

        for (int i = 0; i < 6000; i++) {
            simulation.tick();
        }

        assertTrue(simulation.metrics().gaveUp() > 0,  "aucun abandon");
    }
}
