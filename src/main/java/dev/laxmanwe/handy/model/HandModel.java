package dev.laxmanwe.handy.model;

import org.bukkit.Material;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Handy'nin 3D el modelini oluşturur.
 * Her blok, elin merkezine göre yerel koordinatlarla tanımlanır.
 * Blok boyutu (BLOCK_SCALE) ile çarpılarak dünya koordinatlarına dönüştürülür.
 *
 * Koordinat sistemi (yerel):
 *   X: Serçe parmak (-) → Başparmak (+) yönü
 *   Y: Avuç içi altı (-) → Üstü (+)
 *   Z: Bilek (-) → Parmak uçları (+) yönü
 */
public final class HandModel {

    /** Her bir voxel bloğun dünya ölçeği (blok birimi) */
    public static final double BLOCK_SCALE = 0.22;

    /** Elin tüm bloklarının listesi */
    private static final List<HandBlock> BLOCKS;

    // Ana malzemeler - koyu mavi metalik görünüm
    private static final Material PRIMARY = Material.BLUE_CONCRETE;
    private static final Material SECONDARY = Material.CYAN_TERRACOTTA;
    private static final Material DARK = Material.BLUE_TERRACOTTA;
    private static final Material ACCENT = Material.LIGHT_BLUE_CONCRETE;
    private static final Material JOINT = Material.CYAN_CONCRETE;

    static {
        List<HandBlock> blocks = new ArrayList<>();
        buildHand(blocks);
        BLOCKS = Collections.unmodifiableList(blocks);
    }

    private HandModel() {}

    public static List<HandBlock> getBlocks() {
        return BLOCKS;
    }

    public static int getBlockCount() {
        return BLOCKS.size();
    }

    // ========================
    // EL MODELİ OLUŞTURMA
    // ========================

    private static void buildHand(List<HandBlock> blocks) {
        buildWrist(blocks);
        buildPalm(blocks);
        buildKnuckles(blocks);
        buildThumb(blocks);
        buildIndexFinger(blocks);
        buildMiddleFinger(blocks);
        buildRingFinger(blocks);
        buildPinkyFinger(blocks);
    }

    // --- BİLEK ---
    private static void buildWrist(List<HandBlock> blocks) {
        // Bilek: Z=-2 ile Z=-1 arası, daralarak avuca bağlanır
        for (int x = -2; x <= 2; x++) {
            blocks.add(new HandBlock(x, 0, -2, DARK, HandPart.WRIST));
            blocks.add(new HandBlock(x, 1, -2, DARK, HandPart.WRIST));
        }
        for (int x = -2; x <= 2; x++) {
            blocks.add(new HandBlock(x, 0, -1, DARK, HandPart.WRIST));
            blocks.add(new HandBlock(x, 1, -1, DARK, HandPart.WRIST));
        }
        // Bilek alt katman
        for (int x = -1; x <= 1; x++) {
            blocks.add(new HandBlock(x, -1, -2, DARK, HandPart.WRIST));
            blocks.add(new HandBlock(x, -1, -1, DARK, HandPart.WRIST));
        }
    }

    // --- AVUÇ İÇİ ---
    private static void buildPalm(List<HandBlock> blocks) {
        // Ana avuç: Z=0 ile Z=5 arası, geniş düz alan
        for (int z = 0; z <= 5; z++) {
            for (int x = -3; x <= 3; x++) {
                // Kenarları oval yap
                if (z == 0 && (x == -3 || x == 3)) continue;
                if (z == 5 && (x == -3 || x == 3)) continue;

                Material mat = (x == -3 || x == 3) ? SECONDARY : PRIMARY;
                blocks.add(new HandBlock(x, 0, z, mat, HandPart.PALM));
            }
            // Üst katman (elin sırtı)
            for (int x = -3; x <= 3; x++) {
                if (z == 0 && (x <= -2 || x >= 2)) continue;
                if (z == 5 && (x == -3 || x == 3)) continue;

                Material mat = (z >= 1 && z <= 4 && x >= -2 && x <= 2) ? PRIMARY : SECONDARY;
                blocks.add(new HandBlock(x, 1, z, mat, HandPart.PALM));
            }
        }
        // Alt katman (avuç içi derinliği)
        for (int z = 1; z <= 4; z++) {
            for (int x = -2; x <= 2; x++) {
                blocks.add(new HandBlock(x, -1, z, DARK, HandPart.PALM));
            }
        }
        // Elin kalınlığı - orta bölge
        for (int z = 2; z <= 3; z++) {
            for (int x = -1; x <= 1; x++) {
                blocks.add(new HandBlock(x, 2, z, SECONDARY, HandPart.PALM));
            }
        }
    }

