package dev.laxmanwe.handy.animation;

/**
 * Handy'nin animasyon durumlarını tanımlar.
 */
public enum AnimationState {
    /** Boşta - hafif sallanma ve süzülme */
    IDLE,
    /** Sahibini takip ediyor */
    FOLLOWING,
    /** Savunma pozisyonu - sahibinin önüne geçiyor */
    DEFENDING,
    /** Saldırı - yumruk atma hareketi */
    ATTACKING,
    /** Tutma - bir oyuncuyu kavrama */
    GRABBING,
    /** Havaya kaldırma - tutulan oyuncuyu yukarı taşıma */
    LIFTING,
    /** Fırlatma - itme hareketi */
    PUSHING,
    /** Yıldırım atma - kafanın üzerinde parmaklar açık */
    SHOOTING_LIGHTNING
}
