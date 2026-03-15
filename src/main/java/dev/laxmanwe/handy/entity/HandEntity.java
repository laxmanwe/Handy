package dev.laxmanwe.handy.entity;

import dev.laxmanwe.handy.animation.AnimationState;
import dev.laxmanwe.handy.model.HandBlock;
import dev.laxmanwe.handy.model.HandModel;
import dev.laxmanwe.handy.model.HandPart;
import dev.laxmanwe.handy.util.MathUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.*;

/**
 * BlockDisplay entity'lerinden oluşan 3D el yapısını yönetir.
 * Tüm blokların spawn, despawn, pozisyon güncelleme ve animasyonlarını kontrol eder.
 */
public class HandEntity {

    private final List<BlockDisplay> displays = new ArrayList<>();
    private final List<HandBlock> model;

    private Location centerLocation;
    private double yaw = 0;
    private double pitch = 0;
    private double roll = 0;

    // Animasyon durumu
    private AnimationState currentState = AnimationState.IDLE;
    private int animationTick = 0; // Mevcut animasyonun kaç tick'tir oynadığı

    // Parmak kıvrılma açıları (radyan)
    private final Map<HandPart, Double> fingerCurlAngles = new HashMap<>();

    // Idle animasyon
    private double idleTimer = 0;
    private double bobOffset = 0;

    // Saldırı animasyonu için ileri hareket ofseti
    private Vector attackLungeOffset = new Vector(0, 0, 0);

    // Tutma hedefi
    private org.bukkit.entity.LivingEntity grabbedEntity = null;

    private boolean spawned = false;

    public HandEntity() {
        this.model = HandModel.getBlocks();
        for (HandPart part : HandPart.values()) {
            fingerCurlAngles.put(part, 0.0);
        }
    }

    /**
     * Eli belirtilen konumda spawn eder.
     */
    public void spawn(Location location) {
        if (spawned) despawn();

        this.centerLocation = location.clone();
        World world = location.getWorld();
        if (world == null) return;

        for (HandBlock block : model) {
            BlockDisplay display = world.spawn(location, BlockDisplay.class, entity -> {
                entity.setBlock(Bukkit.createBlockData(block.getMaterial()));

                float scale = (float) HandModel.BLOCK_SCALE;
                Transformation transform = new Transformation(
                    new Vector3f(-scale / 2f, -scale / 2f, -scale / 2f),
                    new AxisAngle4f(0, 0, 1, 0),
                    new Vector3f(scale, scale, scale),
                    new AxisAngle4f(0, 0, 1, 0)
                );
                entity.setTransformation(transform);
                entity.setTeleportDuration(3);
                entity.setInterpolationDuration(3);
                entity.setGravity(false);
                entity.setPersistent(false);
                entity.setInvulnerable(true);
            });

            displays.add(display);
        }

        spawned = true;
        updateBlockPositions();
    }

    /**
     * Tüm blokları kaldırır.
     */
    public void despawn() {
        for (BlockDisplay display : displays) {
            if (display != null && !display.isDead()) {
                display.remove();
            }
        }
        displays.clear();
        spawned = false;
        grabbedEntity = null;
    }

    /**
     * Her tick çağrılır - pozisyonları, animasyonları günceller.
     */
    public void tick() {
        if (!spawned) return;

        idleTimer += 0.05;
        animationTick++;
        updateAnimations();
        updateBlockPositions();

        if (grabbedEntity != null) {
            if (!grabbedEntity.isValid() || grabbedEntity.isDead() || (grabbedEntity instanceof Player p && (!p.isOnline() || p.isDead()))) {
                releaseGrabbedEntity();
            }
        }
    }

    public void moveTo(Location target, double speed) {
        if (centerLocation == null || target == null) return;
        if (centerLocation.getWorld() != target.getWorld()) {
            centerLocation = target.clone();
            return;
        }

        Vector direction = MathUtil.direction(centerLocation, target);
        double distance = direction.length();

        if (distance < 0.05) return;

        double moveSpeed = Math.min(speed, distance);
        Vector movement = direction.normalize().multiply(moveSpeed);

        centerLocation.add(movement);
    }

    public void rotateTo(double targetYaw, double speed) {
        this.yaw = MathUtil.lerpAngle(this.yaw, targetYaw, speed);
    }

