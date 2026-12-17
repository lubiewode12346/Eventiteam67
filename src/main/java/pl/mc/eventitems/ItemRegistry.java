package pl.mc.eventitems;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Trzyma definicje przedmiotów z config.yml i tworzy z nich ItemStacki. */
public final class ItemRegistry {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private final EventItemsPlugin plugin;
    private final NamespacedKey idKey;
    private final Map<String, EventItemDef> items = new LinkedHashMap<>();
    private String cooldownMessage = "&cPoczekaj jeszcze &e{time}s&c!";

    public ItemRegistry(EventItemsPlugin plugin) {
        this.plugin = plugin;
        this.idKey = new NamespacedKey(plugin, "item_id");
    }

    /** Wczytuje (albo przeładowuje) przedmioty z config.yml. */
    public void load() {
        plugin.reloadConfig();
        items.clear();
        cooldownMessage = plugin.getConfig().getString("cooldown-message", cooldownMessage);

        ConfigurationSection root = plugin.getConfig().getConfigurationSection("items");
        if (root == null) return;

        for (String id : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(id);
            if (section == null) continue;
            try {
                items.put(id, parse(id, section));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Pomijam przedmiot '" + id + "': " + e.getMessage());
            }
        }
    }

    private EventItemDef parse(String id, ConfigurationSection s) {
        Material material = Material.matchMaterial(s.getString("material", ""));
        if (material == null) {
            throw new IllegalArgumentException("nieznany materiał: " + s.getString("material"));
        }

        Map<Enchantment, Integer> enchants = new LinkedHashMap<>();
        ConfigurationSection ench = s.getConfigurationSection("enchants");
        if (ench != null) {
            for (String key : ench.getKeys(false)) {
                Enchantment en = Enchantment.getByKey(NamespacedKey.minecraft(key.toLowerCase(Locale.ROOT)));
                if (en == null) {
                    throw new IllegalArgumentException("nieznany enchant: " + key);
                }
                enchants.put(en, ench.getInt(key));
            }
        }

        List<AbilityDef> abilities = new ArrayList<>();
        for (Map<?, ?> raw : s.getMapList("abilities")) {
            abilities.add(AbilityDef.fromMap(raw));
        }

        return new EventItemDef(
                id,
                s.getString("name", id),
                material,
                s.getInt("custom-model-data", 0),
                s.getStringList("lore"),
                Collections.unmodifiableMap(enchants),
                List.copyOf(abilities)
        );
    }

    /** Tworzy przedmiot o danym ID albo zwraca null, jeśli takiego nie ma. */
    public ItemStack create(String id, int amount) {
        EventItemDef def = items.get(id);
        if (def == null) return null;

        int count = Math.max(1, Math.min(amount, def.material().getMaxStackSize()));
        ItemStack stack = new ItemStack(def.material(), count);

        ItemMeta meta = stack.getItemMeta();
        meta.displayName(text(def.name()));
        meta.lore(def.lore().stream().map(this::text).toList());
        if (def.customModelData() > 0) {
            meta.setCustomModelData(def.customModelData());
        }
        def.enchants().forEach((en, level) -> meta.addEnchant(en, level, true));
        meta.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, id);

        stack.setItemMeta(meta);
        return stack;
    }

    /** Zwraca definicję przedmiotu, jeśli ItemStack jest eventowym przedmiotem. */
    public EventItemDef defOf(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return null;
        String id = stack.getItemMeta().getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
        return id == null ? null : items.get(id);
    }

    public EventItemDef def(String id) {
        return items.get(id);
    }

    public Set<String> ids() {
        return items.keySet();
    }

    public int size() {
        return items.size();
    }

    public String cooldownMessage() {
        return cooldownMessage;
    }

    /** Kolor z & i bez kursywy, którą Minecraft dokleja do nazw i lore. */
    private Component text(String legacy) {
        return LEGACY.deserialize(legacy).decoration(TextDecoration.ITALIC, false);
    }
}
