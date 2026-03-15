package dev.laxmanwe.handy.util;

import org.bukkit.Location;
import org.bukkit.util.Vector;

public final class MathUtil {

    private MathUtil() {}

    /**
     * 3D vektörü yaw ve pitch açılarına göre döndürür.
     * El'in tüm bloklarını sahibinin bakış yönüne göre döndürmek için kullanılır.
     */
    public static Vector rotateAroundY(Vector v, double angleRad) {
        double cos = Math.cos(angleRad);
        double sin = Math.sin(angleRad);
        double x = v.getX() * cos - v.getZ() * sin;
        double z = v.getX() * sin + v.getZ() * cos;
        return new Vector(x, v.getY(), z);
    }

    public static Vector rotateAroundX(Vector v, double angleRad) {
        double cos = Math.cos(angleRad);
        double sin = Math.sin(angleRad);
        double y = v.getY() * cos - v.getZ() * sin;
        double z = v.getY() * sin + v.getZ() * cos;
        return new Vector(v.getX(), y, z);
    }

    public static Vector rotateAroundZ(Vector v, double angleRad) {
        double cos = Math.cos(angleRad);
        double sin = Math.sin(angleRad);
        double x = v.getX() * cos - v.getY() * sin;
        double y = v.getX() * sin + v.getY() * cos;
        return new Vector(x, y, v.getZ());
    }

    /**
     * Yaw (derece) ve pitch (derece) kullanarak bir vektörü döndürür.
     * El bloklarının dünya pozisyonlarını hesaplamak için temel fonksiyon.
     */
    public static Vector rotate(Vector local, double yawDeg, double pitchDeg) {
        double yawRad = Math.toRadians(-yawDeg);
        double pitchRad = Math.toRadians(-pitchDeg);

        Vector rotated = rotateAroundX(local, pitchRad);
        rotated = rotateAroundY(rotated, yawRad);
        return rotated;
    }

    /**
     * Parmak kıvrılma animasyonu için - bir noktayı belirli bir eklem etrafında döndürür.
     */
    public static Vector rotateAroundPoint(Vector point, Vector pivot, Vector axis, double angleRad) {
        Vector relative = point.clone().subtract(pivot);
        Vector rotated = rodriguesRotation(relative, axis, angleRad);
        return rotated.add(pivot);
    }

    /**
     * Rodrigues döndürme formülü - herhangi bir eksen etrafında döndürme.
     */
    public static Vector rodriguesRotation(Vector v, Vector axis, double angleRad) {
        Vector k = axis.clone().normalize();
        double cos = Math.cos(angleRad);
        double sin = Math.sin(angleRad);

        // v*cos + (k x v)*sin + k*(k.v)*(1-cos)
        Vector term1 = v.clone().multiply(cos);
        Vector term2 = k.clone().crossProduct(v).multiply(sin);
        Vector term3 = k.clone().multiply(k.dot(v) * (1.0 - cos));

        return term1.add(term2).add(term3);
    }

    /**
     * İki değer arasında yumuşak geçiş (lerp).
     */
    public static double lerp(double a, double b, double t) {
        return a + (b - a) * Math.clamp(t, 0.0, 1.0);
    }

    public static Vector lerp(Vector a, Vector b, double t) {
        t = Math.clamp(t, 0.0, 1.0);
        return new Vector(
            lerp(a.getX(), b.getX(), t),
            lerp(a.getY(), b.getY(), t),
            lerp(a.getZ(), b.getZ(), t)
        );
    }

    /**
     * Smooth step interpolasyon - daha doğal hareket için.
     */
    public static double smoothStep(double t) {
        t = Math.clamp(t, 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    /**
     * İki açı arasında en kısa yoldan interpolasyon (derece).
     */
    public static double lerpAngle(double a, double b, double t) {
        double diff = ((b - a) % 360 + 540) % 360 - 180;
        return a + diff * Math.clamp(t, 0.0, 1.0);
    }

    /**
     * Bir lokasyondan diğerine yön vektörü hesapla.
     */
    public static Vector direction(Location from, Location to) {
        return to.toVector().subtract(from.toVector());
    }

    /**
     * Yatay mesafe (Y ekseni hariç).
     */
    public static double horizontalDistance(Location a, Location b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }
}
