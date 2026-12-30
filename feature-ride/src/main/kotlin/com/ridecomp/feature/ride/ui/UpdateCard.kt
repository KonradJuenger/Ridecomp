package com.ridecomp.feature.ride.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.ridecomp.core.engine.update.AppRelease
import com.ridecomp.core.engine.update.ReleaseHeadline
import com.ridecomp.core.engine.update.ReleaseNotes
import com.ridecomp.feature.ride.R
import com.ridecomp.feature.ride.viewmodel.HomeUiEvent
import com.ridecomp.ui.R as UiR
import com.ridecomp.ui.component.Badge
import com.ridecomp.ui.component.BadgeTone
import com.ridecomp.ui.component.BigButton
import com.ridecomp.ui.component.BigButtonSize
import com.ridecomp.ui.component.BigButtonStyle
import com.ridecomp.ui.component.RideCompCard
import com.ridecomp.ui.component.RideCompMark
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme

/**
 * A newer version (T10.9, redesigned T33.3, D-289): what changed in one sentence, download, or later. The text
 * above the buttons opens the full list. Quiet colors: an optional update must not compete with MULAI RIDE.
 */
@Composable
internal fun UpdateCard(
    release: AppRelease,
    installedVersion: String,
    onEvent: (HomeUiEvent) -> Unit,
    onOpenDetails: () -> Unit,
) {
    val colors = RideCompTheme.colors
    val language = LocalConfiguration.current.locales[0].language
    val notes = remember(release, language) { ReleaseNotes.parse(release.notes, language) }
    RideCompCard {
        Column(
            modifier = Modifier.clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.home_update_details),
                onClick = onOpenDetails,
            ),
            verticalArrangement = Arrangement.spacedBy(RideCompDimens.cardGap),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS),
                    ) {
                        Text(
                            text = stringResource(R.string.home_update_title, release.version),
                            style = RideCompTheme.typography.cardTitle,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Badge(text = stringResource(R.string.home_update_new), tone = BadgeTone.ACCENT_TINT)
                    }
                    Text(
                        text = stringResource(R.string.home_update_installed, installedVersion),
                        style = RideCompTheme.typography.caption,
                        color = colors.textSecondary,
                    )
                }
                RideCompMark()
            }
            if (notes.all.isNotEmpty()) ChangesSentence(notes)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS)) {
            BigButton(
                text = stringResource(R.string.home_update_download),
                onClick = { onEvent(HomeUiEvent.OpenUpdate) },
                style = BigButtonStyle.TINT,
                size = BigButtonSize.COMPACT,
                iconRes = UiR.drawable.ic_download,
                modifier = Modifier.weight(DOWNLOAD_WEIGHT),
            )
            BigButton(
                text = stringResource(R.string.home_backup_later),
                onClick = { onEvent(HomeUiEvent.DismissUpdate) },
                style = BigButtonStyle.SECONDARY,
                size = BigButtonSize.COMPACT,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Names fewer changes until the sentence fits its lines, so the count of the others is never cut off. */
@Composable
private fun ChangesSentence(notes: ReleaseNotes) {
    var titleCount by remember(notes) { mutableIntStateOf(MAX_TITLES) }
    Text(
        text = notes.headline(titleCount).sentence(),
        style = RideCompTheme.typography.body,
        color = RideCompTheme.colors.textTertiary,
        maxLines = MAX_LINES,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { if (it.hasVisualOverflow && titleCount > 0) titleCount-- },
    )
}

@Composable
private fun ReleaseHeadline.sentence() = buildAnnotatedString {
    val rest = when {
        others == 0 -> null
        titles.isEmpty() -> pluralStringResource(R.plurals.home_update_changes, others, others)
        else -> pluralStringResource(R.plurals.home_update_others, others, others)
    }
    val parts = titles + listOfNotNull(rest)
    val text = when (parts.size) {
        1 -> parts[0]
        2 -> stringResource(R.string.home_update_two, parts[0], parts[1])
        else -> stringResource(R.string.home_update_three, parts[0], parts[1], parts[2])
    }
    append(text)
    rest?.let {
        val start = text.lastIndexOf(it)
        addStyle(SpanStyle(RideCompTheme.colors.accent, fontWeight = FontWeight.Bold), start, start + it.length)
    }
}

private const val MAX_LINES = 2

/** Wider than "later": its icon and label must fit on 320 dp with a large font. */
private const val DOWNLOAD_WEIGHT = 1.5f
private const val MAX_TITLES = 2

internal val PreviewRelease = AppRelease(
    version = "0.13.0",
    pageUrl = "https://github.com/wahyurama-creator/Ridecomp/releases/tag/v0.13.0",
    notes = """
        ## Yang baru
        - **Backup otomatis ke Google Drive.** Setiap ride baru dikirim lewat Wi-Fi.
        - **Pindah HP lebih mudah.**
        - **Pilih detail peta.**
        ## What's new
        - **Automatic backup to Google Drive.** Every new ride is sent over Wi-Fi.
        - **Moving to a new phone is easier.**
        - **Choose the map detail.**
    """.trimIndent(),
)

@ThemePreviews
@Composable
private fun UpdateCardPreview() {
    RideCompPreview { UpdateCard(PreviewRelease, "0.12.0", onEvent = {}, onOpenDetails = {}) }
}
