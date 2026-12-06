package com.hikmat.familytree.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import com.hikmat.familytree.data.photos.PhotoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikmat.familytree.data.model.DateUtils
import com.hikmat.familytree.data.model.ExportPrivacy
import com.hikmat.familytree.data.model.FamilyMember

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditMemberDialog(
    member: FamilyMember?,
    allMembers: List<FamilyMember>,
    onDismiss: () -> Unit,
    onSave: (FamilyMember) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val isNew = member == null || member.id == 0L

    var fullName by rememberSaveable { mutableStateOf(member?.fullName ?: "") }
    var dob by rememberSaveable { mutableStateOf(member?.dob ?: "") }
    var gender by rememberSaveable { mutableStateOf(member?.gender ?: "Male") }
    var avatarId by rememberSaveable { mutableStateOf(member?.avatarId ?: "adult_man_1") }
    var generation by rememberSaveable { mutableIntStateOf(member?.generation ?: 2) }

    var fatherId by rememberSaveable { mutableStateOf(member?.fatherId) }
    var motherId by rememberSaveable { mutableStateOf(member?.motherId) }
    var spouseId by rememberSaveable { mutableStateOf(member?.spouseId) }

    var placeOfBirth by rememberSaveable { mutableStateOf(member?.placeOfBirth ?: "") }
    var contactPhone by rememberSaveable { mutableStateOf(member?.contactPhone ?: "") }
    var contactEmail by rememberSaveable { mutableStateOf(member?.contactEmail ?: "") }
    var currentResidence by rememberSaveable { mutableStateOf(member?.currentResidence ?: "") }
    var occupation by rememberSaveable { mutableStateOf(member?.occupation ?: "") }
    var bloodGroup by rememberSaveable { mutableStateOf(member?.bloodGroup ?: "") }
    var lifeNotes by rememberSaveable { mutableStateOf(member?.lifeNotes ?: "") }

    var isDeceased by rememberSaveable { mutableStateOf(member?.isDeceased ?: false) }
    var dateOfDeath by rememberSaveable { mutableStateOf(member?.dateOfDeath ?: "") }

    // Export Privacy Option per profile!
    var exportPrivacy by rememberSaveable {
        mutableStateOf(member?.privacy ?: ExportPrivacy.NECESSARY_ONLY)
    }

    var nameError by rememberSaveable { mutableStateOf(false) }
    var photoPath by rememberSaveable { mutableStateOf(member?.photoPath) }
    var photoBusy by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            photoBusy = true
            scope.launch {
                val stored = withContext(Dispatchers.IO) {
                    runCatching { PhotoStore(context).importPhoto(uri) }.getOrNull()
                }
                if (stored != null) photoPath = stored
                photoBusy = false
            }
        }
    }

    // Generation follows from the parents (or a spouse who has parents); it's only chosen by hand
    // for people at the top of the tree.
    val byId = remember(allMembers) { allMembers.associateBy { it.id } }
    val autoGeneration: Int? = run {
        val parentGens = listOfNotNull(fatherId, motherId).mapNotNull { byId[it]?.generation }
        if (parentGens.isNotEmpty()) return@run parentGens.max() + 1
        val spouse = spouseId?.let(byId::get)
        if (spouse != null && (spouse.fatherId != null || spouse.motherId != null)) spouse.generation else null
    }

    // Dropdown expansion states
    var fatherExpanded by remember { mutableStateOf(false) }
    var motherExpanded by remember { mutableStateOf(false) }
    var spouseExpanded by remember { mutableStateOf(false) }
    var genderExpanded by remember { mutableStateOf(false) }
    var genExpanded by remember { mutableStateOf(false) }

    // A person can't be their own ancestor: exclude self and every descendant from the
    // parent pickers so the tree can never contain a cycle.
    val descendants = remember(allMembers, member?.id) { descendantIdsOf(member?.id, allMembers) }
    val potentialParents = allMembers.filter { it.id != member?.id && it.id !in descendants }
    val potentialSpouses = allMembers.filter { it.id != member?.id }

    // Field validation (only shown once the user has tried to save, or the field is non-blank)
    var attemptedSave by rememberSaveable { mutableStateOf(false) }
    val dobError: String? = when {
        dob.isBlank() -> if (attemptedSave) "Date of birth is required" else null
        !DateUtils.isValidDateOrYear(dob) -> "Use YYYY-MM-DD (e.g. 1985-04-23) or just a year"
        DateUtils.parse(dob)?.let { DateUtils.compare(it, DateUtils.today()) > 0 } == true ->
            "Date of birth can't be in the future"
        else -> null
    }
    val dodError: String? = when {
        !isDeceased || dateOfDeath.isBlank() -> null
        !DateUtils.isValidDateOrYear(dateOfDeath) -> "Use YYYY-MM-DD or just a year"
        (dateOfDeath.trim().take(4).toIntOrNull() ?: 0) < (dob.trim().take(4).toIntOrNull() ?: 0) ->
            "Date of passing is before date of birth"
        else -> null
    }
    val emailError: String? =
        if (contactEmail.isNotBlank() && !EMAIL_REGEX.matches(contactEmail.trim())) "Enter a valid email address" else null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("add_edit_member_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 40.dp)
        ) {
            // Title Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isNew) "Add Family Member" else "Edit Profile",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("dismiss_edit_button")) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Avatar Picker
            Text(
                text = "Choose Profile Avatar",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AvatarPresets.all.forEach { preset ->
                    val isSelected = avatarId == preset.id
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .clickable { avatarId = preset.id }
                            .then(
                                if (isSelected) {
                                    Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AvatarBadge(avatarId = preset.id, name = preset.title, size = 48.dp, showBorder = false)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarBadge(avatarId = avatarId, name = fullName, size = 48.dp, photoPath = photoPath)
                Spacer(modifier = Modifier.width(12.dp))
                OutlinedButton(
                    onClick = {
                        pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !photoBusy,
                    modifier = Modifier.testTag("pick_photo_button")
                ) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (photoBusy) "Adding…" else if (photoPath == null) "Add photo" else "Change photo")
                }
                if (photoPath != null) {
                    TextButton(onClick = { photoPath = null }) { Text("Remove") }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // EXPORT PRIVACY PREFERENCE (KEY USER REQUIREMENT)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_privacy_selector_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Export Privacy for this Profile",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Choose how this person's details are shared when exporting to relatives:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Option 1: Necessary Only
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { exportPrivacy = ExportPrivacy.NECESSARY_ONLY }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = exportPrivacy == ExportPrivacy.NECESSARY_ONLY,
                            onClick = { exportPrivacy = ExportPrivacy.NECESSARY_ONLY },
                            modifier = Modifier.testTag("privacy_radio_necessary")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Necessary Details Only (Privacy Protected)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Text(
                                "Shares name, photo, birth year, and family connections. Contact numbers, email, address, and private notes are hidden.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Option 2: All Details
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { exportPrivacy = ExportPrivacy.ALL_DETAILS }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = exportPrivacy == ExportPrivacy.ALL_DETAILS,
                            onClick = { exportPrivacy = ExportPrivacy.ALL_DETAILS },
                            modifier = Modifier.testTag("privacy_radio_all")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Show All Details", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Text(
                                "Shares full date of birth, contact phone, email, current residence, medical notes, and life notes.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Vital Details
            Text(
                text = "Vital Information",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = fullName,
                onValueChange = {
                    fullName = it
                    nameError = it.isBlank()
                },
                label = { Text("Full Name *") },
                isError = nameError,
                supportingText = if (nameError) { { Text("Full Name is required") } } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_full_name")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dob,
                    onValueChange = { dob = it },
                    label = { Text("Date of Birth (YYYY-MM-DD)") },
                    isError = dobError != null,
                    supportingText = if (dobError != null) { { Text(dobError) } } else null,
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_dob")
                )

                // Gender dropdown
                ExposedDropdownMenuBox(
                    expanded = genderExpanded,
                    onExpandedChange = { genderExpanded = it },
                    modifier = Modifier.weight(0.9f)
                ) {
                    OutlinedTextField(
                        value = gender,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Gender") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderExpanded) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = genderExpanded,
                        onDismissRequest = { genderExpanded = false }
                    ) {
                        listOf("Male", "Female", "Other").forEach { g ->
                            DropdownMenuItem(
                                text = { Text(g) },
                                onClick = {
                                    gender = g
                                    genderExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Generation Tier
            if (autoGeneration != null) {
                OutlinedTextField(
                    value = "Generation $autoGeneration (${generationLabel(autoGeneration)})",
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("Generation Level") },
                    supportingText = { Text("Set automatically from parents/spouse") },
                    modifier = Modifier.fillMaxWidth().testTag("input_generation_auto")
                )
            } else {
            ExposedDropdownMenuBox(
                expanded = genExpanded,
                onExpandedChange = { genExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = "Generation $generation (${generationLabel(generation)})",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Generation Level") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = genExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = genExpanded,
                    onDismissRequest = { genExpanded = false }
                ) {
                    (1..6).forEach { g ->
                        DropdownMenuItem(
                            text = {
                                Text("Generation $g (${generationLabel(g)})")
                            },
                            onClick = {
                                generation = g
                                genExpanded = false
                            }
                        )
                    }
                }
            }

            }
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = placeOfBirth,
                onValueChange = { placeOfBirth = it },
                label = { Text("Place of Birth") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_pob")
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Lineage Relationships
            Text(
                text = "Family Relationships",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Father Dropdown
            ExposedDropdownMenuBox(
                expanded = fatherExpanded,
                onExpandedChange = { fatherExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                val fatherName = potentialParents.find { it.id == fatherId }?.fullName ?: "None"
                OutlinedTextField(
                    value = fatherName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Father") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fatherExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = fatherExpanded,
                    onDismissRequest = { fatherExpanded = false }
                ) {
                    DropdownMenuItem(text = { Text("None") }, onClick = { fatherId = null; fatherExpanded = false })
                    potentialParents.forEach { p ->
                        DropdownMenuItem(
                            text = { Text("${p.fullName} (Gen ${p.generation})") },
                            onClick = { fatherId = p.id; fatherExpanded = false }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Mother Dropdown
            ExposedDropdownMenuBox(
                expanded = motherExpanded,
                onExpandedChange = { motherExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                val motherName = potentialParents.find { it.id == motherId }?.fullName ?: "None"
                OutlinedTextField(
                    value = motherName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Mother") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = motherExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = motherExpanded,
                    onDismissRequest = { motherExpanded = false }
                ) {
                    DropdownMenuItem(text = { Text("None") }, onClick = { motherId = null; motherExpanded = false })
                    potentialParents.forEach { p ->
                        DropdownMenuItem(
                            text = { Text("${p.fullName} (Gen ${p.generation})") },
                            onClick = { motherId = p.id; motherExpanded = false }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Spouse Dropdown
            ExposedDropdownMenuBox(
                expanded = spouseExpanded,
                onExpandedChange = { spouseExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                val spouseName = potentialSpouses.find { it.id == spouseId }?.fullName ?: "None"
                OutlinedTextField(
                    value = spouseName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Spouse / Partner") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = spouseExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = spouseExpanded,
                    onDismissRequest = { spouseExpanded = false }
                ) {
                    DropdownMenuItem(text = { Text("None") }, onClick = { spouseId = null; spouseExpanded = false })
                    potentialSpouses.forEach { s ->
                        DropdownMenuItem(
                            text = { Text("${s.fullName} (Gen ${s.generation})") },
                            onClick = { spouseId = s.id; spouseExpanded = false }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Contact & Personal Info
            Text(
                text = "Contact & Residence (Redacted when Necessary Only)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = contactPhone,
                onValueChange = { contactPhone = it },
                label = { Text("Phone Number") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_phone")
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = contactEmail,
                onValueChange = { contactEmail = it },
                label = { Text("Email Address") },
                isError = emailError != null,
                supportingText = if (emailError != null) { { Text(emailError) } } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_email")
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = currentResidence,
                onValueChange = { currentResidence = it },
                label = { Text("Current Residence / Address") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_residence")
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = occupation,
                    onValueChange = { occupation = it },
                    label = { Text("Occupation") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_occupation")
                )
                OutlinedTextField(
                    value = bloodGroup,
                    onValueChange = { bloodGroup = it },
                    label = { Text("Blood Group") },
                    modifier = Modifier
                        .weight(0.6f)
                        .testTag("input_blood_group")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = lifeNotes,
                onValueChange = { lifeNotes = it },
                label = { Text("Life Notes / Biography") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_life_notes")
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Deceased Checkbox
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isDeceased = !isDeceased }
            ) {
                Checkbox(
                    checked = isDeceased,
                    onCheckedChange = { isDeceased = it },
                    modifier = Modifier.testTag("checkbox_is_deceased")
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Person is deceased", fontWeight = FontWeight.Medium)
            }

            if (isDeceased) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = dateOfDeath,
                    onValueChange = { dateOfDeath = it },
                    label = { Text("Date of Passing (YYYY-MM-DD or Year)") },
                    isError = dodError != null,
                    supportingText = if (dodError != null) { { Text(dodError) } } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_dod")
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Save Button
            Button(
                onClick = {
                    attemptedSave = true
                    if (fullName.isBlank()) {
                        nameError = true
                        return@Button
                    }
                    if (dob.isBlank() || dobError != null || dodError != null || emailError != null) {
                        return@Button
                    }
                    // copy() keeps the permanent uuid; building a new object would give every edit a
                    // new identity and break duplicate-free importing.
                    val base = member ?: FamilyMember(fullName = "", dob = "")
                    val updated = base.copy(
                        id = member?.id ?: 0L,
                        photoPath = photoPath,
                        fullName = fullName.trim(),
                        dob = dob.trim(),
                        gender = gender,
                        avatarId = avatarId,
                        generation = autoGeneration ?: generation,
                        fatherId = fatherId,
                        motherId = motherId,
                        spouseId = spouseId,
                        placeOfBirth = placeOfBirth.trim(),
                        contactPhone = contactPhone.trim(),
                        contactEmail = contactEmail.trim(),
                        currentResidence = currentResidence.trim(),
                        occupation = occupation.trim(),
                        bloodGroup = bloodGroup.trim(),
                        lifeNotes = lifeNotes.trim(),
                        isDeceased = isDeceased,
                        dateOfDeath = if (isDeceased && dateOfDeath.isNotBlank()) dateOfDeath.trim() else null,
                        exportPrivacySetting = exportPrivacy.name
                    )
                    onSave(updated)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_member_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (isNew) "Add to Family Tree" else "Save Profile Changes", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private val EMAIL_REGEX = Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""")

/** All ids that descend from [rootId] (children, grandchildren, …). Cycle-safe. */
internal fun descendantIdsOf(rootId: Long?, members: List<FamilyMember>): Set<Long> {
    if (rootId == null || rootId == 0L) return emptySet()
    val childrenOf = HashMap<Long, MutableList<Long>>()
    members.forEach { m ->
        m.fatherId?.let { childrenOf.getOrPut(it) { mutableListOf() }.add(m.id) }
        m.motherId?.let { childrenOf.getOrPut(it) { mutableListOf() }.add(m.id) }
    }
    val result = HashSet<Long>()
    val stack = ArrayDeque(childrenOf[rootId].orEmpty())
    while (stack.isNotEmpty()) {
        val id = stack.removeLast()
        if (id != rootId && result.add(id)) stack.addAll(childrenOf[id].orEmpty())
    }
    return result
}

private fun generationLabel(g: Int): String = when (g) {
    1 -> "Eldest recorded / Ancestors"
    2 -> "Their children"
    3 -> "Grandchildren"
    4 -> "Great-grandchildren"
    else -> "Lineage tier $g"
}
