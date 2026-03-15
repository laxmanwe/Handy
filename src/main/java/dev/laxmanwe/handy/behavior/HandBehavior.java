package dev.laxmanwe.handy.behavior;

import dev.laxmanwe.handy.animation.AnimationState;
import dev.laxmanwe.handy.entity.HandEntity;
import dev.laxmanwe.handy.util.MathUtil;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Handy'nin yapay zeka davranış kontrolcüsü.
 *
 * Davranış Öncelikleri:
 * 1. Tutma (grab) - Sahibi bir oyuncuya sağ tıkladığında
 * 2. Animasyon kilidi - Devam eden animasyonu bitir
 * 3. Savunma (defend) - Sahibine saldırıldığında
 * 4. Saldırı (attack) - Saldırana cevap (cooldown dahil hedefe yakın kal)
 * 5. Takip (follow) - Normal durumda sahibini takip et
 */
public class HandBehavior {

    private final HandEntity handEntity;

    private Player owner;

    // Saldırı hedefi
    private LivingEntity attackTarget;
    private int attackCooldown = 0;
    private int attackComboCount = 0;
    private static final int MAX_COMBO = 3;

    // Savunma
    private LivingEntity threatEntity;
    private int defendTimer = 0;
    private static final int DEFEND_DURATION = 40;

    // Tutma
    private int grabTimer = 0;
    private int liftTimer = 0;
    private static final int LIFT_HEIGHT_TICKS = 40;
    private static final double LIFT_HEIGHT = 4.0;
    private Location grabStartLoc;

    // Takip parametreleri
    private static final double FOLLOW_DISTANCE = 2.5;
    private static final double FOLLOW_SPEED = 0.35;
    private static final double FAST_FOLLOW_SPEED = 0.7;
    private static final double TELEPORT_DISTANCE = 30.0;
    private static final double IDLE_HOVER_HEIGHT = 1.5;

    // Gezinme (Yapay Zeka) parametreleri
    private Location wanderTarget = null;
    private int wanderTimer = 0;

    // Saldırı parametreleri
    private static final double ATTACK_RANGE = 2.5;
    private static final double ATTACK_DAMAGE = 6.0;
    private static final double PUSH_FORCE = 1.8;
    private static final double DEFEND_INTERCEPT_SPEED = 1.2;

    public HandBehavior(HandEntity handEntity) {
        this.handEntity = handEntity;
    }

    /**
     * Her tick çağrılır - ana davranış döngüsü.
     */
    public void tick() {
        if (owner == null || !owner.isOnline() || owner.isDead()) return;
        if (!handEntity.isSpawned()) return;

        if (attackCooldown > 0) attackCooldown--;

        Location handLoc = handEntity.getCenterLocation();
        if (handLoc == null || handLoc.getWorld() != owner.getWorld()) {
            handEntity.setCenterLocation(getIdlePosition());
            handEntity.tick();
            return;
        }

        // ==========================================
        // DAVRANIŞ ÖNCELİK SIRASI
        // ==========================================

        // 1. Tutma - en yüksek öncelik
        if (handEntity.getGrabbedEntity() != null) {
            tickGrab();
            handEntity.tick();
            return;
        }

        // 2. Animasyon kilidi - devam eden animasyonu bitir (ATTACKING, PUSHING)
        if (handEntity.isAnimationLocked()) {
            // Animasyon devam ederken hedefe yönel ama pozisyon değiştirme
            AnimationState state = handEntity.getCurrentState();
            if (state == AnimationState.ATTACKING && attackTarget != null && !attackTarget.isDead()) {
                Location targetLoc = attackTarget.getLocation().add(0, 1.0, 0);
                Vector toTarget = MathUtil.direction(handEntity.getCenterLocation(), targetLoc);
                double targetYaw = Math.toDegrees(Math.atan2(-toTarget.getX(), toTarget.getZ()));
                handEntity.rotateTo(targetYaw, 0.5);
            } else if (state == AnimationState.SHOOTING_LIGHTNING) {
                // Sahibin kafasının üzerinde süzül ve onun baktığı yere bak
                Location aboveHead = owner.getLocation().add(0, 2.5, 0);
                handEntity.moveTo(aboveHead, 0.5);
                
                // Modelin yönü normalde ters olduğu için bakış açısını 180 derece çevirip, pitch'i negatif veriyoruz
                handEntity.rotateTo(owner.getLocation().getYaw(), 0.5);
                handEntity.setPitch(-owner.getLocation().getPitch());

                // Animasyonun belirli bir anında (örn: tam açıldığında) yıldırımı at
                if (handEntity.getAnimationTick() == 10) {
                    castLightning();
                }
            }
            handEntity.tick();
            return;
        }

        // 3. Animasyon bitti mi? Sonraki davranışa geç
        if (handEntity.isAnimationDone()) {
            AnimationState state = handEntity.getCurrentState();
            if (state == AnimationState.ATTACKING || state == AnimationState.PUSHING || state == AnimationState.SHOOTING_LIGHTNING) {
                // Animasyon bitti, IDLE'a geç
                handEntity.forceState(AnimationState.IDLE);
            }
        }

        // 4. Savunma
        if (threatEntity != null && defendTimer > 0) {
            tickDefend();
            handEntity.tick();
            return;
        }

        // 5. Saldırı (hedef varsa - cooldown olsa bile hedefe yakın kal)
        if (attackTarget != null) {
            tickAttack();
            handEntity.tick();
            return;
        }

        // 6. Takip / Boşta
        tickFollow();
        handEntity.tick();
    }