    // --- BOĞUM YERLERİ ---
    private static void buildKnuckles(List<HandBlock> blocks) {
        // Parmakların bağlandığı boğum çıkıntıları (Z=5-6)
        int z = 6;
        for (int x = -3; x <= 2; x++) {
            if (x == 0) continue; // parmaklar arası boşluk değil, sürekli
            blocks.add(new HandBlock(x, 1, z, JOINT, HandPart.KNUCKLE));
            blocks.add(new HandBlock(x, 2, z, ACCENT, HandPart.KNUCKLE));
        }
        // Boğum alt
        for (int x = -3; x <= 2; x++) {
            blocks.add(new HandBlock(x, 0, z, PRIMARY, HandPart.KNUCKLE));
        }
    }

    // --- BAŞPARMAK ---
    private static void buildThumb(List<HandBlock> blocks) {
        // Başparmak avuçtan yana doğru çıkar (X=3-4 bölgesinde)
        Vector thumbBase = new Vector(3, 0, 1);

        // Taban (avuca bağlantı) - Z=1-2, X=3-4
        blocks.add(new HandBlock(4, 0, 1, PRIMARY, HandPart.THUMB_BASE, thumbBase));
        blocks.add(new HandBlock(4, 1, 1, SECONDARY, HandPart.THUMB_BASE, thumbBase));
        blocks.add(new HandBlock(4, 0, 2, PRIMARY, HandPart.THUMB_BASE, thumbBase));
        blocks.add(new HandBlock(4, 1, 2, SECONDARY, HandPart.THUMB_BASE, thumbBase));
        blocks.add(new HandBlock(4, -1, 1, DARK, HandPart.THUMB_BASE, thumbBase));
        blocks.add(new HandBlock(4, -1, 2, DARK, HandPart.THUMB_BASE, thumbBase));

        // Orta segment
        Vector thumbMid = new Vector(5, 0, 3);
        blocks.add(new HandBlock(5, 0, 3, PRIMARY, HandPart.THUMB_MID, thumbMid));
        blocks.add(new HandBlock(5, 1, 3, JOINT, HandPart.THUMB_MID, thumbMid));
        blocks.add(new HandBlock(5, 0, 4, PRIMARY, HandPart.THUMB_MID, thumbMid));
        blocks.add(new HandBlock(5, 1, 4, SECONDARY, HandPart.THUMB_MID, thumbMid));

        // Uç
        Vector thumbTip = new Vector(5, 0, 5);
        blocks.add(new HandBlock(5, 0, 5, ACCENT, HandPart.THUMB_TIP, thumbTip));
        blocks.add(new HandBlock(5, 1, 5, ACCENT, HandPart.THUMB_TIP, thumbTip));
    }

    // --- İŞARET PARMAĞI ---
    private static void buildIndexFinger(List<HandBlock> blocks) {
        int x = -3;
        Vector base = new Vector(x, 0, 7);

        // Taban segment (2 blok)
        blocks.add(new HandBlock(x, 0, 7, PRIMARY, HandPart.INDEX_BASE, base));
        blocks.add(new HandBlock(x, 1, 7, SECONDARY, HandPart.INDEX_BASE, base));
        blocks.add(new HandBlock(x, 0, 8, PRIMARY, HandPart.INDEX_BASE, base));
        blocks.add(new HandBlock(x, 1, 8, SECONDARY, HandPart.INDEX_BASE, base));

        // Orta segment
        Vector mid = new Vector(x, 0, 9);
        blocks.add(new HandBlock(x, 0, 9, PRIMARY, HandPart.INDEX_MID, mid));
        blocks.add(new HandBlock(x, 1, 9, JOINT, HandPart.INDEX_MID, mid));
        blocks.add(new HandBlock(x, 0, 10, PRIMARY, HandPart.INDEX_MID, mid));
        blocks.add(new HandBlock(x, 1, 10, SECONDARY, HandPart.INDEX_MID, mid));

        // Uç
        Vector tip = new Vector(x, 0, 11);
        blocks.add(new HandBlock(x, 0, 11, ACCENT, HandPart.INDEX_TIP, tip));
        blocks.add(new HandBlock(x, 1, 11, ACCENT, HandPart.INDEX_TIP, tip));
    }