    /**
     * Tüm blokların dünya pozisyonlarını hesaplar ve teleport eder.
     */
    private void updateBlockPositions() {
        if (displays.size() != model.size()) return;

        bobOffset = Math.sin(idleTimer * 2.0) * 0.15;

        for (int i = 0; i < model.size(); i++) {
            BlockDisplay display = displays.get(i);
            if (display == null || display.isDead()) continue;

            HandBlock block = model.get(i);
            Vector localPos = block.getLocalPos();

            // Parmak kıvrılma uygula
            localPos = applyFingerCurl(localPos, block);

            // Ölçekle
            localPos.multiply(HandModel.BLOCK_SCALE);

            // Döndür (yaw, pitch, roll)
            localPos = MathUtil.rotate(localPos, yaw + 180, pitch);
            if (roll != 0) {
                localPos = MathUtil.rotateAroundZ(localPos, Math.toRadians(roll));
            }

            // Saldırı hamle ofseti ekle (dünya uzayında)
            localPos.add(attackLungeOffset);

            // Bob efekti ekle
            localPos.setY(localPos.getY() + bobOffset);

            // Dünya pozisyonu
            Location blockLoc = centerLocation.clone().add(localPos);
            display.teleport(blockLoc);
        }
    }

    private Vector applyFingerCurl(Vector localPos, HandBlock block) {
        if (!block.hasJoint()) return localPos;

        Double curlAngle = fingerCurlAngles.get(block.getPart());
        if (curlAngle == null || Math.abs(curlAngle) < 0.01) return localPos;

        Vector pivot = block.getJointPivot();
        Vector axis = new Vector(1, 0, 0);

        return MathUtil.rotateAroundPoint(localPos, pivot, axis, curlAngle);
    }

    // ===================
    // ANİMASYON KONTROL
    // ===================

    private void updateAnimations() {
        switch (currentState) {
            case IDLE -> animateIdle();
            case FOLLOWING -> animateFollowing();
            case DEFENDING -> animateDefending();
            case ATTACKING -> animateAttacking();
            case GRABBING -> animateGrabbing();
            case LIFTING -> animateLifting();
            case PUSHING -> animatePushing();
            case SHOOTING_LIGHTNING -> animateShootingLightning();
        }
    }

    private void animateIdle() {
        roll = Math.sin(idleTimer * 1.5) * 5.0;
        pitch = Math.sin(idleTimer * 0.8) * 3.0;
        attackLungeOffset = new Vector(0, 0, 0);

        double fingerWave = Math.sin(idleTimer * 1.2) * 0.1;
        fingerCurlAngles.put(HandPart.INDEX_TIP, fingerWave);
        fingerCurlAngles.put(HandPart.MIDDLE_TIP, Math.sin(idleTimer * 1.3 + 0.5) * 0.1);
        fingerCurlAngles.put(HandPart.RING_TIP, Math.sin(idleTimer * 1.1 + 1.0) * 0.1);
        fingerCurlAngles.put(HandPart.PINKY_TIP, Math.sin(idleTimer * 1.4 + 1.5) * 0.1);
    }

    private void animateFollowing() {
        roll = Math.sin(idleTimer * 2.5) * 3.0;
        pitch = 0;
        attackLungeOffset = new Vector(0, 0, 0);
        resetFingerCurls();
    }

    private void animateDefending() {
        pitch = -15;
        roll = 0;
        attackLungeOffset = new Vector(0, 0, 0);
        resetFingerCurls();
        for (HandPart part : HandPart.values()) {
            if (part.name().contains("TIP") || part.name().contains("MID")) {
                fingerCurlAngles.put(part, -0.15);
            }
        }
    }

    private void animateAttacking() {
        // 15 tick süren saldırı animasyonu
        double progress = Math.min(animationTick / 15.0, 1.0);

        // İleri hamle ofseti hesapla (yaw yönünde)
        double lungeAmount;

        if (progress < 0.3) {
            // Faz 1: Geri çekme (0.3 saniye)
            double t = progress / 0.3;
            pitch = MathUtil.lerp(0, 35, t);
            curlAllFingers(MathUtil.lerp(0, 1.8, t));
            lungeAmount = MathUtil.lerp(0, -0.5, t); // Geri çek
        } else if (progress < 0.6) {
            // Faz 2: İleri yumruk (0.3 saniye)
            double t = (progress - 0.3) / 0.3;
            double smoothT = MathUtil.smoothStep(t);
            pitch = MathUtil.lerp(35, -50, smoothT);
            curlAllFingers(1.8);
            lungeAmount = MathUtil.lerp(-0.5, 1.5, smoothT); // İleri hamle
        } else {
            // Faz 3: Geri dönüş (0.4 saniye)
            double t = (progress - 0.6) / 0.4;
            pitch = MathUtil.lerp(-50, 0, t);
            curlAllFingers(MathUtil.lerp(1.8, 0, t));
            lungeAmount = MathUtil.lerp(1.5, 0, t); // Geri çekil
        }

        // Hamle ofsetini yaw yönünde uygula
        double yawRad = Math.toRadians(-yaw);
        attackLungeOffset = new Vector(
            -Math.sin(yawRad) * lungeAmount,
            0,
            Math.cos(yawRad) * lungeAmount
        );

        roll = 0;

        // Animasyon bittiğinde IDLE'a dönme: behavior tarafından yönetilecek
    }