    // ===================
    // TAKİP DAVRANIŞI
    // ===================

    private void tickFollow() {
        Location basePos = getIdlePosition();
        Location handLoc = handEntity.getCenterLocation();
        Location ownerLoc = owner.getLocation();

        double distToBase = handLoc.distance(basePos);
        double distToOwner = handLoc.distance(ownerLoc);

        // Eğer çok uzaklaştıysa ışınlan
        if (distToOwner > TELEPORT_DISTANCE) {
            handEntity.setCenterLocation(basePos);
            wanderTarget = null;
            return;
        }

        // Eğer sahip uzaktaysa (hareket halindeyse) veya el temel pozisyondan uzaklaştıysa hızlıca takibe başla
        if (distToOwner > 8 || distToBase > 6) {
            wanderTarget = null;
            handEntity.setState(AnimationState.FOLLOWING);
            handEntity.moveTo(basePos, FAST_FOLLOW_SPEED);
            handEntity.rotateTo(ownerLoc.getYaw(), 0.15);
            return;
        }

        // Yakın mesafedeysek yapay zeka ile etrafta gezin (wander)
        wanderTimer--;

        // Hedef yoksa veya süre dolduysa yeni bir rastgele konum belirle
        if (wanderTarget == null || wanderTimer <= 0) {
            // Sahibin etrafında rastgele bir açı
            double randomAngle = Math.random() * Math.PI * 2;
            // 1.5 ile 3.5 blok arası mesafe
            double randomRadius = 1.5 + Math.random() * 2.0;
            
            double offsetX = Math.cos(randomAngle) * randomRadius;
            double offsetZ = Math.sin(randomAngle) * randomRadius;
            
            // Yüksekliği biraz rastgele dalgalandır (1.0 ile 2.0 arası)
            double heightOffset = 1.0 + Math.random();

            wanderTarget = ownerLoc.clone().add(offsetX, heightOffset, offsetZ);
            
            // 40 ila 100 tick arası o konumda/doğru gezin
            wanderTimer = 40 + (int)(Math.random() * 60);
        }

        double distToWander = handLoc.distance(wanderTarget);

        if (distToWander > 0.5) {
            handEntity.setState(AnimationState.FOLLOWING);
            // Gezinirken daha yavaş ve yumuşak hareket et
            handEntity.moveTo(wanderTarget, FOLLOW_SPEED * 0.6);
        } else {
            handEntity.setState(AnimationState.IDLE);
        }

        // Gezinirken sahibin etrafına veya sahibin baktığı yöne doğru bak
        // Eğlenceli bir detay: Handy arada sırada sahibine baksın
        if (wanderTimer % 30 < 15) {
            // Sahibine bak
            Vector toOwner = MathUtil.direction(handLoc, ownerLoc.clone().add(0, 1.5, 0));
            double targetYaw = Math.toDegrees(Math.atan2(-toOwner.getX(), toOwner.getZ()));
            handEntity.rotateTo(targetYaw, 0.1);
        } else {
            // Sahibin baktığı yöne bak
            handEntity.rotateTo(ownerLoc.getYaw(), 0.1);
        }
    }

