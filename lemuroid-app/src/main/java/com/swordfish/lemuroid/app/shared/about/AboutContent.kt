package com.swordfish.lemuroid.app.shared.about

import android.content.Context
import android.text.TextUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.utils.android.settings.LocalSettingsFocusMemory
import com.swordfish.lemuroid.app.utils.android.settings.SETTINGS_ITEM_CARDS_SPACING
import com.swordfish.lemuroid.app.utils.android.settings.SettingsFocusItem
import com.swordfish.lemuroid.lib.library.SystemID
import de.charlex.compose.material3.HtmlText

/** Logo of the app with its version below, centered: at the top of the settings, on mobile and on TV. */
@Composable
fun AppLogoHeader(
    logoHeight: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PlayRetroLogo(height = logoHeight)
        AppVersionText(modifier = Modifier.padding(top = 8.dp))
    }
}

/** "Version x.y.z" of the app, centered. Below the sections of the TV settings, whose tabs bar already has the logo. */
@Composable
fun AppVersionText(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    // Explicit color: on TV the content is not inside a Surface, so the default text color is black.
    Text(
        modifier = modifier,
        text = stringResource(R.string.about_version, version),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

/**
 * App information: what PlayRetro is, help and license. "About" of the settings, on mobile and on TV (where each card
 * can be focused, so a remote scrolls through them). It doesn't scroll by itself: the settings screen does.
 */
@Composable
fun AboutContent(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val helpHtml = remember { buildHelpHtml(context) }

    InfoCardsColumn(modifier = modifier) {
        InfoCard(Icons.Outlined.Info, stringResource(R.string.about_what_is_title)) {
            Text(text = stringResource(R.string.about_what_is_text), style = MaterialTheme.typography.bodyMedium)
        }
        InfoCard(Icons.AutoMirrored.Outlined.HelpOutline, stringResource(R.string.about_help_title)) {
            HtmlText(text = helpHtml)
        }
        InfoCard(Icons.Outlined.Description, stringResource(R.string.about_license_title)) {
            Text(text = stringResource(R.string.about_license_text), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Column of [InfoCard]s, as far apart as the options shown as cards. */
@Composable
internal fun InfoCardsColumn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SETTINGS_ITEM_CARDS_SPACING),
    ) {
        content()
    }
}

/**
 * A card with an [icon] and a [title] (both optional) above its [content], like the options shown as cards: their
 * fill without border. On TV it is a focusable item of the settings, with their white focus border. [onClick] is called
 * when it is tapped (OK on TV), and [trailing] goes at the end of the title (e.g. the arrow of a card that expands).
 * [expanded] is the state of a card that expands, announced by TalkBack after its title (null: it doesn't expand).
 */
@Composable
internal fun InfoCard(
    icon: ImageVector?,
    title: String?,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    expanded: Boolean? = null,
    content: (@Composable () -> Unit)?,
) {
    val stateText =
        when (expanded) {
            null -> null
            true -> stringResource(R.string.news_card_expanded)
            false -> stringResource(R.string.news_card_collapsed)
        }
    val state = if (stateText != null) Modifier.semantics { stateDescription = stateText } else Modifier
    val body: @Composable () -> Unit = {
        if (title != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Text(
                    modifier = Modifier.weight(1f).padding(start = if (icon != null) 8.dp else 0.dp),
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                trailing?.invoke()
            }
        }
        if (content != null) {
            Column(modifier = Modifier.padding(top = if (title != null) 8.dp else 0.dp)) {
                content()
            }
        }
    }

    if (LocalSettingsFocusMemory.current != null) {
        // The item draws the card; the content is not inside a Surface, so its text color is set here.
        SettingsFocusItem(enabled = true) { onFocusItemClicked ->
            val interaction = if (onClick != null) {
                Modifier.clickable(role = Role.Button) {
                    onFocusItemClicked()
                    onClick()
                }
            } else {
                Modifier.focusable()
            }
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                Column(modifier = Modifier.fillMaxWidth().then(state).then(interaction).padding(CARD_PADDING.dp)) { body() }
            }
        }
        return
    }

    val shape = MaterialTheme.shapes.medium
    Surface(
        // Clipped before the click, so its ripple keeps the rounded corners.
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .then(state)
                .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(CARD_PADDING.dp)) { body() }
    }
}

/** Help questions of the old mobile dialog, with the list of folder names for each system. */
private fun buildHelpHtml(context: Context): String {
    val systemFolders = SystemID.values().joinToString(", ") { "<i>${it.dbname}</i>" }
    val coversQuestion = TextUtils.htmlEncode(context.getString(R.string.help_covers_question))
    val coversAnswer = TextUtils.htmlEncode(context.getString(R.string.help_covers_answer))
    return context.getString(R.string.lemuroid_help_content).trim().replace("\$SYSTEMS", systemFolders) +
        "<br/><br/><b>&#8226;$coversQuestion</b><br/>$coversAnswer"
}

private const val CARD_PADDING = 16
