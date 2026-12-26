package com.ahin042.exitcoderoast.message

import java.time.LocalTime
import kotlin.random.Random

/** What went wrong, with the details needed to choose a fitting roast. */
sealed interface Failure {
    data object Run : Failure

    data object Build : Failure

    /** [result] is null when the test counts are unknown. */
    data class Test(val result: TestResult?) : Failure

    /** An error logged by a server that keeps running. [status] is null when no HTTP status was found. */
    data class Console(val status: Int?) : Failure
}

/** Chooses roasts and never returns the same one twice in a row. */
class RoastPicker(
    private val load: (RoastCategory) -> List<Roast> = RoastLoader().let { loader -> { loader.load(it) } },
    private val random: Random = Random.Default,
    private val now: () -> LocalTime = LocalTime::now,
) {
    private var last: Roast? = null

    /** [streak] is the number of failures in a row, including this one. Console errors ignore it. */
    @Synchronized
    fun pickFailure(failure: Failure, streak: Int): String {
        val roast = pickStreak(failure, streak)
            ?: pickNight(failure)
            ?: pickFrom(regularRoasts(failure))
        val text = show(roast)
        val result = (failure as? Failure.Test)?.result ?: return text
        return text
            .replace("{total}", result.total.toString())
            .replace("{failed}", result.failed.toString())
            .replace("{passed}", result.passed.toString())
    }

    @Synchronized
    fun pickSuccess(): String = show(pickFrom(load(RoastCategory.SUCCESS)))

    private fun pickStreak(failure: Failure, streak: Int): Roast? {
        if (failure is Failure.Console) return null
        return load(RoastCategory.STREAK).withTags(setOf(streak.toString())).withoutLast().randomOrNull(random)
    }

    private fun pickNight(failure: Failure): Roast? {
        if (failure is Failure.Console && consoleRoasts(failure).isEmpty()) return null
        if (now().hour >= NIGHT_END_HOUR || random.nextInt(NIGHT_ODDS) != 0) return null
        return load(RoastCategory.NIGHT).withoutLast().randomOrNull(random)
    }

    private fun regularRoasts(failure: Failure): List<Roast> {
        val specific = when (failure) {
            Failure.Run -> load(RoastCategory.RUN)
            Failure.Build -> load(RoastCategory.BUILD)
            is Failure.Test -> testRoasts(failure)
            is Failure.Console -> consoleRoasts(failure)
        }
        return specific + load(RoastCategory.COMMON)
    }

    private fun testRoasts(failure: Failure.Test): List<Roast> {
        val tags = failure.result?.let(RoastCondition::tagsFor).orEmpty()
        return load(RoastCategory.TEST).filter { it.condition == null || it.condition in tags }
    }

    private fun consoleRoasts(failure: Failure.Console): List<Roast> =
        load(RoastCategory.CONSOLE).withTags(setOfNotNull(failure.status?.toString()))

    private fun pickFrom(roasts: List<Roast>): Roast = roasts.withoutLast().ifEmpty { roasts }.random(random)

    private fun show(roast: Roast): String {
        last = roast
        return roast.text
    }

    private fun List<Roast>.withTags(tags: Set<String>) = filter { it.condition in tags }

    private fun List<Roast>.withoutLast() = filter { it != last }

    private companion object {
        const val NIGHT_END_HOUR = 6
        const val NIGHT_ODDS = 3
    }
}
