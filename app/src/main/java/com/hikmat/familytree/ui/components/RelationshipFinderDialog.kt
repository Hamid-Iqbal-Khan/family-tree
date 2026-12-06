package com.hikmat.familytree.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hikmat.familytree.data.family.RelationshipFinder
import com.hikmat.familytree.data.model.FamilyMember

/** "How are we related?": pick two people and get the English and Urdu kinship term. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelationshipFinderDialog(
    allMembers: List<FamilyMember>,
    initialPersonId: Long?,
    onDismiss: () -> Unit,
    initialOtherId: Long? = null
) {
    var aId by rememberSaveable { mutableStateOf(initialPersonId) }
    var bId by rememberSaveable { mutableStateOf(initialOtherId) }
    val a = allMembers.find { it.id == aId }
    val b = allMembers.find { it.id == bId }
    val result = remember(a, b, allMembers) {
        if (a != null && b != null) RelationshipFinder.describe(a, b, allMembers) else null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.testTag("relationship_finder_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
        ) {
            Text("How are we related?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            PersonPicker("Person", allMembers, aId, { aId = it }, "relation_pick_a")
            IconButton(
                onClick = { val t = aId; aId = bId; bId = t },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) { Icon(Icons.Default.SwapVert, contentDescription = "Swap the two people") }
            PersonPicker("is what to…", allMembers, bId, { bId = it }, "relation_pick_b")
            Spacer(Modifier.height(18.dp))

            if (a != null && b != null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth().testTag("relation_result")
                ) {
                    Column(Modifier.padding(16.dp)) {
                        if (result == null) {
                            Text(
                                "No family link is recorded between ${a.fullName} and ${b.fullName} yet. " +
                                    "Add the missing parents or spouses to connect them.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            Text(
                                "${a.fullName} is ${b.fullName}'s",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                result.english,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            result.local?.let {
                                Text(it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(result.path, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PersonPicker(
    label: String,
    members: List<FamilyMember>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    tag: String
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = members.find { it.id == selectedId }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected?.fullName ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text("Choose a relative") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor().testTag(tag)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            members.sortedBy { it.fullName.lowercase() }.forEach { m ->
                DropdownMenuItem(
                    text = { Text(m.fullName) },
                    onClick = { onSelect(m.id); expanded = false }
                )
            }
        }
    }
}