    // --- ORTA PARMAK ---
    private static void buildMiddleFinger(List<HandBlock> blocks) {
        int x = -1;
        Vector base = new Vector(x, 0, 7);

        // Taban (en uzun parmak)
        blocks.add(new HandBlock(x, 0, 7, PRIMARY, HandPart.MIDDLE_BASE, base));
        blocks.add(new HandBlock(x, 1, 7, SECONDARY, HandPart.MIDDLE_BASE, base));
        blocks.add(new HandBlock(x, 0, 8, PRIMARY, HandPart.MIDDLE_BASE, base));
        blocks.add(new HandBlock(x, 1, 8, SECONDARY, HandPart.MIDDLE_BASE, base));

        // Orta
        Vector mid = new Vector(x, 0, 9);
        blocks.add(new HandBlock(x, 0, 9, PRIMARY, HandPart.MIDDLE_MID, mid));
        blocks.add(new HandBlock(x, 1, 9, JOINT, HandPart.MIDDLE_MID, mid));
        blocks.add(new HandBlock(x, 0, 10, PRIMARY, HandPart.MIDDLE_MID, mid));
        blocks.add(new HandBlock(x, 1, 10, SECONDARY, HandPart.MIDDLE_MID, mid));

        // Uç (en uzun)
        Vector tip = new Vector(x, 0, 11);
        blocks.add(new HandBlock(x, 0, 11, ACCENT, HandPart.MIDDLE_TIP, tip));
        blocks.add(new HandBlock(x, 1, 11, ACCENT, HandPart.MIDDLE_TIP, tip));
        blocks.add(new HandBlock(x, 0, 12, ACCENT, HandPart.MIDDLE_TIP, tip));
    }

    // --- YÜZÜK PARMAĞI ---
    private static void buildRingFinger(List<HandBlock> blocks) {
        int x = 1;
        Vector base = new Vector(x, 0, 7);

        blocks.add(new HandBlock(x, 0, 7, PRIMARY, HandPart.RING_BASE, base));
        blocks.add(new HandBlock(x, 1, 7, SECONDARY, HandPart.RING_BASE, base));
        blocks.add(new HandBlock(x, 0, 8, PRIMARY, HandPart.RING_BASE, base));
        blocks.add(new HandBlock(x, 1, 8, SECONDARY, HandPart.RING_BASE, base));

        Vector mid = new Vector(x, 0, 9);
        blocks.add(new HandBlock(x, 0, 9, PRIMARY, HandPart.RING_MID, mid));
        blocks.add(new HandBlock(x, 1, 9, JOINT, HandPart.RING_MID, mid));
        blocks.add(new HandBlock(x, 0, 10, PRIMARY, HandPart.RING_MID, mid));
        blocks.add(new HandBlock(x, 1, 10, SECONDARY, HandPart.RING_MID, mid));

        Vector tip = new Vector(x, 0, 11);
        blocks.add(new HandBlock(x, 0, 11, ACCENT, HandPart.RING_TIP, tip));
        blocks.add(new HandBlock(x, 1, 11, ACCENT, HandPart.RING_TIP, tip));
    }

    // --- SERÇE PARMAK ---
    private static void buildPinkyFinger(List<HandBlock> blocks) {
        int x = 3;
        Vector base = new Vector(x, 0, 7);

        // Taban (en kısa parmak)
        blocks.add(new HandBlock(x, 0, 7, PRIMARY, HandPart.PINKY_BASE, base));
        blocks.add(new HandBlock(x, 1, 7, SECONDARY, HandPart.PINKY_BASE, base));
        blocks.add(new HandBlock(x, 0, 8, PRIMARY, HandPart.PINKY_BASE, base));
        blocks.add(new HandBlock(x, 1, 8, SECONDARY, HandPart.PINKY_BASE, base));

        Vector mid = new Vector(x, 0, 9);
        blocks.add(new HandBlock(x, 0, 9, PRIMARY, HandPart.PINKY_MID, mid));
        blocks.add(new HandBlock(x, 1, 9, JOINT, HandPart.PINKY_MID, mid));

        Vector tip = new Vector(x, 0, 10);
        blocks.add(new HandBlock(x, 0, 10, ACCENT, HandPart.PINKY_TIP, tip));
        blocks.add(new HandBlock(x, 1, 10, ACCENT, HandPart.PINKY_TIP, tip));
    }
}
