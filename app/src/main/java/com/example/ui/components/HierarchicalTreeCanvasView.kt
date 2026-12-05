package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FamilyMember
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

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
 * Composable layout that displays family members in a hierarchical tree structure
 * using Canvas for custom connections between nodes (parent-to-child lineage branches,
 * spouse marital bonds, and generation guides).
 */
@Composable
fun HierarchicalTreeCanvasView(
    members: List<FamilyMember>,
    onMemberClick: (FamilyMember) -> Unit,
    modifier: Modifier = Modifier
) {
    if (members.isEmpty()) return

    val density = LocalDensity.current
    val membersMap = remember(members) { members.associateBy { it.id } }

    // Zoom and pan state
    var zoomScale by remember { mutableFloatStateOf(1f) }

    // Layout calculation for nodes
    val (nodePositions, canvasWidthDp, canvasHeightDp) = remember(members) {
        calculateTreeLayout(members)
    }

    // Colors for Canvas drawing
    val branchStrokeColor = MaterialTheme.colorScheme.primary
    val branchShadowColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    val spouseLineColor = Color(0xFFC69255) // Warm Amber Gold
    val junctionDotColor = MaterialTheme.colorScheme.primary
    val junctionDotInner = MaterialTheme.colorScheme.surface

    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("hierarchical_tree_canvas_view")
    ) {
        // Scrollable 2D Viewport containing the Canvas and Nodes
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(vScroll)
                .horizontalScroll(hScroll)
        ) {
            // The scroll container must be sized to the *scaled* tree, otherwise zooming in
            // clips the far edges (unreachable by scrolling) and zooming out leaves dead space.
            Box(
                modifier = Modifier
                    .size((canvasWidthDp * zoomScale).dp, (canvasHeightDp * zoomScale).dp)
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .requiredSize(canvasWidthDp.dp, canvasHeightDp.dp)
                    .graphicsLayer(
                        scaleX = zoomScale,
                        scaleY = zoomScale,
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                    )
            ) {
                // 1. CUSTOM CANVAS FOR CONNECTION LINES
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("tree_connector_canvas")
                ) {
                    val strokeWidthPx = with(density) { 3.dp.toPx() }
                    val shadowStrokeWidthPx = with(density) { 6.dp.toPx() }
                    val dotRadiusPx = with(density) { 4.5.dp.toPx() }

                    // A. Draw Spousal Connections (Bonds between married partners)
                    val processedSpouses = mutableSetOf<Pair<Long, Long>>()
                    nodePositions.forEach { pos ->
                        val spouseId = pos.member.spouseId
                        if (spouseId != null && membersMap.containsKey(spouseId)) {
                            val key = if (pos.member.id < spouseId) pos.member.id to spouseId else spouseId to pos.member.id
                            if (!processedSpouses.contains(key)) {
                                processedSpouses.add(key)
                                val spousePos = nodePositions.find { it.member.id == spouseId }
                                if (spousePos != null) {
                                    drawSpouseConnection(
                                        pos1 = pos,
                                        pos2 = spousePos,
                                        density = density.density,
                                        lineColor = spouseLineColor,
                                        strokeWidthPx = strokeWidthPx
                                    )
                                }
                            }
                        }
                    }

                    // B. Draw Parent-to-Child Lineage Connections
                    // Group children by their parental unit (fatherId, motherId)
                    val childrenGroups = nodePositions.filter { it.member.fatherId != null || it.member.motherId != null }
                        .groupBy { it.member.fatherId to it.member.motherId }

                    childrenGroups.forEach { (parentsKey, childrenInUnit) ->
                        val fatherPos = parentsKey.first?.let { fid -> nodePositions.find { it.member.id == fid } }
                        val motherPos = parentsKey.second?.let { mid -> nodePositions.find { it.member.id == mid } }

                        // Source point for lineage originates from parents
                        val originX: Float
                        val originY: Float

                        if (fatherPos != null && motherPos != null) {
                            // Midpoint between married parents
                            originX = (fatherPos.centerX + motherPos.centerX) / 2f
                            originY = max(fatherPos.bottomCenter, motherPos.bottomCenter)
                        } else if (fatherPos != null) {
                            originX = fatherPos.centerX
                            originY = fatherPos.bottomCenter
                        } else if (motherPos != null) {
                            originX = motherPos.centerX
                            originY = motherPos.bottomCenter
                        } else {
                            return@forEach
                        }

                        // Determine bus level (horizontal branch level between parent and children)
                        val minChildTop = childrenInUnit.minOf { it.topCenter }
                        val busY = originY + (minChildTop - originY) * 0.5f

                        // Convert to pixels
                        val originXPx = originX * density.density
                        val originYPx = originY * density.density
                        val busYPx = busY * density.density

                        // 1. Draw vertical stem down from parent origin to bus bar
                        val stemPath = Path().apply {
                            moveTo(originXPx, originYPx)
                            lineTo(originXPx, busYPx)
                        }
                        // Shadow
                        drawPath(stemPath, branchShadowColor, style = Stroke(shadowStrokeWidthPx, cap = StrokeCap.Round))
                        // Main stroke
                        drawPath(stemPath, branchStrokeColor, style = Stroke(strokeWidthPx, cap = StrokeCap.Round))

                        // Origin junction dot
                        drawCircle(junctionDotColor, radius = dotRadiusPx, center = Offset(originXPx, originYPx))
                        drawCircle(junctionDotInner, radius = dotRadiusPx * 0.5f, center = Offset(originXPx, originYPx))

                        // 2. Draw horizontal bus bar if children span multiple X coordinates
                        val childCentersPx = childrenInUnit.map { it.centerX * density.density }
                        val minChildXPx = min(originXPx, childCentersPx.minOrNull() ?: originXPx)
                        val maxChildXPx = max(originXPx, childCentersPx.maxOrNull() ?: originXPx)

                        val busPath = Path().apply {
                            moveTo(minChildXPx, busYPx)
                            lineTo(maxChildXPx, busYPx)
                        }
                        drawPath(busPath, branchShadowColor, style = Stroke(shadowStrokeWidthPx, cap = StrokeCap.Round))
                        drawPath(busPath, branchStrokeColor, style = Stroke(strokeWidthPx, cap = StrokeCap.Round))

                        // 3. Draw branch down into each child
                        childrenInUnit.forEach { childPos ->
                            val childXPx = childPos.centerX * density.density
                            val childTopPx = childPos.topCenter * density.density

                            val branchToChild = Path().apply {
                                moveTo(childXPx, busYPx)
                                // Smooth rounded curve into child top
                                cubicTo(
                                    childXPx, busYPx + (childTopPx - busYPx) * 0.4f,
                                    childXPx, childTopPx - (childTopPx - busYPx) * 0.4f,
                                    childXPx, childTopPx
                                )
                            }
                            drawPath(branchToChild, branchShadowColor, style = Stroke(shadowStrokeWidthPx, cap = StrokeCap.Round))
                            drawPath(branchToChild, branchStrokeColor, style = Stroke(strokeWidthPx, cap = StrokeCap.Round))

                            // Junction dot at child entrance
                            drawCircle(junctionDotColor, radius = dotRadiusPx, center = Offset(childXPx, childTopPx))
                            drawCircle(junctionDotInner, radius = dotRadiusPx * 0.5f, center = Offset(childXPx, childTopPx))
                        }
                    }
                }

                // 2. RENDER INTERACTIVE TREE NODE CARDS
                nodePositions.forEach { pos ->
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (pos.xDp * density.density).roundToInt(),
                                    y = (pos.yDp * density.density).roundToInt()
                                )
                            }
                    ) {
                        TreeNodeCard(
                            member = pos.member,
                            onClick = { onMemberClick(pos.member) }
                        )
                    }
                }
            }
        }

        // Floating Zoom Controls overlay in bottom right
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
        ) {
            androidx.compose.foundation.layout.Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                IconButton(
                    onClick = { zoomScale = (zoomScale - 0.15f).coerceAtLeast(0.5f) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Zoom Out", modifier = Modifier.size(18.dp))
                }

                Text(
                    text = "${(zoomScale * 100).toInt()}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )

                IconButton(
                    onClick = { zoomScale = (zoomScale + 0.15f).coerceAtMost(1.8f) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Zoom In", modifier = Modifier.size(18.dp))
                }

                IconButton(
                    onClick = { zoomScale = 1f },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = "Reset Zoom", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/**
 * Draws an elegant spousal bond connection on the Canvas between two married partners.
 */
private fun DrawScope.drawSpouseConnection(
    pos1: NodePosition,
    pos2: NodePosition,
    density: Float,
    lineColor: Color,
    strokeWidthPx: Float
) {
    val leftPos = if (pos1.centerX < pos2.centerX) pos1 else pos2
    val rightPos = if (pos1.centerX < pos2.centerX) pos2 else pos1

    // Side connection between the two cards
    val startX = (leftPos.xDp + leftPos.widthDp) * density
    val endX = rightPos.xDp * density
    val y = (leftPos.centerY) * density

    // Draw dual horizontal rings/lines representing marital union
    val offsetDiff = 3f * density
    drawLine(
        color = lineColor.copy(alpha = 0.8f),
        start = Offset(startX, y - offsetDiff),
        end = Offset(endX, y - offsetDiff),
        strokeWidth = strokeWidthPx * 0.8f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = lineColor.copy(alpha = 0.8f),
        start = Offset(startX, y + offsetDiff),
        end = Offset(endX, y + offsetDiff),
        strokeWidth = strokeWidthPx * 0.8f,
        cap = StrokeCap.Round
    )

    // Center interlocking symbol / heart badge
    val midX = (startX + endX) / 2f
    drawCircle(
        color = lineColor,
        radius = 5f * density,
        center = Offset(midX, y)
    )
    drawCircle(
        color = Color.White,
        radius = 2.5f * density,
        center = Offset(midX, y)
    )
}

/**
 * Calculates hierarchical tree node coordinates arranged by generation levels,
 * clustering spouses together and spacing children under parent units.
 */
private fun calculateTreeLayout(members: List<FamilyMember>): Triple<List<NodePosition>, Float, Float> {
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
