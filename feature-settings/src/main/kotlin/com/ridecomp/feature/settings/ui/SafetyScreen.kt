package com.ridecomp.feature.settings.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridecomp.core.model.EmergencyContact
import com.ridecomp.core.model.SafetyConfig
import com.ridecomp.core.usecase.SafetyError
import com.ridecomp.core.util.PhoneMask
import com.ridecomp.feature.settings.R
import com.ridecomp.feature.settings.viewmodel.SafetyEffect
import com.ridecomp.feature.settings.viewmodel.SafetyMessage
import com.ridecomp.feature.settings.viewmodel.SafetyUiEvent
import com.ridecomp.feature.settings.viewmodel.SafetyUiState
import com.ridecomp.feature.settings.viewmodel.SafetyViewModel
import com.ridecomp.ui.R as UiR
import com.ridecomp.ui.component.AlertBanner
import com.ridecomp.ui.component.AlertSeverity
import com.ridecomp.ui.component.BannerAction
import com.ridecomp.ui.component.BigButton
import com.ridecomp.ui.component.BigButtonSize
import com.ridecomp.ui.component.BigButtonStyle
import com.ridecomp.ui.component.IconSquareButton
import com.ridecomp.ui.component.IconTile
import com.ridecomp.ui.component.ListCard
import com.ridecomp.ui.component.ListCardRow
import com.ridecomp.ui.component.RideCompCard
import com.ridecomp.ui.component.RideCompTextField
import com.ridecomp.ui.component.ScreenScaffold
import com.ridecomp.ui.component.SectionHeader
import com.ridecomp.ui.component.SwitchRow
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import com.ridecomp.ui.udf.ObserveEffects
import kotlinx.collections.immutable.persistentListOf
import org.koin.androidx.compose.koinViewModel

/** Android 8.0 needs the phone permission too to send an SMS (as AndroidSmsGateway checks). */
private val NEEDS_PHONE_PERMISSION = Build.VERSION.SDK_INT == SafetyConfig.PHONE_PERMISSION_SDK
private val SMS_PERMISSIONS =
    if (NEEDS_PHONE_PERMISSION) {
        arrayOf(Manifest.permission.SEND_SMS, Manifest.permission.READ_PHONE_STATE)
    } else {
        arrayOf(Manifest.permission.SEND_SMS)
    }

/** Safety screen entry point (T2.14): permission and contact picker launchers live here (UI glue only). */
@Composable
fun SafetyRoute(modifier: Modifier = Modifier, onBack: () -> Unit = {}, viewModel: SafetyViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        viewModel.onEvent(SafetyUiEvent.SmsPermissionResult)
    }
    // ACTION_PICK on phone numbers: the system picker returns one row, no READ_CONTACTS (SEC-SMS-05).
    val pickLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.data?.let { viewModel.onEvent(SafetyUiEvent.Picked(it.toString())) }
    }
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            SafetyEffect.RequestSmsPermission -> permissionLauncher.launch(SMS_PERMISSIONS)
        }
    }
    SafetyScreen(
        state = state,
        onEvent = viewModel::onEvent,
        onPickContact = {
            pickLauncher.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI))
        },
        onBack = onBack,
        modifier = modifier,
    )
}

