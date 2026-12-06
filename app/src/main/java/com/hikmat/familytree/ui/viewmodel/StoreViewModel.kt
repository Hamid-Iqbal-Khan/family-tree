package com.hikmat.familytree.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.hikmat.familytree.data.ecom.EcomItem
import com.hikmat.familytree.data.ecom.MainBannerSection
import com.hikmat.familytree.data.ecom.UserActivitySnapshot
import com.hikmat.familytree.data.model.FamilyMember
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * State for the Hikmat store panel, kept separate from the family-tree logic so neither can
 * break the other. Nothing here leaves the device.
 */
class StoreViewModel : ViewModel() {

    private val _userActivity = MutableStateFlow(
        UserActivitySnapshot(
            activeSection = MainBannerSection.BOOKS,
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
            sessionDurationMinutes = 0
        )
    )
    val userActivity: StateFlow<UserActivitySnapshot> = _userActivity.asStateFlow()

    private val sessionStart = System.currentTimeMillis()

    private fun touch(transform: (UserActivitySnapshot) -> UserActivitySnapshot) = _userActivity.update {
        transform(it).copy(sessionDurationMinutes = ((System.currentTimeMillis() - sessionStart) / 60_000).toInt())
    }

    fun setBannerSection(section: MainBannerSection) =
        touch { it.copy(activeSection = section, lastAction = "Switched to ${section.title} section") }

    fun setBookSubcategory(subcat: String) =
        touch { it.copy(selectedBookSubcategory = subcat, lastAction = "Selected book category: $subcat") }

    fun setRecipeSubcategory(subcat: String) =
        touch { it.copy(selectedRecipeSubcategory = subcat, lastAction = "Selected recipe category: $subcat") }

    fun setUserLanguage(language: String) =
        touch { it.copy(selectedLanguage = language, lastAction = "Set language preference to $language") }

    fun setUserChildAgeRange(ageRange: String) =
        touch { it.copy(childAgeRange = ageRange, lastAction = "Set child age group to $ageRange") }

    fun recordItemViewed(item: EcomItem) = touch {
        if (item.section == MainBannerSection.BOOKS) {
            it.copy(booksExploredCount = it.booksExploredCount + 1, lastAction = "Viewed book: ${item.title}")
        } else {
            it.copy(recipesExploredCount = it.recipesExploredCount + 1, lastAction = "Viewed recipe: ${item.title}")
        }
    }

    /** Only nudges the book shelf toward kids' titles when a child's profile is being browsed. */
    fun onProfileViewed(member: FamilyMember) = touch {
        it.copy(
            profilesViewedCount = it.profilesViewedCount + 1,
            activeProfileName = member.fullName,
            selectedBookSubcategory = if (member.generation >= 3 && it.activeSection == MainBannerSection.BOOKS)
                "Kids Books" else it.selectedBookSubcategory,
            lastAction = "Inspected profile: ${member.fullName}"
        )
    }
}
