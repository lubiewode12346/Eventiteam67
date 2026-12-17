package pl.mc.eventitems;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Zdolności eventowych przedmiotów: na trafienie, na prawy klik oraz pętla zamrożeń i klatek. */
public final class AbilityManager implements Listener {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();
    private static final double LIGHTNING_RANGE = 30.0;

    /** Zamrożenie albo klatka: punkt zakotwiczenia, koniec w ms i połowy wymiarów (0 dla zamrożenia). */
    private record Hold(Location anchor, long until, double halfWidth, double halfLength) {
    }

    private final EventItemsPlugin plugin;
    private final ItemRegistry registry;

    /** Klucz: uuid:id_przedmiotu:indeks_zdolności -> moment (ms), w którym zdolność znów działa. */
    private final Map<String, Long> readyAt = new HashMap<>();
    private final Map<UUID, Hold> frozen = new HashMap<>();
    private final Map<UUID, Hold> caged = new HashMap<>();

    public AbilityManager(EventItemsPlugin plugin, ItemRegistry registry) {
        this.plugin = plugin;
        this.registry = registry;
    }

    /** Pętla pilnująca zamrożonych i klatek. Wywołaj raz w onEnable. */
    public void startTicking() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 2L, 2L);
    }

    // ---------- Trafienie ----------

    @EventHandler(ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player attacker)) return;
        if (!(e.getEntity() instanceof LivingEntity victim)) return;

        EventItemDef def = registry.defOf(attacker.getInventory().getItemInMainHand());
        if (def == null) return;
        if (debug()) {
            plugin.getLogger().info("[debug] Trafienie przedmiotem " + def.id() + " w " + victim.getName());
        }

        for (int i = 0; i < def.abilities().size(); i++) {
            AbilityDef ab = def.abilities().get(i);
            switch (ab.type()) {
                case SLOW_ON_HIT -> {
                    if (ready(attacker, def, i, ab, false)) {
                        victim.addPotionEffect(new PotionEffect(
                                PotionEffectType.SLOWNESS, ab.durationTicks(), ab.amplifier()));
                    }
                }
                case LIFESTEAL -> {
                    if (ready(attacker, def, i, ab, false)) {
                        double max = attacker.getAttribute(Attribute.MAX_HEALTH).getValue();
                        attacker.setHealth(Math.min(max, attacker.getHealth() + e.getFinalDamage() * ab.value()));
                    }
                }
                case FREEZE_ON_HIT -> {
                    if (ready(attacker, def, i, ab, false)) freeze(victim, ab.durationMillis());
                }
                case WEB_ON_HIT -> {
                    if (ready(attacker, def, i, ab, false)) web(victim, ab);
                }
                case CAGE_ON_HIT -> {
                    if (ready(attacker, def, i, ab, false)) cage(attacker, victim, ab);
                }
                case LIGHTNING_ON_HIT -> {
                    if (ready(attacker, def, i, ab, false)) {
                        victim.getWorld().strikeLightningEffect(victim.getLocation());
                        victim.damage(ab.damage());
                    }
                }
                default -> { }
            }
        }
    }

    // ---------- Prawy klik ----------

    @EventHandler
    public void onUse(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = e.getPlayer();
        EventItemDef def = registry.defOf(player.getInventory().getItemInMainHand());
        if (def == null) return;

        for (int i = 0; i < def.abilities().size(); i++) {
            AbilityDef ab = def.abilities().get(i);
            switch (ab.type()) {
                case POTION_ON_USE -> {
                    if (ready(player, def, i, ab, true)) {
                        player.addPotionEffect(new PotionEffect(ab.effect(), ab.durationTicks(), ab.amplifier()));
                    }
                }
                case LIGHTNING_ON_USE -> lightning(player, def, i, ab);
                default -> { }
            }
        }
    }

    // ---------- Efekty ----------

    /** Piorun w celowany cel: sprawdza cel najpierw, żeby nie zużywać cooldownu w próżni. */
    private void lightning(Player player, EventItemDef def, int index, AbilityDef ab) {
        LivingEntity target = aimedAt(player);
        if (target == null) return;
        if (!ready(player, def, index, ab, true)) return;

        target.getWorld().strikeLightningEffect(target.getLocation());
        target.damage(ab.damage());
        freeze(target, ab.durationMillis());
    }

    private LivingEntity aimedAt(Player player) {
        Location eye = player.getEyeLocation();
        RayTraceResult hit = player.getWorld().rayTraceEntities(
                eye,
                eye.getDirection(),
                LIGHTNING_RANGE,
                entity -> entity instanceof LivingEntity && !entity.equals(player));
        if (hit == null) return null;
        return hit.getHitEntity() instanceof LivingEntity target ? target : null;
    }

    /** Zamraża w punkcie, w którym cel stoi w chwili pierwszego zamrożenia. */
    private void freeze(LivingEntity target, long durationMillis) {
        long until = System.currentTimeMillis() + durationMillis;
        Hold current = frozen.get(target.getUniqueId());
        Location anchor;
        if (current != null) {
            anchor = current.anchor();
            until = Math.max(until, current.until());
        } else {
            anchor = target.getLocation();
        }
        frozen.put(target.getUniqueId(), new Hold(anchor, until, 0, 0));
        // Dodatkowo spowolnienie 255, tak jak w Skripcie: cel nie może iść nawet między teleportami.
        target.addPotionEffect(new PotionEffect(
                PotionEffectType.SLOWNESS, (int) (durationMillis / 50), 255, false, false, false));
        if (debug()) {
            plugin.getLogger().info("[debug] Zamrożono " + target.getName() + " na " + durationMillis + " ms");
        }
    }

    private boolean debug() {
        return plugin.getConfig().getBoolean("debug", false);
    }

    /** Stawia pajęczyny width x length na poziomie stóp wroga, nie nadpisując istniejących bloków. */
    private void web(LivingEntity target, AbilityDef ab) {
        Location base = target.getLocation();
        World world = base.getWorld();
        int halfWidth = ab.width() / 2;
        int halfLength = ab.length() / 2;

        List<Block> placed = new ArrayList<>();
        for (int dz = -halfLength; dz <= halfLength; dz++) {
            for (int dx = -halfWidth; dx <= halfWidth; dx++) {
                Block block = world.getBlockAt(base.getBlockX() + dx, base.getBlockY(), base.getBlockZ() + dz);
                if (block.getType().isAir()) {
                    block.setType(Material.COBWEB, false);
                    placed.add(block);
                }
            }
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (Block block : placed) {
                if (block.getType() == Material.COBWEB) {
                    block.setType(Material.AIR, false);
                }
            }
        }, ab.durationMillis() / 50);
    }

    /** Zamyka atakującego i wroga w klatce width x length, wyśrodkowanej na wrogu. */
    private void cage(Player attacker, LivingEntity victim, AbilityDef ab) {
        long until = System.currentTimeMillis() + ab.durationMillis();
        Location center = victim.getLocation();
        Hold hold = new Hold(center, until, ab.width() / 2.0, ab.length() / 2.0);

        caged.put(attacker.getUniqueId(), hold);
        caged.put(victim.getUniqueId(), hold);
    }

    // ---------- Pętla ----------

    private void tick() {
        long now = System.currentTimeMillis();

        frozen.entrySet().removeIf(entry -> {
            Hold hold = entry.getValue();
            Entity entity = Bukkit.getEntity(entry.getKey());
            if (hold.until() <= now || entity == null || !entity.isValid()) return true;
            entity.teleport(hold.anchor());
            entity.setVelocity(new Vector(0, 0, 0));
            return false;
        });

        caged.entrySet().removeIf(entry -> {
            Hold hold = entry.getValue();
            Entity entity = Bukkit.getEntity(entry.getKey());
            if (hold.until() <= now || entity == null || !entity.isValid()) return true;
            Location loc = entity.getLocation();
            double dx = Math.abs(loc.getX() - hold.anchor().getX());
            double dz = Math.abs(loc.getZ() - hold.anchor().getZ());
            if (dx > hold.halfWidth() || dz > hold.halfLength()) {
                entity.teleport(hold.anchor());
            }
            return false;
        });
    }

    // ---------- Cooldowny ----------

    /** Sprawdza cooldown i go ustawia. Zwraca true, jeśli zdolność może zadziałać teraz. */
    private boolean ready(Player player, EventItemDef def, int index, AbilityDef ab, boolean notify) {
        if (ab.cooldownMillis() <= 0) return true;

        String key = player.getUniqueId() + ":" + def.id() + ":" + index;
        long now = System.currentTimeMillis();
        long until = readyAt.getOrDefault(key, 0L);

        if (now < until) {
            if (notify) {
                long secondsLeft = (until - now + 999) / 1000;
                String msg = registry.cooldownMessage().replace("{time}", String.valueOf(secondsLeft));
                player.sendMessage(LEGACY.deserialize(msg));
            }
            return false;
        }

        readyAt.put(key, now + ab.cooldownMillis());
        return true;
    }

    /** Czyści wygasłe cooldowny, żeby mapa nie rosła w nieskończoność. */
    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        long now = System.currentTimeMillis();
        readyAt.values().removeIf(until -> until < now);
    }
}