    private Location getIdlePosition() {
        Location ownerLoc = owner.getLocation();
        double yawRad = Math.toRadians(ownerLoc.getYaw());
        double rightX = -Math.cos(yawRad) * FOLLOW_DISTANCE;
        double rightZ = Math.sin(yawRad) * FOLLOW_DISTANCE;

        double backX = Math.sin(yawRad) * 0.5;
        double backZ = Math.cos(yawRad) * 0.5;

        return ownerLoc.clone().add(rightX + backX, IDLE_HOVER_HEIGHT, rightZ + backZ);
    }

    // ===================
    // SAVUNMA DAVRANIŞI
    // ===================

    public void onOwnerAttacked(LivingEntity attacker) {
        // Tutma durumunda savunma yapma
        if (handEntity.getGrabbedEntity() != null) return;

        this.threatEntity = attacker;
        this.defendTimer = DEFEND_DURATION;
        handEntity.forceState(AnimationState.DEFENDING);
    }

    private void tickDefend() {
        defendTimer--;

        if (threatEntity == null || threatEntity.isDead() ||
            !threatEntity.getWorld().equals(owner.getWorld())) {
            endDefend();
            return;
        }

        // Tehdit ile sahip arasına gir
        Location interceptPos = getInterceptPosition();
        handEntity.moveTo(interceptPos, DEFEND_INTERCEPT_SPEED);

        // Tehdide doğru bak
        Location handLoc = handEntity.getCenterLocation();
        Vector toThreat = MathUtil.direction(handLoc, threatEntity.getLocation());
        double targetYaw = Math.toDegrees(Math.atan2(-toThreat.getX(), toThreat.getZ()));
        handEntity.rotateTo(targetYaw, 0.3);

        // İtme mesafesindeyse it
        double distToThreat = handLoc.distance(threatEntity.getLocation());
        if (distToThreat < ATTACK_RANGE && defendTimer > DEFEND_DURATION / 2) {
            pushEntity(threatEntity);
            handEntity.forceState(AnimationState.PUSHING);

            attackTarget = threatEntity;
            attackCooldown = 20; // İtme animasyonu bittikten sonra saldırsın
            endDefend();
        }

        if (defendTimer <= 0) {
            attackTarget = threatEntity;
            endDefend();
        }
    }

    private Location getInterceptPosition() {
        Location ownerLoc = owner.getLocation().add(0, 1.0, 0);
        Location threatLoc = threatEntity.getLocation().add(0, 1.0, 0);

        Vector direction = MathUtil.direction(ownerLoc, threatLoc);
        double distance = direction.length();
        if (distance < 0.1) return ownerLoc;
        Vector interceptPoint = direction.normalize().multiply(Math.min(distance * 0.7, distance - 1.0));

        return ownerLoc.clone().add(interceptPoint);
    }

    private void endDefend() {
        threatEntity = null;
        defendTimer = 0;
    }

    private void pushEntity(LivingEntity entity) {
        Location handLoc = handEntity.getCenterLocation();
        Vector pushDir = MathUtil.direction(handLoc, entity.getLocation()).normalize();
        pushDir.setY(0.4);
        pushDir.multiply(PUSH_FORCE);

        entity.setVelocity(pushDir);
        entity.damage(3.0);

        World world = entity.getWorld();
        world.playSound(entity.getLocation(), Sound.ENTITY_IRON_GOLEM_ATTACK, 1.0f, 0.8f);
        world.spawnParticle(Particle.CLOUD, entity.getLocation(), 15, 0.3, 0.3, 0.3, 0.1);
        world.spawnParticle(Particle.CRIT, entity.getLocation(), 10, 0.2, 0.2, 0.2, 0.1);
    }

    // ===================
    // SALDIRI DAVRANIŞI
    // ===================

    private void tickAttack() {
        if (attackTarget == null || attackTarget.isDead() ||
            !attackTarget.getWorld().equals(owner.getWorld())) {
            attackTarget = null;
            attackComboCount = 0;
            handEntity.forceState(AnimationState.IDLE);
            return;
        }

        double distToTarget = handEntity.getCenterLocation().distance(attackTarget.getLocation());

        if (distToTarget > 20) {
            attackTarget = null;
            attackComboCount = 0;
            handEntity.forceState(AnimationState.IDLE);
            return;
        }

        // Hedefe doğru hareket et
        Location targetLoc = attackTarget.getLocation().add(0, 1.0, 0);
        handEntity.moveTo(targetLoc, FAST_FOLLOW_SPEED);

        // Hedefe doğru bak
        Location handLoc = handEntity.getCenterLocation();
        Vector toTarget = MathUtil.direction(handLoc, targetLoc);
        double targetYaw = Math.toDegrees(Math.atan2(-toTarget.getX(), toTarget.getZ()));
        handEntity.rotateTo(targetYaw, 0.3);

        // Cooldown sırasında hedefe yakın kal ama vurma
        if (attackCooldown > 0) {
            // Saldırı bekleme - sadece takip et
            if (handEntity.getCurrentState() != AnimationState.ATTACKING &&
                handEntity.getCurrentState() != AnimationState.PUSHING) {
                handEntity.setState(AnimationState.FOLLOWING);
            }
            return;
        }

        // Saldırı menzilindeyse vur
        if (distToTarget < ATTACK_RANGE) {
            performAttack();
        }
    }

