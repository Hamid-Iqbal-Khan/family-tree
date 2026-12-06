package com.hikmat.familytree.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikmat.familytree.BuildConfig
import com.hikmat.familytree.data.ecom.EcomCatalog
import com.hikmat.familytree.data.ecom.EcomItem
import com.hikmat.familytree.data.ecom.MainBannerSection
import com.hikmat.familytree.data.ecom.SpiceRecommendation
import com.hikmat.familytree.data.ecom.UserActivitySnapshot

/**
 * Developer E-Commerce Banner on top of the header:
 * - Top-level sections: Books & Recipe
 * - Books sublist: Islamic Books, Novel, Kids Books, etc.
 * - Recipe sublist: Biryani, Bread, Fastfood, etc. along with spices recommendation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcomBanner(
    userActivity: UserActivitySnapshot,
    onSectionChange: (MainBannerSection) -> Unit,
    onBookSubcategoryChange: (String) -> Unit,
    onRecipeSubcategoryChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onKidAgeChange: (String) -> Unit,
    onItemViewed: (EcomItem) -> Unit,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false
) {
    val context = LocalContext.current
    var isExpanded by remember { mutableStateOf(initiallyExpanded) }
    var selectedItemForDetail by remember { mutableStateOf<EcomItem?>(null) }
    var showDeveloperActivityDialog by remember { mutableStateOf(false) }

    val currentItems = remember(
        userActivity.activeSection,
        userActivity.selectedBookSubcategory,
        userActivity.selectedRecipeSubcategory,
        userActivity.selectedLanguage,
        userActivity.childAgeRange
    ) {
        if (userActivity.activeSection == MainBannerSection.BOOKS) {
            EcomCatalog.getItems(
                section = MainBannerSection.BOOKS,
                subcategory = userActivity.selectedBookSubcategory,
                languageFilter = userActivity.selectedLanguage,
                kidAgeFilter = userActivity.childAgeRange
            )
        } else {
            EcomCatalog.getItems(
                section = MainBannerSection.RECIPES,
                subcategory = userActivity.selectedRecipeSubcategory
            )
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("developer_ecom_banner"),
        shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E3A2F) // Heritage emerald
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Ultra-compact Store Header Bar (takes only ~36dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFE2A855),
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = null,
                                tint = Color(0xFF1E3A2F),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = EcomCatalog.store.name,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFFE2A855).copy(alpha = 0.25f)
                    ) {
                        Text(
                            text = EcomCatalog.store.promoDiscount,
                            color = Color(0xFFFFDFA6),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = if (userActivity.activeSection == MainBannerSection.BOOKS) "• Books (${userActivity.selectedBookSubcategory})" else "• Recipes (${userActivity.selectedRecipeSubcategory})",
                        color = Color(0xFFFFDFA6).copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Actions: Activity/User Details and Collapse/Expand
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Internal analytics panel: developer builds only, never shown to end users.
                    if (BuildConfig.DEBUG) IconButton(
                        onClick = { showDeveloperActivityDialog = true },
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("developer_activity_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Analytics,
                            contentDescription = "User Activity & Demographics",
                            tint = Color(0xFFFFDFA6),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    IconButton(
                        onClick = { isExpanded = !isExpanded },
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("toggle_banner_expand")
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse Banner" else "Expand Banner",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF162D24))
                        .padding(bottom = 8.dp)
                ) {
                    // Compact Category Selectors: "Books" & "Recipe"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (userActivity.activeSection == MainBannerSection.BOOKS) Color(0xFFE2A855) else Color(0xFF26493B),
                            modifier = Modifier
                                .clickable { onSectionChange(MainBannerSection.BOOKS) }
                                .testTag("banner_tab_books")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Book,
                                    contentDescription = null,
                                    tint = if (userActivity.activeSection == MainBannerSection.BOOKS) Color(0xFF1E3A2F) else Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "Books",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (userActivity.activeSection == MainBannerSection.BOOKS) Color(0xFF1E3A2F) else Color.White
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (userActivity.activeSection == MainBannerSection.RECIPES) Color(0xFFE2A855) else Color(0xFF26493B),
                            modifier = Modifier
                                .clickable { onSectionChange(MainBannerSection.RECIPES) }
                                .testTag("banner_tab_recipes")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.RestaurantMenu,
                                    contentDescription = null,
                                    tint = if (userActivity.activeSection == MainBannerSection.RECIPES) Color(0xFF1E3A2F) else Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "Recipe & Spices",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (userActivity.activeSection == MainBannerSection.RECIPES) Color(0xFF1E3A2F) else Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Text(
                            text = "Tap card to order",
                            color = Color(0xFFFFDFA6).copy(alpha = 0.65f),
                            fontSize = 9.sp
                        )
                    }

                    // Compact Subcategories Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (userActivity.activeSection == MainBannerSection.BOOKS) {
                            EcomCatalog.bookSubcategories.forEach { subcat ->
                                val isSelected = userActivity.selectedBookSubcategory.equals(subcat, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) Color(0xFFFFDFA6) else Color(0xFF26493B),
                                    modifier = Modifier
                                        .clickable { onBookSubcategoryChange(subcat) }
                                        .testTag("book_subcat_$subcat")
                                ) {
                                    Text(
                                        text = subcat,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color(0xFF1E3A2F) else Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        } else {
                            EcomCatalog.recipeSubcategories.forEach { subcat ->
                                val isSelected = userActivity.selectedRecipeSubcategory.equals(subcat, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) Color(0xFFFFDFA6) else Color(0xFF26493B),
                                    modifier = Modifier
                                        .clickable { onRecipeSubcategoryChange(subcat) }
                                        .testTag("recipe_subcat_$subcat")
                                ) {
                                    Text(
                                        text = subcat,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color(0xFF1E3A2F) else Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = "🌿 with spices",
                                color = Color(0xFFFFDFA6),
                                fontSize = 9.sp,
                                modifier = Modifier.padding(start = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    // Ultra-Compact Horizontal Cards Showcase
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(currentItems, key = { it.id }) { item ->
                            EcomItemCard(
                                item = item,
                                onClick = {
                                    selectedItemForDetail = item
                                    onItemViewed(item)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Sheet: Developer User Details & Activity Dashboard
    if (showDeveloperActivityDialog) {
        DeveloperUserActivitySheet(
            snapshot = userActivity,
            onDismiss = { showDeveloperActivityDialog = false }
        )
    }

    // Dialog: Detailed Item View (with full spices recommendation for recipes!)
    selectedItemForDetail?.let { item ->
        EcomItemDetailDialog(
            item = item,
            onDismiss = { selectedItemForDetail = null },
            onOrderNow = {
                // Previously this only showed a "Redirecting…" toast and never opened the store.
                val opened = try {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(EcomCatalog.store.websiteUrl))
                    )
                    true
                } catch (_: ActivityNotFoundException) {
                    false
                }
                Toast.makeText(
                    context,
                    if (opened) "Use code ${EcomCatalog.store.promoCode} at checkout for ${item.title}"
                    else "No browser found. Visit ${EcomCatalog.store.websiteUrl}",
                    Toast.LENGTH_LONG
                ).show()
                selectedItemForDetail = null
            }
        )
    }
}

/**
 * Ultra-Compact Card for an individual Book or Recipe item in the banner (Height only 50dp!).
 */
