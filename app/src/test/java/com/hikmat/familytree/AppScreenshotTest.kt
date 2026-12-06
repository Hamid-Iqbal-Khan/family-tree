package com.hikmat.familytree

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.hikmat.familytree.data.db.FamilyTreeDatabase
import com.hikmat.familytree.data.photos.PhotoStore
import com.hikmat.familytree.data.repository.FamilyTreeRepository
import com.hikmat.familytree.ui.FamilyTreeScreen
import com.hikmat.familytree.ui.components.RelationshipFinderDialog
import com.hikmat.familytree.ui.theme.MyApplicationTheme
import com.hikmat.familytree.ui.viewmodel.FamilyTreeViewModel
import com.hikmat.familytree.ui.viewmodel.StoreViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the main screens (light and dark) so layout or colour regressions are visible in CI.
 * Images are written to app/screenshots/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class AppScreenshotTest {

  @get:Rule val compose = createComposeRule()

  private lateinit var db: FamilyTreeDatabase
  private lateinit var vm: FamilyTreeViewModel

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, FamilyTreeDatabase::class.java).allowMainThreadQueries().build()
    vm = FamilyTreeViewModel(FamilyTreeRepository(db), photoStore = PhotoStore(context))
  }

  @After fun tearDown() = db.close()

  private fun shoot(
    name: String,
    dark: Boolean,
    expectMembers: Boolean = false,
    content: @androidx.compose.runtime.Composable () -> Unit
  ) {
    compose.setContent { MyApplicationTheme(darkTheme = dark) { content() } }
    // Room loads on a background thread; wait until the screen has real data to show.
    compose.waitUntil(10_000) { vm.isLoaded.value && (!expectMembers || vm.allMembers.value.isNotEmpty()) }
    compose.waitForIdle()
    compose.onRoot().captureRoboImage(filePath = "screenshots/$name${if (dark) "_dark" else ""}.png")
  }

  @androidx.compose.runtime.Composable
  private fun Main() {
    FamilyTreeScreen(vm, StoreViewModel(), appLockEnabled = false, onToggleAppLock = { null })
  }

  @Test fun onboarding_light() = shoot("onboarding", false) { Main() }
  @Test fun onboarding_dark() = shoot("onboarding", true) { Main() }

  @Test fun tree_light() {
    runBlocking { db.familyMemberDao().insertAll(FamilyTreeDatabase.getInitialSeedData()) }
    shoot("tree", false, expectMembers = true) { Main() }
  }

  @Test fun tree_dark() {
    runBlocking { db.familyMemberDao().insertAll(FamilyTreeDatabase.getInitialSeedData()) }
    shoot("tree", true, expectMembers = true) { Main() }
  }

  @Test fun profile_light() {
    runBlocking { db.familyMemberDao().insertAll(FamilyTreeDatabase.getInitialSeedData()) }
    vm.selectMember(FamilyTreeDatabase.getInitialSeedData().first { it.id == 3L })
    shoot("profile", false, expectMembers = true) { Main() }
  }

  @Test fun profile_dark() {
    runBlocking { db.familyMemberDao().insertAll(FamilyTreeDatabase.getInitialSeedData()) }
    vm.selectMember(FamilyTreeDatabase.getInitialSeedData().first { it.id == 3L })
    shoot("profile", true, expectMembers = true) { Main() }
  }

  @Test fun relationship_finder() {
    val family = FamilyTreeDatabase.getInitialSeedData()
    shoot("relationship", false) { RelationshipFinderDialog(family, initialPersonId = 8L, initialOtherId = 6L, onDismiss = {}) }
  }
}
