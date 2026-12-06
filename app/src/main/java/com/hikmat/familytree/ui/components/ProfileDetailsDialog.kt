package com.hikmat.familytree.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikmat.familytree.data.model.ExportPrivacy
import com.hikmat.familytree.data.model.FamilyMember
import com.hikmat.familytree.data.model.HijriDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileDetailsDialog(
    member: FamilyMember,
    allMembers: List<FamilyMember>,
    onDismiss: () -> Unit,
    onEdit: (FamilyMember) -> Unit,
    onDelete: (FamilyMember) -> Unit,
    onTogglePrivacy: (FamilyMember) -> Unit,
    onNavigateToMember: (FamilyMember) -> Unit,
    onAddChild: (FamilyMember) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val membersMap = remember(allMembers) { allMembers.associateBy { it.id } }
    val father = member.fatherId?.let { membersMap[it] }
    val mother = member.motherId?.let { membersMap[it] }
    val spouse = member.spouseId?.let { membersMap[it] }
    val children = remember(allMembers, member.id) {
        allMembers.filter { it.fatherId == member.id || it.motherId == member.id }
    }
    val siblings = remember(allMembers, member.id, member.fatherId, member.motherId) {
        if (member.fatherId == null && member.motherId == null) emptyList()
        else allMembers.filter { other ->
            other.id != member.id &&
                ((member.fatherId != null && other.fatherId == member.fatherId) ||
                 (member.motherId != null && other.motherId == member.motherId))
        }
    }

    val isNecessaryOnly = member.privacy == ExportPrivacy.NECESSARY_ONLY

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("profile_details_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
        ) {
            // Header Bar with Close and Edit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_profile_button")) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }

                Row {
                    IconButton(
                        onClick = { onEdit(member) },
                        modifier = Modifier.testTag("edit_profile_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("delete_profile_button")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Member", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Profile Header with Avatar, Name, DOB & Age
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AvatarBadge(
                    avatarId = member.avatarId,
                    name = member.fullName,
                    size = 92.dp,
                    photoPath = member.photoPath
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = member.fullName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("profile_full_name")
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = member.getDisplayAgeOrLifespan(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )

                if (member.occupation.isNotBlank()) {
                    Text(
                        text = member.occupation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // EXPORT PRIVACY STATUS CARD (Key prompt requirement!)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_privacy_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isNecessaryOnly) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    }
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (isNecessaryOnly) Icons.Default.Lock else Icons.Default.Public,
                                contentDescription = null,
                                tint = if (isNecessaryOnly) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Export: ${member.privacy.label}",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (isNecessaryOnly) "Private info redacted when sharing" else "Full profile included when sharing",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = !isNecessaryOnly, // true = All Details
                            onCheckedChange = { onTogglePrivacy(member) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.primary,
                                checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("privacy_toggle_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (isNecessaryOnly) {
                            "🛡️ Relatives receiving export will see: Full Name, birth year (${member.getBirthYear()}), place of birth, occupation and family links. (Photos are never exported.) Phone, email, address, and medical/personal notes are hidden."
                        } else {
                            "📋 Relatives receiving export will see: Full Date of Birth (${member.dob}), contact numbers, email, full address, medical records, and personal life notes."
                        },
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // PERSONAL & VITAL DETAILS SECTION
            Text(
                text = "Personal Records & Vital Details",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    DetailRow(
                        icon = Icons.Default.Cake,
                        label = "Date of Birth (DOB)",
                        value = listOfNotNull(member.dob.ifBlank { "Not recorded" }, HijriDate.format(member.dob))
                            .joinToString("  •  ")
                    )
                    if (member.isDeceased) {
                        DetailRow(
                            icon = Icons.Default.Info,
                            label = "Date of Passing",
                            value = member.dateOfDeath?.let { d ->
                                listOfNotNull(d, HijriDate.format(d)).joinToString("  •  ")
                            } ?: "Recorded as deceased"
                        )
                    }
                    DetailRow(
                        icon = Icons.Default.Person,
                        label = "Gender & Generation",
                        value = "${member.gender} • Generation ${member.generation}"
                    )
                    if (member.placeOfBirth.isNotBlank()) {
                        DetailRow(
                            icon = Icons.Default.LocationOn,
                            label = "Place of Birth",
                            value = member.placeOfBirth
                        )
                    }
                    if (member.bloodGroup.isNotBlank()) {
                        DetailRow(
                            icon = Icons.Default.MedicalServices,
                            label = "Blood Group",
                            value = member.bloodGroup,
                            privacyTag = if (isNecessaryOnly) "Excluded in export" else "Shared in export"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // CONTACT & RESIDENCE
            Text(
                text = "Contact & Residence Details",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    DetailRow(
                        icon = Icons.Default.Phone,
                        label = "Phone Number",
                        value = member.contactPhone.ifBlank { "Not provided" },
                        privacyTag = if (isNecessaryOnly) "Protected" else "Shared"
                    )
                    DetailRow(
                        icon = Icons.Default.Email,
                        label = "Email Address",
                        value = member.contactEmail.ifBlank { "Not provided" },
                        privacyTag = if (isNecessaryOnly) "Protected" else "Shared"
                    )
                    DetailRow(
                        icon = Icons.Default.Home,
                        label = "Current Residence",
                        value = member.currentResidence.ifBlank { "Not provided" },
                        privacyTag = if (isNecessaryOnly) "Protected" else "Shared"
                    )
                }
            }

            if (member.lifeNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Personal Notes & Life Biography",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = member.lifeNotes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isNecessaryOnly) "🔒 Kept private in necessary export" else "Shared in full export",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // FAMILY CONNECTIONS & LINEAGE
            Text(
                text = "Family Lineage & Relations",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Parents
                if (father != null || mother != null) {
                    Text("Parents", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        father?.let { f ->
                            RelativeChip(name = "Father: ${f.fullName}", onClick = { onNavigateToMember(f) })
                        }
                        mother?.let { m ->
                            RelativeChip(name = "Mother: ${m.fullName}", onClick = { onNavigateToMember(m) })
                        }
                    }
                }

                // Spouse
                if (spouse != null) {
                    Text("Spouse / Partner", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    RelativeChip(name = "💍 ${spouse.fullName}", onClick = { onNavigateToMember(spouse) })
                }

                // Children
                Text("Children (${children.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                if (children.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        children.forEach { child ->
                            RelativeChip(name = "👶 ${child.fullName}", onClick = { onNavigateToMember(child) })
                        }
                    }
                } else {
                    Text("No children recorded", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                // Add Child Shortcut
                OutlinedButton(
                    onClick = { onAddChild(member) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .testTag("add_child_button")
                ) {
                    Text("+ Add Child to ${member.fullName.split(" ").first()}")
                }

                // Siblings
                if (siblings.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Siblings (${siblings.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        siblings.forEach { sib ->
                            RelativeChip(name = sib.fullName, onClick = { onNavigateToMember(sib) })
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Profile") },
            text = { Text("Are you sure you want to remove ${member.fullName} from the family tree?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(member)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    privacyTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (privacyTag != null) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (privacyTag == "Protected" || privacyTag.contains("Excluded")) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                }
            ) {
                Text(
                    text = privacyTag,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun RelativeChip(
    name: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}
