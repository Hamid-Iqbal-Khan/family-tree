package com.hikmat.familytree.data.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.hikmat.familytree.data.family.calculateTreeLayout
import com.hikmat.familytree.data.model.ExportPrivacy
import com.hikmat.familytree.data.model.FamilyMember
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * Printable PDF: page 1 is the whole tree drawn to fit an A4 landscape page (name, birth year and
 * year of passing only, so it is safe to print or post in a family group); following pages are the
 * same privacy-filtered dossier as the text export.
 */
object PdfExporter {

    private const val A4_LONG = 842
    private const val A4_SHORT = 595
    private const val MARGIN = 36f

    fun write(
        file: File,
        evaluated: List<Pair<FamilyMember, ExportPrivacy>>,
        dossierText: String,
        title: String = "Family Tree"
    ) {
        val doc = PdfDocument()
        try {
            drawTreePage(doc, evaluated.map { it.first }, title)
            drawTextPages(doc, dossierText)
            file.outputStream().use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
    }

    private fun drawTreePage(doc: PdfDocument, members: List<FamilyMember>, title: String) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(A4_LONG, A4_SHORT, 1).create())
        val c = page.canvas
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(27, 77, 62); textSize = 18f; typeface = Typeface.DEFAULT_BOLD
        }
        c.drawText(title, MARGIN, MARGIN + 6f, titlePaint)

        if (members.isNotEmpty()) {
            val (positions, w, h) = calculateTreeLayout(members)
            val availW = A4_LONG - 2 * MARGIN
            val availH = A4_SHORT - 2 * MARGIN - 24f
            val scale = min(availW / w, availH / h).coerceAtMost(1f)
            c.save()
            c.translate(MARGIN + (availW - w * scale) / 2f, MARGIN + 24f)
            c.scale(scale, scale)

            val byId = positions.associateBy { it.member.id }
            val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(44, 82, 130); strokeWidth = 2.5f; style = Paint.Style.STROKE
            }
            val spouseLine = Paint(line).apply { color = Color.rgb(198, 146, 85) }

            // Spouse bonds
            positions.forEach { p ->
                val s = p.member.spouseId?.let(byId::get) ?: return@forEach
                if (p.member.id < s.member.id) {
                    val left = if (p.xDp < s.xDp) p else s
                    val right = if (left === p) s else p
                    c.drawLine(left.xDp + left.widthDp, left.centerY, right.xDp, right.centerY, spouseLine)
                }
            }
            // Parent → child branches
            positions.filter { it.member.fatherId != null || it.member.motherId != null }
                .groupBy { it.member.fatherId to it.member.motherId }
                .forEach { (key, kids) ->
                    val parents = listOfNotNull(key.first?.let(byId::get), key.second?.let(byId::get))
                    if (parents.isEmpty()) return@forEach
                    val ox = parents.map { it.centerX }.average().toFloat()
                    val oy = parents.maxOf { it.bottomCenter }
                    val busY = oy + (kids.minOf { it.topCenter } - oy) / 2f
                    c.drawLine(ox, oy, ox, busY, line)
                    val minX = min(ox, kids.minOf { it.centerX })
                    val maxX = max(ox, kids.maxOf { it.centerX })
                    c.drawLine(minX, busY, maxX, busY, line)
                    kids.forEach { k -> c.drawLine(k.centerX, busY, k.centerX, k.topCenter, line) }
                }
            // Cards
            val box = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(247, 244, 236) }
            val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(27, 77, 62); style = Paint.Style.STROKE; strokeWidth = 1.5f
            }
            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(20, 20, 20); textSize = 15f; typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            val sub = Paint(namePaint).apply {
                typeface = Typeface.DEFAULT; textSize = 13f; color = Color.rgb(90, 90, 90)
            }
            positions.forEach { p ->
                val r = RectF(p.xDp, p.yDp + 30f, p.xDp + p.widthDp, p.yDp + p.heightDp - 30f)
                c.drawRoundRect(r, 12f, 12f, box)
                c.drawRoundRect(r, 12f, 12f, border)
                val lines = wrap(p.member.fullName, namePaint, p.widthDp - 12f).take(2)
                var y = r.top + 24f
                lines.forEach { c.drawText(it, p.centerX, y, namePaint); y += 18f }
                val born = p.member.birthYearOrNull()
                val died = p.member.dateOfDeath?.trim()?.take(4)?.takeIf { it.all(Char::isDigit) && it.length == 4 }
                val years = when {
                    p.member.isDeceased && born != null -> "$born – ${died ?: "?"}"
                    p.member.isDeceased -> "Deceased"
                    born != null -> "b. $born"
                    else -> ""
                }
                c.drawText(years, p.centerX, r.bottom - 12f, sub)
            }
            c.restore()
        }
        doc.finishPage(page)
    }

    private fun drawTextPages(doc: PdfDocument, text: String) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK; textSize = 9.5f; typeface = Typeface.MONOSPACE
        }
        val lineHeight = 13f
        val maxWidth = A4_SHORT - 2 * MARGIN
        val lines = text.lines().flatMap { if (it.isEmpty()) listOf("") else wrap(it, paint, maxWidth) }
        val perPage = ((A4_LONG - 2 * MARGIN) / lineHeight).toInt()
        lines.chunked(perPage).forEachIndexed { i, chunk ->
            val page = doc.startPage(PdfDocument.PageInfo.Builder(A4_SHORT, A4_LONG, i + 2).create())
            var y = MARGIN + lineHeight
            chunk.forEach { page.canvas.drawText(it, MARGIN, y, paint); y += lineHeight }
            footer(page.canvas, i + 2)
            doc.finishPage(page)
        }
    }

    private fun footer(c: Canvas, n: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.GRAY; textSize = 8f; textAlign = Paint.Align.CENTER }
        c.drawText("Family Tree • page $n", A4_SHORT / 2f, A4_LONG - 18f, p)
    }

    /** Greedy word wrap; very long words are hard-broken. */
    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        val out = mutableListOf<String>()
        var current = StringBuilder()
        text.split(' ').forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) out += current.toString()
                var w = word
                while (paint.measureText(w) > maxWidth && w.length > 1) {
                    var cut = w.length
                    while (cut > 1 && paint.measureText(w, 0, cut) > maxWidth) cut--
                    out += w.substring(0, cut)
                    w = w.substring(cut)
                }
                current = StringBuilder(w)
            }
        }
        if (current.isNotEmpty() || out.isEmpty()) out += current.toString()
        return out
    }
}
