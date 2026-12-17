package pl.mc.eventitems;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;

import java.util.List;
import java.util.Map;

/** Jeden przedmiot eventowy wczytany z config.yml. */
public record EventItemDef(
        String id,
        String name,
        Material material,
        int customModelData,
        List<String> lore,
        Map<Enchantment, Integer> enchants,
        List<AbilityDef> abilities
) {
}
