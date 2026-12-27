/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom

import android.app.settings.SettingsEnums
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.provider.Settings
import com.mist.freeflow.ElixirPastelPalette
import com.mist.freeflow.VividSettingsIcons
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.core.SubSettingLauncher
import com.android.settingslib.spa.framework.theme.SettingsTheme
import kotlinx.coroutines.launch
import java.util.Locale

class CustomEnhancements : SettingsPreferenceFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SettingsTheme {
                    CustomEnhancementsScreen(
                        onTitleChange = { title ->
                            activity?.title = title
                        },
                        onLaunchSubSetting = { dest, titleRes ->
                            SubSettingLauncher(requireContext())
                                .setDestination(dest)
                                .setTitleRes(titleRes)
                                .setSourceMetricsCategory(metricsCategory)
                                .launch()
                        },
                        onLaunchLineagePart = { partKey ->
                            launchLineagePart(requireContext(), partKey)
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        requireActivity().setTitle(R.string.custom_enhancements_title)
    }

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN

    private fun launchLineagePart(context: Context, key: String) {
        val intent = Intent("org.lineageos.lineageparts.parts.$key").apply {
            component = ComponentName(
                "org.lineageos.lineageparts",
                "org.lineageos.lineageparts.PartsActivity"
            )
            putExtra(":settings:fragment_args_key", key)
        }
        runCatching { context.startActivity(intent) }
    }
}


@Composable
private fun CustomEnhancementsScreen(
    onTitleChange: (CharSequence) -> Unit,
    onLaunchSubSetting: (String, Int) -> Unit,
    onLaunchLineagePart: (String) -> Unit
) {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }
    val rootTitle = stringResource(R.string.custom_enhancements_title)

