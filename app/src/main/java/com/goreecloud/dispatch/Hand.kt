package com.goreecloud.dispatch

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sign

/**
 * Where each app lies in the hand of cards. Pure geometry, so that it can be tested without a screen.
 * `turn` is the position of the hand: 0 shows the first app in front, 1 the second.
 */
object Hand {
    /** Three or more cards go round. One or two have an end. */
    fun goesRound(count: Int) = count >= 3

    /** Distance of a card from the front: 0 in front, -1 on the left, 1 on the right, further is behind. */
    fun distance(index: Int, turn: Float, count: Int): Float {
        val plain = index - turn
        if (!goesRound(count)) return plain
        return plain - floor(plain / count + 0.5f) * count
    }

    fun front(turn: Float, count: Int): Int {
        if (count <= 0) return -1
        val nearest = floor(turn + 0.5f).toInt()
        return if (goesRound(count)) nearest.mod(count) else nearest.coerceIn(0, count - 1)
    }

    /**
     * The place to come to rest after a drag: one card on at most. How far the finger moved decides first.
     * The measured speed only helps a short flick, because it can point the wrong way when a phone reports few movements.
     */
    fun rest(turn: Float, start: Float, flick: Float, count: Int): Float {
        val from = floor(start + 0.5f)
        val target = when {
            abs(turn - from) > 0.3f -> from + sign(turn - from)
            flick > 0.6f -> from + 1f
            flick < -0.6f -> from - 1f
            else -> from
        }
        return if (goesRound(count)) target else target.coerceIn(0f, (count - 1).coerceAtLeast(0).toFloat())
    }

    /** The shortest way to bring one card to the front. */
    fun towards(index: Int, turn: Float, count: Int): Float = turn + distance(index, turn, count)

    data class Pose(val x: Float, val y: Float, val degrees: Float, val scale: Float, val alpha: Float, val front: Float)

    /** `spread` 0 is a closed stack, 1 the open hand. Lengths are in dp. */
    fun pose(distance: Float, spread: Float): Pose {
        val near = distance.coerceIn(-1f, 1f)
        val size = abs(distance)
        val behind = (size - 1f).coerceIn(0f, 1f)
        val out = near * (1f - behind) * spread
        return Pose(x = 88f * out, y = 20f * abs(near) * spread, degrees = 11f * out,
            scale = 1f - 0.16f * abs(near) - 0.1f * behind, alpha = if (size >= 1.98f) 0f else 1f,
            front = 1f - abs(near))
    }
}
