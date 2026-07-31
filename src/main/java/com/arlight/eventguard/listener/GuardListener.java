package com.arlight.eventguard.listener;

import com.arlight.eventguard.EventGuardPlugin;
import com.arlight.eventguard.policy.GuardAction;
import com.arlight.eventguard.policy.PolicyManager;
import com.arlight.eventguard.policy.WorldPolicy;
import org.bukkit.ChatColor;
import org.bukkit.Keyed;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

public final class GuardListener implements Listener {
    private final EventGuardPlugin plugin;
    private final PolicyManager policies;
    private final Map<String, Long> notices = new HashMap<>();

    public GuardListener(EventGuardPlugin plugin, PolicyManager policies) {
        this.plugin = plugin;
        this.policies = policies;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!allowed(event.getPlayer(), event.getBlock().getWorld(), event.getBlock().getType(), GuardAction.BLOCKS)) {
            event.setCancelled(true);
            notifyBlocked(event.getPlayer(), ContentKeys.full(event.getBlock().getType()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBucket(PlayerBucketEmptyEvent event) {
        if (!allowed(event.getPlayer(), event.getBlock().getWorld(), event.getBucket(), GuardAction.ITEMS)) {
            event.setCancelled(true);
            notifyBlocked(event.getPlayer(), ContentKeys.full(event.getBucket()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item != null && !allowed(event.getPlayer(), event.getPlayer().getWorld(),
                item.getType(), GuardAction.ITEMS)) {
            event.setCancelled(true);
            notifyBlocked(event.getPlayer(), ContentKeys.full(item.getType()));
            return;
        }
        if (event.getClickedBlock() != null && !allowed(event.getPlayer(), event.getClickedBlock().getWorld(),
                event.getClickedBlock().getType(), GuardAction.INTERACTIONS)) {
            event.setCancelled(true);
            notifyBlocked(event.getPlayer(), ContentKeys.full(event.getClickedBlock().getType()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityInteract(PlayerInteractEntityEvent event) {
        if (!allowed(event.getPlayer(), event.getRightClicked().getWorld(),
                event.getRightClicked().getType(), GuardAction.INTERACTIONS)) {
            event.setCancelled(true);
            notifyBlocked(event.getPlayer(), ContentKeys.full(event.getRightClicked().getType()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntitySpawn(EntitySpawnEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Player) return;
        if (!policies.permits(entity.getWorld().getName(), ContentKeys.namespace(entity.getType()),
                GuardAction.ENTITIES)) {
            event.setCancelled(true);
            plugin.recordBlocked(entity.getWorld().getName(), ContentKeys.full(entity.getType()), GuardAction.ENTITIES);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onProjectile(ProjectileLaunchEvent event) {
        Entity entity = event.getEntity();
        if (!policies.permits(entity.getWorld().getName(), ContentKeys.namespace(entity.getType()),
                GuardAction.PROJECTILES)) {
            event.setCancelled(true);
            plugin.recordBlocked(entity.getWorld().getName(), ContentKeys.full(entity.getType()), GuardAction.PROJECTILES);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        if (!policies.permits(event.getBlock().getWorld().getName(),
                ContentKeys.namespace(event.getItem().getType()), GuardAction.ITEMS)) {
            event.setCancelled(true);
            plugin.recordBlocked(event.getBlock().getWorld().getName(),
                    ContentKeys.full(event.getItem().getType()), GuardAction.ITEMS);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        ItemStack item = event.getItemDrop().getItemStack();
        if (!allowed(event.getPlayer(), event.getPlayer().getWorld(), item.getType(), GuardAction.ITEMS)) {
            event.setCancelled(true);
            notifyBlocked(event.getPlayer(), ContentKeys.full(item.getType()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        ItemStack item = event.getItem().getItemStack();
        if (!allowed(player, player.getWorld(), item.getType(), GuardAction.ITEMS)) {
            event.setCancelled(true);
            notifyBlocked(player, ContentKeys.full(item.getType()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        String namespace = ContentKeys.commandNamespace(event.getMessage());
        if (!allowed(event.getPlayer(), event.getPlayer().getWorld(), null, namespace, GuardAction.COMMANDS)) {
            event.setCancelled(true);
            notifyBlocked(event.getPlayer(), namespace + ":command");
        }
    }

    private boolean allowed(Player player, World world, Keyed keyed, GuardAction action) {
        return allowed(player, world, keyed, ContentKeys.namespace(keyed), action);
    }

    private boolean allowed(Player player, World world, Keyed keyed, String namespace, GuardAction action) {
        if (world == null) return true;
        WorldPolicy policy = policies.policyFor(world.getName()).orElse(null);
        if (policy == null || (player != null && player.hasPermission(policy.bypassPermission()))) return true;
        return policy.permits(namespace, action);
    }

    private void notifyBlocked(Player player, String content) {
        if (player == null) return;
        long now = System.currentTimeMillis();
        long window = Math.max(1, plugin.getConfig().getLong("logging.repeat-window-seconds", 5)) * 1000L;
        String key = player.getUniqueId() + "|" + content;
        Long last = notices.put(key, now);
        if (last == null || now - last >= window) {
            String message = plugin.getConfig().getString("messages.blocked",
                    "&cEse contenido (&e%content%&c) no está permitido en este mundo.");
            player.sendMessage(ChatColor.translateAlternateColorCodes('&',
                    message.replace("%content%", content)));
        }
        plugin.recordBlocked(player.getWorld().getName(), content, GuardAction.ITEMS);
    }
}
