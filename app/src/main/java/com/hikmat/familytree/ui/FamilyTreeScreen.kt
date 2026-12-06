package com.hikmat.familytree.ui

import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.saveable.rememberSaveable
import com.hikmat.familytree.data.ecom.EcomCatalog
import com.hikmat.familytree.ui.components.OnboardingEmptyState
import com.hikmat.familytree.ui.components.RelationshipFinderDialog
import com.hikmat.familytree.ui.components.StoreStrip
import com.hikmat.familytree.ui.components.UpcomingDatesCard
import com.hikmat.familytree.ui.viewmodel.StoreViewModel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hikmat.familytree.data.model.ExportPrivacy
import com.hikmat.familytree.data.model.FamilyMember
import com.hikmat.familytree.ui.components.AddEditMemberDialog
import com.hikmat.familytree.ui.components.EcomBanner
import com.hikmat.familytree.ui.components.ExportShareDialog
import com.hikmat.familytree.ui.components.HierarchicalTreeCanvasView
import com.hikmat.familytree.ui.components.ImportFamilyDialog
import com.hikmat.familytree.ui.components.ProfileDetailsDialog
import com.hikmat.familytree.ui.components.TreeNodeCard
import com.hikmat.familytree.ui.viewmodel.FamilyTreeViewModel