@Composable
private fun EcomItemCard(
    item: EcomItem,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(155.dp)
            .height(50.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag("ecom_item_${item.id}"),
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF224336)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFF162D24),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = item.coverEmoji, fontSize = 16.sp)
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = item.title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.price,
                        color = Color(0xFFE2A855),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (item.recommendedSpices.isNotEmpty()) "• Spices" else "• ★ ${item.rating}",
                        color = Color(0xFFFFDFA6).copy(alpha = 0.8f),
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Detailed view for an individual Book or Recipe item with full Spices Recommendation!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EcomItemDetailDialog(
    item: EcomItem,
    onDismiss: () -> Unit,
    onOrderNow: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(item.coverEmoji, fontSize = 26.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScrollState()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = item.price, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF276749))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = item.originalPrice, fontSize = 13.sp, color = Color.Gray, textDecoration = TextDecoration.LineThrough)
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFFE2A855).copy(alpha = 0.2f)
                    ) {
                        Text("${EcomCatalog.store.promoDiscount} with ${EcomCatalog.store.promoCode}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC69255), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(text = item.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)

                // SPECIAL SECTION FOR RECIPES: Recommended Spices & Aromatics!
                if (item.recommendedSpices.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "🌿 Recommended Spices & Aromatics",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF276749)
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        item.recommendedSpices.forEach { spice ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(spice.emoji, fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(spice.name, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Text(spice.note, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(tag, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onOrderNow,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E3A2F))
            ) {
                Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (item.section == MainBannerSection.RECIPES) "Order Recipe & Spice Kit" else "Order from E-Store")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

/**
 * Developer User Activity & Analytics Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeveloperUserActivitySheet(
    snapshot: UserActivitySnapshot,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("developer_activity_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Analytics,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "User Details & Activity Insights",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Developer Store Recommendations & User Preferences",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Active Preference Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Active Banner Preference",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• Main Section: ${snapshot.activeSection.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    if (snapshot.activeSection == MainBannerSection.BOOKS) {
                        Text(
                            text = "• Selected Book Sublist: ${snapshot.selectedBookSubcategory}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (snapshot.selectedBookSubcategory == "Islamic Books") {
                            Text(text = "• Language Preference: ${snapshot.selectedLanguage}", style = MaterialTheme.typography.bodyMedium)
                        } else if (snapshot.selectedBookSubcategory == "Kids Books") {
                            Text(text = "• Age Group: ${snapshot.childAgeRange}", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        Text(
                            text = "• Selected Recipe Sublist: ${snapshot.selectedRecipeSubcategory} (with Spices Recommendation)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (snapshot.activeProfileName != null) {
                        Text(
                            text = "• Focused Relative: ${snapshot.activeProfileName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Activity Metrics Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "User In-App Activity & Engagement",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        MetricItem(title = "Profiles Viewed", value = "${snapshot.profilesViewedCount}")
                        MetricItem(title = "Tree Taps", value = "${snapshot.treeInteractionsCount}")
                        MetricItem(title = "Items Explored", value = "${snapshot.booksExploredCount + snapshot.recipesExploredCount}")
                        MetricItem(title = "Session", value = "${snapshot.sessionDurationMinutes}m")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Last Action: ${snapshot.lastAction}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Google Play Policy Compliance & Transparency Card
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Privacy Compliance Notice: All user activity and recommendation rules are computed strictly on-device. No personal identity or sensitive family tree data is exfiltrated or sold, in strict compliance with Google Play User Data policies.",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricItem(title: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
        Text(text = title, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// Simple modifier helper for vertical scroll in dialog content
@Composable
private fun Modifier.verticalScrollState(): Modifier {
    val scrollState = rememberScrollState()
    return this.background(Color.Transparent)
}
