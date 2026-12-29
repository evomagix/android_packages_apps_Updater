/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.updater.ui

import android.content.Context
import android.icu.text.DateFormat
import android.icu.util.TimeZone
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lineageos.updater.R
import org.lineageos.updater.data.Update
import org.lineageos.updater.data.UpdateStatus
import org.lineageos.updater.deviceinfo.ChangelogDialog
import org.lineageos.updater.deviceinfo.DeviceInfoUtils
import org.lineageos.updater.updates.action.UpdateAction
import org.lineageos.updater.updates.action.UpdateActionType
import org.lineageos.updater.updates.state.ProgressState
import org.lineageos.updater.updates.state.UpdateItemState
import org.lineageos.updater.updatescheck.UpdatesCheckModel
import org.lineageos.updater.updatescheck.UpdatesCheckState
import org.lineageos.updater.updatescheck.UpdatesCheckUiState
import org.lineageos.updater.updatescheck.formatLastCheckedText
import org.lineageos.updater.util.StringUtil
import java.util.Date
import java.util.Locale

private enum class HeroVisualMode {
    UP_TO_DATE,
    CHECKING,
    UPDATE_AVAILABLE,
    ACTIVE_PROGRESS,
    READY_TO_REBOOT,
    ERROR,
    OFFLINE,
}

