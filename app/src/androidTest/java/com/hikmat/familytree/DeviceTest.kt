package com.hikmat.familytree

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hikmat.familytree.data.db.FamilyTreeDatabase
import com.hikmat.familytree.data.export.ExportFormat
import com.hikmat.familytree.data.export.ExportScopeMode
import com.hikmat.familytree.data.export.FamilyTreeExporter
import com.hikmat.familytree.data.export.PdfExporter
import com.hikmat.familytree.data.model.HijriDate
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on a real Android emulator in CI. */
@RunWith(AndroidJUnit4::class)
class DeviceTest {

  @get:Rule val compose = createAndroidComposeRule<MainActivity>()

  @Test
  fun appStartsOnOnboardingAndLoadsDemoFamily() {
    compose.waitUntil(10_000) { compose.onAllNodes(androidx.compose.ui.test.hasTestTag("onboarding")).fetchSemanticsNodes().isNotEmpty() }
    compose.onNodeWithTag("onboarding_demo").performClick()
    compose.waitUntil(10_000) {
      compose.onAllNodes(androidx.compose.ui.test.hasText("Arthur Pendelton", substring = true))
        .fetchSemanticsNodes().isNotEmpty()
    }
    compose.onNodeWithTag("fab_add_member").assertIsDisplayed()
  }

  @Test
  fun printablePdfHasTreePageAndDetailPages() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val result = FamilyTreeExporter.generateExport(
      FamilyTreeDatabase.getInitialSeedData(), ExportScopeMode.ALL_NECESSARY_ONLY, ExportFormat.PRINTABLE_PDF
    )
    val file = File(context.cacheDir, "device-test.pdf")
    PdfExporter.write(file, result.evaluated, result.content)
    assertEquals("%PDF", file.readBytes().copyOfRange(0, 4).toString(Charsets.US_ASCII))
    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
      PdfRenderer(fd).use { pdf ->
        assertTrue(pdf.pageCount >= 2)
        pdf.openPage(0).use { page -> assertTrue(page.width > page.height) } // landscape tree page
      }
    }
  }

  @Test
  fun hijriConversionUsesUmmAlQura() {
    // 1 Ramadan 1445 AH = 11 March 2024 (Umm al-Qura)
    assertEquals("1 Ramadan 1445 AH", HijriDate.format("2024-03-11"))
  }
}
