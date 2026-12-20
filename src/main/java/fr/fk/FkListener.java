package fr.fk;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.inventory.EquipmentSlot;

public class FkListener implements Listener {
    private final FallenKingdoms plugin;
    private final Game game;

    public FkListener(FallenKingdoms plugin, Game game) {
        this.plugin = plugin;
        this.game = game;
    }

    private boolean bypass(Player p) {
        return p.getGameMode() == GameMode.CREATIVE && p.hasPermission("fk.admin");
    }

    private boolean lightOrSign(Material m) {
        return m == Material.TORCH || m == Material.WALL_TORCH
                || m == Material.SOUL_TORCH || m == Material.SOUL_WALL_TORCH
                || m == Material.REDSTONE_TORCH || m == Material.REDSTONE_WALL_TORCH
                || Tag.SIGNS.isTagged(m);
    }

    /**
     * Règles de pose/casse façon FK de Siphano :
     * - hors partie : bases verrouillées pour tout le monde ;
     * - chez soi : on construit librement ;
     * - hors de toute base : seulement TNT, torches, panneaux, seaux d'eau/lave ;
     * - dans une base ennemie : jamais de casse à la main (explosifs uniquement) ;
     *   on n'y pose que torches, panneaux et TNT (TNT à partir du jour des assauts), pas d'eau/lave.
     */
    private boolean denyBuild(Player p, Location l, boolean placing, Material placed) {
        Kingdom base = game.atBase(l);
        if (base == null) {
            if (!placing || game.state != Game.State.RUNNING || !game.inFkWorld(l.getWorld())) return false;
            if (game.getKingdom(p) == null) return false;
            return !(placed == Material.TNT || lightOrSign(placed)
                    || placed == Material.WATER || placed == Material.LAVA);
        }
        if (game.state != Game.State.RUNNING) return true;
        if (game.getKingdom(p) == base) return false;
        if (placing) {
            if (placed == Material.TNT) return !game.assault();
            return !lightOrSign(placed);
        }
        return true;
    }

    private void denyMsg(Player p, boolean placing, Material placed) {
        int day = game.cfg("assault-day", 4);
        String m;
        if (game.state != Game.State.RUNNING) m = "§cLes bases sont protégées en dehors des parties.";
        else if (placing && game.atBase(p.getLocation()) == null) m = "§cHors de votre base, vous ne pouvez poser que : TNT, torches, panneaux, seaux d'eau/lave.";
        else if (placing && placed == Material.TNT) m = "§cLa TNT est autorisée à partir du jour " + day + ".";
        else if (placing) m = "§cDans une base ennemie, seules la TNT (assauts), les torches et les panneaux sont autorisés.";
        else m = "§cUne base ennemie ne se détruit qu'avec des explosifs (TNT, creepers) à partir du jour " + day + ".";
        p.sendActionBar(Game.c(m));
    }