    private void animateGrabbing() {
        // 20 tick süren tutma animasyonu - cips tutar gibi parmak ucu kavraması
        double progress = Math.min(animationTick / 20.0, 1.0);
        double smooth = MathUtil.smoothStep(progress);

        // Cips tutuş: tabanlar neredeyse düz, ortalar hafif, uçlar belirgin kıvrık
        // Parmak uçları entity'nin kafasına doğru kapanıyor
        double baseCurl = smooth * 0.12;  // ~7° - neredeyse düz
        double midCurl = smooth * 0.35;   // ~20° - hafif bükülme
        double tipCurl = smooth * 1.1;    // ~63° - belirgin kavrama

        // 4 parmak - cips tutuşu
        fingerCurlAngles.put(HandPart.INDEX_BASE, baseCurl);
        fingerCurlAngles.put(HandPart.INDEX_MID, midCurl);
        fingerCurlAngles.put(HandPart.INDEX_TIP, tipCurl);

        fingerCurlAngles.put(HandPart.MIDDLE_BASE, baseCurl);
        fingerCurlAngles.put(HandPart.MIDDLE_MID, midCurl);
        fingerCurlAngles.put(HandPart.MIDDLE_TIP, tipCurl);

        fingerCurlAngles.put(HandPart.RING_BASE, baseCurl);
        fingerCurlAngles.put(HandPart.RING_MID, midCurl);
        fingerCurlAngles.put(HandPart.RING_TIP, tipCurl);

        fingerCurlAngles.put(HandPart.PINKY_BASE, baseCurl);
        fingerCurlAngles.put(HandPart.PINKY_MID, midCurl);
        fingerCurlAngles.put(HandPart.PINKY_TIP, tipCurl);

        // Başparmak karşıdan kavrar (negatif = içe doğru)
        fingerCurlAngles.put(HandPart.THUMB_BASE, -baseCurl * 0.5);
        fingerCurlAngles.put(HandPart.THUMB_MID, -midCurl * 0.9);
        fingerCurlAngles.put(HandPart.THUMB_TIP, -tipCurl * 0.85);

        pitch = MathUtil.lerp(0, -5, progress);
        roll = 0;
        attackLungeOffset = new Vector(0, 0, 0);
    }

