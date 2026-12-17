package pl.mc.eventitems;

import org.bukkit.plugin.java.JavaPlugin;

public final class EventItemsPlugin extends JavaPlugin {

    private ItemRegistry registry;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        registry = new ItemRegistry(this);
        registry.load();

        AbilityManager abilities = new AbilityManager(this, registry);
        getServer().getPluginManager().registerEvents(abilities, this);
        abilities.startTicking();

        EventItemCommand command = new EventItemCommand(registry);
        getCommand("eventitem").setExecutor(command);
        getCommand("eventitem").setTabCompleter(command);

        getLogger().info("Załadowano eventowe przedmioty: " + registry.size());
    }

    /** Dostęp dla innych klas (np. GUI eventów), żeby mogły tworzyć przedmioty po ID. */
    public ItemRegistry registry() {
        return registry;
    }
}
