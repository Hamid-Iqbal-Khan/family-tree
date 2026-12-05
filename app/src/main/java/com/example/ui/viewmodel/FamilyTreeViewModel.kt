package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.export.ExportFormat
import com.example.data.export.ExportResult
import com.example.data.export.ExportScopeMode
import com.example.data.export.FamilyTreeExporter
import com.example.data.model.ExportPrivacy
import com.example.data.model.FamilyMember
import com.example.data.repository.FamilyTreeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FamilyTreeViewModel(private val repository: FamilyTreeRepository) : ViewModel() {

    private val _rawMembers = repository.allMembers
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedGeneration = MutableStateFlow<Int?>(null) // null = all
    val selectedGeneration: StateFlow<Int?> = _selectedGeneration.asStateFlow()

    // Filtered members for display
    val filteredMembers: StateFlow<List<FamilyMember>> = combine(
        _rawMembers,
        _searchQuery,
        _selectedGeneration
    ) { members, query, gen ->
        members.filter { member ->
            val matchesQuery = query.isBlank() ||
                member.fullName.contains(query, ignoreCase = true) ||
                member.dob.contains(query, ignoreCase = true) ||
                member.placeOfBirth.contains(query, ignoreCase = true) ||
                member.occupation.contains(query, ignoreCase = true)
            val matchesGen = gen == null || member.generation == gen
            matchesQuery && matchesGen
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allMembers: StateFlow<List<FamilyMember>> = _rawMembers

    /** Generations actually present in the tree, so filter chips cover Gen IV, V, … too. */
    val availableGenerations: StateFlow<List<Int>> = _rawMembers
        .map { members -> members.map { it.generation }.distinct().sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Selected member for Profile Details Dialog
    private val _selectedMember = MutableStateFlow<FamilyMember?>(null)
    val selectedMember: StateFlow<FamilyMember?> = _selectedMember.asStateFlow()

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

    private val _exportFormat = MutableStateFlow(ExportFormat.FAMILY_DOSSIER)
    val exportFormat: StateFlow<ExportFormat> = _exportFormat.asStateFlow()

    /**
     * Export preview is derived reactively from the live records + chosen options, so it can never
     * show stale data (previously it was recomputed by hand right after a DB write, before Room had
     * emitted the updated rows, so a privacy toggle often wasn't reflected in the preview).
     */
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

    // User feedback messages
    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    // Developer User Activity & E-Commerce Recommendation State
    private val _userActivity = MutableStateFlow(
        com.example.data.ecom.UserActivitySnapshot(
            activeSection = com.example.data.ecom.MainBannerSection.BOOKS,
            selectedBookSubcategory = "Islamic Books",
            selectedRecipeSubcategory = "Biryani",
            selectedLanguage = "English",
            childAgeRange = "Ages 6-9",
            profilesViewedCount = 0,
            treeInteractionsCount = 0,
            booksExploredCount = 0,
            recipesExploredCount = 0,
            activeProfileName = null,
            lastAction = "Browsing Tree View",
            sessionDurationMinutes = 15
        )
    )
    val userActivity: StateFlow<com.example.data.ecom.UserActivitySnapshot> = _userActivity.asStateFlow()

    fun setBannerSection(section: com.example.data.ecom.MainBannerSection) {
        _userActivity.value = _userActivity.value.copy(
            activeSection = section,
            lastAction = "Switched to ${section.title} section"
        )
    }

    fun setBookSubcategory(subcat: String) {
        _userActivity.value = _userActivity.value.copy(
            selectedBookSubcategory = subcat,
            lastAction = "Selected book category: $subcat"
        )
    }

    fun setRecipeSubcategory(subcat: String) {
        _userActivity.value = _userActivity.value.copy(
            selectedRecipeSubcategory = subcat,
            lastAction = "Selected recipe category: $subcat"
        )
    }

    fun setUserLanguage(language: String) {
        _userActivity.value = _userActivity.value.copy(
            selectedLanguage = language,
            lastAction = "Set language preference to $language"
        )
    }

    fun setUserChildAgeRange(ageRange: String) {
        _userActivity.value = _userActivity.value.copy(
            childAgeRange = ageRange,
            lastAction = "Set child age group to $ageRange"
        )
    }

    fun recordItemViewed(item: com.example.data.ecom.EcomItem) {
        if (item.section == com.example.data.ecom.MainBannerSection.BOOKS) {
            _userActivity.value = _userActivity.value.copy(
                booksExploredCount = _userActivity.value.booksExploredCount + 1,
                lastAction = "Viewed book: ${item.title}"
            )
        } else {
            _userActivity.value = _userActivity.value.copy(
                recipesExploredCount = _userActivity.value.recipesExploredCount + 1,
                lastAction = "Viewed recipe with spices: ${item.title}"
            )
        }
    }

    fun recordTreeInteraction() {
        _userActivity.value = _userActivity.value.copy(
            treeInteractionsCount = _userActivity.value.treeInteractionsCount + 1
        )
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onSelectGeneration(gen: Int?) {
        _selectedGeneration.value = gen
    }

    fun selectMember(member: FamilyMember?) {
        _selectedMember.value = member
        if (member != null) {
            // Only nudge the book shelf toward kids' titles when browsing a child's profile.
            // (The previous version switched the store to recipes for every female profile —
            // a gender stereotype that also overrode the user's own category choice.)
            val current = _userActivity.value
            _userActivity.value = current.copy(
                profilesViewedCount = current.profilesViewedCount + 1,
                activeProfileName = member.fullName,
                selectedBookSubcategory = if (member.generation >= 3 &&
                    current.activeSection == com.example.data.ecom.MainBannerSection.BOOKS
                ) "Kids Books" else current.selectedBookSubcategory,
                lastAction = "Inspected profile: ${member.fullName}"
            )
        }
    }

    fun openAddMember(suggestedParentId: Long? = null, suggestedGeneration: Int? = null) {
        val parent = suggestedParentId?.let { id -> _rawMembers.value.find { it.id == id } }
        val nextGen = suggestedGeneration ?: if (parent != null) parent.generation + 1 else 2
        val newMember = FamilyMember(
            id = 0,
            fullName = "",
            dob = "1990-01-01",
            gender = "Male",
            avatarId = "adult_man_1",
            fatherId = if (parent?.gender == "Male") parent.id
                else if (parent?.gender == "Female") parent.spouseId else null,
            motherId = if (parent?.gender == "Female") parent.id
                else if (parent?.gender == "Male") parent.spouseId else null,
            generation = nextGen,
            exportPrivacySetting = ExportPrivacy.NECESSARY_ONLY.name
        )
        _memberToEdit.value = newMember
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
                _userMessage.value = if (isNew) "Added ${member.fullName} to family tree"
                else "Updated ${member.fullName}'s profile"
                if (_selectedMember.value != null) {
                    _selectedMember.value = repository.getMemberById(id)
                }
                closeAddEdit()
            } catch (e: Exception) {
                _userMessage.value = "Couldn't save: ${e.localizedMessage ?: "unknown error"}"
            }
        }
    }

    fun deleteMember(member: FamilyMember) {
        viewModelScope.launch {
            repository.deleteMember(member)
            if (_selectedMember.value?.id == member.id) {
                _selectedMember.value = null
            }
            _userMessage.value = "Removed ${member.fullName}"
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
            val updated = member.copy(exportPrivacySetting = newPrivacy.name)
            if (_selectedMember.value?.id == member.id) {
                _selectedMember.value = updated
            }
            _userMessage.value = "${member.fullName}: Export set to ${newPrivacy.label}"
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
        try {
            FamilyTreeExporter.shareViaIntent(context, result)
        } catch (e: Exception) {
            _userMessage.value = "Couldn't open share sheet: ${e.localizedMessage ?: "unknown error"}"
        }
    }

    fun openImportDialog() {
        _isImportDialogOpen.value = true
    }

    fun closeImportDialog() {
        _isImportDialogOpen.value = false
    }

    fun importFamilyJson(jsonContent: String) {
        viewModelScope.launch {
            try {
                val parsed = withContext(Dispatchers.Default) {
                    FamilyTreeExporter.parseImportJson(jsonContent)
                }
                if (parsed.isNotEmpty()) {
                    val count = repository.importMembers(parsed)
                    _userMessage.value = "Imported $count family records successfully"
                    closeImportDialog()
                } else {
                    _userMessage.value = "No valid records found in import data"
                }
            } catch (e: Exception) {
                _userMessage.value = "Import failed: ${e.localizedMessage ?: "Invalid format"}"
            }
        }
    }

    /** Reports a problem that happened outside the ViewModel (e.g. reading a picked file). */
    fun showMessage(message: String) {
        _userMessage.value = message
    }

    fun resetToSampleData() {
        viewModelScope.launch {
            repository.resetToSampleData()
            _selectedMember.value = null
            _userMessage.value = "Restored 3-generation sample family tree"
        }
    }

    fun clearUserMessage() {
        _userMessage.value = null
    }
}

class FamilyTreeViewModelFactory(private val repository: FamilyTreeRepository) :
    ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FamilyTreeViewModel::class.java)) {
            return FamilyTreeViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