    private boolean protectedBlock(Block b) {
        if (game.heartAt(b.getLocation()) != null || game.chestAt(b.getLocation()) != null) return true;
        return (game.state != Game.State.RUNNING || !game.assault()) && game.atBase(b.getLocation()) != null;
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (bypass(p)) return;
        Block b = e.getBlock();
        Kingdom chest = game.chestAt(b.getLocation());
        if (chest != null) {
            e.setCancelled(true);
            p.sendActionBar(Game.c("§cLes coffres ne se cassent pas : capturez la salle (toute l'équipe dedans)."));
            return;
        }
        if (game.heartMode() && game.heartAt(b.getLocation()) != null) {
            e.setCancelled(true);
            p.sendActionBar(Game.c("§cLe cœur s'attaque par clic gauche pendant les assauts."));
            return;
        }
        if (denyBuild(p, b.getLocation(), false, null)) {
            e.setCancelled(true);
            denyMsg(p, false, null);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        if (bypass(p)) return;
        Material placed = e.getBlockPlaced().getType();
        if (denyBuild(p, e.getBlock().getLocation(), true, placed)) {
            e.setCancelled(true);
            denyMsg(p, true, placed);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucket(PlayerBucketEmptyEvent e) {
        Player p = e.getPlayer();
        if (bypass(p)) return;
        Material liquid = e.getBucket() == Material.LAVA_BUCKET ? Material.LAVA : Material.WATER;
        if (denyBuild(p, e.getBlock().getLocation(), true, liquid)) {
            e.setCancelled(true);
            denyMsg(p, true, liquid);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        Block b = e.getClickedBlock();
        if (b == null) return;
        Player p = e.getPlayer();
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK) {
            Kingdom ch = game.chestAt(b.getLocation());
            if (ch != null && game.state == Game.State.RUNNING && !game.assault()
                    && game.getKingdom(p) != ch && !bypass(p)) {
                e.setCancelled(true);
                p.sendActionBar(Game.c("§cCoffre protégé jusqu'au jour " + game.cfg("assault-day", 4) + "."));
            }
            return;
        }
        if (e.getAction() != Action.LEFT_CLICK_BLOCK) return;
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (!game.heartMode()) return;
        Kingdom k = game.heartAt(b.getLocation());
        if (k == null) return;
        if (bypass(p)) return;
        e.setCancelled(true);
        game.hitHeart(p, k);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim)) return;
        if (!game.inFkWorld(victim.getWorld())) return;
        Player damager = null;
        if (e.getDamager() instanceof Player pl) {
            damager = pl;
        } else if (e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player shooter) {
            damager = shooter;
        }
        if (damager == null || damager.equals(victim)) return;
        if (game.state != Game.State.RUNNING) {
            e.setCancelled(true);
            return;
        }
        if (!game.pvp()) {
            e.setCancelled(true);
            damager.sendActionBar(Game.c("§cPvP activé au jour " + game.cfg("pvp-day", 2) + "."));
            return;
        }
        Kingdom a = game.getKingdom(damager);
        Kingdom b = game.getKingdom(victim);
        if (a != null && a == b) e.setCancelled(true);
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent e) {
        e.blockList().removeIf(this::protectedBlock);
    }

    @EventHandler
    public void onBlockExplode(BlockExplodeEvent e) {
        e.blockList().removeIf(this::protectedBlock);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        Kingdom k = game.getKingdom(p);
        if (k == null || k.spawn == null || game.state == Game.State.LOBBY) return;
        e.setRespawnLocation(k.spawn);
        if (game.state == Game.State.RUNNING && k.playing && !k.alive) {
            Bukkit.getScheduler().runTask(plugin, () -> p.setGameMode(GameMode.SPECTATOR));
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (game.inFkWorld(p.getWorld())) p.setScoreboard(game.board());
        Kingdom k = game.getKingdom(p);
        if (k == null) return;
        k.team.addEntry(p.getName());
        p.displayName(Game.c(k.code + p.getName()));
        if (game.state == Game.State.RUNNING && k.playing && !k.alive) {
            p.setGameMode(GameMode.SPECTATOR);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        if (e.getCause() != TeleportCause.ENDER_PEARL) return;
        if (game.state != Game.State.RUNNING || e.getTo() == null) return;
        Player p = e.getPlayer();
        if (bypass(p)) return;
        Kingdom base = game.atBase(e.getTo());
        if (base != null && game.getKingdom(p) != base) {
            e.setCancelled(true);
            p.sendActionBar(Game.c("§cLes perles de l'Ender sont interdites pour entrer dans une base ennemie."));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent e) {
        if (game.nearPortal(e.getPlayer().getLocation())) {
            e.setCancelled(true);
            return;
        }
        if (game.state != Game.State.RUNNING) return;
        if (!game.inFkWorld(e.getPlayer().getWorld())) return;
        TeleportCause c = e.getCause();
        Player p = e.getPlayer();
        if (c == TeleportCause.NETHER_PORTAL && !game.nether()) {
            e.setCancelled(true);
            p.sendActionBar(Game.c("§5Le Nether ouvre au jour " + game.cfg("nether-day", 3) + "."));
        } else if (c == TeleportCause.END_PORTAL && !game.end()) {
            e.setCancelled(true);
            p.sendActionBar(Game.c("§dL'End ouvre au jour " + game.cfg("end-day", 6) + "."));
        }
    }
}
