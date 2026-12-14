package dev.codex.go.runtime

import dev.codex.go.protocol.objects
import dev.codex.go.protocol.stringOrNull
import org.json.JSONObject

data class ReasoningOption(val id: String, val description: String)
data class Model(val id: String, val name: String, val description: String = "", val efforts: List<ReasoningOption> = emptyList(), val defaultEffort: String? = null, val isDefault: Boolean = false, val inputModalities: List<String> = listOf("text"),
    val speeds: List<String> = emptyList(), val defaultSpeed: String? = null) {
    val supportsImages get() = "image" in inputModalities
    fun effort(selected: String?): String? = selected?.takeIf { choice -> efforts.any { it.id == choice } }
        ?: defaultEffort?.takeIf { choice -> efforts.any { it.id == choice } }
    fun speed(choice: String?): String = when {
        choice == null -> defaultSpeed?.takeIf { it in speeds } ?: "default"
        choice in speeds -> choice
        else -> "default"
    }
    companion object {
        private fun tiers(value: JSONObject): List<String> {
            val modern = value.optJSONArray("serviceTiers")
            val legacy = value.optJSONArray("additionalSpeedTiers")
            val ids = if (modern != null) modern.objects().map { it.optString("id") }
                else (0 until (legacy?.length() ?: 0)).map { legacy!!.optString(it) }
            return listOf("priority", "ultrafast").filter { it in ids || it == "priority" && "fast" in ids }
        }

        fun fromJson(value: JSONObject) = Model(
            value.stringOrNull("model") ?: value.getString("id"), (value.stringOrNull("displayName") ?: value.getString("id")).replace(Regex("""^(GPT-[0-9.]+)-(Astra|Sol|Luna|Terra)$"""), "$1 $2"), value.optString("description"),
            value.optJSONArray("supportedReasoningEfforts")?.objects().orEmpty().mapNotNull { option -> option.stringOrNull("reasoningEffort")?.let { ReasoningOption(it, option.optString("description")) } }.distinctBy { it.id },
            value.stringOrNull("defaultReasoningEffort"), value.optBoolean("isDefault"),
            value.optJSONArray("inputModalities")?.let { array -> (0 until array.length()).map { array.optString(it) } } ?: listOf("text"),
            tiers(value), value.stringOrNull("defaultServiceTier")?.let { if (it == "fast") "priority" else it },
        )
    }
}

fun reasoningLabel(id: String): String = when (id) {
    "none" -> "关闭"; "minimal" -> "最少"; "low" -> "低"; "medium" -> "中"; "high" -> "高"; "xhigh" -> "很高"; "max" -> "最高"; else -> id
}

val EngineState.pickedModel: Model? get() = if (selectedModel.isEmpty()) models.firstOrNull { it.isDefault }
    else models.firstOrNull { it.id == selectedModel }

/** Avoid inheriting a previous accelerated tier after switching models or revoking access. */
internal fun EngineState.applyGenerationOptions(params: JSONObject) {
    val model = pickedModel
    if (selectedModel.isNotEmpty() || selectedEffort != null) {
        model?.effort(selectedEffort)?.let { params.put("effort", it) }
    }
    if (engine == AgentEngine.Codex && selectedSpeed != null) {
        params.put("serviceTier", model?.speed(selectedSpeed) ?: "default")
    }
}
