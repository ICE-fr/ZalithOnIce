/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.game.launch

private const val MIB = 1024L * 1024L
private val initialHeap = Regex("-Xms([0-9]+)([kKmMgG]?)")
private val processorCount = Regex("-XX:ActiveProcessorCount=([0-9]+)")

/** Validate before multiplying so even a huge suffixed value cannot wrap into range. */
internal fun parseInitialHeap(argument: String?, maxHeapMiB: Int): Long? {
    val match = initialHeap.matchEntire(argument ?: return null) ?: return null
    val amount = match.groupValues[1].toLongOrNull() ?: return null
    val unit = when (match.groupValues[2].lowercase()) {
        "k" -> 1024L
        "m" -> MIB
        "g" -> 1024L * MIB
        else -> 1L
    }
    if (amount > maxHeapMiB * MIB / unit) return null
    return (amount * unit).takeIf { it >= 16 * MIB }
}

internal fun parseProcessorCount(argument: String?, available: Int): Int? {
    val match = processorCount.matchEntire(argument ?: return null) ?: return null
    return match.groupValues[1].toIntOrNull()?.takeIf { it in 1..available }
}
