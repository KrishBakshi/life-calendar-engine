package com.nasiwak.lifewallpaperengine.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nasiwak.lifewallpaperengine.model.DeviceCatalog
import com.nasiwak.lifewallpaperengine.model.DaysLayoutMode
import com.nasiwak.lifewallpaperengine.model.ThemePreset
import com.nasiwak.lifewallpaperengine.model.WallpaperConfig
import com.nasiwak.lifewallpaperengine.model.WallpaperMode
import com.nasiwak.lifewallpaperengine.model.WallpaperTarget
import com.nasiwak.lifewallpaperengine.wallpaper.WallpaperApplier
import com.nasiwak.lifewallpaperengine.wallpaper.WallpaperRenderer
import com.nasiwak.lifewallpaperengine.wallpaper.WallpaperScheduler
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LifeWallpaperApp(viewModel: WallpaperViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val config by viewModel.config.collectAsStateWithLifecycle()
    val brandOptions = remember { DeviceCatalog.brands }
    val deviceOptions = remember(config.deviceProfile.brand) { DeviceCatalog.byBrand(config.deviceProfile.brand) }
    val defaultConfig = remember { WallpaperConfig() }

    var birthDateDraft by rememberSaveable { mutableStateOf(config.birthDate.toString()) }
    LaunchedEffect(config.birthDate) {
        birthDateDraft = config.birthDate.toString()
    }
    LaunchedEffect(config.scheduleEnabled, config.scheduleHour, config.scheduleMinute, config.target) {
        WallpaperScheduler.update(context, config)
    }

    val previewBitmap by produceState(
        initialValue = WallpaperRenderer.render(config, config.deviceProfile.width, config.deviceProfile.height),
        config,
    ) {
        value = withContext(Dispatchers.Default) {
            WallpaperRenderer.render(config, config.deviceProfile.width, config.deviceProfile.height)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Life Wallpaper Engine") },
                scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState()),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Modes: Life, Year / Months, Year / Quarters, Year / Days / Continuous, and Year / Days / Calendar.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                shape = RoundedCornerShape(28.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "Wallpaper preview",
                        modifier = Modifier
                            .size(
                                width = 220.dp,
                                height = (220f * config.deviceProfile.height / config.deviceProfile.width).dp,
                            )
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(24.dp)),
                    )
                }
            }

            Section("Wallpaper") {
                EnumDropdown(
                    label = "Brand",
                    selected = config.deviceProfile.brand,
                    values = brandOptions,
                    onSelected = { brand ->
                        val firstDevice = DeviceCatalog.byBrand(brand).first()
                        viewModel.update { it.copy(deviceProfile = firstDevice) }
                    },
                    labelFor = { it },
                )

                EnumDropdown(
                    label = "Device",
                    selected = config.deviceProfile,
                    values = deviceOptions,
                    onSelected = { device -> viewModel.update { it.copy(deviceProfile = device) } },
                    labelFor = { "${it.model} (${it.width} x ${it.height})" },
                )

                EnumDropdown(
                    label = "Mode",
                    selected = config.wallpaperMode,
                    values = WallpaperMode.entries.toList(),
                    onSelected = { mode -> viewModel.update { it.copy(wallpaperMode = mode) } },
                    labelFor = { mode ->
                        when (mode) {
                            WallpaperMode.YEAR_MONTHS -> "Year / Months"
                            WallpaperMode.YEAR_QUARTERS -> "Year / Quarters"
                            WallpaperMode.YEAR_DAYS -> "Year / Days"
                            WallpaperMode.LIFE -> "Life"
                        }
                    },
                )

                OutlinedTextField(
                    value = birthDateDraft,
                    onValueChange = { draft ->
                        birthDateDraft = draft
                        runCatching { LocalDate.parse(draft) }.onSuccess { parsed ->
                            viewModel.update { it.copy(birthDate = parsed) }
                        }
                    },
                    label = { Text("Birth date (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                ToggleRow(
                    label = "Show stats",
                    checked = config.showStats,
                    onCheckedChange = { checked -> viewModel.update { it.copy(showStats = checked) } },
                )
            }

            Section("Theme") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemePreset.all.forEach { preset ->
                        FilterChip(
                            selected = config.palette == preset.palette,
                            onClick = { viewModel.update { it.copy(palette = preset.palette) } },
                            label = { Text(preset.label) },
                        )
                    }
                }
            }

            if (config.wallpaperMode != WallpaperMode.LIFE) {
                Section("Year Layout") {
                    ToggleRow(
                        label = "Monday first",
                        checked = config.isMondayFirst,
                        onCheckedChange = { checked -> viewModel.update { it.copy(isMondayFirst = checked) } },
                    )
                    if (config.wallpaperMode == WallpaperMode.YEAR_DAYS) {
                        EnumDropdown(
                            label = "Year / Days type",
                            selected = config.daysLayoutMode,
                            values = DaysLayoutMode.entries.toList(),
                            onSelected = { value -> viewModel.update { it.copy(daysLayoutMode = value) } },
                            labelFor = {
                                when (it) {
                                    DaysLayoutMode.CONTINUOUS -> "Continuous"
                                    DaysLayoutMode.CALENDAR -> "Calendar"
                                }
                            },
                        )
                    }
                }
            }

            Section(
                title = "Spacing",
                headerAction = {
                    TextButton(
                        onClick = {
                            viewModel.update {
                                it.copy(
                                    topPaddingRatio = defaultConfig.topPaddingRatio,
                                    bottomPaddingRatio = defaultConfig.bottomPaddingRatio,
                                    sidePaddingRatio = defaultConfig.sidePaddingRatio,
                                    dotSpacingRatio = defaultConfig.dotSpacingRatio,
                                )
                            }
                        },
                        enabled =
                            config.topPaddingRatio != defaultConfig.topPaddingRatio ||
                            config.bottomPaddingRatio != defaultConfig.bottomPaddingRatio ||
                            config.sidePaddingRatio != defaultConfig.sidePaddingRatio ||
                            config.dotSpacingRatio != defaultConfig.dotSpacingRatio,
                    ) {
                        Text("Reset")
                    }
                },
            ) {
                SliderRow(
                    label = "Top padding",
                    value = config.topPaddingRatio,
                    range = 0.18f..0.34f,
                    onValueChange = { value -> viewModel.update { it.copy(topPaddingRatio = value) } },
                )
                SliderRow(
                    label = "Bottom padding",
                    value = config.bottomPaddingRatio,
                    range = 0.08f..0.2f,
                    onValueChange = { value -> viewModel.update { it.copy(bottomPaddingRatio = value) } },
                )
                SliderRow(
                    label = "Side padding",
                    value = config.sidePaddingRatio,
                    range = 0.06f..0.2f,
                    onValueChange = { value -> viewModel.update { it.copy(sidePaddingRatio = value) } },
                )
                SliderRow(
                    label = "Dot spacing",
                    value = config.dotSpacingRatio,
                    range = 0.2f..1.0f,
                    onValueChange = { value -> viewModel.update { it.copy(dotSpacingRatio = value) } },
                )
            }

            Section("Scheduling") {
                ToggleRow(
                    label = "Refresh wallpaper every day",
                    checked = config.scheduleEnabled,
                    onCheckedChange = { checked -> viewModel.update { it.copy(scheduleEnabled = checked) } },
                )
                if (config.scheduleEnabled) {
                    SliderRow(
                        label = "Hour",
                        value = config.scheduleHour.toFloat(),
                        range = 0f..23f,
                        steps = 22,
                        onValueChange = { value -> viewModel.update { it.copy(scheduleHour = value.toInt()) } },
                        valueText = config.scheduleHour.toString().padStart(2, '0'),
                    )
                    SliderRow(
                        label = "Minute",
                        value = config.scheduleMinute.toFloat(),
                        range = 0f..59f,
                        steps = 58,
                        onValueChange = { value -> viewModel.update { it.copy(scheduleMinute = value.toInt()) } },
                        valueText = config.scheduleMinute.toString().padStart(2, '0'),
                    )
                }
                EnumDropdown(
                    label = "Apply target",
                    selected = config.target,
                    values = WallpaperTarget.entries.toList(),
                    onSelected = { value -> viewModel.update { it.copy(target = value) } },
                    labelFor = {
                        when (it) {
                            WallpaperTarget.HOME -> "Home screen"
                            WallpaperTarget.LOCK -> "Lock screen"
                            WallpaperTarget.BOTH -> "Both"
                        }
                    },
                )
                Text(
                    text = "Next refresh: ${WallpaperScheduler.nextRun(config)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            val result = WallpaperApplier.apply(context, config)
                            val message = if (result.isSuccess) {
                                "Wallpaper applied"
                            } else {
                                "Applying wallpaper failed"
                            }
                            snackbarHostState.showSnackbar(message)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text("Apply now")
                }
                TextButton(
                    onClick = {
                        scope.launch {
                            WallpaperScheduler.update(context, config)
                            snackbarHostState.showSnackbar(
                                if (config.scheduleEnabled) "Daily schedule synced" else "Daily schedule disabled",
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Text("Sync schedule")
                }
            }
        }
    }
}

