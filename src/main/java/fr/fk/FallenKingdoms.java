package fr.fk;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

public class FallenKingdoms extends JavaPlugin {
    private Game game;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadMapWorld(); // avant Game : les bases sont dans ce monde
        game = new Game(this);
        FkCommand cmd = new FkCommand(this, game);
        PluginCommand pc = getCommand("fk");
        if (pc != null) {
            pc.setExecutor(cmd);
            pc.setTabCompleter(cmd);
        }
        getServer().getPluginManager().registerEvents(new FkListener(this, game), this);
        game.startTicker();
        game.applyBorder();
        getLogger().info("FallenKingdoms active.");
    }

    public World loadMapWorld() {
        String name = getConfig().getString("map.world", "");
        if (name == null || name.isBlank()) return null;
        World w = Bukkit.getWorld(name);
        if (w == null) {
            File dir = new File(Bukkit.getWorldContainer(), name);
            if (!dir.isDirectory()) {
                getLogger().warning("Map introuvable : dossier '" + name + "' absent a la racine du serveur.");
                return null;
            }
            WorldCreator wc = new WorldCreator(name);
            if (new File(dir, "fk_generated.txt").exists()) {
                wc.generator(new FkChunkGenerator()).biomeProvider(new FkBiomeProvider()).generateStructures(false);
            }
            w = wc.createWorld();
        }
        return w;
    }

    /** Génère la map 500x500 (monde neuf) et enregistre bases, coeurs et coffres. Retourne un message d'erreur ou null. */
    public String generateMap(Game game, boolean castle) {
        String name = getConfig().getString("map.world", "");
        if (name == null || name.isBlank()) return "§cmap.world est vide dans config.yml.";
        File dir = new File(Bukkit.getWorldContainer(), name);
        if (Bukkit.getWorld(name) != null || dir.exists()) {
            return "§cUn monde ou dossier '" + name + "' existe déjà. Changez map.world dans config.yml ou supprimez ce dossier.";
        }
        World w = new WorldCreator(name)
                .generator(new FkChunkGenerator())
                .biomeProvider(new FkBiomeProvider())
                .generateStructures(false)
                .createWorld();
        if (w == null) return "§cImpossible de créer le monde.";
        try {
            Files.writeString(new File(w.getWorldFolder(), "fk_generated.txt").toPath(), "fk map v1");
        } catch (IOException e) {
            getLogger().warning("Marqueur de map non écrit : " + e.getMessage());
        }
        new MapBuilder(w, game).build(castle);
        game.setCenter(0, 0);
        game.applyBorder();
        return null;
    }

    /** Reconstruit bases/arène sur une map déjà générée par le plugin (ex. pour retirer les châteaux). */
    public String rebuildMap(Game game, boolean castle) {
        World w = game.mapWorld();
        if (w == null) return "§cLa map n'est pas chargée.";
        if (!new File(w.getWorldFolder(), "fk_generated.txt").exists()) {
            return "§cCette map n'a pas été générée par le plugin : reconstruction refusée.";
        }
        new MapBuilder(w, game).build(castle);
        game.applyBorder();
        return null;
    }

    @Override
    public void onDisable() {
        if (game != null) {
            game.stopTicker();
            game.save();
        }
    }
}