    private void performAttack() {
        if (attackTarget == null) return;

        // Saldırı animasyonunu başlat
        handEntity.forceState(AnimationState.ATTACKING);

        // Hasar ver
        attackTarget.damage(ATTACK_DAMAGE);

        // Geri itme
        Location handLoc = handEntity.getCenterLocation();
        Vector knockback = MathUtil.direction(handLoc, attackTarget.getLocation()).normalize();
        knockback.setY(0.3);
        knockback.multiply(0.8);
        attackTarget.setVelocity(attackTarget.getVelocity().add(knockback));

        // Efektler
        World world = attackTarget.getWorld();
        world.playSound(attackTarget.getLocation(), Sound.ENTITY_IRON_GOLEM_ATTACK, 1.2f, 1.0f);
        world.spawnParticle(Particle.CRIT, attackTarget.getLocation().add(0, 1, 0), 20, 0.3, 0.5, 0.3, 0.2);
        world.spawnParticle(Particle.CLOUD, attackTarget.getLocation().add(0, 1, 0), 8, 0.2, 0.2, 0.2, 0.05);

        attackComboCount++;
        attackCooldown = 20; // Animasyon (15 tick) + kısa bekleme

        if (attackComboCount >= MAX_COMBO) {
            attackComboCount = 0;
            attackCooldown = 45;
        }

        // Hedef öldüyse temizle
        if (attackTarget.isDead() || (attackTarget instanceof Player p && !p.isOnline())) {
            attackTarget = null;
            attackComboCount = 0;
        }
    }

    // ===================
    // TUTMA DAVRANIŞI
    // ===================

    private long lastGrabTime = 0;

    /**
     * Entity'yi zorla bırak - sol tık veya sağ tık ile tetiklenir.
     */
    public void forceReleaseGrab() {
        LivingEntity grabbed = handEntity.getGrabbedEntity();
        if (grabbed != null) {
            grabbed.setVelocity(new Vector(0, -0.5, 0));
            World world = grabbed.getWorld();
            world.playSound(grabbed.getLocation(), Sound.ENTITY_IRON_GOLEM_HURT, 0.8f, 1.2f);
        }
        handEntity.releaseGrabbedEntity();
        grabTimer = 0;
        liftTimer = 0;
        wanderTarget = null;
    }

    public void grabEntity(LivingEntity target) {
        if (target == null || target.equals(owner)) return;

        // Mevcut saldırı/savunmayı iptal et
        attackTarget = null;
        threatEntity = null;
        defendTimer = 0;
        attackCooldown = 0;

        handEntity.setGrabbedEntity(target);
        handEntity.forceState(AnimationState.GRABBING);
        grabTimer = 0;
        liftTimer = 0;
        wanderTarget = null; // Gezinmeyi durdur
        lastGrabTime = System.currentTimeMillis();
    }

