package com.hikmat.familytree.ui.viewmodel

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hikmat.familytree.data.export.ExportFormat
import com.hikmat.familytree.data.export.ExportResult
import com.hikmat.familytree.data.export.ExportScopeMode
import com.hikmat.familytree.data.export.FamilyTreeExporter
import com.hikmat.familytree.data.family.GenerationResolver
import com.hikmat.familytree.data.family.UpcomingDates
import com.hikmat.familytree.data.family.UpcomingEvent
import com.hikmat.familytree.data.model.DateUtils
import com.hikmat.familytree.data.model.ExportPrivacy
import com.hikmat.familytree.data.model.FamilyMember
import com.hikmat.familytree.data.photos.PhotoStore
import com.hikmat.familytree.data.repository.DeletedSnapshot
import com.hikmat.familytree.data.repository.FamilyTreeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A one-off message for the Snackbar, optionally with an action such as "Undo". */
data class UiMessage(
    val text: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val id: Long = System.nanoTime()
)

class FamilyTreeViewModel(
    private val repository: FamilyTreeRepository,
    private val savedState: SavedStateHandle = SavedStateHandle(),
    private val photoStore: PhotoStore? = null
) : ViewModel() {

    /** `null` until the database has emitted once, so the UI can tell "loading" from "empty". */
    private val _loadedMembers = repository.allMembers
        // Generations are derived from parent links, never trusted from user input.
        .map { GenerationResolver.withDerivedGenerations(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _rawMembers: StateFlow<List<FamilyMember>> = _loadedMembers
        .map { it.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val isLoaded: StateFlow<Boolean> = _loadedMembers
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _searchQuery = MutableStateFlow(savedState.get<String>(KEY_QUERY) ?: "")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedGeneration = MutableStateFlow(savedState.get<Int>(KEY_GEN))
    val selectedGeneration: StateFlow<Int?> = _selectedGeneration.asStateFlow()

    // Filtered members for display
    val filteredMembers: StateFlow<List<FamilyMember>> = combine(
        _rawMembers,
        _searchQuery,
        _selectedGeneration
    ) { members, query, gen ->
        val q = query.trim()
        members.filter { member ->
            val matchesQuery = q.isBlank() ||
                member.fullName.contains(q, ignoreCase = true) ||
                member.dob.contains(q, ignoreCase = true) ||
                member.placeOfBirth.contains(q, ignoreCase = true) ||
                member.occupation.contains(q, ignoreCase = true) ||
                member.currentResidence.contains(q, ignoreCase = true)
            val matchesGen = gen == null || member.generation == gen
            matchesQuery && matchesGen
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMembers: StateFlow<List<FamilyMember>> = _rawMembers

    /** Generations actually present in the tree, so filter chips cover Gen IV, V, … too. */
    val availableGenerations: StateFlow<List<Int>> = _rawMembers
        .map { members -> members.map { it.generation }.distinct().sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Birthdays and death anniversaries in the next 30 days. */
    val upcomingEvents: StateFlow<List<UpcomingEvent>> = _rawMembers
        .map { UpcomingDates.compute(it, DateUtils.today(), withinDays = 30) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hasDemoFamily: StateFlow<Boolean> = _rawMembers
        .map { list -> list.any { it.uuid.startsWith(FamilyTreeRepository.DEMO_UUID_PREFIX) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // The open profile is stored by id in SavedStateHandle (survives process death) and always
    // resolved against the live records, so it can never show stale data after an edit.
    private val _selectedMemberId = MutableStateFlow(savedState.get<Long>(KEY_SELECTED))
    val selectedMember: StateFlow<FamilyMember?> = combine(_rawMembers, _selectedMemberId) { members, id ->
        id?.let { wanted -> members.find { it.id == wanted } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Add / Edit Dialog state
    private val _isAddEditDialogOpen = MutableStateFlow(false)
    val isAddEditDialogOpen: StateFlow<Boolean> = _isAddEditDialogOpen.asStateFlow()

    private val _memberToEdit = MutableStateFlow<FamilyMember?>(null)
    val memberToEdit: StateFlow<FamilyMember?> = _memberToEdit.asStateFlow()

    // Export Dialog state
    private val _isExportDialogOpen = MutableStateFlow(false)
    val isExportDialogOpen: StateFlow<Boolean> = _isExportDialogOpen.asStateFlow()

    private val _exportScopeMode = MutableStateFlow(ExportScopeMode.RESPECT_PROFILE_SETTINGS)
    val exportScopeMode: StateFlow<ExportScopeMode> = _exportScopeMode.asStateFlow()

    private val _exportFormat = MutableStateFlow(ExportFormat.PRINTABLE_PDF)
    val exportFormat: StateFlow<ExportFormat> = _exportFormat.asStateFlow()

    /** Export preview, derived reactively from live records + chosen options. */
    val exportResult: StateFlow<ExportResult?> = combine(
        _rawMembers, _exportScopeMode, _exportFormat, _isExportDialogOpen
    ) { members, scope, format, open ->
        if (!open) null
        else FamilyTreeExporter.generateExport(members = members, scopeMode = scope, format = format)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Import Dialog state
    private val _isImportDialogOpen = MutableStateFlow(false)
    val isImportDialogOpen: StateFlow<Boolean> = _isImportDialogOpen.asStateFlow()

    /** Text of a file another app (e.g. WhatsApp) opened with us, waiting for the user to confirm. */
    private val _pendingImport = MutableStateFlow<String?>(null)
    val pendingImport: StateFlow<String?> = _pendingImport.asStateFlow()

    // Relationship finder
    private val _isRelationshipFinderOpen = MutableStateFlow(false)
    val isRelationshipFinderOpen: StateFlow<Boolean> = _isRelationshipFinderOpen.asStateFlow()

    // User feedback messages
    private val _userMessage = MutableStateFlow<UiMessage?>(null)
    val userMessage: StateFlow<UiMessage?> = _userMessage.asStateFlow()

    init {
        // Remove photo files no longer referenced by anyone (e.g. a cancelled form).
        // Runs once after the first real load, never against the initial empty list.
        viewModelScope.launch {
            val members = _loadedMembers.first { it != null }.orEmpty()
            withContext(Dispatchers.IO) {
                photoStore?.deleteOrphans(members.mapNotNull { it.photoPath }.toSet())
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        savedState[KEY_QUERY] = query
    }

    fun onSelectGeneration(gen: Int?) {
        _selectedGeneration.value = gen
        savedState[KEY_GEN] = gen
    }

    fun selectMember(member: FamilyMember?) {
        _selectedMemberId.value = member?.id
        savedState[KEY_SELECTED] = member?.id
    }

    fun openAddMember(suggestedParentId: Long? = null) {
        val parent = suggestedParentId?.let { id -> _rawMembers.value.find { it.id == id } }
        val newMember = FamilyMember(
            id = 0,
            fullName = "",
            dob = "",
            gender = "Male",
            avatarId = "adult_man_1",
            fatherId = when (parent?.gender) {
                "Male" -> parent.id
                "Female" -> parent.spouseId
                else -> null
            },
            motherId = when (parent?.gender) {
                "Female" -> parent.id
                "Male" -> parent.spouseId
                else -> null
            },
            generation = parent?.let { it.generation + 1 } ?: 1,
            exportPrivacySetting = ExportPrivacy.NECESSARY_ONLY.name
        )
        _memberToEdit.value = newMember
        _isAddEditDialogOpen.value = true
    }

    /** Onboarding: start the tree with the user themself. */
    fun openAddYourself() {
        _memberToEdit.value = FamilyMember(
            id = 0, fullName = "", dob = "", gender = "Male", avatarId = "adult_man_1", generation = 1
        )
        _isAddEditDialogOpen.value = true
    }

    fun openEditMember(member: FamilyMember) {
        _memberToEdit.value = member
        _isAddEditDialogOpen.value = true
    }

    fun closeAddEdit() {
        _isAddEditDialogOpen.value = false
        _memberToEdit.value = null
    }

    fun saveMember(member: FamilyMember) {
        viewModelScope.launch {
            try {
                val isNew = member.id == 0L
                val id = repository.saveMember(member)
                _userMessage.value = UiMessage(
                    if (isNew) "Added ${member.fullName} to family tree"
                    else "Updated ${member.fullName}'s profile"
                )
                if (_selectedMemberId.value != null) selectMember(repository.getMemberById(id))
                closeAddEdit()
            } catch (e: Exception) {
                _userMessage.value = UiMessage("Couldn't save: ${e.localizedMessage ?: "unknown error"}")
            }
        }
    }

    fun deleteMember(member: FamilyMember) {
        viewModelScope.launch {
            val snapshot = repository.deleteMember(member)
            if (_selectedMemberId.value == member.id) selectMember(null)
            _userMessage.value = UiMessage(
                text = "Removed ${member.fullName}",
                actionLabel = "Undo",
                onAction = { undoDelete(snapshot) }
            )
        }
    }

    private fun undoDelete(snapshot: DeletedSnapshot) {
        viewModelScope.launch {
            repository.restoreDeleted(snapshot)
            _userMessage.value = UiMessage("Restored ${snapshot.member.fullName}")
        }
    }

    fun toggleProfilePrivacy(member: FamilyMember) {
        val newPrivacy = if (member.privacy == ExportPrivacy.ALL_DETAILS) {
            ExportPrivacy.NECESSARY_ONLY
        } else {
            ExportPrivacy.ALL_DETAILS
        }
        viewModelScope.launch {
            repository.updatePrivacySetting(member.id, newPrivacy.name)
            _userMessage.value = UiMessage("${member.fullName}: Export set to ${newPrivacy.label}")
        }
    }

    fun openExportDialog() {
        _isExportDialogOpen.value = true
    }

    fun closeExportDialog() {
        _isExportDialogOpen.value = false
    }

    fun setExportScopeMode(mode: ExportScopeMode) {
        _exportScopeMode.value = mode
    }

    fun setExportFormat(format: ExportFormat) {
        _exportFormat.value = format
    }

    fun shareExport(context: Context) {
        val result = exportResult.value ?: return
        viewModelScope.launch {
            try {
                // Writing a PDF can take a moment for big trees: do it off the main thread.
                withContext(Dispatchers.IO) { FamilyTreeExporter.prepareShareFile(context, result) }
                    .let { FamilyTreeExporter.launchShare(context, result, it) }
            } catch (e: Exception) {
                _userMessage.value = UiMessage("Couldn't share: ${e.localizedMessage ?: "unknown error"}")
            }
        }
    }

    fun openImportDialog() {
        _isImportDialogOpen.value = true
    }

    fun closeImportDialog() {
        _isImportDialogOpen.value = false
        _pendingImport.value = null
    }

    /** Called when another app opens a shared .json file with us. */
    fun onIncomingFile(text: String) {
        _pendingImport.value = text
        _isImportDialogOpen.value = true
    }

    fun importFamilyJson(jsonContent: String) {
        viewModelScope.launch {
            try {
                val parsed = withContext(Dispatchers.Default) {
                    FamilyTreeExporter.parseImportJson(jsonContent)
                }
                if (parsed.isNotEmpty()) {
                    val summary = repository.importMembers(parsed)
                    _userMessage.value = UiMessage(
                        when {
                            summary.updated == 0 -> "Added ${summary.added} relatives"
                            summary.added == 0 -> "Updated ${summary.updated} relatives you already had"
                            else -> "Added ${summary.added} new and updated ${summary.updated} existing relatives"
                        }
                    )
                    closeImportDialog()
                } else {
                    _userMessage.value = UiMessage("No valid records found in import data")
                }
            } catch (e: Exception) {
                _userMessage.value = UiMessage("Import failed: ${e.localizedMessage ?: "Invalid format"}")
            }
        }
    }

    /** Reports a problem that happened outside the ViewModel (e.g. reading a picked file). */
    fun showMessage(message: String) {
        _userMessage.value = UiMessage(message)
    }

    fun loadDemoFamily() {
        viewModelScope.launch {
            repository.loadDemoFamily()
            _userMessage.value = UiMessage("Demo family loaded. Remove it any time from the menu.")
        }
    }

    fun removeDemoFamily() {
        viewModelScope.launch {
            val n = repository.removeDemoFamily()
            selectMember(null)
            _userMessage.value = UiMessage("Removed $n demo relatives")
        }
    }

    fun openRelationshipFinder() {
        _isRelationshipFinderOpen.value = true
    }

    fun closeRelationshipFinder() {
        _isRelationshipFinderOpen.value = false
    }

    fun clearUserMessage(message: UiMessage) {
        if (_userMessage.value?.id == message.id) _userMessage.value = null
    }

    companion object {
        private const val KEY_SELECTED = "selected_member_id"
        private const val KEY_QUERY = "search_query"
        private const val KEY_GEN = "selected_generation"

        fun factory(repository: FamilyTreeRepository, photoStore: PhotoStore) = viewModelFactory {
            initializer { FamilyTreeViewModel(repository, createSavedStateHandle(), photoStore) }
        }
    }
}