    var selectedCategory by remember { mutableStateOf<EnhancementCategory?>(null) }
    LaunchedEffect(selectedCategory, isEs, rootTitle) {
        val cat = selectedCategory
        onTitleChange(if (cat == null) rootTitle else if (isEs) cat.labelEs else cat.labelEn)
    }
    var searchQuery by remember { mutableStateOf("") }
    var freeFlowSearchExpanded by remember { mutableStateOf(false) }
    var customEnhancementsStyle by remember {
        mutableIntStateOf(
            getSystemInt(context, "custom_enhancements_style", 1).coerceIn(0, 1)
        )
    }
    var settingsIconStyle by remember {
        mutableIntStateOf(VividSettingsIcons.getStyle(context))
    }
    var pastelWarm by remember {
        mutableStateOf(ElixirPastelPalette.isWarmPastelEnabled(context))
    }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                settingsIconStyle = VividSettingsIcons.getStyle(context)
                pastelWarm = ElixirPastelPalette.isWarmPastelEnabled(context)
            }
        }
        val cr = context.contentResolver
        runCatching {
            cr.registerContentObserver(
                Settings.System.getUriFor(VividSettingsIcons.SETTING_KEY),
                false,
                observer
            )
            cr.registerContentObserver(
                Settings.System.getUriFor(ElixirPastelPalette.SETTING_PASTEL_WARM),
                false,
                observer
            )
        }
        onDispose {
            runCatching { cr.unregisterContentObserver(observer) }
        }
    }
    val normalizedQuery = searchQuery.trim().lowercase(Locale.getDefault())
    val isDashboardHome = selectedCategory == null && normalizedQuery.isEmpty()
    val isFreeFlowHub = customEnhancementsStyle == 1
    BackHandler(enabled = selectedCategory != null || searchQuery.isNotEmpty() || freeFlowSearchExpanded) {
        if (searchQuery.isNotEmpty()) {
            searchQuery = ""
        } else if (freeFlowSearchExpanded) {
            freeFlowSearchExpanded = false
        } else {
            selectedCategory = null
        }
    }
    fun shouldShowSection(cat: EnhancementCategory, vararg keywords: String): Boolean {
        if (normalizedQuery.isNotEmpty()) {
            return keywords.any { it.lowercase(Locale.getDefault()).contains(normalizedQuery) } ||
                cat.labelEn.lowercase(Locale.getDefault()).contains(normalizedQuery) ||
                cat.labelEs.lowercase(Locale.getDefault()).contains(normalizedQuery)
        }
        return selectedCategory == cat
    }

    val nestedScrollConnection = rememberNestedScrollInteropConnection()
    CompositionLocalProvider(
        LocalSettingsIconStyle provides settingsIconStyle,
        LocalPastelWarm provides pastelWarm,
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isDashboardHome && !isFreeFlowHub) {
            item {
                val heroBrush = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
                    )
                )
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(heroBrush)
                            .padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CustomOS",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (isEs) "Centro de personalización"
                                    else "Customization hub",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    Toast.makeText(context, R.string.custom_restart_systemui_toast, Toast.LENGTH_SHORT).show()
                                    context.sendBroadcastAsUser(
                                        Intent("org.custom.action.RESTART_SYSTEMUI").setPackage("com.android.systemui"),
                                        UserHandle.SYSTEM
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "SystemUI",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            QuickShortcutChip(
                                icon = Icons.Rounded.Palette,
                                label = "Monet",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onLaunchSubSetting("com.android.settings.custom.MonetSettings", R.string.monet_engine_title)
                                }
                            )
                            QuickShortcutChip(
                                icon = Icons.Rounded.Lock,
                                label = if (isEs) "App Lock" else "App Lock",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onLaunchSubSetting("com.android.settings.custom.applock.AppLockSettings", R.string.custom_app_lock_title)
                                }
                            )
                            QuickShortcutChip(
                                icon = Icons.Rounded.SportsEsports,
                                label = if (isEs) "Juegos" else "Games",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onLaunchSubSetting("com.android.settings.custom.gamemode.GameModeSettings", R.string.custom_gamemode_title)
                                }
                            )
                        }
                    }
                }
            }
        }

        if (isDashboardHome && isFreeFlowHub) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilledTonalButton(
                            onClick = {
                                Toast.makeText(context, R.string.custom_restart_systemui_toast, Toast.LENGTH_SHORT).show()
                                context.sendBroadcastAsUser(
                                    Intent("org.custom.action.RESTART_SYSTEMUI").setPackage("com.android.systemui"),
                                    UserHandle.SYSTEM
                                )
                            },
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SystemUI",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable {
                                    freeFlowSearchExpanded = !freeFlowSearchExpanded
                                    if (!freeFlowSearchExpanded) {
                                        searchQuery = ""
                                    }
                                }
                        ) {
                            Icon(
                                imageVector = if (freeFlowSearchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.ff_search_settings),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = freeFlowSearchExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = if (isEs) "Buscar en CustomOS (reloj, Pulse, gestos, blur…)"
                                    else "Search CustomOS (clock, Pulse, gestures, blur…)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                FreeFlowHeroCard()
            }
        }

        if (!isDashboardHome || !isFreeFlowHub) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (selectedCategory != null && normalizedQuery.isEmpty()) {
                        val activeCat = selectedCategory!!
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable { selectedCategory = null }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEs) activeCat.labelEs else activeCat.labelEn,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isEs) activeCat.descEs else activeCat.descEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = if (isEs) "Buscar en CustomOS (reloj, Pulse, gestos, blur…)"
                                else "Search CustomOS (clock, Pulse, gestures, blur…)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (selectedCategory != null && normalizedQuery.isEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(EnhancementCategory.entries) { cat ->
                                val selected = selectedCategory == cat
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedCategory = cat },
                                    label = {
                                        Text(
                                            text = if (isEs) cat.labelEs else cat.labelEn,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = cat.icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isDashboardHome && !isFreeFlowHub) {
            val rows = EnhancementCategory.entries.chunked(2)
            rows.forEach { pair ->
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { cat ->
                            BentoCategoryCard(
                                category = cat,
                                isEs = isEs,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedCategory = cat }
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (isDashboardHome && isFreeFlowHub) {
            item {
                val monetTitle = stringResource(R.string.monet_engine_title)
                val monetSummary = stringResource(R.string.monet_engine_summary)
                val openCat: (EnhancementCategory) -> Unit = { cat ->
                    freeFlowSearchExpanded = false
                    selectedCategory = cat
                }
                val groups = listOf(
                    listOf(
                        FreeFlowListItem(
                            title = monetTitle,
                            subtitle = monetSummary,
                            icon = Icons.Rounded.ColorLens,
                            circleColor = Color(0xFF1A73E8),
                            onClick = {
                                onLaunchSubSetting(
                                    "com.android.settings.custom.MonetSettings",
                                    R.string.monet_engine_title
                                )
                            }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.LOOK.labelEs else EnhancementCategory.LOOK.labelEn,
                            subtitle = if (isEs) EnhancementCategory.LOOK.descEs else EnhancementCategory.LOOK.descEn,
                            icon = EnhancementCategory.LOOK.icon,
                            circleColor = Color(0xFF1A73E8),
                            onClick = { openCat(EnhancementCategory.LOOK) }
                        )
                    ),
                    listOf(
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.LOCK.labelEs else EnhancementCategory.LOCK.labelEn,
                            subtitle = if (isEs) EnhancementCategory.LOCK.descEs else EnhancementCategory.LOCK.descEn,
                            icon = EnhancementCategory.LOCK.icon,
                            circleColor = Color(0xFFF57C00),
                            onClick = { openCat(EnhancementCategory.LOCK) }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.STATUS_BAR.labelEs else EnhancementCategory.STATUS_BAR.labelEn,
                            subtitle = if (isEs) EnhancementCategory.STATUS_BAR.descEs else EnhancementCategory.STATUS_BAR.descEn,
                            icon = EnhancementCategory.STATUS_BAR.icon,
                            circleColor = Color(0xFFE91E63),
                            onClick = { openCat(EnhancementCategory.STATUS_BAR) }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.QS.labelEs else EnhancementCategory.QS.labelEn,
                            subtitle = if (isEs) EnhancementCategory.QS.descEs else EnhancementCategory.QS.descEn,
                            icon = EnhancementCategory.QS.icon,
                            circleColor = Color(0xFFD81B60),
                            onClick = { openCat(EnhancementCategory.QS) }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.NOTIFICATIONS.labelEs else EnhancementCategory.NOTIFICATIONS.labelEn,
                            subtitle = if (isEs) EnhancementCategory.NOTIFICATIONS.descEs else EnhancementCategory.NOTIFICATIONS.descEn,
                            icon = EnhancementCategory.NOTIFICATIONS.icon,
                            circleColor = Color(0xFFD99A00),
                            onClick = { openCat(EnhancementCategory.NOTIFICATIONS) }
                        )
                    ),
                    listOf(
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.GESTURES.labelEs else EnhancementCategory.GESTURES.labelEn,
                            subtitle = if (isEs) EnhancementCategory.GESTURES.descEs else EnhancementCategory.GESTURES.descEn,
                            icon = EnhancementCategory.GESTURES.icon,
                            circleColor = Color(0xFF7E57C2),
                            onClick = { openCat(EnhancementCategory.GESTURES) }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.PRIVACY.labelEs else EnhancementCategory.PRIVACY.labelEn,
                            subtitle = if (isEs) EnhancementCategory.PRIVACY.descEs else EnhancementCategory.PRIVACY.descEn,
                            icon = EnhancementCategory.PRIVACY.icon,
                            circleColor = Color(0xFF2E8B57),
                            onClick = { openCat(EnhancementCategory.PRIVACY) }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.SYSTEM.labelEs else EnhancementCategory.SYSTEM.labelEn,
                            subtitle = if (isEs) EnhancementCategory.SYSTEM.descEs else EnhancementCategory.SYSTEM.descEn,
                            icon = EnhancementCategory.SYSTEM.icon,
                            circleColor = Color(0xFFE53935),
                            onClick = { openCat(EnhancementCategory.SYSTEM) }
                        )
                    )
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    groups.forEach { group ->
                        FreeFlowGroupedSection(items = group)
                    }
                }
            }
        }


        qsEnhancementsSection(
            shouldShowSection = { cat, kw -> shouldShowSection(cat, *kw) },
        )
        statusBarEnhancementsSection(
            shouldShowSection = { cat, kw -> shouldShowSection(cat, *kw) },
        )
        lookEnhancementsSection(
            shouldShowSection = { cat, kw -> shouldShowSection(cat, *kw) },
            onLaunchSubSetting = onLaunchSubSetting,
            onLaunchLineagePart = onLaunchLineagePart,
            customEnhancementsStyle = customEnhancementsStyle,
            onEnhancementsStyleChange = { customEnhancementsStyle = it },
        )
        lockscreenEnhancementsSection(
            shouldShowSection = { cat, kw -> shouldShowSection(cat, *kw) },
        )
        privacyEnhancementsSection(
            shouldShowSection = { cat, kw -> shouldShowSection(cat, *kw) },
            onLaunchSubSetting = onLaunchSubSetting,
        )
        gesturesEnhancementsSection(
            shouldShowSection = { cat, kw -> shouldShowSection(cat, *kw) },
            onLaunchLineagePart = onLaunchLineagePart,
        )
        notificationsEnhancementsSection(
            shouldShowSection = { cat, kw -> shouldShowSection(cat, *kw) },
        )
        systemEnhancementsSection(
            shouldShowSection = { cat, kw -> shouldShowSection(cat, *kw) },
            onLaunchSubSetting = onLaunchSubSetting,
        )

        if (isDashboardHome) {
        item {
            SectionCard(
                title = stringResource(R.string.custom_about_category),
                icon = Icons.Rounded.AutoAwesome,
                tone = SectionTone.PRIMARY
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.custom_credits_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.custom_credits_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        }
    }
    }
}
