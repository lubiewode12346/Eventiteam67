package pl.mc.eventitems;

import org.bukkit.NamespacedKey;
import org.bukkit.potion.PotionEffectType;

import java.util.Locale;
import java.util.Map;

/** Jedna zdolność przedmiotu, już sparsowana z config.yml. */
public record AbilityDef(
        AbilityType type,
        long cooldownMillis,
        long durationMillis,
        double value,
        int amplifier,
        double damage,
        int width,
        int length,
        PotionEffectType effect
) {

    public int durationTicks() {
        return (int) (durationMillis / 50);
    }

    public static AbilityDef fromMap(Map<?, ?> m) {
        AbilityType type;
        try {
            type = AbilityType.valueOf(String.valueOf(m.get("type")).toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("nieznany typ zdolności: " + m.get("type"));
        }

        PotionEffectType effect = null;
        if (m.get("effect") != null) {
            String name = String.valueOf(m.get("effect")).toLowerCase(Locale.ROOT);
            effect = PotionEffectType.getByKey(NamespacedKey.minecraft(name));
            if (effect == null) {
                throw new IllegalArgumentException("nieznany efekt: " + name);
            }
        }

        if (type == AbilityType.POTION_ON_USE && effect == null) {
            throw new IllegalArgumentException("POTION_ON_USE wymaga pola 'effect'");
        }

        return new AbilityDef(
                type,
                Math.round(number(m, "cooldown-seconds", 0) * 1000),
                Math.round(number(m, "duration-seconds", 0) * 1000),
                number(m, "value", 0),
                (int) number(m, "amplifier", 0),
                number(m, "damage", 0),
                (int) number(m, "width", 0),
                (int) number(m, "length", 0),
                effect
        );
    }

    private static double number(Map<?, ?> m, String key, double fallback) {
        Object v = m.get(key);
        return v instanceof Number n ? n.doubleValue() : fallback;
    }
}
