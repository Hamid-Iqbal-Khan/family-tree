package com.hikmat.familytree.data.export

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.hikmat.familytree.data.model.ExportPrivacy
import com.hikmat.familytree.data.model.FamilyMember
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportScopeMode(val title: String, val description: String) {
    RESPECT_PROFILE_SETTINGS(
        title = "Respect Profile Settings (Recommended)",
        description = "Uses each profile's individual export choice (All Details vs Necessary Only)."
    ),
    ALL_NECESSARY_ONLY(
        title = "Necessary Only for All Profiles",
        description = "Highest privacy. Redacts personal contact, address, medical and private notes for every relative."
    ),
    FULL_UNREDACTED(
        title = "Complete Archive (All Details)",
        description = "Includes all personal records unredacted for trusted direct family archiving."
    )
}

enum class ExportFormat(val title: String, val extension: String) {
    PRINTABLE_PDF("Printable PDF (tree + details)", "pdf"),
    FAMILY_DOSSIER("Readable Family Dossier (.txt)", "txt"),
    JSON_PACKAGE("Secure JSON Package (.json) — for importing", "json")
}

data class ExportResult(
    val title: String,
    val content: String,
    val fullDetailsCount: Int,
    val necessaryOnlyCount: Int,
    val format: ExportFormat,
    val mode: ExportScopeMode,
    /** Records with the privacy level applied to each; used to render the PDF. */
    val evaluated: List<Pair<FamilyMember, ExportPrivacy>> = emptyList()
)

object FamilyTreeExporter {

    fun generateExport(
        members: List<FamilyMember>,
        scopeMode: ExportScopeMode,
        format: ExportFormat
    ): ExportResult {
        var fullCount = 0
        var necessaryCount = 0

        val membersMap = members.associateBy { it.id }

        // Determine effective privacy for each member
        val evaluatedMembers = members.map { member ->
            val effectivePrivacy = when (scopeMode) {
                ExportScopeMode.RESPECT_PROFILE_SETTINGS -> member.privacy
                ExportScopeMode.ALL_NECESSARY_ONLY -> ExportPrivacy.NECESSARY_ONLY
                ExportScopeMode.FULL_UNREDACTED -> ExportPrivacy.ALL_DETAILS
            }
            if (effectivePrivacy == ExportPrivacy.ALL_DETAILS) fullCount++ else necessaryCount++
            member to effectivePrivacy
        }

        val content = when (format) {
            ExportFormat.FAMILY_DOSSIER, ExportFormat.PRINTABLE_PDF ->
                buildDossierText(evaluatedMembers, membersMap, scopeMode)
            ExportFormat.JSON_PACKAGE -> buildJsonPackage(evaluatedMembers, membersMap, scopeMode)
        }

        val exportTitle = "Family_Tree_Export_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())}.${format.extension}"

        return ExportResult(
            title = exportTitle,
            content = content,
            fullDetailsCount = fullCount,
            necessaryOnlyCount = necessaryCount,
            format = format,
            mode = scopeMode,
            evaluated = evaluatedMembers
        )
    }

