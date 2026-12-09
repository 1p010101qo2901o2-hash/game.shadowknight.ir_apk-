package game.shadowknight.ir

import game.shadowknight.ir.data.RelicWeapon
import game.shadowknight.ir.data.WorldCatalog
import game.shadowknight.ir.ui.allCutsceneKinds
import game.shadowknight.ir.ui.cutsceneImageIds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameIntegrityTest {

    @Test
    fun `every cutscene uses unique images locally and globally across all cutscenes`() {
        val kinds = allCutsceneKinds()
        assertTrue("Expected at least 20 cutscenes", kinds.size >= 20)

        val globalSeen = mutableSetOf<Int>()
        var totalFrames = 0

        for (kind in kinds) {
            val ids = cutsceneImageIds(kind)
            assertTrue("Cutscene $kind must not be empty", ids.isNotEmpty())
            assertEquals(
                "Duplicate image inside cutscene $kind: $ids",
                ids.size,
                ids.toSet().size
            )
            for (resId in ids) {
                assertTrue("Invalid drawable resource id in $kind", resId != 0)
                assertTrue(
                    "Duplicate image resource $resId reused across cutscenes (found again in $kind)",
                    globalSeen.add(resId)
                )
            }
            totalFrames += ids.size
        }

        assertEquals(totalFrames, globalSeen.size)
    }

    @Test
    fun `all story dungeons trials and tower floors define objectives and valid portals`() {
        val allNamedStages = WorldCatalog.stages.distinctBy { it.id }

        for (stage in allNamedStages) {
            assertTrue(
                "Stage ${stage.id} must have a non-blank objectiveFa",
                stage.objectiveFa.isNotBlank()
            )
            assertTrue(
                "Stage ${stage.id} portalX=${stage.portalX} out of bounds [0, ${stage.worldWidth}]",
                stage.portalX in 0f..stage.worldWidth
            )
        }

        for (floor in 1..4) {
            val towerStage = WorldCatalog.buildTowerFloor(floor)
            assertTrue(
                "Tower floor $floor must have objectiveFa",
                towerStage.objectiveFa.isNotBlank()
            )
            assertTrue(
                "Tower floor $floor portalX out of bounds",
                towerStage.portalX in 0f..towerStage.worldWidth
            )
        }
    }

    @Test
    fun `continuous exploration stages provide multi-path upper skyways and lower terrain`() {
        val explorationStages = WorldCatalog.stages.filter { it.worldWidth >= 3600f }

        assertTrue("Expected multiple wide exploration stages", explorationStages.size >= 10)

        for (stage in explorationStages) {
            val hasUpperRoute = stage.platforms.any { it.y <= 325f }
            val hasLowerRoute = stage.groundY >= 400f || stage.platforms.any { it.y > 325f }
            assertTrue(
                "Stage ${stage.id} must offer an upper branching path (platform y <= 325)",
                hasUpperRoute
            )
            assertTrue(
                "Stage ${stage.id} must offer a lower route",
                hasLowerRoute
            )
        }
    }

    @Test
    fun `all dragon knight story stage ids and four relics align with world catalog`() {
        val expectedStoryIds = listOf(
            "china_meadow", "china_pass", "china_cavern", "china_shrine",
            "india_dunes", "india_ruins", "india_catacombs", "india_vault",
            "islands_harbor", "islands_cliffs", "islands_bridge", "islands_peak",
            "tikal_jungle", "volcano_temple", "castle_courtyard", "castle_keep",
            "dungeon_cursed_forest", "dungeon_sunken_crypt",
            "dungeon_frost_citadel", "dungeon_abyss_labyrinth",
            "trial_blades", "trial_iron", "trial_rivals", "trial_monarch"
        )
        for (id in expectedStoryIds) {
            val stage = WorldCatalog.stageById(id)
            assertEquals(id, stage.id)
        }

        val rewards = WorldCatalog.stages.mapNotNull { it.rewardRelic }.toSet()
        assertEquals(RelicWeapon.entries.toSet(), rewards)
    }

    @Test
    fun `lone shadow knight story has no companions and ends cleanly on continued cliffhanger`() {
        val forbiddenTerms = listOf("پانگه‌آ", "لوثرا", "پینگ", "دیا", "آکنا", "حکیم")
        val poWordRegex = Regex("(^|\\s|[،.!؟«»])پو($|\\s|[،.!؟«»])")
        val kinds = game.shadowknight.ir.ui.allCutsceneKinds()
        for (kind in kinds) {
            val captions = game.shadowknight.ir.ui.cutsceneNarrations(kind)
            for (caption in captions) {
                for (forbidden in forbiddenTerms) {
                    assertTrue(
                        "Forbidden companion/term '$forbidden' found in cutscene $kind: $caption",
                        !caption.contains(forbidden)
                    )
                }
                assertTrue(
                    "Forbidden name 'پو' found in cutscene $kind: $caption",
                    !poWordRegex.containsMatchIn(caption)
                )
            }
        }

        val endingCaptions = game.shadowknight.ir.ui.cutsceneNarrations(
            game.shadowknight.ir.ui.CutsceneKind.ShadowArmyEnding
        )
        assertEquals("ادامه دارد...", endingCaptions.last())
        assertTrue(
            "Ending must explicitly mention freeing the Shadow Army from the sword",
            endingCaptions.any { it.contains("لشکر") && it.contains("شمشیر") }
        )

        for (stage in WorldCatalog.stages) {
            for (forbidden in forbiddenTerms) {
                assertTrue(
                    "Forbidden companion/term '$forbidden' found in stage ${stage.id}",
                    !stage.subtitleFa.contains(forbidden) &&
                        !stage.hintFa.contains(forbidden) &&
                        !stage.objectiveFa.contains(forbidden)
                )
            }
        }
    }
}
