package dev.justinsmith.bellcrush.acceptance

import dev.justinsmith.bellcrush.fixtures.DAMAGED_EXPORT
import dev.justinsmith.bellcrush.fixtures.MORE_EQUIPMENT_EXPORT
import dev.justinsmith.bellcrush.fixtures.SCHEMA_17_EXPORT
import dev.justinsmith.bellcrush.fixtures.SCHEMA_1_EXPORT
import dev.justinsmith.bellcrush.fixtures.SPORT_DAYS_EXPORT
import kotlin.test.Test

/** `journeys/settings.xml`'s Import: a file another phone exported comes in once, and a bad one changes nothing. */
class ImportAcceptanceTest {
    @Test
    fun `an export from another phone comes in once`() = acceptanceScenario {
        openSettings()
        importFile(SCHEMA_1_EXPORT)
        seeImportReview(
            exported = "by version 0.2.0",
            new = "New: 2 workouts, 1 strength session, 1 preset, 1 plan, 2 bell sizes",
        )
        confirmImport()
        seeImported("Imported 2 workouts, 1 strength session, 1 preset, 1 plan, 2 bell sizes")
        savedWorkouts(2)
        savedPresetsNamed("Hills")

        importFile(SCHEMA_1_EXPORT)
        see("Everything in it is already here.")
        seeAlreadyHere(7)
        cancelImport()
        savedWorkouts(2)
    }

    @Test
    fun `a backup's sport days and recorded classes are counted as themselves`() = acceptanceScenario {
        openSettings()
        importFile(SPORT_DAYS_EXPORT)
        seeImportReview(
            exported = "by version 0.2.0",
            new = "New: 2 workouts, 2 sport days, 1 recorded class, 1 strength session, 1 preset, 1 plan, " +
                "2 bell sizes",
        )
        confirmImport()
        seeImported(
            "Imported 2 workouts, 2 sport days, 1 recorded class, 1 strength session, 1 preset, 1 plan, 2 bell sizes",
        )

        importFile(SPORT_DAYS_EXPORT)
        see("Everything in it is already here.")
        seeAlreadyHere(10)
        cancelImport()
    }

    @Test
    fun `a file whose only news is equipment comes in`() = acceptanceScenario {
        openSettings()
        importFile(SCHEMA_1_EXPORT)
        confirmImport()
        seeImported("Imported 2 workouts, 1 strength session, 1 preset, 1 plan, 2 bell sizes")

        importFile(MORE_EQUIPMENT_EXPORT)
        seeImportReview(
            exported = "by version 0.2.0",
            new = "New: 1 bell size, 1 barbell, 2 dumbbell sizes, 1 band",
        )
        seeAlreadyHere(7)
        confirmImport()
        seeImported("Imported 1 bell size, 1 barbell, 2 dumbbell sizes, 1 band")
    }

    @Test
    fun `a damaged file or one from a newer app changes nothing`() = acceptanceScenario {
        openSettings()
        importFile(DAMAGED_EXPORT)
        seeImportRefused("isn't a Bellcrush export")
        importFile(SCHEMA_17_EXPORT)
        seeImportRefused("from a newer Bellcrush, 0.9.0")
        nothingIsSaved()
    }
}
