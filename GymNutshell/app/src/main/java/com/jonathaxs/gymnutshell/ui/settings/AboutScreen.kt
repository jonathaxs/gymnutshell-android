package com.jonathaxs.gymnutshell.ui.settings

import kotlinx.coroutines.launch
import androidx.compose.ui.draw.scale
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import android.os.Build
import android.view.HapticFeedbackConstants
import android.widget.ImageView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jonathaxs.gymnutshell.R
import com.jonathaxs.gymnutshell.ui.components.GlassIcon
import com.jonathaxs.gymnutshell.ui.components.GroupRow
import com.jonathaxs.gymnutshell.ui.components.GroupRowDivider
import com.jonathaxs.gymnutshell.ui.components.GroupSection
import com.jonathaxs.gymnutshell.ui.theme.color
import androidx.compose.ui.graphics.Color

/**
 * Sobre o app — porte da AboutView (iOS): ícone com easter egg, versão, descrição, seção Detalhes
 * (conquista do dia, bônus de sequência, anel de progresso e frase do dia) e botão de feedback por e-mail.
 */
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit = {},
    viewModel: SettingsViewModel = viewModel(),
) {
    val accent = viewModel.accentColor.collectAsStateWithLifecycle().value.color
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val view = LocalView.current

    // Versão lida do PackageManager (mesma fonte do CFBundleShortVersionString no iOS)
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "-"
    }

    // Easter egg: 10 toques no ícone do app (no máximo 2 s entre eles) reabrem o Welcome
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapTime by remember { mutableLongStateOf(0L) }

    // Cada toque no ícone dá um zoom (1.18 e volta com mola), além do easter egg.
    val iconScale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    val onIconTap: () -> Unit = {
        scope.launch {
            iconScale.animateTo(1.18f, spring(dampingRatio = 0.5f, stiffness = 1000f))
            iconScale.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 250f))
        }
        val now = System.currentTimeMillis()
        if (now - lastTapTime > 2_000L) {
            tapCount = 0
        }
        lastTapTime = now
        tapCount += 1

        if (tapCount >= 10) {
            tapCount = 0
            lastTapTime = 0L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            }
            viewModel.resetOnboarding()
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    Scaffold(topBar = { SettingsTopBar(stringResource(R.string.settings_about_title), onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))

            // Ícone do app com suporte a toques do easter egg
            AppIcon(onTap = onIconTap, modifier = Modifier.scale(iconScale.value))

            Spacer(Modifier.height(12.dp))
            Text(
                text = "${stringResource(R.string.settings_about_version)} $versionName",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = accent,
            )

            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.settings_about_description),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
            )

            // Seção Detalhes: como funcionam a conquista do dia, o bônus, o anel e a frase do dia.
            GroupSection(
                title = stringResource(R.string.settings_about_section_details),
                titleColor = accent,
            ) {
                detailRows.forEachIndexed { index, row ->
                    if (index > 0) GroupRowDivider(startInset = 66.dp)
                    GroupRow(
                        title = stringResource(row.title),
                        leading = { GlassIcon(painter = painterResource(row.icon), color = row.color) },
                        showChevron = true,
                        onClick = { onOpenDetail(row.route) },
                    )
                }
            }

            Spacer(Modifier.height(32.dp))

            // Botão centralizado de feedback por e-mail
            OutlinedButton(
                onClick = {
                    uriHandler.openUri("mailto:jonathaxs@icloud.com")
                },
                shape = CircleShape,
                border = BorderStroke(1.5.dp, accent),
                modifier = Modifier
                    .height(48.dp)
                    .padding(horizontal = 24.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings_envelope),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.settings_about_feedback),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = accent,
                    )
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

/** Linha da seção Detalhes: título, ícone de vidro, cor e rota da página. */
private data class DetailRow(val title: Int, val icon: Int, val color: Color, val route: String)

/** Ordem da seção Detalhes, igual ao iOS. */
private val detailRows = listOf(
    DetailRow(R.string.settings_about_achievement, R.drawable.ic_settings_trophy, Color(0xFFFFCC00), SettingsRoutes.TIER_INFO),
    DetailRow(R.string.settings_about_streak_bonus, R.drawable.ic_settings_streak_bonus, Color(0xFF34C759), SettingsRoutes.BONUS_INFO),
    DetailRow(R.string.settings_about_progress_ring, R.drawable.ic_settings_ring, Color(0xFFFF9500), SettingsRoutes.RING_INFO),
    DetailRow(R.string.settings_about_day_insight, R.drawable.ic_settings_day_insight, Color(0xFF32ADE6), SettingsRoutes.DAY_INSIGHT_INFO),
)

@Composable
private fun AppIcon(onTap: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val appIcon = remember {
        runCatching {
            context.packageManager.getApplicationIcon(context.packageName)
        }.getOrNull()
    }
    val iconDescription = stringResource(R.string.a11y_app_icon)

    Box(
        modifier = modifier
            .size(80.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap,
            )
            .semantics { contentDescription = iconDescription },
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { ctx ->
                ImageView(ctx).apply {
                    setImageDrawable(appIcon)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