    private void animateLifting() {
        attackLungeOffset = new Vector(0, 0, 0);

        // ============================================================
        // TUTMA ANİMASYONU - Ritmik Sıkma (Pençe Kavraması)
        // ============================================================
        // Blok pozisyon değişimi hesabı (görünür olması için):
        //   Pivot'tan 1 birim uzaklıktaki blok, scale=0.22 ile:
        //   ±0.65 rad salınım → ~0.24 blok hareket → BELİRGİN
        //   ±0.08 rad salınım → ~0.02 blok hareket → GÖRÜNMEZ
        //
        // Bu yüzden TIP: ±0.65, MID: ±0.30, BASE: ±0.12 kullanılıyor.
        // Her parmak farklı fazda → dalga etkisi
        // ============================================================

        // INDEX - faz 0 (dalga başlangıcı)
        double idxP = Math.sin(idleTimer * 4.0);
        fingerCurlAngles.put(HandPart.INDEX_BASE, 0.15 + idxP * 0.12);
        fingerCurlAngles.put(HandPart.INDEX_MID,  0.45 + idxP * 0.30);
        fingerCurlAngles.put(HandPart.INDEX_TIP,  1.15 + idxP * 0.65);  // 0.50 ↔ 1.80

        // MIDDLE - faz +0.4 (gecikme ile dalga yayılımı)
        double midP = Math.sin(idleTimer * 4.0 + 0.4);
        fingerCurlAngles.put(HandPart.MIDDLE_BASE, 0.15 + midP * 0.12);
        fingerCurlAngles.put(HandPart.MIDDLE_MID,  0.45 + midP * 0.30);
        fingerCurlAngles.put(HandPart.MIDDLE_TIP,  1.15 + midP * 0.65);

        // RING - faz +0.8
        double ringP = Math.sin(idleTimer * 4.0 + 0.8);
        fingerCurlAngles.put(HandPart.RING_BASE, 0.15 + ringP * 0.12);
        fingerCurlAngles.put(HandPart.RING_MID,  0.45 + ringP * 0.30);
        fingerCurlAngles.put(HandPart.RING_TIP,  1.15 + ringP * 0.65);

        // PINKY - faz +1.2 (dalga sonu)
        double pinkyP = Math.sin(idleTimer * 4.0 + 1.2);
        fingerCurlAngles.put(HandPart.PINKY_BASE, 0.15 + pinkyP * 0.12);
        fingerCurlAngles.put(HandPart.PINKY_MID,  0.45 + pinkyP * 0.30);
        fingerCurlAngles.put(HandPart.PINKY_TIP,  1.10 + pinkyP * 0.60);

        // THUMB - karşıdan kıskaç (faz -0.3, parmaklarla senkronize)
        double thumbP = Math.sin(idleTimer * 4.0 - 0.3);
        fingerCurlAngles.put(HandPart.THUMB_BASE, -(0.10 + thumbP * 0.06));
        fingerCurlAngles.put(HandPart.THUMB_MID,  -(0.40 + thumbP * 0.25));
        fingerCurlAngles.put(HandPart.THUMB_TIP,  -(1.00 + thumbP * 0.55));  // -0.45 ↔ -1.55

        // El sallanması - belirgin hareket (±8° roll, ±6° pitch)
        roll = Math.sin(idleTimer * 3.0) * 8.0;
        pitch = -5 + Math.sin(idleTimer * 2.0) * 6.0;
    }

    private void animatePushing() {
        // 10 tick süren itme animasyonu
        double progress = Math.min(animationTick / 10.0, 1.0);

        double lungeAmount;

        if (progress < 0.4) {
            double t = progress / 0.4;
            pitch = MathUtil.lerp(0, -45, MathUtil.smoothStep(t));
            lungeAmount = MathUtil.lerp(0, 1.8, MathUtil.smoothStep(t));
        } else {
            double t = (progress - 0.4) / 0.6;
            pitch = MathUtil.lerp(-45, 0, t);
            lungeAmount = MathUtil.lerp(1.8, 0, t);
        }

        // Hamle ofseti
        double yawRad = Math.toRadians(-yaw);
        attackLungeOffset = new Vector(
            -Math.sin(yawRad) * lungeAmount,
            0,
            Math.cos(yawRad) * lungeAmount
        );

        // Açık avuç
        resetFingerCurls();
        for (HandPart part : HandPart.values()) {
            if (part.name().contains("TIP")) {
                fingerCurlAngles.put(part, -0.2);
            }
        }

        roll = 0;
    }

    private void animateShootingLightning() {
        // 20 tick süren yıldırım animasyonu (1 saniye)
        double progress = Math.min(animationTick / 20.0, 1.0);

        // Parmakları ayırma (geriye doğru kıvırma)
        double curl = MathUtil.lerp(0, -0.4, MathUtil.smoothStep(progress < 0.3 ? progress / 0.3 : 1.0));
        curlAllFingers(curl);

        roll = 0;
        attackLungeOffset = new Vector(0, 0, 0);
    }

    // ===================
    // YARDIMCI METODLAR
    // ===================

    private void curlAllFingers(double angle) {
        curlFingers(angle);
        fingerCurlAngles.put(HandPart.THUMB_BASE, angle * 0.5);
        fingerCurlAngles.put(HandPart.THUMB_MID, angle * 0.7);
        fingerCurlAngles.put(HandPart.THUMB_TIP, angle * 0.9);
    }

    private void curlFingers(double angle) {
        for (HandPart part : HandPart.values()) {
            if (part == HandPart.PALM || part == HandPart.WRIST || part == HandPart.KNUCKLE) continue;
            if (part.name().startsWith("THUMB")) continue;

            double multiplier = 1.0;
            if (part.name().contains("BASE")) multiplier = 0.6;
            else if (part.name().contains("MID")) multiplier = 0.8;

            fingerCurlAngles.put(part, angle * multiplier);
        }
    }

    private void resetFingerCurls() {
        for (HandPart part : HandPart.values()) {
            fingerCurlAngles.put(part, 0.0);
        }
    }

