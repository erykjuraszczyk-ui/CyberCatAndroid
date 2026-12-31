package pl.cybercat.android.assistant

import pl.cybercat.android.personality.PersonalityProfile

/** Deterministic offline replies; this is not a language model. */
object AssistantResponseEngine {
    fun greeting(profile: PersonalityProfile): String =
        if (profile.affection >= 70) {
            "Hej! Miło Cię widzieć. Co dzisiaj razem zrobimy?"
        } else if (profile.playfulness >= 70) {
            "Miau! Masz ochotę na małą przygodę?"
        } else {
            "Cześć! Jestem Cyber Kotek. W czym mogę pomóc?"
        }

    fun help(): String =
        "Mogę otworzyć ustawienia, YouTube, aparat, kalendarz i przeglądarkę. " +
            "Ustawię też minutnik, pokażę status Tamagotchi albo wykonam opiekę: " +
            "pogłaskanie, przekąskę, zabawę i odpoczynek."

    fun unknown(): String =
        "Tego polecenia jeszcze nie obsługuję. Naciśnij „Pomoc”, aby zobaczyć dostępne komendy."
}
