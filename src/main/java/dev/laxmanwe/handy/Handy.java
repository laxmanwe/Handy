package dev.laxmanwe.handy;

import dev.laxmanwe.handy.behavior.HandBehavior;
import dev.laxmanwe.handy.command.HandyCommand;
import dev.laxmanwe.handy.entity.HandEntity;
import dev.laxmanwe.handy.listener.HandyListener;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Handy Plugin - Ana sınıf.
 *
 * "laxmanwe" adlı oyuncunun hükmettiği, küçük bloklardan oluşan
 * bir el companion. Sahibini korur, saldıranlara karşılık verir
 * ve sağ tıklanan oyuncuları tutup havaya kaldırır.
 */
public final class Handy extends JavaPlugin {

    private static final String OWNER_NAME = "laxmanwe";

    private HandEntity handEntity;
    private HandBehavior handBehavior;
    private BukkitTask tickTask;

    @Override
    public void onEnable() {
        // Komut kaydı
        HandyCommand handyCommand = new HandyCommand(this);
        getCommand("handy").setExecutor(handyCommand);
        getCommand("handy").setTabCompleter(handyCommand);

        // Olay dinleyicisi kaydı
        getServer().getPluginManager().registerEvents(new HandyListener(this), this);

        // Sahip zaten çevrimiçiyse spawn et (reload durumu)
        getServer().getScheduler().runTaskLater(this, () -> {
            for (Player player : getServer().getOnlinePlayers()) {
                if (player.getName().equalsIgnoreCase(OWNER_NAME)) {
                    spawnHandy(player);
                    break;
                }
            }
        }, 40L);

        getLogger().info("Handy plugin aktif! Sahip: " + OWNER_NAME);
    }

    @Override
    public void onDisable() {
        despawnHandy();
        getLogger().info("Handy plugin deaktif edildi.");
    }

    /**
     * Handy'yi spawn eder ve tick döngüsünü başlatır.
     */
    public void spawnHandy(Player owner) {
        if (handEntity != null && handEntity.isSpawned()) {
            despawnHandy();
        }

        handEntity = new HandEntity();
        handBehavior = new HandBehavior(handEntity);
        handBehavior.setOwner(owner);

        // Sahibinin sağ tarafında spawn et
        handEntity.spawn(owner.getLocation().add(2, 1.5, 0));

        // Ana tick döngüsü - her tick çalışır (20 TPS)
        tickTask = getServer().getScheduler().runTaskTimer(this, () -> {
            if (handBehavior != null) {
                handBehavior.tick();
            }

            // Bütünlük kontrolü - bozulmuşsa yeniden spawn et
            if (handEntity != null && handEntity.isSpawned() && !handEntity.isIntact()) {
                getLogger().warning("Handy bütünlüğü bozuldu, yeniden oluşturuluyor...");
                Player ownerPlayer = handBehavior.getOwner();
                if (ownerPlayer != null && ownerPlayer.isOnline()) {
                    handEntity.despawn();
                    handEntity.spawn(ownerPlayer.getLocation().add(2, 1.5, 0));
                }
            }
        }, 1L, 1L);

        owner.sendMessage("§b§lHandy §7>> §aYanınızdayım, efendim!");
    }

    /**
     * Handy'yi kaldırır ve tick döngüsünü durdurur.
     */
    public void despawnHandy() {
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }

        if (handBehavior != null) {
            if (handBehavior.isGrabbing()) {
                handBehavior.releaseGrab();
            }
        }

        if (handEntity != null) {
            handEntity.despawn();
            handEntity = null;
        }

        handBehavior = null;
    }

    public boolean isHandySpawned() {
        return handEntity != null && handEntity.isSpawned();
    }

    public HandEntity getHandEntity() {
        return handEntity;
    }

    public HandBehavior getHandBehavior() {
        return handBehavior;
    }
}
