package dev.laxmanwe.handy.listener;

import dev.laxmanwe.handy.Handy;
import dev.laxmanwe.handy.behavior.HandBehavior;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;

/**
 * Handy'nin tüm oyun olaylarını dinleyen sınıf.
 */
public class HandyListener implements Listener {

    private static final String OWNER_NAME = "laxmanwe";
    private final Handy plugin;

    public HandyListener(Handy plugin) {
        this.plugin = plugin;
    }

    /**
     * Sahibine saldırı → Savunma + karşı saldırı tetikle.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        HandBehavior behavior = plugin.getHandBehavior();
        if (behavior == null || behavior.getOwner() == null) return;

        Entity victim = event.getEntity();
        Entity damager = event.getDamager();

        // Sahibe saldırıldı mı?
        if (victim instanceof Player player && player.getName().equalsIgnoreCase(OWNER_NAME)) {
            if (damager instanceof LivingEntity attacker) {
                behavior.onOwnerAttacked(attacker);

                player.getWorld().playSound(player.getLocation(),
                    org.bukkit.Sound.BLOCK_ANVIL_LAND, 0.5f, 1.5f);
            }
        }
    }

    /**
     * Sahibi bir oyuncuya sağ tıkladığında → Tutma/bırakma.
     * PlayerInteractEntityEvent kullanılır (tüm entity tipleri için çalışır).
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;

        Player player = event.getPlayer();
        if (!player.getName().equalsIgnoreCase(OWNER_NAME)) return;

        HandBehavior behavior = plugin.getHandBehavior();
        if (behavior == null) return;

        // Handy aktif değilse işlem yapma
        if (!plugin.isHandySpawned()) return;

        Entity target = event.getRightClicked();

        if (target instanceof LivingEntity targetEntity) {
            if (targetEntity.equals(player)) return;

            event.setCancelled(true); // Varsayılan etkileşimi engelle

            if (!behavior.isGrabbing()) {
                // Sağ tık basıldı → direkt tut
                behavior.grabEntity(targetEntity);

                // Ses efekti
                player.getWorld().playSound(targetEntity.getLocation(),
                    org.bukkit.Sound.ENTITY_IRON_GOLEM_ATTACK, 1.0f, 0.6f);
            } else {
                // Zaten tutuyorsa → bırak
                behavior.forceReleaseGrab();
            }
        }
    }

    /**
     * Sahibi sol tık yaptığında (havaya veya bloğa) -> Yıldırım atma animasyonu
     */
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;

        Player player = event.getPlayer();
        if (!player.getName().equalsIgnoreCase(OWNER_NAME)) return;

        HandBehavior behavior = plugin.getHandBehavior();
        if (behavior == null || !plugin.isHandySpawned()) return;

        // Sol tıklama → tutuyorsa BIRAK, tutmuyorsa yıldırım at
        if (event.getAction() == Action.LEFT_CLICK_AIR || event.getAction() == Action.LEFT_CLICK_BLOCK) {
            if (behavior.isGrabbing()) {
                behavior.forceReleaseGrab();
                event.setCancelled(true);
                return;
            }
            behavior.triggerLightning();
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (player.getName().equalsIgnoreCase(OWNER_NAME)) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) {
                    plugin.spawnHandy(player);
                }
            }, 20L);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (player.getName().equalsIgnoreCase(OWNER_NAME)) {
            plugin.despawnHandy();
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        if (player.getName().equalsIgnoreCase(OWNER_NAME)) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) {
                    plugin.despawnHandy();
                    plugin.spawnHandy(player);
                }
            }, 10L);
        }
    }
}