enum class TreeViewMode(val title: String) {
    CANVAS_TREE("Tree Canvas"),
    TIER_CARDS("Tiers")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyTreeScreen(
    viewModel: FamilyTreeViewModel,
    storeViewModel: StoreViewModel,
    appLockEnabled: Boolean,
    onToggleAppLock: (Boolean) -> String?,
    modifier: Modifier = Modifier
) {
    val allMembers by viewModel.allMembers.collectAsStateWithLifecycle()
    val filteredMembers by viewModel.filteredMembers.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedGen by viewModel.selectedGeneration.collectAsStateWithLifecycle()

    val selectedMember by viewModel.selectedMember.collectAsStateWithLifecycle()
    val isAddEditOpen by viewModel.isAddEditDialogOpen.collectAsStateWithLifecycle()
    val memberToEdit by viewModel.memberToEdit.collectAsStateWithLifecycle()

    val isExportOpen by viewModel.isExportDialogOpen.collectAsStateWithLifecycle()
    val exportResult by viewModel.exportResult.collectAsStateWithLifecycle()
    val exportScopeMode by viewModel.exportScopeMode.collectAsStateWithLifecycle()
    val exportFormat by viewModel.exportFormat.collectAsStateWithLifecycle()

    val isImportOpen by viewModel.isImportDialogOpen.collectAsStateWithLifecycle()
    val userMessage by viewModel.userMessage.collectAsStateWithLifecycle()
    val userActivity by storeViewModel.userActivity.collectAsStateWithLifecycle()
    val isLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()
    val upcomingEvents by viewModel.upcomingEvents.collectAsStateWithLifecycle()
    val hasDemoFamily by viewModel.hasDemoFamily.collectAsStateWithLifecycle()
    val pendingImport by viewModel.pendingImport.collectAsStateWithLifecycle()
    val isRelationshipFinderOpen by viewModel.isRelationshipFinderOpen.collectAsStateWithLifecycle()
    var storeHidden by rememberSaveable { mutableStateOf(false) }
    var storeSheetOpen by rememberSaveable { mutableStateOf(false) }

    // Opening a profile also lets the store suggest age-appropriate books.
    val openProfile: (FamilyMember) -> Unit = { member ->
        viewModel.selectMember(member)
        storeViewModel.onProfileViewed(member)
    }

    var viewMode by remember { mutableStateOf(TreeViewMode.CANVAS_TREE) }

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    val availableGenerations by viewModel.availableGenerations.collectAsStateWithLifecycle()

    LaunchedEffect(userMessage) {
        val msg = userMessage ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = msg.text,
            actionLabel = msg.actionLabel,
            withDismissAction = msg.actionLabel != null,
            duration = if (msg.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) msg.onAction?.invoke()
        viewModel.clearUserMessage(msg)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {

                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Park,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Family Tree",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${allMembers.size} relatives",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        // Secure Export button
                        IconButton(
                            onClick = { viewModel.openExportDialog() },
                            modifier = Modifier.testTag("open_export_dialog_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Export & Share Data Securely",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Overflow Menu
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Options")
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Export & Share") },
                                leadingIcon = { Icon(Icons.Default.Security, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    viewModel.openExportDialog()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Import Shared Records") },
                                leadingIcon = { Icon(Icons.Default.FileDownload, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    viewModel.openImportDialog()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("How are we related?") },
                                leadingIcon = { Icon(Icons.Default.Diversity3, contentDescription = null) },
                                enabled = allMembers.size >= 2,
                                onClick = {
                                    menuExpanded = false
                                    viewModel.openRelationshipFinder()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (hasDemoFamily) "Remove demo family" else "Load demo family") },
                                leadingIcon = { Icon(Icons.Default.Groups, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    if (hasDemoFamily) viewModel.removeDemoFamily() else viewModel.loadDemoFamily()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (appLockEnabled) "Turn off app lock" else "Lock app with fingerprint/PIN") },
                                leadingIcon = { Icon(if (appLockEnabled) Icons.Default.LockOpen else Icons.Default.Lock, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    val error = onToggleAppLock(!appLockEnabled)
                                    viewModel.showMessage(
                                        error ?: if (!appLockEnabled) "App lock turned on" else "App lock turned off"
                                    )
                                }
                            )
                            if (storeHidden) {
                                DropdownMenuItem(
                                    text = { Text(EcomCatalog.store.name) },
                                    leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        storeSheetOpen = true
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
                // Slim, dismissible store strip (the full catalogue opens on tap).
                if (!storeHidden && allMembers.isNotEmpty()) {
                    StoreStrip(
                        onOpen = { storeSheetOpen = true },
                        onDismiss = { storeHidden = true }
                    )
                }
            }
        },
        floatingActionButton = {
            if (allMembers.isNotEmpty()) ExtendedFloatingActionButton(
                onClick = { viewModel.openAddMember() },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add Relative", fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_member")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search and Generation Filters (hidden until there is someone to search)
            if (allMembers.isNotEmpty()) Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.onSearchQueryChange(it) },
                    placeholder = { Text("Search name, place or year", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_family_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Generation Filter Chips and View Mode Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // View Mode Toggle Chips
                    FilterChip(
                        selected = viewMode == TreeViewMode.CANVAS_TREE,
                        onClick = { viewMode = TreeViewMode.CANVAS_TREE },
                        leadingIcon = { Icon(Icons.Default.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Tree Canvas", fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.testTag("view_mode_canvas")
                    )

                    FilterChip(
                        selected = viewMode == TreeViewMode.TIER_CARDS,
                        onClick = { viewMode = TreeViewMode.TIER_CARDS },
                        leadingIcon = { Icon(Icons.Default.ViewAgenda, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Tiers") },
                        modifier = Modifier.testTag("view_mode_tiers")
                    )

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )

                    FilterChip(
                        selected = selectedGen == null,
                        onClick = { viewModel.onSelectGeneration(null) },
                        label = { Text("All Tiers") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("filter_gen_all")
                    )
                    availableGenerations.forEach { gen ->
                        FilterChip(
                            selected = selectedGen == gen,
                            onClick = { viewModel.onSelectGeneration(if (selectedGen == gen) null else gen) },
                            label = { Text(generationChipLabel(gen)) },
                            modifier = Modifier.testTag("filter_gen_$gen")
                        )
                    }
                }
            }

            UpcomingDatesCard(
                events = upcomingEvents,
                onOpen = { openProfile(it.member) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            if (!isLoaded) {
                Box(Modifier.fillMaxSize())
            } else if (allMembers.isEmpty()) {
                OnboardingEmptyState(
                    onAddYourself = { viewModel.openAddYourself() },
                    onExploreDemo = { viewModel.loadDemoFamily() },
                    onImport = { viewModel.openImportDialog() }
                )
            } else if (filteredMembers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Park,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = when {
                                allMembers.isEmpty() -> "Your family tree is empty"
                                searchQuery.isNotEmpty() -> "No relatives matched '$searchQuery'"
                                else -> "No relatives in this generation"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Try a different name, or clear the filters.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (viewMode == TreeViewMode.CANVAS_TREE) {
                // HIERARCHICAL TREE CANVAS VIEW WITH CUSTOM CONNECTOR LINES
                HierarchicalTreeCanvasView(
                    members = filteredMembers,
                    onMemberClick = openProfile,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // GENERATION TIER CARDS LIST
                val groupedByGeneration = remember(filteredMembers) {
                    filteredMembers.groupBy { it.generation }.toSortedMap()
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("main_tree_list"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    groupedByGeneration.forEach { (generation, membersInGen) ->
                        item(key = "gen_header_$generation") {
                            GenerationTierSection(
                                generation = generation,
                                members = membersInGen,
                                onMemberClick = openProfile
                            )
                        }
                    }
                }
            }
        }
    }

    // PROFILE DETAILS MODAL SHEET
    selectedMember?.let { member ->
        ProfileDetailsDialog(
            member = member,
            allMembers = allMembers,
            onDismiss = { viewModel.selectMember(null) },
            onEdit = { toEdit ->
                viewModel.openEditMember(toEdit)
            },
            onDelete = { toDelete ->
                viewModel.deleteMember(toDelete)
            },
            onTogglePrivacy = { toToggle ->
                viewModel.toggleProfilePrivacy(toToggle)
            },
            onNavigateToMember = openProfile,
            onAddChild = { parent ->
                viewModel.openAddMember(suggestedParentId = parent.id)
            }
        )
    }

    // ADD / EDIT DIALOG
    if (isAddEditOpen) {
        AddEditMemberDialog(
            member = memberToEdit,
            allMembers = allMembers,
            onDismiss = { viewModel.closeAddEdit() },
            onSave = { updated ->
                viewModel.saveMember(updated)
            }
        )
    }

    // EXPORT & SHARE DIALOG
    if (isExportOpen) {
        ExportShareDialog(
            exportResult = exportResult,
            currentScopeMode = exportScopeMode,
            currentFormat = exportFormat,
            onScopeModeChange = { viewModel.setExportScopeMode(it) },
            onFormatChange = { viewModel.setExportFormat(it) },
            onShare = { ctx -> viewModel.shareExport(ctx) },
            onDismiss = { viewModel.closeExportDialog() }
        )
    }

    // IMPORT DIALOG
    if (isImportOpen) {
        ImportFamilyDialog(
            onDismiss = { viewModel.closeImportDialog() },
            onImport = { json -> viewModel.importFamilyJson(json) },
            onError = { msg -> viewModel.showMessage(msg) },
            initialFileText = pendingImport
        )
    }

    if (isRelationshipFinderOpen) {
        RelationshipFinderDialog(
            allMembers = allMembers,
            initialPersonId = selectedMember?.id,
            onDismiss = { viewModel.closeRelationshipFinder() }
        )
    }

    if (storeSheetOpen) {
        ModalBottomSheet(onDismissRequest = { storeSheetOpen = false }) {
            EcomBanner(
                userActivity = userActivity,
                onSectionChange = storeViewModel::setBannerSection,
                onBookSubcategoryChange = storeViewModel::setBookSubcategory,
                onRecipeSubcategoryChange = storeViewModel::setRecipeSubcategory,
                onLanguageChange = storeViewModel::setUserLanguage,
                onKidAgeChange = storeViewModel::setUserChildAgeRange,
                onItemViewed = storeViewModel::recordItemViewed,
                initiallyExpanded = true,
                modifier = Modifier.padding(bottom = 24.dp)
            )
        }
    }
}

private fun generationChipLabel(gen: Int): String = "Gen ${romanNumeral(gen)}"

internal fun romanNumeral(n: Int): String {
    if (n !in 1..39) return n.toString()
    val tens = listOf("", "X", "XX", "XXX")
    val ones = listOf("", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX")
    return tens[n / 10] + ones[n % 10]
}

/**
 * High-level Generation Tier Section:
 * Organizes tree levels with lineage lines and cleanly displays high-level node cards
 * strictly featuring images (avatars) and names for visual clarity!
 */
@Composable
private fun GenerationTierSection(
    generation: Int,
    members: List<FamilyMember>,
    onMemberClick: (FamilyMember) -> Unit
) {
    // Generation 1 is simply the eldest generation recorded, so labels avoid assuming roles.
    val tierTitle = if (generation == 1) "Generation ${romanNumeral(generation)} • Eldest recorded"
        else "Generation ${romanNumeral(generation)}"

    val tierSubtitle = "${members.size} " + if (members.size == 1) "profile" else "profiles"

    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Tier Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$generation",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tierTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = tierSubtitle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Lineage Line Connector
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Main High-level Cards Row: Focuses on Images & Names for Maximum Clarity
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(members, key = { it.id }) { member ->
                    TreeNodeCard(
                        member = member,
                        onClick = { onMemberClick(member) }
                    )
                }
            }
        }
    }
}
