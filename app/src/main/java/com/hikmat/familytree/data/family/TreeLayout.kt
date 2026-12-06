package com.hikmat.familytree.data.family

import com.hikmat.familytree.data.model.FamilyMember
import kotlin.math.max

/** Position of one person's card in the tree, in dp (screen) or pt (PDF) units. */
data class NodePosition(
    val member: FamilyMember,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float = 136f,
    val heightDp: Float = 148f
) {
    val centerX: Float get() = xDp + widthDp / 2f
    val centerY: Float get() = yDp + heightDp / 2f
    val topCenter: Float get() = yDp
    val bottomCenter: Float get() = yDp + heightDp
}

/**
 * Computes card positions for the tree. Shared by the on-screen canvas and the printable PDF.
 * Returns positions, total width and total height.
 */
fun calculateTreeLayout(members: List<FamilyMember>): Triple<List<NodePosition>, Float, Float> {
    val groupedByGen = members.groupBy { it.generation }.toSortedMap()
    val minGeneration = groupedByGen.keys.firstOrNull() ?: 1

    val cardWidth = 136f
    val cardHeight = 152f
    val spouseGap = 28f
    val siblingGap = 44f
    val familyUnitGap = 72f
    val levelHeight = 220f
    val paddingX = 48f
    val paddingY = 48f

    val positions = mutableListOf<NodePosition>()
    val centerXById = HashMap<Long, Float>()
    var maxRowWidth = 0f

    // Lay out generation by generation (top to bottom). Within a row, family units are ordered by
    // the horizontal position of their parents in the row above (a barycentre heuristic), so
    // children sit under their own parents and connector lines rarely cross. Previously units were
    // placed in database order, which scattered siblings and tangled the branches.
    groupedByGen.forEach { (generation, membersInGen) ->
        val yOffset = paddingY + (generation - minGeneration) * levelHeight

        // Group members in this generation into spousal couples or singles
        val handled = mutableSetOf<Long>()
        val units = mutableListOf<List<FamilyMember>>()

        membersInGen.forEach { member ->
            if (!handled.contains(member.id)) {
                val spouseId = member.spouseId
                val spouse = if (spouseId != null) membersInGen.find { it.id == spouseId } else null

                if (spouse != null && !handled.contains(spouse.id)) {
                    units.add(listOf(member, spouse))
                    handled.add(member.id)
                    handled.add(spouse.id)
                } else {
                    units.add(listOf(member))
                    handled.add(member.id)
                }
            }
        }

        fun parentAnchor(m: FamilyMember): Float? {
            val xs = listOfNotNull(m.fatherId?.let(centerXById::get), m.motherId?.let(centerXById::get))
            return if (xs.isEmpty()) null else xs.average().toFloat()
        }

        val orderedUnits = units
            .mapIndexed { index, unit ->
                // Within a couple, place the partner whose parents are further left on the left.
                val sortedUnit = if (unit.size == 2) unit.sortedBy { parentAnchor(it) ?: Float.MAX_VALUE } else unit
                val anchors = sortedUnit.mapNotNull(::parentAnchor)
                Triple(sortedUnit, if (anchors.isEmpty()) null else anchors.average().toFloat(), index)
            }
            // Units with known parents are ordered by parent position; units without keep their
            // relative order and go after them (stable sort).
            .sortedWith(compareBy<Triple<List<FamilyMember>, Float?, Int>>({ it.second == null }, { it.second ?: 0f }, { it.third }))
            .map { it.first }

        // Place units sequentially across the X axis
        var currentX = paddingX
        orderedUnits.forEach { unit ->
            if (unit.size == 2) {
                // Couple
                positions.add(NodePosition(unit[0], currentX, yOffset, cardWidth, cardHeight))
                centerXById[unit[0].id] = currentX + cardWidth / 2f
                currentX += cardWidth + spouseGap
                positions.add(NodePosition(unit[1], currentX, yOffset, cardWidth, cardHeight))
                centerXById[unit[1].id] = currentX + cardWidth / 2f
                currentX += cardWidth + familyUnitGap
            } else {
                // Single member
                positions.add(NodePosition(unit[0], currentX, yOffset, cardWidth, cardHeight))
                centerXById[unit[0].id] = currentX + cardWidth / 2f
                currentX += cardWidth + siblingGap
            }
        }

        maxRowWidth = max(maxRowWidth, currentX + paddingX)
    }

    val levels = (groupedByGen.keys.lastOrNull() ?: minGeneration) - minGeneration + 1
    val totalHeight = paddingY * 2 + levels * levelHeight

    return Triple(positions, maxRowWidth.coerceAtLeast(700f), totalHeight.coerceAtLeast(600f))
}
