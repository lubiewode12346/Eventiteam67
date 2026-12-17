package pl.mc.eventitems;

/**
 * Typy zdolności. Nowy typ: dopisz tu wartość, obsłuż ją w AbilityManager
 * i opisz pola w config.yml.
 */
public enum AbilityType {
    /** Po trafieniu nakłada Slowness (duration-seconds, amplifier). */
    SLOW_ON_HIT,
    /** Po trafieniu leczy atakującego o value * zadane obrażenia. */
    LIFESTEAL,
    /** Po trafieniu zamraża wroga w miejscu, także w powietrzu (duration-seconds). */
    FREEZE_ON_HIT,
    /** Po trafieniu stawia pajęczyny width x length wokół wroga, znikają po duration-seconds. */
    WEB_ON_HIT,
    /** Po trafieniu zamyka atakującego i wroga w klatce width x length na duration-seconds. */
    CAGE_ON_HIT,
    /** Po trafieniu uderza piorunem w wroga: damage (HP), najwyżej raz na cooldown-seconds. */
    LIGHTNING_ON_HIT,
    /** Po prawym kliku uderza piorunem w celowany cel: damage (HP) i zamrożenie (duration-seconds). */
    LIGHTNING_ON_USE,
    /** Po prawym kliku daje efekt graczowi (effect, duration-seconds, amplifier). */
    POTION_ON_USE
}
