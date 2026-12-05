package com.example.data.export

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.ExportPrivacy
import com.example.data.model.FamilyMember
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
    FAMILY_DOSSIER("Readable Family Dossier (.txt)", "txt"),
    JSON_PACKAGE("Secure JSON Package (.json)", "json")
}

data class ExportResult(
    val title: String,
    val content: String,
    val fullDetailsCount: Int,
    val necessaryOnlyCount: Int,
    val format: ExportFormat,
    val mode: ExportScopeMode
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
            ExportFormat.FAMILY_DOSSIER -> buildDossierText(evaluatedMembers, membersMap, scopeMode)
            ExportFormat.JSON_PACKAGE -> buildJsonPackage(evaluatedMembers, membersMap, scopeMode)
        }

        val exportTitle = "Family_Tree_Export_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())}.${format.extension}"

        return ExportResult(
            title = exportTitle,
            content = content,
            fullDetailsCount = fullCount,
            necessaryOnlyCount = necessaryCount,
            format = format,
            mode = scopeMode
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
            val genName = when (gen) {
                1 -> "GENERATION I: ANCESTORS & GRANDPARENTS"
                2 -> "GENERATION II: PARENTS, AUNTS & UNCLES"
                3 -> "GENERATION III: CHILDREN & COUSINS"
                4 -> "GENERATION IV: GRANDCHILDREN"
                else -> "GENERATION $gen"
            }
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
        root.put("version", "1.0")
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(Date()))
        root.put("privacyScopeMode", scopeMode.name)
        root.put("totalRecords", evaluatedMembers.size)

        val membersArray = JSONArray()

        evaluatedMembers.forEach { (member, privacy) ->
            val isFull = (privacy == ExportPrivacy.ALL_DETAILS)
            val obj = JSONObject()
            obj.put("id", member.id)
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
                obj.put("birthYear", member.getBirthYear())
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
    fun shareViaIntent(context: Context, exportResult: ExportResult) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        // Keep only the latest export on disk; these files can contain personal data.
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, exportResult.title)
        file.writeText(exportResult.content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (exportResult.format == ExportFormat.JSON_PACKAGE) "application/json" else "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Family Tree Records (${exportResult.title})")
            putExtra(Intent.EXTRA_STREAM, uri)
            if (exportResult.content.length <= INLINE_TEXT_LIMIT) {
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
     * the repository remaps them to fresh local ids on insert.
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
