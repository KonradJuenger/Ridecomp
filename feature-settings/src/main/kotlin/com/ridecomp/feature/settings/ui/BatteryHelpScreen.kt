package com.ridecomp.feature.settings.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.ridecomp.feature.settings.R
import com.ridecomp.ui.R as UiR
import com.ridecomp.ui.component.BigButton
import com.ridecomp.ui.component.BigButtonStyle
import com.ridecomp.ui.component.IconTile
import com.ridecomp.ui.component.ListCard
import com.ridecomp.ui.component.ListCardRow
import com.ridecomp.ui.component.ScreenScaffold
import com.ridecomp.ui.component.SectionHeader
import com.ridecomp.ui.component.Step
import com.ridecomp.ui.component.StepList
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import com.ridecomp.ui.util.rememberLinkOpener
import java.util.Locale
import kotlinx.collections.immutable.toImmutableList

/** Help page base (opened in the browser; the app itself makes no request). */
private const val DONT_KILL_MY_APP_URL = "https://dontkillmyapp.com/"

/** Between a step and its detail in the `battery_steps_*` arrays. */
private const val STEP_DETAIL_SEPARATOR = '\n'

/**
 * Phone makers known to stop background apps (03-ARCHITECTURE §7), matched on `Build.MANUFACTURER`.
 * [slug] is the page on dontkillmyapp.com, [summaryRes] all steps in one text (setup), [stepsRes] one by one.
 * [isInAppSettings]: the first step is RideComp's own page in the phone's settings.
 */
enum class PhoneBrand(
    private val keys: List<String>,
    val slug: String,
    @param:StringRes val summaryRes: Int?,
    @param:ArrayRes val stepsRes: Int,
    val isInAppSettings: Boolean = false,
) {
    XIAOMI(
        listOf("xiaomi", "redmi", "poco"),
        "xiaomi",
        R.string.battery_help_xiaomi,
        R.array.battery_steps_xiaomi,
        isInAppSettings = true,
    ),
    OPPO(listOf("oppo", "realme", "oneplus"), "oppo", R.string.battery_help_oppo, R.array.battery_steps_oppo),
    VIVO(listOf("vivo", "iqoo"), "vivo", R.string.battery_help_vivo, R.array.battery_steps_vivo),
    TRANSSION(
        listOf("infinix", "tecno", "itel"),
        "infinix",
        R.string.battery_help_transsion,
        R.array.battery_steps_transsion,
    ),
    SAMSUNG(listOf("samsung"), "samsung", R.string.battery_help_samsung, R.array.battery_steps_samsung),
    OTHER(emptyList(), "", null, R.array.battery_steps_generic, isInAppSettings = true),
    ;

    companion object {
        fun of(manufacturer: String): PhoneBrand {
            val name = manufacturer.lowercase(Locale.ROOT)
            return entries.firstOrNull { brand -> brand.keys.any { name.contains(it) } } ?: OTHER
        }
    }
}

/** "My phone kills the app": steps for this phone's brand + link (02-DESIGN §3.10). */
@Composable
fun BatteryHelpRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val openLink = rememberLinkOpener()
    val brand = PhoneBrand.of(Build.MANUFACTURER)
    BatteryHelpScreen(
        manufacturer = Build.MANUFACTURER,
        brand = brand,
        onBack = onBack,
        onOpenSettings = { context.openSettings(brand) },
        onOpenHelp = { openLink(DONT_KILL_MY_APP_URL + brand.slug) },
        modifier = modifier,
    )
}

private fun Context.openSettings(brand: PhoneBrand) {
    try {
        startActivity(if (brand.isInAppSettings) appSettingsIntent() else Intent(Settings.ACTION_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        // Some phone makers leave the page out; the steps on this screen still say where to go.
        Toast.makeText(this, R.string.battery_help_no_settings, Toast.LENGTH_LONG).show()
    }
}

@Composable
fun BatteryHelpScreen(
    manufacturer: String,
    brand: PhoneBrand,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(modifier = modifier, title = stringResource(R.string.battery_help_title), onBack = onBack) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = RideCompDimens.screenPaddingHorizontal)
                .padding(bottom = RideCompDimens.screenPaddingBottom),
            verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingSm),
        ) {
            ListCard {
                ListCardRow(
                    title = stringResource(R.string.battery_help_phone, manufacturer),
                    subtitle = stringResource(R.string.battery_help_intro),
                    leading = { IconTile(UiR.drawable.ic_phone, tint = RideCompTheme.colors.textSecondary) },
                    hasDivider = false,
                )
            }
            SectionHeader(stringResource(R.string.battery_help_steps), horizontalPadding = RideCompDimens.none)
            StepList(stringArrayResource(brand.stepsRes).map(::stepOf).toImmutableList())
            BigButton(
                text = stringResource(
                    if (brand.isInAppSettings) R.string.battery_help_open_app else R.string.battery_help_open_phone,
                ),
                onClick = onOpenSettings,
            )
            BigButton(
                text = stringResource(R.string.battery_help_more),
                onClick = onOpenHelp,
                style = BigButtonStyle.TEXT,
            )
        }
    }
}

private fun stepOf(item: String) = Step(
    title = item.substringBefore(STEP_DETAIL_SEPARATOR),
    detail = item.substringAfter(STEP_DETAIL_SEPARATOR, "").ifEmpty { null },
)

@ThemePreviews
@Composable
private fun BatteryHelpScreenPreview() {
    RideCompPreview {
        BatteryHelpScreen("Xiaomi", PhoneBrand.XIAOMI, onBack = {}, onOpenSettings = {}, onOpenHelp = {})
    }
}
