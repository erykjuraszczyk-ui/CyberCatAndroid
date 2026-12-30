package pl.cybercat.android.behavior

/**
 * Canonical emotion catalog for Cyber Cat.
 *
 * Asset path convention:
 * app/src/main/assets/cybercat/emotions/<assetFile>
 */
enum class EmotionCategory {
    POSITIVE,
    SOCIAL,
    COGNITIVE,
    NEGATIVE,
    ENERGY
}

enum class CatEmotion(
    val labelPl: String,
    val assetFile: String,
    val category: EmotionCategory,
    val defaultDurationMs: Long
) {
    JOY("Radość", "01_joy.png", EmotionCategory.POSITIVE, 1800),
    SADNESS("Smutek", "02_sadness.png", EmotionCategory.NEGATIVE, 2400),
    ANGER("Złość", "03_anger.png", EmotionCategory.NEGATIVE, 1800),
    FEAR("Strach", "04_fear.png", EmotionCategory.NEGATIVE, 1800),
    CALM("Spokój", "05_calm.png", EmotionCategory.ENERGY, 0),
    DETERMINATION("Determinacja", "06_determination.png", EmotionCategory.POSITIVE, 2200),
    EMBARRASSMENT("Zakłopotanie", "07_embarrassment.png", EmotionCategory.SOCIAL, 2000),
    AMAZEMENT("Zachwyt", "08_amazement.png", EmotionCategory.POSITIVE, 2200),
    PRIDE("Duma", "09_pride.png", EmotionCategory.POSITIVE, 2000),
    SHAME("Wstyd", "10_shame.png", EmotionCategory.NEGATIVE, 2200),
    BOREDOM("Nuda", "11_boredom.png", EmotionCategory.ENERGY, 2600),
    EXCITEMENT("Podekscytowanie", "12_excitement.png", EmotionCategory.POSITIVE, 1800),
    SURPRISE("Zaskoczenie", "13_surprise.png", EmotionCategory.POSITIVE, 1400),
    LOVE("Miłość", "14_love.png", EmotionCategory.SOCIAL, 2400),
    CURIOSITY("Ciekawość", "15_curiosity.png", EmotionCategory.COGNITIVE, 2000),
    SLEEPINESS("Senność", "16_sleepiness.png", EmotionCategory.ENERGY, 3000),

    GRATITUDE("Wdzięczność", "17_gratitude.png", EmotionCategory.SOCIAL, 2400),
    TRUST("Zaufanie", "18_trust.png", EmotionCategory.SOCIAL, 2400),
    TENDERNESS("Czułość", "19_tenderness.png", EmotionCategory.SOCIAL, 2400),
    AMUSEMENT("Rozbawienie", "20_amusement.png", EmotionCategory.POSITIVE, 1800),
    MISCHIEF("Figlarność", "21_mischief.png", EmotionCategory.POSITIVE, 2000),
    SHYNESS("Nieśmiałość", "22_shyness.png", EmotionCategory.SOCIAL, 2200),
    FRUSTRATION("Frustracja", "23_frustration.png", EmotionCategory.NEGATIVE, 1800),
    IRRITATION("Irytacja", "24_irritation.png", EmotionCategory.NEGATIVE, 1600),
    UNCERTAINTY("Niepewność", "25_uncertainty.png", EmotionCategory.COGNITIVE, 2200),
    CONFUSION("Zagubienie", "26_confusion.png", EmotionCategory.COGNITIVE, 2200),
    FOCUS("Skupienie", "27_focus.png", EmotionCategory.COGNITIVE, 2400),
    ANTICIPATION("Oczekiwanie", "28_anticipation.png", EmotionCategory.COGNITIVE, 2200),
    IMPATIENCE("Zniecierpliwienie", "29_impatience.png", EmotionCategory.NEGATIVE, 1800),
    RELIEF("Ulga", "30_relief.png", EmotionCategory.POSITIVE, 2200),
    LONGING("Tęsknota", "31_longing.png", EmotionCategory.SOCIAL, 2600),
    COMPASSION("Współczucie", "32_compassion.png", EmotionCategory.SOCIAL, 2400);

    val assetPath: String
        get() = "cybercat/emotions/$assetFile"
}
