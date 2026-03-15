package dev.laxmanwe.handy.model;

import org.bukkit.Material;
import org.bukkit.util.Vector;

/**
 * Elin tek bir bloğunu temsil eder.
 * localPos: El merkezine göre yerel koordinat (ölçeklenmemiş).
 * material: Bloğun malzeme tipi.
 * part: Bloğun ait olduğu el parçası (animasyon için).
 */
public class HandBlock {

    private final Vector localPos;
    private final Material material;
    private final HandPart part;
    private final Vector jointPivot; // Parmak kıvrılma noktası

    public HandBlock(double x, double y, double z, Material material, HandPart part, Vector jointPivot) {
        this.localPos = new Vector(x, y, z);
        this.material = material;
        this.part = part;
        this.jointPivot = jointPivot != null ? jointPivot.clone() : null;
    }

    public HandBlock(double x, double y, double z, Material material, HandPart part) {
        this(x, y, z, material, part, null);
    }

    public Vector getLocalPos() {
        return localPos.clone();
    }

    public Material getMaterial() {
        return material;
    }

    public HandPart getPart() {
        return part;
    }

    public Vector getJointPivot() {
        return jointPivot != null ? jointPivot.clone() : null;
    }

    public boolean hasJoint() {
        return jointPivot != null;
    }
}
