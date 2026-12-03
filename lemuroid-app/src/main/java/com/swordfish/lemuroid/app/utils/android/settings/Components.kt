package com.swordfish.lemuroid.app.utils.android.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alorma.compose.settings.storage.base.SettingValueState
import com.alorma.compose.settings.ui.SettingsSlider
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.icons.PlayRetroIcons
import kotlin.math.roundToInt

/**
 * Only provided on TV, on the right of the settings: each option is drawn as a card of its own (with a white border
 * while focused) instead of a row of the card of its group.
 */
val LocalSettingsItemCards = staticCompositionLocalOf { false }

internal val SETTINGS_ITEM_CARDS_SPACING = 8.dp

@Composable
fun LemuroidSettingsPage(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // On TV the options shown as cards start at the top, like the ones of the settings sections.
    val top = if (LocalSettingsFocusMemory.current != null && LocalSettingsItemCards.current) 0.dp else 16.dp
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = top, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        content()
    }
}

@Composable
fun LemuroidSettingsSwitch(
    enabled: Boolean = true,
    state: SettingValueState<Boolean>,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable () -> Unit,
    subtitle: @Composable (() -> Unit)? = null,
    onCheckedChange: (Boolean) -> Unit = {},
) {
    SettingsFocusItem(enabled) { onFocusItemClicked ->
        BrandGreenFills {
            val update: (Boolean) -> Unit = {
                onFocusItemClicked()
                state.value = it
                onCheckedChange(it)
            }
            // The whole row toggles; the switch only shows the value (it would be a second focus stop otherwise).
            SettingsTile(
                modifier =
                    Modifier.toggleable(
                        value = state.value,
                        enabled = enabled,
                        role = Role.Switch,
                        onValueChange = update,
                    ),
                enabled = enabled,
                icon = icon,
                title = title,
                subtitle = subtitle,
                trailing = { Switch(checked = state.value, onCheckedChange = null, enabled = enabled) },
            )
        }
    }
}

@Composable
fun LemuroidSettingsMenuLink(
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
    title: @Composable () -> Unit,
    subtitle: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    // With a remote, → opens what an option with an arrow opens, like OK.
    SettingsFocusItem(enabled, onRightKey = if (action != null) onClick else null) { onFocusItemClicked ->
        val click = {
            onFocusItemClicked()
            onClick()
        }
        SettingsTile(
            modifier = Modifier.clickable(enabled = enabled, onClick = click),
            enabled = enabled,
            icon = icon,
            title = title,
            subtitle = subtitle,
            trailing = action,
        )
    }
}

/**
 * Row of an option: a Material 3 list item with the icon and the trailing content (switch, arrow) vertically centered.
 * With a description of two lines the list item becomes "three-line" and puts them at the top of the row instead.
 */
@Composable
private fun SettingsTile(
    modifier: Modifier,
    enabled: Boolean,
    icon: (@Composable () -> Unit)?,
    title: @Composable () -> Unit,
    subtitle: (@Composable () -> Unit)?,
    trailing: (@Composable () -> Unit)? = null,
) {
    // As tall as its texts, so the icon and the trailing content can fill that height and center inside it.
    val height = if (icon != null || trailing != null) Modifier.height(IntrinsicSize.Min) else Modifier
    ListItem(
        headlineContent = title,
        modifier = Modifier.fillMaxWidth().then(height).then(modifier),
        supportingContent = subtitle,
        leadingContent = icon?.let { { CenteredSlot(it) } },
        trailingContent = trailing?.let { { CenteredSlot(it) } },
        colors = lemuroidSettingsColor(enabled),
    )
}

@Composable
private fun CenteredSlot(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) { content() }
}

@Composable
fun LemuroidSettingsGroup(
    modifier: Modifier = Modifier,
    title: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Transparent: it is used inside the in-game menu, whose window has its own color.
    Surface(color = Color.Transparent) {
        Column(
            modifier = modifier.fillMaxWidth(),
        ) {
            if (title != null) {
                SettingsGroupTitleSmall(title)
            }
            content()
        }
    }
}

@Composable
fun LemuroidCardSettingsGroup(
    modifier: Modifier = Modifier,
    title: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Each option is a card of its own (see SettingsFocusItem), with the title of the group above them.
    if (LocalSettingsItemCards.current) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SETTINGS_ITEM_CARDS_SPACING),
        ) {
            if (title != null) {
                SettingsGroupTitleSmall(title)
            }
            content()
        }
        return
    }

    Surface {
        Column(
            modifier =
                modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp),
        ) {
            // The fill of the option cards of the settings sections (see settingsItemCardModifier).
            OutlinedCard(
                colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                if (title != null) {
                    SettingsGroupTitleSmall(title)
                }
                content()
            }
        }
    }
}

/** Arrow at the end of an option that opens another screen. */
@Composable
fun SettingsOpenArrow() {
    Icon(
        imageVector = PlayRetroIcons.KeyboardArrowRight,
        contentDescription = null,
    )
}

@Composable
fun LemuroidSettingsSlider(
    modifier: Modifier = Modifier,
    state: SettingValueState<Int>,
    steps: Int,
    enabled: Boolean,
    valueRange: ClosedFloatingPointRange<Float>,
    title: @Composable () -> Unit,
    subtitle: @Composable () -> Unit = { },
) {
    val defaultColors = ListItemDefaults.colors(containerColor = Color.Transparent)
    val disabledColors =
        ListItemDefaults.colors(
            containerColor = Color.Transparent,
            headlineColor = defaultColors.disabledHeadlineColor,
            leadingIconColor = defaultColors.disabledLeadingIconColor,
            trailingIconColor = defaultColors.disabledTrailingIconColor,
            supportingColor = defaultColors.supportingTextColor.copy(alpha = 0.3f),
        )

    SettingsFocusItem(enabled) {
        SettingsSlider(
            modifier = modifier,
            steps = steps,
            value = state.value.toFloat(),
            onValueChange = { state.value = it.roundToInt() },
            valueRange = valueRange,
            title = title,
            subtitle = subtitle,
            enabled = enabled,
            colors = if (enabled) defaultColors else disabledColors,
        )
    }
}

// Switch tracks use the almost grey tone of the logo green (with a white thumb) instead of the primary color, which
// is white.
@Composable
private fun BrandGreenFills(content: @Composable () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    MaterialTheme(
        colorScheme =
            colorScheme.copy(
                primary = colorResource(R.color.playretro_soft_green),
                onPrimary = colorResource(R.color.playretro_on_soft_green),
            ),
        content = content,
    )
}

@Composable
private fun SettingsGroupTitleSmall(title: @Composable () -> Unit) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        // As big as the options inside the card (16sp) and bolder, so it never looks smaller than them.
        val primary = MaterialTheme.colorScheme.primary
        val titleStyle = MaterialTheme.typography.titleMedium.copy(color = primary, fontWeight = FontWeight.Medium)
        ProvideTextStyle(value = titleStyle) { title() }
    }
}

@Composable
// Transparent rows: the background is the one of the card.
private fun lemuroidSettingsColor(enabled: Boolean): ListItemColors {
    val defaultColors = ListItemDefaults.colors(containerColor = Color.Transparent)

    if (enabled) {
        return defaultColors
    }

    return ListItemDefaults.colors(
        containerColor = Color.Transparent,
        headlineColor = defaultColors.disabledHeadlineColor,
        leadingIconColor = defaultColors.disabledLeadingIconColor,
        trailingIconColor = defaultColors.disabledTrailingIconColor,
        supportingColor = defaultColors.supportingTextColor.copy(alpha = 0.3f),
    )
}
