package dev.spacepunk.prison.workshop;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class WorkshopLoadTest {
    @Test void simultaneousLogins() throws Exception {
        var yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/workshop.yml"));
        yaml.set("decor", null); // needs a live item registry
        var config = WorkshopConfig.load(yaml, key -> 10L, Logger.getAnonymousLogger());
        var sim = new Simulator(() -> config, new Simulator.Hooks() {
            public long lockerCapacity(Bay bay) { return 1_000_000; }
            public Map<String, Long> cargo(UUID owner) { return Map.of(); }
            public long cargoWithdraw(UUID owner, String id, long amount) { return 0; }
            public void chuteSale(Bay bay, String key, long n) { fail(); }
            public void crafted(Bay bay, String key, long n) {}
        }, null);
        var queue = new CatchUpQueue();
        int[] complete = {0};
        int players = 50;
        for (int i = 0; i < players; i++) {
            var data = new BayData();
            for (String type : new String[]{"generator", "crusher", "depot"}) {
                var machine = new BayData.MachineData();
                machine.type = type;
                machine.id = data.machines.size() + 1;
                machine.z = -machine.id;
                if (type.equals("crusher")) machine.input.put("minecraft:coal_ore", 100000L);
                data.machines.add(machine);
            }
            data.locker.put("minecraft:coal_ore", 10000L);
            var bay = new Bay(UUID.randomUUID(), new PlotRegistry.Plot(), data);
            double seconds = CatchUpQueue.duration(28800, config.offlineHours, config.offlineEfficiency, 1);
            queue.add(bay.owner, seconds, (dt, progress) -> {
                sim.tick(bay, dt);
                if (progress == 1) {
                    assertTrue(data.lifetimeCrafted > 0);
                    complete[0]++;
                }
                return true;
            });
        }
        long start = System.nanoTime();
        int slices = 0;
        while (complete[0] < players && slices++ < 10000)
            queue.run(System.nanoTime() + config.catchUpBudgetNanos);
        System.out.printf("%d bays in %d slices, %.1f ms total%n", complete[0], slices, (System.nanoTime() - start) / 1e6);
        assertEquals(players, complete[0]);
    }
}
