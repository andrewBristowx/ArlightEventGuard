package com.arlight.eventguard.command;

import com.arlight.eventguard.EventGuardPlugin;
import com.arlight.eventguard.policy.GuardAction;
import com.arlight.eventguard.policy.PolicyManager;
import com.arlight.eventguard.policy.WorldPolicy;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class EventGuardCommand implements CommandExecutor, TabCompleter {
    private final EventGuardPlugin plugin;
    private final PolicyManager policies;

    public EventGuardCommand(EventGuardPlugin plugin, PolicyManager policies) {
        this.plugin = plugin;
        this.policies = policies;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("arlighteventguard.admin")) {
            sender.sendMessage(ChatColor.RED + "No tienes permiso.");
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            sender.sendMessage(ChatColor.GOLD + "ArlightEventGuard " + ChatColor.WHITE
                    + plugin.getDescription().getVersion());
            sender.sendMessage(ChatColor.YELLOW + "Políticas: " + ChatColor.WHITE + policies.policies().size());
            sender.sendMessage(ChatColor.YELLOW + "Bloqueos desde el arranque: " + ChatColor.WHITE
                    + plugin.blockedCount());
            for (WorldPolicy policy : policies.policies()) {
                sender.sendMessage(ChatColor.GRAY + "- " + policy.worldPattern() + ": "
                        + (policy.enabled() ? ChatColor.GREEN + "ACTIVA" : ChatColor.RED + "INACTIVA")
                        + ChatColor.GRAY + " default=" + (policy.defaultAllow() ? "ALLOW" : "DENY"));
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            plugin.reloadGuard();
            sender.sendMessage(ChatColor.GREEN + "Políticas recargadas.");
            return true;
        }
        if (args[0].equalsIgnoreCase("allowhand")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ChatColor.RED + "Debes usarlo dentro del juego.");
                return true;
            }
            ItemStack held = player.getInventory().getItemInMainHand();
            if (held.getType() == Material.AIR) {
                sender.sendMessage(ChatColor.RED + "Sostén el objeto del mod que quieres permitir.");
                return true;
            }
            String world = args.length >= 2 ? args[1] : player.getWorld().getName();
            GuardAction action = args.length >= 3 ? GuardAction.parse(args[2]) : GuardAction.ITEMS;
            if (action == null) {
                sender.sendMessage(ChatColor.RED + "Categoría inválida.");
                return true;
            }
            String namespace = held.getType().getKey().getNamespace();
            updateRule(world, "allow", namespace, action, true);
            sender.sendMessage(ChatColor.GREEN + "Permitido " + namespace + " / " + action
                    + " en " + world + ".");
            return true;
        }
        if ((args[0].equalsIgnoreCase("allow") || args[0].equalsIgnoreCase("deny")) && args.length >= 4) {
            GuardAction action = GuardAction.parse(args[3]);
            if (action == null) {
                sender.sendMessage(ChatColor.RED + "Categoría inválida.");
                return true;
            }
            updateRule(args[1], args[0].toLowerCase(Locale.ROOT), args[2], action, true);
            sender.sendMessage(ChatColor.GREEN + "Regla guardada para " + args[1] + ": "
                    + args[0].toUpperCase(Locale.ROOT) + " " + args[2] + " / " + action + ".");
            return true;
        }
        if (args[0].equalsIgnoreCase("world") && args.length >= 3) {
            boolean enabled = args[2].equalsIgnoreCase("enable") || args[2].equalsIgnoreCase("on");
            plugin.getConfig().set("worlds." + args[1] + ".enabled", enabled);
            if (!plugin.getConfig().isSet("worlds." + args[1] + ".default")) {
                plugin.getConfig().set("worlds." + args[1] + ".default", "DENY");
                plugin.getConfig().set("worlds." + args[1] + ".allow-vanilla", true);
                plugin.getConfig().set("worlds." + args[1] + ".ignored-mods",
                        List.of("minecraft", "neoforge", "forge", "curios", "geckolib"));
            }
            plugin.saveConfig();
            plugin.reloadGuard();
            sender.sendMessage(ChatColor.GREEN + "Protección de " + args[1] + " = " + enabled);
            return true;
        }
        sender.sendMessage(ChatColor.YELLOW + "Uso: /eventguard <status|reload|world <mundo> <enable|disable>"
                + "|allow <mundo> <modid> <categoría>|deny ...|allowhand [mundo] [categoría]>");
        return true;
    }

    private void updateRule(String world, String mode, String namespace,
                            GuardAction action, boolean add) {
        String path = "worlds." + world + "." + mode + "." + namespace.toLowerCase(Locale.ROOT);
        List<String> values = new ArrayList<>(plugin.getConfig().getStringList(path));
        if (add && values.stream().noneMatch(value -> value.equalsIgnoreCase(action.name()))) {
            values.add(action.name());
        }
        plugin.getConfig().set(path, values);
        plugin.saveConfig();
        plugin.reloadGuard();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return match(args[0], List.of("status", "reload", "world", "allow", "deny", "allowhand"));
        if (args.length == 3 && args[0].equalsIgnoreCase("world")) return match(args[2], List.of("enable", "disable"));
        if ((args.length == 4 && (args[0].equalsIgnoreCase("allow") || args[0].equalsIgnoreCase("deny")))
                || (args.length == 3 && args[0].equalsIgnoreCase("allowhand"))) {
            return match(args[args.length - 1], Arrays.stream(GuardAction.values()).map(Enum::name).toList());
        }
        return List.of();
    }

    private static List<String> match(String prefix, List<String> values) {
        String normalized = prefix.toLowerCase(Locale.ROOT);
        return values.stream().filter(value -> value.toLowerCase(Locale.ROOT).startsWith(normalized)).toList();
    }
}