/** Stateless Safety screen (02-DESIGN §3.10, 12-FEATURE-SPECS §5.1, 13-UI-SCREENS #19). */
@Composable
fun SafetyScreen(
    state: SafetyUiState,
    onEvent: (SafetyUiEvent) -> Unit,
    onPickContact: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    ScreenScaffold(
        modifier = modifier,
        title = stringResource(R.string.safety_title),
        onBack = onBack,
        backLabel = stringResource(R.string.onboarding_back_label),
        banner = { state.message?.let { SafetyBanner(it, onEvent) } },
    ) {
        if (!state.isLoaded) return@ScreenScaffold
        Column(
            modifier = Modifier
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = RideCompDimens.screenPaddingHorizontal,
                    end = RideCompDimens.screenPaddingHorizontal,
                    bottom = RideCompDimens.screenPaddingBottom,
                ),
            verticalArrangement = Arrangement.spacedBy(RideCompDimens.blockGap),
        ) {
            ListCard {
                SwitchRow(
                    label = stringResource(R.string.safety_enabled),
                    description = stringResource(R.string.safety_enabled_description),
                    isChecked = state.isEnabled,
                    onCheckedChange = { onEvent(SafetyUiEvent.Enable(it)) },
                )
            }
            Contacts(state, onEvent, onPickContact)
            Message(state.riderName) { onEvent(SafetyUiEvent.RiderName(it)) }
            BigButton(
                text = stringResource(R.string.safety_send_test),
                onClick = { onEvent(SafetyUiEvent.SendTest) },
                style = BigButtonStyle.SECONDARY,
                size = BigButtonSize.TERTIARY,
                isEnabled = state.contacts.isNotEmpty() && !state.isSendingTest,
            )
            Text(
                text = stringResource(R.string.safety_disclaimer),
                style = RideCompTheme.typography.caption,
                color = RideCompTheme.colors.textSecondary,
            )
        }
    }
}

@Composable
private fun Contacts(state: SafetyUiState, onEvent: (SafetyUiEvent) -> Unit, onPickContact: () -> Unit) {
    // Closes by itself once a contact is added.
    var isAdding by rememberSaveable(state.contacts.size) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS)) {
        SectionHeader(
            stringResource(R.string.safety_contacts, state.contacts.size, SafetyConfig.MAX_CONTACTS),
            horizontalPadding = RideCompDimens.none,
        )
        ListCard {
            state.contacts.forEachIndexed { index, contact ->
                ContactRow(contact, hasDivider = state.canAddContact || index < state.contacts.lastIndex) {
                    onEvent(SafetyUiEvent.Remove(contact.id))
                }
            }
            if (state.canAddContact && !isAdding) {
                ListCardRow(
                    title = stringResource(R.string.safety_new_contact),
                    subtitle = stringResource(R.string.safety_new_contact_hint),
                    onClick = { isAdding = true },
                    hasDivider = false,
                    leading = { IconTile(UiR.drawable.ic_plus, tint = RideCompTheme.colors.textSecondary) },
                )
            }
            if (state.canAddContact && isAdding) {
                ListCardRow(
                    title = stringResource(R.string.safety_pick_contact),
                    onClick = onPickContact,
                    leading = { IconTile(UiR.drawable.ic_phone, tint = RideCompTheme.colors.textSecondary) },
                )
                TypedContact(state, onEvent)
            }
        }
    }
}

/** Typing a number is the fallback when the contact is not in the phone book. */
@Composable
private fun TypedContact(state: SafetyUiState, onEvent: (SafetyUiEvent) -> Unit) {
    Column(
        modifier = Modifier.padding(RideCompDimens.spacingM),
        verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingSm),
    ) {
        RideCompTextField(
            label = stringResource(R.string.safety_contact_name),
            value = state.newName,
            onValueChange = { onEvent(SafetyUiEvent.NewName(it)) },
        )
        RideCompTextField(
            label = stringResource(R.string.safety_contact_phone),
            value = state.newPhone,
            onValueChange = { onEvent(SafetyUiEvent.NewPhone(it)) },
            keyboardType = KeyboardType.Phone,
        )
        BigButton(
            text = stringResource(R.string.safety_add_contact),
            onClick = { onEvent(SafetyUiEvent.AddTyped) },
            size = BigButtonSize.TERTIARY,
            isEnabled = state.newPhone.isNotBlank(),
        )
    }
}

