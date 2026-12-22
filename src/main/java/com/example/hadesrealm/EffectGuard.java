package com.example.hadesrealm;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * HadesMedallion refreshes short (15 tick) Speed / Strength / Invisibility / Resistance effects on whoever holds it and
 * removes them again when vanish mode drops (e.g. when you hit someone). If you already had a weaker effect of the same
 * type from a potion, a golden apple, a beacon... Minecraft keeps it "underneath" the medallion's effect, and removing the
 * medallion's effect deletes both. This remembers the effect that was underneath and gives it back, with the time that
 * is left, right after the medallion removes its own.
 */
public final class EffectGuard implements Listener {
    private static final int HADES_MAX_TICKS = 15;
    private static final Set<PotionEffectType> WATCH = new HashSet<PotionEffectType>();
    private final JavaPlugin plugin;
    private final Map<UUID, Map<PotionEffectType, Saved>> saved = new HashMap<UUID, Map<PotionEffectType, Saved>>();

    static {
        WATCH.add(PotionEffectType.SPEED);
        WATCH.add(PotionEffectType.STRENGTH);
        WATCH.add(PotionEffectType.INVISIBILITY);
        WATCH.add(PotionEffectType.RESISTANCE);
    }

    public EffectGuard(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEffect(EntityPotionEffectEvent e) {
        if (!(e.getEntity() instanceof Player)) {
            return;
        }
        Player p = (Player) e.getEntity();
        UUID id = p.getUniqueId();
        EntityPotionEffectEvent.Action act = e.getAction();
        if (act == EntityPotionEffectEvent.Action.CLEARED) {
            this.saved.remove(id);
            return;
        }
        PotionEffectType type = e.getModifiedType();
        if (type == null || !WATCH.contains(type)) {
            return;
        }
        PotionEffect old = e.getOldEffect();
        PotionEffect now = e.getNewEffect();
        if (act == EntityPotionEffectEvent.Action.ADDED || act == EntityPotionEffectEvent.Action.CHANGED) {
            // the medallion's short effect lands on top of a real, longer, weaker one: remember the real one
            if (e.getCause() == EntityPotionEffectEvent.Cause.PLUGIN && now != null && now.getDuration() <= HADES_MAX_TICKS
                    && old != null && old.getDuration() > HADES_MAX_TICKS && now.getAmplifier() > old.getAmplifier()) {
                this.saved.computeIfAbsent(id, k -> new HashMap<PotionEffectType, Saved>()).put(type, new Saved(old, Bukkit.getCurrentTick() + old.getDuration()));
            }
            return;
        }
        Map<PotionEffectType, Saved> mine = this.saved.get(id);
        if (mine == null) {
            return;
        }
        Saved s = mine.remove(type);
        if (s == null) {
            return;
        }
        // the medallion itself removed its effect (vanish mode dropped): give the real effect back
        if (act == EntityPotionEffectEvent.Action.REMOVED && e.getCause() == EntityPotionEffectEvent.Cause.PLUGIN
                && old != null && old.getDuration() <= HADES_MAX_TICKS) {
            int left = s.endTick - Bukkit.getCurrentTick();
            if (left > 20) {
                Bukkit.getScheduler().runTask(this.plugin, () -> {
                    if (p.isOnline() && !p.isDead()) {
                        p.addPotionEffect(new PotionEffect(type, left, s.amplifier, s.ambient, s.particles, s.icon));
                    }
                });
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        this.saved.remove(e.getPlayer().getUniqueId());
    }

    private static final class Saved {
        final int amplifier;
        final boolean ambient;
        final boolean particles;
        final boolean icon;
        final int endTick;

        Saved(PotionEffect effect, int endTick) {
            this.amplifier = effect.getAmplifier();
            this.ambient = effect.isAmbient();
            this.particles = effect.hasParticles();
            this.icon = effect.hasIcon();
            this.endTick = endTick;
        }
    }
}
