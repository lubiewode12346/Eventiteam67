package pl.mc.eventitems;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Locale;

/** /eventitem give <gracz> <id> [ilość] | list | reload */
public final class EventItemCommand implements CommandExecutor, TabCompleter {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private final ItemRegistry registry;

    public EventItemCommand(ItemRegistry registry) {
        this.registry = registry;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            usage(sender);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "give" -> give(sender, args);
            case "list" -> list(sender);
            case "reload" -> {
                registry.load();
                msg(sender, "&aPrzeładowano config. Przedmiotów: &e" + registry.size());
            }
            default -> usage(sender);
        }
        return true;
    }

    private void give(CommandSender sender, String[] args) {
        if (args.length < 3) {
            usage(sender);
            return;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            msg(sender, "&cGracz nie jest online.");
            return;
        }

        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Math.max(1, Integer.parseInt(args[3]));
            } catch (NumberFormatException ex) {
                msg(sender, "&cIlość musi być liczbą.");
                return;
            }
        }

        ItemStack stack = registry.create(args[2], amount);
        if (stack == null) {
            msg(sender, "&cNie ma przedmiotu o ID: &e" + args[2]);
            return;
        }

        target.getInventory().addItem(stack)
                .values()
                .forEach(left -> target.getWorld().dropItemNaturally(target.getLocation(), left));

        msg(sender, "&aDano &e" + stack.getAmount() + "x " + args[2] + " &agraczowi &e" + target.getName());
    }

    private void list(CommandSender sender) {
        if (registry.size() == 0) {
            msg(sender, "&7Brak przedmiotów w configu.");
            return;
        }
        for (String id : registry.ids()) {
            EventItemDef def = registry.def(id);
            msg(sender, "&e" + id + " &7- " + def.name());
        }
    }

    private void usage(CommandSender sender) {
        msg(sender, "&e/eventitem give <gracz> <id> [ilość] &7- daj przedmiot");
        msg(sender, "&e/eventitem list &7- lista ID");
        msg(sender, "&e/eventitem reload &7- przeładuj config.yml");
    }

    private static void msg(CommandSender sender, String text) {
        sender.sendMessage(LEGACY.deserialize(text));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 1) {
            return filter(List.of("give", "list", "reload"), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            return filter(List.copyOf(registry.ids()), args[2]);
        }
        return List.of();
    }

    private static List<String> filter(List<String> options, String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(p)).toList();
    }
}
