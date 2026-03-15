package dev.laxmanwe.handy.command;

import dev.laxmanwe.handy.Handy;
import dev.laxmanwe.handy.behavior.HandBehavior;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * /handy komutu - Handy'yi kontrol eder.
 *
 * Kullanım:
 *   /handy          - Handy'yi spawn/despawn et
 *   /handy spawn    - Handy'yi spawn et
 *   /handy despawn  - Handy'yi kaldır
 *   /handy release  - Tutulan oyuncuyu bırak
 *   /handy status   - Durum bilgisi
 */
public class HandyCommand implements CommandExecutor, TabCompleter {

    private static final String OWNER_NAME = "laxmanwe";
    private final Handy plugin;

    public HandyCommand(Handy plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cBu komut sadece oyuncular tarafından kullanılabilir!");
            return true;
        }

        // Sadece laxmanwe veya OP kullanabilir
        if (!player.getName().equalsIgnoreCase(OWNER_NAME) && !player.isOp()) {
            player.sendMessage("§cBu komut sadece §b" + OWNER_NAME + " §ctarafından kullanılabilir!");
            return true;
        }

        String sub = args.length > 0 ? args[0].toLowerCase() : "toggle";

        switch (sub) {
            case "spawn" -> {
                Player target = getOwnerPlayer();
                if (target == null) {
                    player.sendMessage("§c" + OWNER_NAME + " çevrimiçi değil!");
                    return true;
                }
                if (plugin.isHandySpawned()) {
                    player.sendMessage("§eHandy zaten aktif!");
                    return true;
                }
                plugin.spawnHandy(target);
                player.sendMessage("§b§lHandy §7>> §aAktif edildi!");
            }

            case "despawn", "remove" -> {
                if (!plugin.isHandySpawned()) {
                    player.sendMessage("§eHandy zaten aktif değil!");
                    return true;
                }
                plugin.despawnHandy();
                player.sendMessage("§b§lHandy §7>> §cDeaktif edildi!");
            }

            case "release", "birak" -> {
                HandBehavior behavior = plugin.getHandBehavior();
                if (behavior != null && behavior.isGrabbing()) {
                    behavior.releaseGrab();
                    player.sendMessage("§b§lHandy §7>> §eTutulan oyuncu bırakıldı.");
                } else {
                    player.sendMessage("§eHandy şu anda kimseyi tutmuyor.");
                }
            }

            case "status", "durum" -> {
                HandBehavior behavior = plugin.getHandBehavior();
                if (behavior == null || !plugin.isHandySpawned()) {
                    player.sendMessage("§eHandy aktif değil.");
                    return true;
                }
                player.sendMessage("§b§l═══ Handy Durum ═══");
                player.sendMessage("§7Durum: §f" + plugin.getHandEntity().getCurrentState().name());
                player.sendMessage("§7Sahip: §f" + (behavior.getOwner() != null ? behavior.getOwner().getName() : "Yok"));
                player.sendMessage("§7Saldırı Hedefi: §f" + (behavior.getAttackTarget() != null ? behavior.getAttackTarget().getName() : "Yok"));
                player.sendMessage("§7Tutma: §f" + (behavior.isGrabbing() ? "Evet" : "Hayır"));
                player.sendMessage("§7Savunma: §f" + (behavior.isDefending() ? "Evet" : "Hayır"));
            }

            case "toggle" -> {
                if (plugin.isHandySpawned()) {
                    plugin.despawnHandy();
                    player.sendMessage("§b§lHandy §7>> §cDeaktif edildi!");
                } else {
                    Player target = getOwnerPlayer();
                    if (target == null) {
                        player.sendMessage("§c" + OWNER_NAME + " çevrimiçi değil!");
                        return true;
                    }
                    plugin.spawnHandy(target);
                    player.sendMessage("§b§lHandy §7>> §aAktif edildi!");
                }
            }

            default -> {
                player.sendMessage("§b§lHandy Komutları:");
                player.sendMessage("§7/handy §f- Aç/Kapat");
                player.sendMessage("§7/handy spawn §f- Spawn et");
                player.sendMessage("§7/handy despawn §f- Kaldır");
                player.sendMessage("§7/handy release §f- Tutulan oyuncuyu bırak");
                player.sendMessage("§7/handy status §f- Durum bilgisi");
            }
        }

        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> completions = new ArrayList<>();
            String input = args[0].toLowerCase();
            for (String sub : List.of("spawn", "despawn", "release", "status")) {
                if (sub.startsWith(input)) completions.add(sub);
            }
            return completions;
        }
        return List.of();
    }

    private Player getOwnerPlayer() {
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            if (p.getName().equalsIgnoreCase(OWNER_NAME)) return p;
        }
        return null;
    }
}