    /**
     * Animasyon durumunu değiştirir ve tick sayacını sıfırlar.
     * Eğer animasyon kilitliyse (ATTACKING/PUSHING henüz bitmedi) değiştirmez.
     */
    public void setState(AnimationState state) {
        if (this.currentState == state) return;

        // Animasyon kilidi: ATTACKING ve PUSHING bitmeden değiştirilmez
        if (isAnimationLocked()) {
            // Sadece GRABBING/LIFTING gibi yüksek öncelikli durumlar geçebilir
            if (state != AnimationState.GRABBING && state != AnimationState.LIFTING) {
                return;
            }
        }

        this.currentState = state;
        this.animationTick = 0;
    }

    /**
     * Zorla durum değiştirme - animasyon kilidi bypass. İç kullanım.
     */
    public void forceState(AnimationState state) {
        this.currentState = state;
        this.animationTick = 0;
    }

    /**
     * Mevcut animasyon hala oynuyor mu? (Kilitli mi?)
     */
    public boolean isAnimationLocked() {
        return switch (currentState) {
            case ATTACKING -> animationTick < 15;
            case PUSHING -> animationTick < 10;
            case GRABBING -> animationTick < 20;
            case SHOOTING_LIGHTNING -> animationTick < 20;
            default -> false;
        };
    }

    /**
     * Mevcut animasyon tamamlandı mı?
     */
    public boolean isAnimationDone() {
        return switch (currentState) {
            case ATTACKING -> animationTick >= 15;
            case PUSHING -> animationTick >= 10;
            case GRABBING -> animationTick >= 20;
            case SHOOTING_LIGHTNING -> animationTick >= 20;
            default -> true;
        };
    }

    public int getAnimationTick() {
        return animationTick;
    }

    // ===================
    // GETTER / SETTER
    // ===================

    public boolean isSpawned() {
        return spawned;
    }

    public Location getCenterLocation() {
        return centerLocation != null ? centerLocation.clone() : null;
    }

    public void setCenterLocation(Location loc) {
        this.centerLocation = loc.clone();
    }

    public AnimationState getCurrentState() {
        return currentState;
    }

    public double getYaw() {
        return yaw;
    }

    public void setYaw(double yaw) {
        this.yaw = yaw;
    }

    public void setPitch(double pitch) {
        this.pitch = pitch;
    }

    public void setRoll(double roll) {
        this.roll = roll;
    }

    public org.bukkit.entity.LivingEntity getGrabbedEntity() {
        return grabbedEntity;
    }

    public void setGrabbedEntity(org.bukkit.entity.LivingEntity entity) {
        this.grabbedEntity = entity;
    }

    public void releaseGrabbedEntity() {
        this.grabbedEntity = null;
        forceState(AnimationState.IDLE);
        resetFingerCurls();
        attackLungeOffset = new Vector(0, 0, 0);
    }

    public boolean isIntact() {
        if (!spawned) return false;
        for (BlockDisplay d : displays) {
            if (d == null || d.isDead()) return false;
        }
        return true;
    }

    public Location getHandFront() {
        if (centerLocation == null) return null;
        Vector front = MathUtil.rotate(new Vector(0, 0, 2.0 * HandModel.BLOCK_SCALE), yaw, pitch);
        return centerLocation.clone().add(front);
    }

    /**
     * Parmak uçlarının kavrama noktasını döndürür.
     * Model koordinatlarında parmak uçları Z≈10-11'de, curl ile -Y'ye kıvrılır.
     * Render'da yaw+180 dönüşü uygulandığı için, ham koordinatlarda
     * parmak yönü -Z'dir.
     *
     * Kavrama noktası: parmak uçlarının ortası (avuçtan ~1.8 blok ileride, ~0.4 blok aşağıda)
     */
    public Location getGripPoint() {
        if (centerLocation == null) return null;
        // Model'de parmak uçları Z≈10, scale=0.22 → ~2.2 blok ileri
        // Render +180 ile görsel parmak yönü = -Z (ham koordinat)
        // Curl ile uçlar -Y'ye kıvrılır → kavrama noktası aşağıda
        double gripForward = -9.0 * HandModel.BLOCK_SCALE; // ~-1.98 blok (ham -Z = görsel parmak yönü)
        double gripDown = -2.0 * HandModel.BLOCK_SCALE;    // ~-0.44 blok aşağı (curl etkisi)
        Vector offset = MathUtil.rotate(new Vector(0, gripDown, gripForward), yaw, pitch);
        return centerLocation.clone().add(offset);
    }
}
