package com.h2ocompanion.app.domain

import java.time.LocalDate

object DailyTips {
    private val tips = listOf(
        "Start the day with a glass of water. It is an easy way to anchor a new habit.",
        "Keep a refillable bottle where you can see it. Visibility makes sipping more likely.",
        "Pair water with something you already do: coffee, meals, or an afternoon break.",
        "A quick sip after every bathroom visit is a simple way to top up.",
        "Foods such as soup, fruit, and vegetables also contribute to your fluid intake.",
        "During hot weather, drink regularly rather than waiting until you feel very thirsty.",
        "For longer exercise, plan fluids before, during, and after the session.",
        "Pale straw-coloured urine is a useful everyday hydration clue for most people.",
        "If plain water is unappealing, try sparkling water, herbal tea, or water with lemon.",
        "Alcohol can increase fluid loss. Alternate alcoholic drinks with water.",
        "Coffee and tea still count toward fluids for most people. The caffeine dose matters.",
        "Sip steadily through the day instead of trying to catch up all at once.",
        "Set a reminder only as often as it helps. Too many alerts can become background noise.",
        "A water bottle by your desk removes one decision from your day.",
        "During illness with vomiting or diarrhoea, fluid needs can rise quickly. Seek medical advice if unsure.",
        "Older adults may feel thirst less strongly, so regular drinks can be especially useful.",
        "If you are pregnant, breastfeeding, or managing a medical condition, ask a clinician about your needs.",
        "Sports drinks are mainly useful for long, sweaty exercise. Water is enough for most everyday activity.",
        "Hydration is not a competition. Aim for steady, comfortable habits.",
        "Thirst, urine colour, energy, and your own routine are all useful signals to check in with.",
        "Very large amounts of water in a short time can be dangerous. Spread drinks out.",
        "Make the last part of the evening gentle: sip if thirsty without forcing extra water before bed.",
        "A glass of water with a meal is an easy default that adds up over the week.",
        "Celebrate small wins. Consistency matters more than a perfect day.",
    )

    fun forDate(date: LocalDate): String {
        val index = Math.floorMod(date.toEpochDay(), tips.size.toLong()).toInt()
        return tips[index]
    }
}
