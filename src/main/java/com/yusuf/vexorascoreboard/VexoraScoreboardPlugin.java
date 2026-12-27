package com.yusuf.vexorascoreboard;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class VexoraScoreboardPlugin extends JavaPlugin implements Listener {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM HH:mm");
    private final Set<UUID> disabledPlayers = new HashSet<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Bukkit.getPluginManager().registerEvents(this, this);

        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!disabledPlayers.contains(player.getUniqueId())) {
                    updateScoreboard(player);
                }
            }
        }, 20L, 40L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        String path = "stats." + player.getUniqueId();
        FileConfiguration cfg = getConfig();
        if (!cfg.contains(path + ".kills")) {
            cfg.set(path + ".kills", 0);
            cfg.set(path + ".deaths", 0);
            cfg.set(path + ".mined", 0);
            saveConfig();
        }
        updateScoreboard(player);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        disabledPlayers.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();

        FileConfiguration cfg = getConfig();
        String vPath = "stats." + victim.getUniqueId();
        cfg.set(vPath + ".deaths", cfg.getInt(vPath + ".deaths", 0) + 1);

        if (killer != null && !killer.equals(victim)) {
            String kPath = "stats." + killer.getUniqueId();
            cfg.set(kPath + ".kills", cfg.getInt(kPath + ".kills", 0) + 1);
            updateScoreboard(killer);
        }

        saveConfig();
        updateScoreboard(victim);
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Material type = event.getBlock().getType();
        if (type == Material.OBSIDIAN || type == Material.CRYING_OBSIDIAN || type == Material.ENDER_CHEST
                || type.name().endsWith("_ORE") || type.name().endsWith("_DEEPSLATE_ORE")) {
            Player player = event.getPlayer();
            String path = "stats." + player.getUniqueId();
            FileConfiguration cfg = getConfig();
            cfg.set(path + ".mined", cfg.getInt(path + ".mined", 0) + 1);
            saveConfig();
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Bu komut sadece oyuncular icindir.");
            return true;
        }
        if (!command.getName().equalsIgnoreCase("vscore")) {
            return false;
        }

        UUID uuid = player.getUniqueId();
        if (disabledPlayers.contains(uuid)) {
            disabledPlayers.remove(uuid);
            player.sendMessage(ChatColor.LIGHT_PURPLE + "Vexora Scoreboard acildi.");
            updateScoreboard(player);
        } else {
            disabledPlayers.add(uuid);
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            player.sendMessage(ChatColor.DARK_PURPLE + "Vexora Scoreboard kapatildi.");
        }
        return true;
    }

    private void updateScoreboard(Player player) {
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager == null) {
            return;
        }

        FileConfiguration cfg = getConfig();
        String path = "stats." + player.getUniqueId();
        int kills = cfg.getInt(path + ".kills", 0);
        int deaths = cfg.getInt(path + ".deaths", 0);
        int mined = cfg.getInt(path + ".mined", 0);
        double kd = deaths == 0 ? kills : (double) kills / deaths;

        String rank = player.isOp() ? "&5Kurucu" : "&dOyuncu";
        String clan = "&5TrapPvP";
        int ping = Math.max(0, player.getPing());
        String date = LocalDateTime.now().format(DATE_FMT);

        Scoreboard board = manager.getNewScoreboard();
        Objective obj = board.registerNewObjective(
                "vexora_sb",
                Criteria.DUMMY,
                color("&5&lVEXORA &d&lNETWORK")
        );
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);

        String[] lines = {
                "&8&m----------------",
                "&dOyuncu: &f" + player.getName(),
                "&5Rütbe: " + rank,
                "&dKlan: " + clan,
                "&7 ",
                "&5K/D: &d" + kills + "&7/&5" + deaths + " &7(" + String.format("%.2f", kd) + ")",
                "&dKazılan: &f" + mined,
                "&5Ping: &d" + ping + "ms",
                "&7  ",
                "&dTarih: &f" + date,
                "&5vexorapvp.gamesrv.top"
        };

        int score = lines.length;
        for (String raw : lines) {
            String line = color(raw);
            while (board.getEntries().contains(line)) {
                line = line + ChatColor.RESET;
            }
            obj.getScore(line).setScore(score--);
        }

        player.setScoreboard(board);
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
