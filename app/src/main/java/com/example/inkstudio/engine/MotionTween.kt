package com.example.inkstudio.engine

/**
 * Captures evaluated transforms under a key and blends from the captured value
 * to the target value by a progress value. With no captured key, or when the
 * tween is inactive, the caller's normal evaluation is used unchanged.
 */
class MotionTween {
    private val fromValues = LinkedHashMap<String, MotionEngine.EvaluatedTransform>()
    private val toValues = LinkedHashMap<String, MotionEngine.EvaluatedTransform>()

    var active: Boolean = false
        private set
    var progress: Float = 0f
        private set

    fun capture(key: String, from: MotionEngine.EvaluatedTransform, to: MotionEngine.EvaluatedTransform) {
        fromValues[key] = from
        toValues[key] = to
    }

    fun begin(startProgress: Float = 0f) {
        progress = startProgress.coerceIn(0f, 1f)
        active = fromValues.isNotEmpty()
    }

    fun setProgress(value: Float) {
        progress = value.coerceIn(0f, 1f)
    }

    fun evaluate(key: String, fallback: () -> MotionEngine.EvaluatedTransform): MotionEngine.EvaluatedTransform {
        if (!active) return fallback()
        val from = fromValues[key] ?: return fallback()
        val to = toValues[key] ?: return fallback()
        return MotionEngine.blendTransform(from, to, progress)
    }

    fun fromMap(): Map<String, MotionEngine.EvaluatedTransform> = LinkedHashMap(fromValues)

    fun toMap(): Map<String, MotionEngine.EvaluatedTransform> = LinkedHashMap(toValues)

    fun discard() {
        fromValues.clear()
        toValues.clear()
        active = false
        progress = 0f
    }
}