    private fun buildDossierText(
        evaluatedMembers: List<Pair<FamilyMember, ExportPrivacy>>,
        membersMap: Map<Long, FamilyMember>,
        scopeMode: ExportScopeMode
    ): String {
        val dateStr = SimpleDateFormat("MMMM dd, yyyy", Locale.US).format(Date())
        val sb = StringBuilder()

        sb.append("====================================================\n")
        sb.append("             FAMILY TREE LINEAGE RECORD             \n")
        sb.append("====================================================\n")
        sb.append("Export Date: $dateStr\n")
        sb.append("Privacy Mode: ${scopeMode.title}\n")
        sb.append("Total Family Records: ${evaluatedMembers.size}\n")
        sb.append("Note: Profiles set to 'Necessary Only' have private contact details,\n")
        sb.append("residences, and personal notes securely redacted for relative sharing.\n")
        sb.append("====================================================\n\n")

        val groupedByGen = evaluatedMembers.groupBy { it.first.generation }.toSortedMap()

        groupedByGen.forEach { (gen, list) ->
            val genName = if (gen == 1) "GENERATION 1 (ELDEST RECORDED)" else "GENERATION $gen"
            sb.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n")
            sb.append(" $genName\n")
            sb.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n")

            list.forEach { (member, privacy) ->
                val isFull = (privacy == ExportPrivacy.ALL_DETAILS)
                sb.append("• ${member.fullName.uppercase()}\n")
                sb.append("  [Export Privacy Status: ${if (isFull) "FULL DETAILS" else "NECESSARY ONLY"}]\n")
                
                // DOB & Lifespan
                if (isFull) {
                    sb.append("  Date of Birth: ${member.dob} (${member.getDisplayAgeOrLifespan()})\n")
                } else {
                    sb.append("  Birth Year: ${member.getBirthYear()} (DOB Day/Month redacted for privacy)\n")
                }

                if (member.isDeceased) {
                    sb.append("  Status: Deceased${if (member.dateOfDeath != null) " (${member.dateOfDeath})" else ""}\n")
                }

                sb.append("  Gender: ${member.gender}\n")
                if (member.placeOfBirth.isNotBlank()) {
                    sb.append("  Place of Birth: ${member.placeOfBirth}\n")
                }

                // Lineage & Relationships
                val father = member.fatherId?.let { membersMap[it]?.fullName }
                val mother = member.motherId?.let { membersMap[it]?.fullName }
                val spouse = member.spouseId?.let { membersMap[it]?.fullName }

                if (father != null || mother != null) {
                    sb.append("  Parents: ${listOfNotNull(father?.let { "Father: $it" }, mother?.let { "Mother: $it" }).joinToString(", ")}\n")
                }
                if (spouse != null) {
                    sb.append("  Spouse: $spouse\n")
                }

                // Find Children
                val children = membersMap.values.filter { it.fatherId == member.id || it.motherId == member.id }
                if (children.isNotEmpty()) {
                    sb.append("  Children: ${children.joinToString(", ") { it.fullName }}\n")
                }

                // Personal / Sensitive details (filtered if NECESSARY_ONLY)
                if (isFull) {
                    if (member.contactPhone.isNotBlank()) sb.append("  Phone: ${member.contactPhone}\n")
                    if (member.contactEmail.isNotBlank()) sb.append("  Email: ${member.contactEmail}\n")
                    if (member.currentResidence.isNotBlank()) sb.append("  Current Residence: ${member.currentResidence}\n")
                    if (member.occupation.isNotBlank()) sb.append("  Occupation: ${member.occupation}\n")
                    if (member.bloodGroup.isNotBlank()) sb.append("  Blood Group: ${member.bloodGroup}\n")
                    if (member.lifeNotes.isNotBlank()) sb.append("  Life Notes: ${member.lifeNotes}\n")
                } else {
                    sb.append("  Occupation: ${member.occupation.ifBlank { "Unspecified" }}\n")
                    sb.append("  Contact Details: [REDACTED FOR RELATIVE PRIVACY]\n")
                    sb.append("  Current Address: [REDACTED FOR RELATIVE PRIVACY]\n")
                    sb.append("  Medical & Personal Notes: [REDACTED FOR RELATIVE PRIVACY]\n")
                }

                sb.append("\n")
            }
        }

        sb.append("====================================================\n")
        sb.append("End of Family Tree Record. Shared via Family Tree App.\n")
        return sb.toString()
    }

    private fun buildJsonPackage(
        evaluatedMembers: List<Pair<FamilyMember, ExportPrivacy>>,
        membersMap: Map<Long, FamilyMember>,
        scopeMode: ExportScopeMode
    ): String {
        val root = JSONObject()
        root.put("app", "FamilyTreeRecords")
        root.put("version", "2.0")
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(Date()))
        root.put("privacyScopeMode", scopeMode.name)
        root.put("totalRecords", evaluatedMembers.size)

        val membersArray = JSONArray()

        evaluatedMembers.forEach { (member, privacy) ->
            val isFull = (privacy == ExportPrivacy.ALL_DETAILS)
            val obj = JSONObject()
            obj.put("id", member.id)
            obj.put("uuid", member.uuid)
            obj.put("fullName", member.fullName)
            obj.put("gender", member.gender)
            obj.put("avatarId", member.avatarId)
            obj.put("generation", member.generation)
            obj.put("isDeceased", member.isDeceased)
            obj.put("exportPrivacyApplied", privacy.name)

            if (member.fatherId != null) obj.put("fatherId", member.fatherId)
            if (member.motherId != null) obj.put("motherId", member.motherId)
            if (member.spouseId != null) obj.put("spouseId", member.spouseId)

            if (isFull) {
                obj.put("dob", member.dob)
                if (member.dateOfDeath != null) obj.put("dateOfDeath", member.dateOfDeath)
                obj.put("placeOfBirth", member.placeOfBirth)
                obj.put("contactPhone", member.contactPhone)
                obj.put("contactEmail", member.contactEmail)
                obj.put("currentResidence", member.currentResidence)
                obj.put("occupation", member.occupation)
                obj.put("bloodGroup", member.bloodGroup)
                obj.put("lifeNotes", member.lifeNotes)
                obj.put("isRedacted", false)
            } else {
                // Necessary details only
                member.birthYearOrNull()?.let { obj.put("birthYear", it.toString()) }
                obj.put("placeOfBirth", member.placeOfBirth)
                obj.put("occupation", member.occupation)
                obj.put("isRedacted", true)
                obj.put("redactedNotice", "Personal contact, exact DOB, address, medical info, and private notes omitted as per member's privacy preference.")
            }

            membersArray.put(obj)
        }

