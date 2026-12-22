package com.example.hadesrealm;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Death gives sanity, killing a player costs sanity. Uses HadesMedallion's own sanity (HadesSanity.adminSet), so its
 * clamping, "mind slipping / recovered" messages and medallion lock all still apply.
 */
public final class SanityRules implements Listener {
    private final JavaPlugin plugin;
    private Method adminSet;
    private Field instanceField;
    private Field statesField;
    private Field sanityField;
    private boolean failed;

    public SanityRules(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent e) {
        Player dead = e.getEntity();
        this.add(dead, this.plugin.getConfig().getInt("sanity.death-gain", 5));
        Player killer = dead.getKiller();
        if (killer != null && !killer.equals(dead)) {
            this.add(killer, -this.plugin.getConfig().getInt("sanity.kill-loss", 5));
        }
    }

    private boolean link() {
        if (this.adminSet != null) {
            return true;
        }
        if (this.failed) {
            return false;
        }
        Plugin hades = Bukkit.getPluginManager().getPlugin("HadesMedallion");
        if (hades == null) {
            return false;
        }
        try {
            Class<?> cls = hades.getClass().getClassLoader().loadClass("com.example.hades.HadesSanity");
            this.adminSet = cls.getMethod("adminSet", Player.class, Integer.TYPE);
            this.instanceField = cls.getDeclaredField("instance");
            this.instanceField.setAccessible(true);
            this.statesField = cls.getDeclaredField("states");
            this.statesField.setAccessible(true);
            return true;
        } catch (Exception ex) {
            this.failed = true;
            this.plugin.getLogger().warning("Could not link HadesMedallion's sanity (" + ex + "); death/kill sanity changes are off.");
            return false;
        }
    }

    private int current(Player p) throws Exception {
        Object inst = this.instanceField.get(null);
        if (inst == null) {
            return 30;
        }
        Object st = ((Map<?, ?>) this.statesField.get(inst)).get(p.getUniqueId());
        if (st == null) {
            return 30;
        }
        if (this.sanityField == null) {
            this.sanityField = st.getClass().getDeclaredField("sanity");
            this.sanityField.setAccessible(true);
        }
        return this.sanityField.getInt(st);
    }

    private void add(Player p, int delta) {
        if (delta == 0 || !this.link()) {
            return;
        }
        try {
            this.adminSet.invoke(null, p, this.current(p) + delta);
        } catch (Exception ex) {
            this.plugin.getLogger().warning("Sanity change failed: " + ex);
        }
    }
}