    private void tickGrab() {
        LivingEntity grabbed = handEntity.getGrabbedEntity();
        if (grabbed == null || !grabbed.isValid() || grabbed.isDead() || (grabbed instanceof Player p && !p.isOnline())) {
            handEntity.releaseGrabbedEntity();
            grabTimer = 0;
            liftTimer = 0;
            return;
        }

        AnimationState state = handEntity.getCurrentState();
        
        double eyeHeight = grabbed.getEyeHeight();
        Location targetHeadLoc = grabbed.getLocation().add(0, eyeHeight + 0.2, 0);
        Location handLoc = handEntity.getCenterLocation();

        if (state == AnimationState.GRABBING) {
            // Hedefin kafasına doğru hızla git
            handEntity.moveTo(targetHeadLoc, FAST_FOLLOW_SPEED * 1.5);

            // Hedefe doğru bak
            Vector toTarget = MathUtil.direction(handLoc, targetHeadLoc);
            if (toTarget.lengthSquared() > 0.01) {
                double targetYaw = Math.toDegrees(Math.atan2(-toTarget.getX(), toTarget.getZ()));
                handEntity.rotateTo(targetYaw, 0.4);
            }

            grabTimer++;
            double distance = handLoc.distance(targetHeadLoc);

            // El hedefe yeterince yaklaştıysa veya belli bir süre geçtiyse kaldırmaya başla
            if ((distance < 0.8 && grabTimer > 10) || grabTimer > 40) {
                handEntity.forceState(AnimationState.LIFTING);
            }
        }

        if (state == AnimationState.LIFTING) {
            liftTimer++;

            // Telekinezi - sahibin baktığı yöne doğru hareket ettir
            Vector lookDir = owner.getLocation().getDirection();
            double telekinesisDistance = 6.0; // Sahibinden ne kadar uzakta tutacağı
            Location targetPos = owner.getEyeLocation().add(lookDir.multiply(telekinesisDistance));

            // Eli hedef pozisyona yumuşak taşı
            handEntity.moveTo(targetPos, 0.6);

            // Varlığı parmak uçlarının kavrama noktasında tut (avuç merkezi değil!)
            Location gripPoint = handEntity.getGripPoint();
            if (gripPoint == null) gripPoint = handEntity.getCenterLocation();
            Location entityHoldPos = gripPoint.clone().add(0, -eyeHeight * 0.5, 0);
            grabbed.teleport(entityHoldPos);
            grabbed.setVelocity(new Vector(0, 0.08, 0)); // Düşmeyi engelle
            grabbed.setFallDistance(0);

            // Sahibin baktığı yöne dönsün
            handEntity.rotateTo(owner.getLocation().getYaw(), 0.3);

            // Efektler
            if (liftTimer % 10 == 0) {
                World world = grabbed.getWorld();
                world.spawnParticle(Particle.CLOUD, grabbed.getLocation(), 3, 0.2, 0.1, 0.2, 0.02);
            }
        }
    }

    public boolean releaseGrab() {
        if (System.currentTimeMillis() - lastGrabTime < 500) return false; // 0.5 saniye geçmeden bırakma

        LivingEntity grabbed = handEntity.getGrabbedEntity();
        if (grabbed != null) {
            grabbed.setVelocity(new Vector(0, -0.5, 0));
            World world = grabbed.getWorld();
            world.playSound(grabbed.getLocation(), Sound.ENTITY_IRON_GOLEM_HURT, 0.8f, 1.2f);
        }
        handEntity.releaseGrabbedEntity();
        grabTimer = 0;
        liftTimer = 0;
        wanderTarget = null; // Bırakıldıktan sonra yumuşak bir gezinmeye dönmesi için sıfırla
        return true;
    }

    // ===================
    // GETTER / SETTER
    // ===================

    public Player getOwner() {
        return owner;
    }

    public void setOwner(Player owner) {
        this.owner = owner;
    }

    public LivingEntity getAttackTarget() {
        return attackTarget;
    }

    public void setAttackTarget(LivingEntity target) {
        this.attackTarget = target;
        this.attackComboCount = 0;
    }

    public boolean isGrabbing() {
        return handEntity.getGrabbedEntity() != null;
    }

    public boolean isDefending() {
        return threatEntity != null && defendTimer > 0;
    }

    public boolean isAttacking() {
        return attackTarget != null;
    }

    // ===================
    // YILDIRIM YETENEĞİ
    // ===================

    public void triggerLightning() {
        // Mevcut saldırı/tutmayı iptal et (opsiyonel)
        if (isGrabbing()) return; 

        handEntity.forceState(AnimationState.SHOOTING_LIGHTNING);
    }

    private void castLightning() {
        if (owner == null) return;

        // Baktığı yeri bul (maks 30 blok)
        org.bukkit.block.Block targetBlock = owner.getTargetBlock((java.util.Set<org.bukkit.Material>) null, 30);
        if (targetBlock != null) {
            org.bukkit.Location targetLoc = targetBlock.getLocation();
            
            // Görsel efektler
            org.bukkit.World world = owner.getWorld();
            world.strikeLightning(targetLoc);
            
            // Elin ucundan partikül
            org.bukkit.Location handFront = handEntity.getHandFront();
            if (handFront != null) {
                world.spawnParticle(org.bukkit.Particle.END_ROD, handFront, 10, 0.2, 0.2, 0.2, 0.1);
            }
        }
    }
}