@Composable
fun CustomUpdaterScreen(
    isWide: Boolean,
    updates: List<Update>,
    items: List<UpdateItemState>,
    checkModel: UpdatesCheckModel,
    checkUiState: UpdatesCheckUiState,
    onAction: (UpdateAction, String) -> Unit,
    onRefreshClick: () -> Unit,
    onLocalUpdateClick: () -> Unit,
    onPreferencesClick: () -> Unit,
    onBackClick: () -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isEs = remember(configuration.locales) {
        Locale.getDefault().language.equals("es", ignoreCase = true)
    }
    var showChangelog by rememberSaveable { mutableStateOf(false) }

    if (showChangelog) {
        ChangelogDialog(onDismiss = { showChangelog = false })
    }

    val featuredItem = remember(items) {
        items.firstOrNull { it.progress != null }
            ?: items.firstOrNull { it.actions.primary.type == UpdateActionType.REBOOT }
            ?: items.firstOrNull()
    }
    val secondaryItems = remember(items, featuredItem) {
        if (featuredItem == null) emptyList()
        else items.filterNot { it.downloadId == featuredItem.downloadId }
    }

    val heroMode = remember(updates, featuredItem, checkUiState.displayedState) {
        when {
            updates.any { it.status == UpdateStatus.UPDATED_NEED_REBOOT } ->
                HeroVisualMode.READY_TO_REBOOT
            featuredItem?.progress != null -> HeroVisualMode.ACTIVE_PROGRESS
            updates.any { it.status == UpdateStatus.INSTALLATION_FAILED } -> HeroVisualMode.ERROR
            checkUiState.displayedState == UpdatesCheckState.Checking -> HeroVisualMode.CHECKING
            checkUiState.displayedState == UpdatesCheckState.NoInternet -> HeroVisualMode.OFFLINE
            checkUiState.displayedState == UpdatesCheckState.Error -> HeroVisualMode.ERROR
            featuredItem != null -> HeroVisualMode.UPDATE_AVAILABLE
            else -> HeroVisualMode.UP_TO_DATE
        }
    }

    val lastCheckedText = remember(checkModel.lastCheckedTimestamp, configuration.locales) {
        if (checkModel.lastCheckedTimestamp > 0L) {
            formatLastCheckedText(context, checkModel.lastCheckedTimestamp)
        } else {
            if (isEs) "Sin comprobaciones recientes" else "No recent checks"
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            CustomUpdaterTopBar(
                isEs = isEs,
                onBackClick = onBackClick,
                onLocalUpdateClick = onLocalUpdateClick,
                onPreferencesClick = onPreferencesClick,
            )

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CustomUpdaterHeroStage(
                            mode = heroMode,
                            featuredItem = featuredItem,
                            checkModel = checkModel,
                            lastCheckedText = lastCheckedText,
                            isEs = isEs,
                            onRefreshClick = onRefreshClick,
                        )
                        SystemTelemetryBento(isEs = isEs)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (featuredItem != null) {
                            FeaturedUpdateCard(
                                item = featuredItem,
                                isEs = isEs,
                                onAction = { onAction(it, featuredItem.downloadId) },
                            )
                        }
                        if (secondaryItems.isNotEmpty()) {
                            SecondaryUpdatesSection(
                                items = secondaryItems,
                                isEs = isEs,
                                onAction = onAction,
                            )
                        }
                        UpdaterToolsDock(
                            isEs = isEs,
                            onChangelogClick = { showChangelog = true },
                            onLocalUpdateClick = onLocalUpdateClick,
                            onPreferencesClick = onPreferencesClick,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CustomUpdaterHeroStage(
                        mode = heroMode,
                        featuredItem = featuredItem,
                        checkModel = checkModel,
                        lastCheckedText = lastCheckedText,
                        isEs = isEs,
                        onRefreshClick = onRefreshClick,
                    )

                    if (featuredItem != null) {
                        FeaturedUpdateCard(
                            item = featuredItem,
                            isEs = isEs,
                            onAction = { onAction(it, featuredItem.downloadId) },
                        )
                    }

                    if (secondaryItems.isNotEmpty()) {
                        SecondaryUpdatesSection(
                            items = secondaryItems,
                            isEs = isEs,
                            onAction = onAction,
                        )
                    }

                    SystemTelemetryBento(isEs = isEs)

                    UpdaterToolsDock(
                        isEs = isEs,
                        onChangelogClick = { showChangelog = true },
                        onLocalUpdateClick = onLocalUpdateClick,
                        onPreferencesClick = onPreferencesClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomUpdaterTopBar(
    isEs: Boolean,
    onBackClick: () -> Unit,
    onLocalUpdateClick: () -> Unit,
    onPreferencesClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(
            onClick = onBackClick,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            modifier = Modifier.size(42.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = if (isEs) "Atrás" else "Back",
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "CUSTOMOS OTA",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = if (isEs) "Actualización del sistema" else "System updates",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        FilledTonalIconButton(
            onClick = onLocalUpdateClick,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            modifier = Modifier.size(42.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Archive,
                contentDescription = stringResource(R.string.local_update_import),
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        FilledTonalIconButton(
            onClick = onPreferencesClick,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            modifier = Modifier.size(42.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = stringResource(R.string.menu_preferences),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun CustomUpdaterHeroStage(
    mode: HeroVisualMode,
    featuredItem: UpdateItemState?,
    checkModel: UpdatesCheckModel,
    lastCheckedText: String,
    isEs: Boolean,
    onRefreshClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val emerald = Color(0xFF22C55E)
    val accentColor = when (mode) {
        HeroVisualMode.READY_TO_REBOOT -> emerald
        HeroVisualMode.ERROR, HeroVisualMode.OFFLINE -> cs.error
        HeroVisualMode.UPDATE_AVAILABLE, HeroVisualMode.ACTIVE_PROGRESS -> cs.primary
        HeroVisualMode.CHECKING -> cs.tertiary
        HeroVisualMode.UP_TO_DATE -> cs.primary
    }
    val secondaryOrbColor = when (mode) {
        HeroVisualMode.READY_TO_REBOOT -> cs.primary
        HeroVisualMode.ERROR, HeroVisualMode.OFFLINE -> cs.errorContainer
        else -> cs.tertiary
    }

    val infinite = rememberInfiniteTransition(label = "hero_orbital")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (mode == HeroVisualMode.CHECKING || mode == HeroVisualMode.ACTIVE_PROGRESS) 2400 else 16000,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbit_angle",
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    val determinateFraction = (featuredItem?.progress as? ProgressState.Determinate)?.percent?.div(100f)
    val animatedProgress by animateFloatAsState(
        targetValue = determinateFraction?.coerceIn(0f, 1f) ?: 0f,
        animationSpec = tween(durationMillis = 350),
        label = "hero_progress",
    )

    val statusPillText = when (mode) {
        HeroVisualMode.UP_TO_DATE -> if (isEs) "SISTEMA AL DÍA" else "UP TO DATE"
        HeroVisualMode.CHECKING -> if (isEs) "BUSCANDO ACTUALIZACIONES" else "CHECKING FOR UPDATES"
        HeroVisualMode.UPDATE_AVAILABLE -> if (isEs) "ACTUALIZACIÓN DISPONIBLE" else "UPDATE AVAILABLE"
        HeroVisualMode.ACTIVE_PROGRESS -> {
            val st = featuredItem?.status.orEmpty()
            if (st.isNotBlank()) st.uppercase(Locale.getDefault())
            else if (isEs) "EN PROGRESO" else "IN PROGRESS"
        }
        HeroVisualMode.READY_TO_REBOOT -> if (isEs) "LISTO PARA REINICIAR" else "READY TO REBOOT"
        HeroVisualMode.OFFLINE -> if (isEs) "SIN CONEXIÓN" else "OFFLINE"
        HeroVisualMode.ERROR -> if (isEs) "ERROR DE COMPROBACIÓN" else "CHECK FAILED"
    }

    val heroTitle = when (mode) {
        HeroVisualMode.UP_TO_DATE -> "${stringResource(R.string.brand_name)} ${DeviceInfoUtils.androidVersion}"
        HeroVisualMode.CHECKING -> if (isEs) "Conectando con OTA…" else "Checking OTA…"
        HeroVisualMode.UPDATE_AVAILABLE -> featuredItem?.buildVersion ?: stringResource(R.string.brand_name)
        HeroVisualMode.ACTIVE_PROGRESS -> featuredItem?.buildVersion ?: stringResource(R.string.installing_update)
        HeroVisualMode.READY_TO_REBOOT -> if (isEs) "Instalación completada" else "Update installed"
        HeroVisualMode.OFFLINE -> if (isEs) "Sin conexión a internet" else "No internet connection"
        HeroVisualMode.ERROR -> if (isEs) "No se pudo comprobar" else "Unable to check updates"
    }

    val heroSubtitle = when (mode) {
        HeroVisualMode.UP_TO_DATE ->
            "${Build.MODEL} (${DeviceInfoUtils.device.ifBlank { Build.DEVICE }}) · ${DeviceInfoUtils.buildVersion.ifBlank { "Android ${DeviceInfoUtils.androidVersion}" }}"
        HeroVisualMode.CHECKING ->
            if (isEs) "Consultando el canal oficial de CustomOS" else "Querying the official CustomOS OTA feed"
        HeroVisualMode.UPDATE_AVAILABLE ->
            if (isEs) "Nueva compilación ${featuredItem?.buildDate.orEmpty()} lista para descargar"
            else "New ${featuredItem?.buildDate.orEmpty()} build ready to download"
        HeroVisualMode.ACTIVE_PROGRESS -> {
            val p = featuredItem?.progress
            when (p) {
                is ProgressState.Determinate -> listOf(p.downloadedSize, p.eta)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                    .ifBlank { featuredItem.buildDate }
                else -> featuredItem?.status?.ifBlank { featuredItem.buildDate }.orEmpty()
            }
        }
        HeroVisualMode.READY_TO_REBOOT ->
            if (isEs) "Reinicia el dispositivo para arrancar la nueva compilación"
            else "Restart your device to boot into the updated build"
        HeroVisualMode.OFFLINE ->
            if (isEs) "Conéctate a Wi-Fi o datos móviles para buscar nuevas versiones"
            else "Connect to Wi-Fi or mobile data to check for updates"
        HeroVisualMode.ERROR ->
            if (isEs) "Comprueba tu red o vuelve a intentarlo en unos segundos"
            else "Check your network connection and try again"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Atmospheric Aurora Canvas
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.22f * pulse),
                            accentColor.copy(alpha = 0.05f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.5f, h * 0.24f),
                        radius = w * 0.72f,
                    ),
                    radius = w * 0.72f,
                    center = Offset(w * 0.5f, h * 0.24f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondaryOrbColor.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.88f, h * 0.82f),
                        radius = w * 0.52f,
                    ),
                    radius = w * 0.52f,
                    center = Offset(w * 0.88f, h * 0.82f),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Orbital Gauge + Brand Emblem / Live Progress Ring
                Box(
                    modifier = Modifier.size(136.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val outerR = size.minDimension * 0.46f
                        val innerR = size.minDimension * 0.37f

                        // Dashed subtle outer orbit
                        drawCircle(
                            color = accentColor.copy(alpha = 0.24f),
                            radius = outerR,
                            center = center,
                            style = Stroke(
                                width = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 12f), orbitAngle),
                            ),
                        )

                        // Progress / Radar Track
                        val arcRectSize = Size(innerR * 2f, innerR * 2f)
                        val arcTopLeft = Offset(center.x - innerR, center.y - innerR)
                        drawArc(
                            color = accentColor.copy(alpha = 0.14f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcRectSize,
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                        )

                        when {
                            mode == HeroVisualMode.ACTIVE_PROGRESS && determinateFraction != null -> {
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        colors = listOf(accentColor, secondaryOrbColor, accentColor),
                                        center = center,
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = (animatedProgress * 360f).coerceAtLeast(6f),
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcRectSize,
                                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                                )
                            }
                            mode == HeroVisualMode.CHECKING || mode == HeroVisualMode.ACTIVE_PROGRESS -> {
                                drawArc(
                                    color = accentColor,
                                    startAngle = orbitAngle - 90f,
                                    sweepAngle = 110f,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcRectSize,
                                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                                )
                            }
                            mode == HeroVisualMode.READY_TO_REBOOT -> {
                                drawArc(
                                    color = emerald,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcRectSize,
                                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                                )
                            }
                            mode == HeroVisualMode.UPDATE_AVAILABLE -> {
                                drawArc(
                                    color = accentColor,
                                    startAngle = orbitAngle - 90f,
                                    sweepAngle = 240f,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcRectSize,
                                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round),
                                )
                            }
                        }
                    }

                    // Inner Medallion
                    Surface(
                        modifier = Modifier.size(82.dp),
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when {
                                mode == HeroVisualMode.ACTIVE_PROGRESS && determinateFraction != null -> {
                                    Text(
                                        text = "${(animatedProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = accentColor,
                                    )
                                }
                                mode == HeroVisualMode.READY_TO_REBOOT -> {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = null,
                                        tint = emerald,
                                        modifier = Modifier.size(38.dp),
                                    )
                                }
                                mode == HeroVisualMode.OFFLINE -> {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        tint = cs.error,
                                        modifier = Modifier.size(34.dp),
                                    )
                                }
                                mode == HeroVisualMode.ERROR -> {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = cs.error,
                                        modifier = Modifier.size(36.dp),
                                    )
                                }
                                else -> {
                                    Image(
                                        painter = painterResource(R.drawable.lineage_mark_tight),
                                        contentDescription = stringResource(R.string.brand_name),
                                        modifier = Modifier.size(44.dp),
                                        contentScale = ContentScale.Fit,
                                        colorFilter = ColorFilter.tint(accentColor),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Status Pill Badge
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.14f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(accentColor),
                        )
                        Text(
                            text = statusPillText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp,
                            ),
                            color = accentColor,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = heroTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = heroSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                if (mode != HeroVisualMode.ACTIVE_PROGRESS && mode != HeroVisualMode.READY_TO_REBOOT) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onRefreshClick,
                        enabled = checkModel.canCheckForUpdates && mode != HeroVisualMode.CHECKING,
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (mode) {
                                HeroVisualMode.CHECKING ->
                                    if (isEs) "Comprobando…" else "Checking…"
                                HeroVisualMode.ERROR, HeroVisualMode.OFFLINE ->
                                    if (isEs) "Reintentar comprobación" else "Retry check"
                                else -> stringResource(R.string.check_for_updates)
                            },
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = lastCheckedText,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeaturedUpdateCard(
    item: UpdateItemState,
    isEs: Boolean,
    onAction: (UpdateAction) -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var overflowExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = cs.primaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (item.isLocal) Icons.Rounded.Archive else Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (item.isLocal) {
                            if (isEs) "Paquete local" else "Local package"
                        } else {
                            item.buildVersion
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Text(
                        text = buildString {
                            append(item.buildDate)
                            if (item.status.isNotBlank()) {
                                append(" · ")
                                append(item.status)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }

                if (item.actions.overflow.isNotEmpty()) {
                    Box {
                        IconButton(onClick = { overflowExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = if (isEs) "Más opciones" else "More options",
                            )
                        }
                        DropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false },
                        ) {
                            item.actions.overflow.forEach { action ->
                                DropdownMenuItem(
                                    text = { Text(action.type.title(context)) },
                                    enabled = action.enabled,
                                    onClick = {
                                        overflowExpanded = false
                                        onAction(action)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Metadata pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (item.fileSize.isNotBlank()) {
                    MetaTagChip(text = item.fileSize, icon = Icons.Rounded.CloudDownload)
                }
                if (item.androidUpdateInfo.isNotBlank()) {
                    MetaTagChip(text = item.androidUpdateInfo, icon = Icons.Rounded.AutoAwesome)
                }
                if (item.securityUpdate.isNotBlank()) {
                    MetaTagChip(text = item.securityUpdate, icon = Icons.Rounded.Security)
                }
            }

            // Live Progress or Install Note
            when (val progress = item.progress) {
                is ProgressState.Determinate -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${progress.percent.toInt()}%${if (progress.downloadedSize.isNotBlank()) " · ${progress.downloadedSize}" else ""}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.primary,
                            )
                            if (progress.eta.isNotBlank()) {
                                Text(
                                    text = progress.eta,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { (progress.percent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            strokeCap = StrokeCap.Round,
                        )
                    }
                }
                ProgressState.Indeterminate -> {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        strokeCap = StrokeCap.Round,
                    )
                }
                null -> {
                    val noteText = if (item.installNote == R.string.list_major_upgrade_recovery_install) {
                        stringResource(item.installNote, stringResource(R.string.brand_name))
                    } else {
                        stringResource(item.installNote)
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerHighest.copy(alpha = 0.7f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = noteText,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Action Buttons
            UpdateActionRow(
                context = context,
                primary = item.actions.primary,
                secondary = item.actions.secondary,
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun UpdateActionRow(
    context: Context,
    primary: UpdateAction,
    secondary: UpdateAction?,
    onAction: (UpdateAction) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val primaryIcon = actionIconFor(primary.type)
        val isReboot = primary.type == UpdateActionType.REBOOT
        Button(
            onClick = { onAction(primary) },
            enabled = primary.enabled,
            shape = RoundedCornerShape(16.dp),
            colors = if (isReboot) {
                ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF16A34A),
                    contentColor = Color.White,
                )
            } else {
                ButtonDefaults.buttonColors()
            },
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (primaryIcon != null) {
                Icon(
                    imageVector = primaryIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = primary.type.title(context),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (secondary != null) {
            val secIcon = actionIconFor(secondary.type)
            val isIconOnly = secondary.type == UpdateActionType.PAUSE_DOWNLOAD ||
                secondary.type == UpdateActionType.PAUSE_INSTALL ||
                secondary.type == UpdateActionType.RESUME_DOWNLOAD ||
                secondary.type == UpdateActionType.RESUME_INSTALL
            if (isIconOnly && secIcon != null) {
                FilledTonalIconButton(
                    onClick = { onAction(secondary) },
                    enabled = secondary.enabled,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = secIcon,
                        contentDescription = secondary.type.title(context),
                    )
                }
            } else {
                OutlinedButton(
                    onClick = { onAction(secondary) },
                    enabled = secondary.enabled,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                ) {
                    Text(
                        text = secondary.type.title(context),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

private fun actionIconFor(type: UpdateActionType): ImageVector? = when (type) {
    UpdateActionType.START_DOWNLOAD -> Icons.Rounded.Download
    UpdateActionType.PAUSE_DOWNLOAD, UpdateActionType.PAUSE_INSTALL -> Icons.Rounded.Pause
    UpdateActionType.RESUME_DOWNLOAD, UpdateActionType.RESUME_INSTALL -> Icons.Rounded.PlayArrow
    UpdateActionType.START_INSTALL -> Icons.Rounded.SystemUpdate
    UpdateActionType.REBOOT -> Icons.Rounded.RestartAlt
    else -> null
}

@Composable
private fun SecondaryUpdatesSection(
    items: List<UpdateItemState>,
    isEs: Boolean,
    onAction: (UpdateAction, String) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isEs) "Otras versiones disponibles (${items.size})"
                    else "Other available builds (${items.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items.forEach { item ->
                        FeaturedUpdateCard(
                            item = item,
                            isEs = isEs,
                            onAction = { onAction(it, item.downloadId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemTelemetryBento(isEs: Boolean) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val locale = remember(context, configuration.locales) { StringUtil.getCurrentLocale(context) }

    val buildVersion = remember {
        DeviceInfoUtils.buildVersion.ifBlank { "Android ${DeviceInfoUtils.androidVersion}" }
    }
    val buildDate = remember(locale) {
        DateFormat.getInstanceForSkeleton("MMMd", locale)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date(DeviceInfoUtils.buildDateTimestamp * 1000L))
    }
    val securityPatch = remember(locale) {
        StringUtil.formatSecurityPatch(context, DeviceInfoUtils.buildSecurityPatch)
    }
    val deviceCode = remember { DeviceInfoUtils.device.ifBlank { Build.DEVICE } }
    val releaseChannel = remember {
        DeviceInfoUtils.releaseType.ifBlank { if (isEs) "Oficial" else "Official" }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = if (isEs) "Estado del sistema" else "System telemetry",
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TelemetryTile(
                icon = Icons.Rounded.AutoAwesome,
                label = if (isEs) "Versión ROM" else "ROM version",
                value = "${stringResource(R.string.brand_name)} $buildVersion",
                subvalue = "Android ${DeviceInfoUtils.androidVersion}",
                modifier = Modifier.weight(1f),
            )
            TelemetryTile(
                icon = Icons.Rounded.Security,
                label = if (isEs) "Seguridad" else "Security patch",
                value = securityPatch,
                subvalue = "API ${DeviceInfoUtils.sdkLevel}",
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TelemetryTile(
                icon = Icons.Rounded.Schedule,
                label = if (isEs) "Compilación" else "Build date",
                value = buildDate,
                subvalue = releaseChannel,
                modifier = Modifier.weight(1f),
            )
            TelemetryTile(
                icon = Icons.Rounded.PhoneAndroid,
                label = if (isEs) "Dispositivo" else "Device",
                value = Build.MODEL,
                subvalue = if (DeviceInfoUtils.isABDevice) "$deviceCode · A/B" else deviceCode,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TelemetryTile(
    icon: ImageVector,
    label: String,
    value: String,
    subvalue: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subvalue,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun UpdaterToolsDock(
    isEs: Boolean,
    onChangelogClick: () -> Unit,
    onLocalUpdateClick: () -> Unit,
    onPreferencesClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = if (isEs) "Herramientas OTA" else "OTA tools",
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ToolDockCard(
                icon = Icons.Rounded.NewReleases,
                title = if (isEs) "Novedades" else "Changelog",
                subtitle = if (isEs) "Cambios" else "Release notes",
                onClick = onChangelogClick,
                modifier = Modifier.weight(1f),
            )
            ToolDockCard(
                icon = Icons.Rounded.Archive,
                title = if (isEs) "ZIP local" else "Local ZIP",
                subtitle = if (isEs) "Instalar" else "Import file",
                onClick = onLocalUpdateClick,
                modifier = Modifier.weight(1f),
            )
            ToolDockCard(
                icon = Icons.Rounded.Tune,
                title = if (isEs) "Ajustes" else "Settings",
                subtitle = if (isEs) "OTA y A/B" else "OTA & A/B",
                onClick = onPreferencesClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ToolDockCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = CircleShape,
                color = cs.primaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MetaTagChip(
    text: String,
    icon: ImageVector,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = cs.surfaceContainerHighest,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