@Composable
private fun Section(
    title: String,
    headerAction: @Composable (RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    headerAction?.invoke(this)
                }
                HorizontalDivider()
                content()
            },
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        animationSpec = tween(durationMillis = 220),
        label = "toggle-row-background",
    )
    val textColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 220),
        label = "toggle-row-text",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f), color = textColor)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
        )
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    steps: Int = 0,
    valueText: String = "%.2f".format(value),
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, color = MaterialTheme.colorScheme.onSurface)
            AnimatedContent(targetState = valueText, label = "slider-value") { animatedValue ->
                Text(
                    animatedValue,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f),
            ),
        )
    }
}

@Composable
private fun <T> EnumDropdown(
    label: String,
    selected: T,
    values: List<T>,
    onSelected: (T) -> Unit,
    labelFor: (T) -> String,
) {
    var expanded by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "dropdown-icon-rotation",
    )
    Box {
        OutlinedTextField(
            value = labelFor(selected),
            onValueChange = { },
            readOnly = true,
            label = { Text(label) },
            modifier = Modifier
                .fillMaxWidth(),
            trailingIcon = {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Expand",
                    modifier = Modifier.rotate(rotation),
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                focusedLabelColor = MaterialTheme.colorScheme.primary,
                cursorColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            ),
        )
        TextButton(
            onClick = { expanded = !expanded },
            modifier = Modifier.fillMaxSize(),
            colors = ButtonDefaults.textButtonColors(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentColor = androidx.compose.ui.graphics.Color.Transparent,
            ),
        ) {
            Text("")
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            values.forEach { value ->
                DropdownMenuItem(
                    text = { Text(labelFor(value)) },
                    onClick = {
                        expanded = false
                        onSelected(value)
                    },
                )
            }
        }
    }
}