/** Initial avatar, name and the masked number (never the full number in the list, 13-UI-SCREENS #19). */
@Composable
private fun ContactRow(contact: EmergencyContact, hasDivider: Boolean, onRemove: () -> Unit) {
    val colors = RideCompTheme.colors
    val masked = PhoneMask.mask(contact.phone)
    // A contact saved without a name carries the number as its name: never show it in full.
    val hasName = contact.displayName.filter(Char::isDigit) != contact.phone.filter(Char::isDigit)
    val name = if (hasName) contact.displayName else masked
    ListCardRow(
        title = name,
        subtitle = if (hasName) masked else null,
        hasDivider = hasDivider,
        leading = {
            Box(
                modifier = Modifier.size(RideCompDimens.avatarSize).background(colors.divider, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (hasName) name.take(1).uppercase() else PHONE_AVATAR,
                    style = RideCompTheme.typography.cardTitle,
                    color = colors.textPrimary,
                )
            }
        },
        trailing = {
            IconSquareButton(
                iconRes = UiR.drawable.ic_close,
                contentDescription = stringResource(R.string.safety_remove_contact, name),
                onClick = onRemove,
            )
        },
    )
}

/** Avatar of a contact without a name. */
private const val PHONE_AVATAR = "#"

/**
 * What the contacts receive, as a chat bubble. The real text is `sms_incident` in :platform (built by the
 * recording service); keep this sample in step with it.
 */
@Composable
private fun Message(riderName: String, onNameChange: (String) -> Unit) {
    val colors = RideCompTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS)) {
        SectionHeader(stringResource(R.string.safety_sms_example_title), horizontalPadding = RideCompDimens.none)
        RideCompCard {
            Column(verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingSm)) {
                RideCompTextField(
                    label = stringResource(R.string.safety_rider_name),
                    value = riderName,
                    onValueChange = onNameChange,
                )
                Text(
                    text = stringResource(
                        R.string.safety_sms_example,
                        riderName.ifBlank { stringResource(R.string.safety_sms_rider_unknown) },
                    ),
                    style = RideCompTheme.typography.body,
                    color = colors.textPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceRaised, BUBBLE)
                        .padding(RideCompDimens.spacingSm),
                )
            }
        }
    }
}

/** The square corner makes it read as a received message. */
private val BUBBLE = RoundedCornerShape(
    topStart = RideCompDimens.cornerRadiusCard,
    topEnd = RideCompDimens.cornerRadiusCard,
    bottomEnd = RideCompDimens.cornerRadiusCard,
)

@Composable
private fun SafetyBanner(message: SafetyMessage, onEvent: (SafetyUiEvent) -> Unit) {
    val text = when (message) {
        is SafetyMessage.TestSent -> pluralStringResource(R.plurals.safety_test_sent, message.count, message.count)
        is SafetyMessage.Error -> stringResource(message.error.messageRes())
    }
    AlertBanner(
        message = text,
        severity = if (message is SafetyMessage.Error) AlertSeverity.WARN else AlertSeverity.INFO,
        actions = listOf(
            BannerAction(stringResource(R.string.safety_ok)) {
                onEvent(SafetyUiEvent.MessageShown)
            },
        ),
    )
}

@StringRes
private fun SafetyError.messageRes(): Int = when (this) {
    SafetyError.NO_CONTACTS -> R.string.safety_error_no_contacts
    SafetyError.NO_SMS_PERMISSION ->
        if (NEEDS_PHONE_PERMISSION) R.string.safety_error_permission_phone else R.string.safety_error_permission
    SafetyError.INVALID_PHONE -> R.string.safety_error_phone
    SafetyError.TOO_MANY_CONTACTS -> R.string.safety_error_too_many
    SafetyError.TOO_SOON -> R.string.safety_error_too_soon
    SafetyError.SEND_FAILED -> R.string.safety_error_send_failed
}

@ThemePreviews
@Composable
private fun SafetyScreenPreview() {
    RideCompPreview {
        SafetyScreen(
            state = SafetyUiState(
                isEnabled = true,
                riderName = "Rama",
                contacts = persistentListOf(EmergencyContact(1, "Ibu", "+6281200000000")),
                isLoaded = true,
            ),
            onEvent = {},
            onPickContact = {},
        )
    }
}
