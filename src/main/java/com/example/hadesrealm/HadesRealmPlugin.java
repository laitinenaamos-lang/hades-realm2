package com.example.hadesrealm;

import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.PacketListener;
import com.example.hadesrealm.Lurkers;
import com.example.hadesrealm.RealmEffects;
import com.example.hadesrealm.RealmPackets;
import com.example.hadesrealm.RealmState;
import com.example.hadesrealm.ShadowSkin;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class HadesRealmPlugin
extends JavaPlugin {
    private RealmEffects effects;
    private NameTags nameTags;
    private Lurkers lurkers;
    private RealmCompass compass;

    public void onEnable() {
        this.saveDefaultConfig();
        Plugin hades = this.getServer().getPluginManager().getPlugin("HadesMedallion");
        ProtocolManager pm = ProtocolLibrary.getProtocolManager();
        RealmState state = new RealmState(this, hades);
        ShadowSkin.configure(this.getConfig().getString("name-prefix", "&4"));
        ShadowSkin.load(this, this.getConfig().getString("skin-owner", "drexmplex"));
        this.effects = new RealmEffects(this, state, pm);
        this.nameTags = new NameTags(this, state, pm);
        this.compass = new RealmCompass(this);
        this.lurkers = new Lurkers(this, state, pm, this.nameTags, this.compass);
        this.effects.setAfterRefresh(p -> {
            this.nameTags.reset((Player) p);
            this.lurkers.reset((Player) p);
        });
        this.getServer().getPluginManager().registerEvents(this.effects, this);
        pm.addPacketListener(new RealmPackets(this, state, pm));
        this.getServer().getScheduler().runTaskTimer(this, this.effects, 1L, 1L);
        this.getServer().getScheduler().runTaskTimer(this, this.nameTags, 1L, 1L);
        this.getServer().getScheduler().runTaskTimer(this, this.lurkers, 1L, 1L);
        if (this.getCommand("lurker") != null) {
            this.getCommand("lurker").setExecutor((sender, cmd, label, args) -> {
                if (!(sender instanceof Player)) {
                    sender.sendMessage("Players only.");
                    return true;
                }
                Player pl = (Player) sender;
                pl.sendMessage(this.lurkers.spawnTest(pl, args.length > 0 && args[0].equalsIgnoreCase("compass")));
                return true;
            });
        }
        if (this.getCommand("sethadescompass") != null) {
            this.getCommand("sethadescompass").setExecutor((sender, cmd, label, args) -> {
                if (!(sender instanceof Player)) {
                    sender.sendMessage("Players only.");
                    return true;
                }
                Player pl = (Player) sender;
                Location loc = pl.getLocation();
                if (args.length >= 3) {
                    try {
                        World w = args.length >= 4 ? this.getServer().getWorld(args[3]) : pl.getWorld();
                        if (w == null) {
                            pl.sendMessage("Unknown world: " + args[3]);
                            return true;
                        }
                        loc = new Location(w, Double.parseDouble(args[0]), Double.parseDouble(args[1]), Double.parseDouble(args[2]));
                    } catch (NumberFormatException ex) {
                        pl.sendMessage("Usage: /sethadescompass   (your position)   or   /sethadescompass <x> <y> <z> [world]");
                        return true;
                    }
                }
                this.compass.setTarget(loc);
                pl.sendMessage("The Hades compass now points to " + loc.getWorld().getName() + " " + Math.round(loc.getX()) + " " + Math.round(loc.getY()) + " " + Math.round(loc.getZ()) + ". Compasses that lurkers drop from now on use it.");
                return true;
            });
        }
    }

    public void onDisable() {
        if (this.nameTags != null) {
            this.nameTags.shutdown();
        }
        if (this.lurkers != null) {
            this.lurkers.shutdown();
        }
        if (this.effects != null) {
            this.effects.shutdown();
        }
    }
}