        root.put("members", membersArray)
        return root.toString(2)
    }

    /**
     * Shares the export as a real file attachment (via FileProvider) so large trees don't hit the
     * ~1 MB Binder limit that crashes `EXTRA_TEXT` shares, and so recipients get a proper .json/.txt
     * file they can import. Small exports also include the text inline for chat apps.
     */
    /** Writes the export to a private cache file and returns a shareable content:// Uri. */
    fun prepareShareFile(context: Context, exportResult: ExportResult): Uri {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        // Keep only the latest export on disk; these files can contain personal data.
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, exportResult.title)
        if (exportResult.format == ExportFormat.PRINTABLE_PDF) {
            PdfExporter.write(file, exportResult.evaluated, exportResult.content)
        } else {
            file.writeText(exportResult.content, Charsets.UTF_8)
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    /**
     * Opens the share sheet with the export attached as a real file, so large trees don't hit the
     * ~1 MB Binder limit of `EXTRA_TEXT`, and recipients get a file they can open or import.
     */
    fun launchShare(context: Context, exportResult: ExportResult, uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = when (exportResult.format) {
                ExportFormat.JSON_PACKAGE -> "application/json"
                ExportFormat.PRINTABLE_PDF -> "application/pdf"
                ExportFormat.FAMILY_DOSSIER -> "text/plain"
            }
            putExtra(Intent.EXTRA_SUBJECT, "Family Tree Records (${exportResult.title})")
            putExtra(Intent.EXTRA_STREAM, uri)
            if (exportResult.format == ExportFormat.FAMILY_DOSSIER && exportResult.content.length <= INLINE_TEXT_LIMIT) {
                putExtra(Intent.EXTRA_TEXT, exportResult.content)
            }
            clipData = ClipData.newRawUri(exportResult.title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Family Tree with Relatives")
        if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private const val INLINE_TEXT_LIMIT = 50_000

    /** Upper bound to keep a malformed or hostile paste from flooding the database. */
    const val MAX_IMPORT_RECORDS = 5000

    /**
     * Parses a JSON package produced by [generateExport].
     * Returned records keep the *sender's* ids in `id`/`fatherId`/`motherId`/`spouseId`;
     * the repository merges by `uuid` and remaps links to local ids.
     */
    fun parseImportJson(jsonString: String): List<FamilyMember> {
        val root = JSONObject(jsonString.trim())
        val array = root.optJSONArray("members")
            ?: throw IllegalArgumentException("Not a Family Tree package (missing \"members\")")
        require(array.length() <= MAX_IMPORT_RECORDS) {
            "Package has ${array.length()} records; the limit is $MAX_IMPORT_RECORDS"
        }
        val list = mutableListOf<FamilyMember>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val fullName = obj.optString("fullName", "").trim()
            if (fullName.isEmpty()) continue
            val sourceId = obj.optLong("id", 0L)
            val dob = obj.optString("dob", "").ifBlank { obj.optString("birthYear", "") }
                .takeIf { it.isNotBlank() && it != "N/A" } ?: ""
            val uuid = obj.optString("uuid", "").trim().take(64)
            val gender = obj.optString("gender", "Male")
            val avatarId = obj.optString("avatarId", "adult_man")
            val generation = obj.optInt("generation", 2)
            val fatherId = obj.optLongOrNull("fatherId")
            val motherId = obj.optLongOrNull("motherId")
            val spouseId = obj.optLongOrNull("spouseId")
            val placeOfBirth = obj.optString("placeOfBirth", "")
            val contactPhone = obj.optString("contactPhone", "")
            val contactEmail = obj.optString("contactEmail", "")
            val currentResidence = obj.optString("currentResidence", "")
            val occupation = obj.optString("occupation", "")
            val bloodGroup = obj.optString("bloodGroup", "")
            val lifeNotes = obj.optString("lifeNotes", "")
            val isDeceased = obj.optBoolean("isDeceased", false)
            val dateOfDeath = obj.optString("dateOfDeath", "").ifBlank { null }
            val privacySetting = ExportPrivacy.fromString(
                obj.optString("exportPrivacyApplied", ExportPrivacy.NECESSARY_ONLY.name)
            ).name

            list.add(
                FamilyMember(
                    id = sourceId, // Sender's id; remapped by FamilyTreeRepository.importMembers
                    uuid = uuid, // blank for packages from v1.0; matched by name + DOB instead
                    fullName = fullName,
                    dob = dob,
                    gender = gender,
                    avatarId = avatarId,
                    fatherId = fatherId,
                    motherId = motherId,
                    spouseId = spouseId,
                    generation = generation.coerceIn(1, 20),
                    placeOfBirth = placeOfBirth,
                    contactPhone = contactPhone,
                    contactEmail = contactEmail,
                    currentResidence = currentResidence,
                    occupation = occupation,
                    bloodGroup = bloodGroup,
                    lifeNotes = lifeNotes,
                    isDeceased = isDeceased,
                    dateOfDeath = dateOfDeath,
                    exportPrivacySetting = privacySetting
                )
            )
        }
        return list
    }
}

private fun JSONObject.optLongOrNull(key: String): Long? =
    if (has(key) && !isNull(key)) optLong(key).takeIf { it != 0L } else null
