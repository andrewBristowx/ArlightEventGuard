package com.arlight.eventguard;

import com.arlight.eventguard.api.EventGuardAPI;
import com.arlight.eventguard.command.EventGuardCommand;
import com.arlight.eventguard.listener.GuardListener;
import com.arlight.eventguard.policy.GuardAction;
import com.arlight.eventguard.policy.PolicyManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.atomic.AtomicLong;

public final class EventGuardPlugin extends JavaPlugin {
    private final PolicyManager policies = new PolicyManager();
    private final AtomicLong blocked = new AtomicLong();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadGuard();
        EventGuardAPI.initialize(policies);
        getServer().getPluginManager().registerEvents(new GuardListener(this, policies), this);
        EventGuardCommand command = new EventGuardCommand(this, policies);
        if (getCommand("eventguard") != null) {
            getCommand("eventguard").setExecutor(command);
            getCommand("eventguard").setTabCompleter(command);
        }
        getLogger().info("ArlightEventGuard 1.0.0 activo con " + policies.policies().size() + " políticas.");
    }

    @Override
    public void onDisable() {
        EventGuardAPI.shutdown();
    }

    public void reloadGuard() {
        reloadConfig();
        getConfig().options().copyDefaults(true);
        saveConfig();
        policies.load(getConfig());
    }

    public void recordBlocked(String world, String content, GuardAction action) {
        blocked.incrementAndGet();
        if (getConfig().getBoolean("logging.blocked-actions", true)) {
            getLogger().fine("Bloqueado " + action + " " + content + " en " + world);
        }
    }

    public long blockedCount() {
        return blocked.get();
    }
}
