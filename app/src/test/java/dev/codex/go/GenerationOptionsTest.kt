package dev.codex.go

import dev.codex.go.runtime.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class GenerationOptionsTest {
    private val data = JSONObject("""{
        "id":"test","isDefault":true,"defaultReasoningEffort":"high",
        "supportedReasoningEfforts":[{"reasoningEffort":"high"},{"reasoningEffort":"ultra"},{"reasoningEffort":"persistent"}],
        "serviceTiers":[{"id":"priority"},{"id":"ultrafast"},{"id":"unknown"}],
        "additionalSpeedTiers":["fast"],"defaultServiceTier":"priority"
    }""")
    private fun state() = EngineState(models = listOf(Model.fromJson(data)))
    private fun EngineState.params() = JSONObject().also { applyGenerationOptions(it) }

    @Test fun leavesImplicitDefaultsAloneAndSupportsExplicitStandard() {
        assertEquals(0, state().params().length())
        assertEquals("priority", state().pickedModel!!.speed(null))
        assertEquals("default", state().copy(selectedSpeed = "default").params().getString("serviceTier"))
    }

    @Test fun persistentAndUltraAreIndependentOfSpeed() {
        assertEquals(listOf("priority", "ultrafast"), state().pickedModel!!.speeds)
        for (effort in listOf("ultra", "persistent")) for (tier in listOf("priority", "ultrafast")) {
            val params = state().copy(selectedEffort = effort, selectedSpeed = tier).params()
            assertEquals(effort, params.getString("effort"))
            assertEquals(tier, params.getString("serviceTier"))
        }
    }

    @Test fun revokingTiersDoesNotReenableLegacyFast() {
        data.put("serviceTiers", org.json.JSONArray())
        assertTrue(state().pickedModel!!.speeds.isEmpty())
        assertEquals("default", state().copy(selectedSpeed = "ultrafast").params().getString("serviceTier"))
        data.remove("serviceTiers")
        assertEquals(listOf("priority"), state().pickedModel!!.speeds)
    }
}
