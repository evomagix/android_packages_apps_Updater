/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.updater.deviceinfo

import android.graphics.RuntimeShader
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.android.settingslib.spa.debug.UiModePreviews
import com.android.settingslib.spa.framework.theme.SettingsDimension
import com.android.settingslib.spa.framework.theme.SettingsShape.CornerExtraLarge1
import com.android.settingslib.spa.framework.theme.SettingsSpace
import com.android.settingslib.spa.framework.theme.SettingsTheme
import org.lineageos.updater.R
import kotlin.math.max
import kotlin.math.roundToInt

// Pattern: preferred motif radius before snapping the pattern to the card height.
private const val PATTERN_BASE_RADIUS_DP = 28

// Pattern: keep each tile proportional to the motif radius on every screen size.
private const val PATTERN_TILE_RADIUS_RATIO = 5.5f

// CustomOS AGSL geometric constellation shader: subtle open C-arcs + 4-point sparkle stars.
private const val PATTERN_SHADER_SRC =
    """ uniform float iTileSize;
    uniform float iRadius;
    uniform float2 iResolution;
    layout(color) uniform half4 iPatternColor;
    layout(color) uniform half4 iSheenColor;

    float cArcAlpha(float2 point, float2 center, float radius, float halfStroke) {
        float2 d = point - center;
        float dist = length(d);
        float ring = smoothstep(halfStroke + 1.0, halfStroke - 1.0, abs(dist - radius));
        // Open mouth on the right side (approx +/- 38 deg) to echo the CustomOS C mark.
        float mouth = smoothstep(-0.08, 0.08, abs(d.y) - d.x * 0.78);
        float keepLeft = step(d.x, 0.0);
        return ring * max(keepLeft, mouth);
    }

    float sparkleAlpha(float2 point, float2 center, float size) {
        float2 p = abs(point - center);
        float val = sqrt(p.x + 0.001) + sqrt(p.y + 0.001);
        float limit = sqrt(size);
        return smoothstep(limit + 0.14, limit - 0.14, val);
    }

    half4 main(float2 fragCoord) {
        float tileSize = iTileSize;
        float radius = iRadius;
        float halfStroke = max(1.5, radius * 0.14);
        float starSize = radius * 0.42;
        float2 local = mod(fragCoord, tileSize);
        float hit = 0.0;

        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                float2 point = local - float2(float(dx), float(dy)) * tileSize;

                // Primary C-arcs
                hit = max(hit, cArcAlpha(point, float2(tileSize * 0.25, tileSize * 0.25), radius, halfStroke));
                hit = max(hit, cArcAlpha(point, float2(tileSize * 0.75, tileSize * 0.75), radius * 0.85, halfStroke));

                // Paired 4-point sparkle stars at arc openings and constellation nodes
                hit = max(hit, sparkleAlpha(point, float2(tileSize * 0.25 + radius * 0.85, tileSize * 0.25), starSize));
                hit = max(hit, sparkleAlpha(point, float2(tileSize * 0.75 + radius * 0.72, tileSize * 0.75), starSize * 0.85));
                hit = max(hit, sparkleAlpha(point, float2(tileSize * 0.75, tileSize * 0.22), starSize * 0.65));
                hit = max(hit, sparkleAlpha(point, float2(tileSize * 0.22, tileSize * 0.78), starSize * 0.65));
            }
        }

        // Layer 1 — tiled CustomOS motif at subtle 11% opacity.
        float patternAlpha = 0.11 * hit * iPatternColor.a;
        half4 pattern = half4(iPatternColor.rgb * patternAlpha, patternAlpha);

        // Layer 2 — smooth diagonal luminous sheen across the card.
        float2 gradEnd = float2(iResolution.x * 1.05, iResolution.y * 0.90);
        float t = clamp(dot(fragCoord, gradEnd) / max(dot(gradEnd, gradEnd), 1.0), 0.0, 1.0);
        float wave = sin(t * 3.14159265);
        float sheenAlpha = (0.05 + 0.14 * wave * hit) * iSheenColor.a;
        half4 sheen = half4(iSheenColor.rgb * sheenAlpha, sheenAlpha);

        return sheen + pattern * (1.0 - sheen.a);
    }
"""

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpdaterCard(
    buildVersion: String,
    androidVersion: String,
    buildDate: String,
    securityPatch: String,
    modifier: Modifier = Modifier,
    shape: Shape = CornerExtraLarge1,
    device: String = DeviceInfoUtils.device,
    // For narrow, short panes such as TVs': less space, and info that wraps to a new line
    compact: Boolean = false,
) {
    val brandColor = MaterialTheme.colorScheme.primaryContainer
    val onBrandColor = MaterialTheme.colorScheme.onPrimaryContainer
    val patternColor = MaterialTheme.colorScheme.primary
    val sheenColor = MaterialTheme.colorScheme.tertiary

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent,
            contentColor = onBrandColor,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(brandColor)
                .updaterHeaderPattern(
                    patternColor = patternColor,
                    sheenColor = sheenColor,
                ),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = SettingsDimension.paddingLarge,
                            end = SettingsDimension.paddingLarge,
                            top = 18.dp,
                            bottom = 10.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(R.drawable.lineage_mark_tight),
                        contentDescription = stringResource(R.string.brand_name),
                        modifier = Modifier.size(38.dp),
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.tint(onBrandColor),
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = stringResource(R.string.brand_name),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = onBrandColor,
                        modifier = Modifier.alignByBaseline(),
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = androidVersion,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Light,
                        ),
                        color = onBrandColor.copy(alpha = 0.82f),
                        modifier = Modifier.alignByBaseline(),
                    )
                }

                if (compact) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = SettingsDimension.paddingLarge,
                                vertical = 12.dp,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(SettingsDimension.paddingLarge),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        InfoColumn(
                            label = stringResource(R.string.android_version_label),
                            value = androidVersion,
                            labelColor = onBrandColor.copy(alpha = 0.74f),
                            valueColor = onBrandColor,
                        )
                        InfoColumn(
                            label = stringResource(R.string.device_label),
                            value = device.ifEmpty { buildVersion },
                            labelColor = onBrandColor.copy(alpha = 0.74f),
                            valueColor = onBrandColor,
                        )
                        InfoColumn(
                            label = stringResource(R.string.build_date),
                            value = buildDate,
                            labelColor = onBrandColor.copy(alpha = 0.74f),
                            valueColor = onBrandColor,
                        )
                        InfoColumn(
                            label = stringResource(R.string.security_update),
                            value = securityPatch,
                            labelColor = onBrandColor.copy(alpha = 0.74f),
                            valueColor = onBrandColor,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = SettingsDimension.paddingLarge,
                                end = SettingsDimension.paddingLarge,
                                top = 4.dp,
                                bottom = 16.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(SettingsDimension.paddingLarge),
                        ) {
                            InfoColumn(
                                label = stringResource(R.string.android_version_label),
                                value = androidVersion,
                                labelColor = onBrandColor.copy(alpha = 0.74f),
                                valueColor = onBrandColor,
                                modifier = Modifier.weight(1f),
                            )
                            InfoColumn(
                                label = stringResource(R.string.device_label),
                                value = device.ifEmpty { buildVersion },
                                labelColor = onBrandColor.copy(alpha = 0.74f),
                                valueColor = onBrandColor,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(SettingsDimension.paddingLarge),
                        ) {
                            InfoColumn(
                                label = stringResource(R.string.build_date),
                                value = buildDate,
                                labelColor = onBrandColor.copy(alpha = 0.74f),
                                valueColor = onBrandColor,
                                modifier = Modifier.weight(1f),
                            )
                            InfoColumn(
                                label = stringResource(R.string.security_update),
                                value = securityPatch,
                                labelColor = onBrandColor.copy(alpha = 0.74f),
                                valueColor = onBrandColor,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.updaterHeaderPattern(
    patternColor: Color,
    sheenColor: Color,
): Modifier = drawWithCache {
    val baseRadiusPx = PATTERN_BASE_RADIUS_DP.dp.toPx()
    val radiusSteps = max(1, (size.height / baseRadiusPx).roundToInt())
    val radiusPx = size.height / radiusSteps
    val tileSizePx = radiusPx * PATTERN_TILE_RADIUS_RATIO

    val shader = RuntimeShader(PATTERN_SHADER_SRC).apply {
        setFloatUniform("iTileSize", tileSizePx)
        setFloatUniform("iRadius", radiusPx)
        setFloatUniform("iResolution", size.width, size.height)
        setColorUniform("iPatternColor", patternColor.toArgb())
        setColorUniform("iSheenColor", sheenColor.toArgb())
    }
    val brush = ShaderBrush(shader)

    val patternLayer = obtainGraphicsLayer().apply {
        compositingStrategy = CompositingStrategy.Offscreen
        record { drawRect(brush) }
    }

    onDrawBehind {
        drawLayer(patternLayer)
    }
}

@Composable
private fun InfoColumn(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(SettingsSpace.extraSmall2),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Medium,
            ),
            color = valueColor,
        )
    }
}

@UiModePreviews
@Composable
private fun UpdaterCardPreview() {
    SettingsTheme {
        UpdaterCard(
            buildVersion = "17",
            androidVersion = "17",
            buildDate = "Apr 20",
            securityPatch = "Apr 2026",
            device = "blazer",
            modifier = Modifier.padding(SettingsDimension.itemPadding),
        )
    }
}
