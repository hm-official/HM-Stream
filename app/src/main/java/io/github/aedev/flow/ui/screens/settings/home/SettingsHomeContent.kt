package io.github.aedev.flow.ui.screens.settings.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import io.github.aedev.flow.BuildConfig
import io.github.aedev.flow.R
import io.github.aedev.flow.data.recommendation.FlowPersona
import io.github.aedev.flow.ui.components.settings.SettingsDestination
import io.github.aedev.flow.ui.components.settings.SettingsGroupScope
import io.github.aedev.flow.ui.components.settings.SettingsListScope
import io.github.aedev.flow.ui.components.settings.SettingsTarget
import io.github.aedev.flow.ui.components.settings.nav
import io.github.aedev.flow.ui.components.settings.switch
import io.github.aedev.flow.ui.components.shared.DeepFlowState
import io.github.aedev.flow.ui.components.shared.FlowNavRow
import io.github.aedev.flow.ui.components.shared.FlowSwitchRow
import io.github.aedev.flow.ui.components.shared.deepFlowStatus
import io.github.aedev.flow.ui.screens.settings.index.DestinationIndex
import io.github.aedev.flow.ui.screens.settings.index.HomeIndex

@Immutable
internal data class SettingsHomeState(
    val selected: SettingsDestination?,
    val persona: FlowPersona?,
    val deepFlow: DeepFlowState,
    /** Shown on the update row while a check the user started is running; null when idle. */
    val updateCheckingLabel: String?,
    /** Attached to the [selected] page's row, so a host can return focus to it. */
    val selectedRowFocus: FocusRequester? = null,
    /** The app-wide vibration switch. */
    val vibration: Boolean = true,
)

internal class SettingsHomeActions(
    val onOpen: (SettingsTarget) -> Unit,
    val onOpenDonations: () -> Unit,
    val onDeepFlowChange: (Boolean) -> Unit,
    val onDurationClick: () -> Unit,
    val onSaveHistoryChange: (Boolean) -> Unit,
    val onScrobbleChange: (Boolean) -> Unit,
    val onShowOnSearchChange: (Boolean) -> Unit,
    val onCheckForUpdates: () -> Unit,
    val onVibrationChange: (Boolean) -> Unit = {},
)

/** The settings list when no search is running. */
internal fun SettingsListScope.homeContent(
    state: SettingsHomeState,
    actions: SettingsHomeActions,
) {
    item(HomeIndex.persona.key) {
        PersonaEntryCard(
            persona = state.persona,
            selected = state.selected == SettingsDestination.TASTE,
            onOpen = { actions.onOpen(SettingsTarget(SettingsDestination.TASTE)) },
            modifier = state.selectedFocusModifier(SettingsDestination.TASTE),
        )
    }

    fun SettingsGroupScope.page(destination: SettingsDestination) =
        nav(
            entry = DestinationIndex.entry(destination),
            onClick = { actions.onOpen(SettingsTarget(destination)) },
            icon = destinationIcon(destination),
            selected = state.selected == destination,
            showChevron = false,
            modifier = state.selectedFocusModifier(destination),
        )

    // One switch for every vibration in the app, kept at the top so it is easy to find.
    group(key = "home.vibration") {
        row("home.vibration.all") { shape ->
            FlowSwitchRow(
                title = stringResource(R.string.settings_vibration_all_title),
                supportingText = stringResource(R.string.settings_vibration_all_summary),
                checked = state.vibration,
                onCheckedChange = actions.onVibrationChange,
                leadingIcon = Icons.Outlined.Vibration,
                shape = shape,
            )
        }
    }

    // YouTube's Settings order: Account, Video and audio preferences, Help and policy.
    group(key = "home.account", header = R.string.settings_group_account) {
        page(SettingsDestination.PROFILES)
        page(SettingsDestination.LANGUAGE_REGION)
        page(SettingsDestination.WELLBEING)
        page(SettingsDestination.NOTIFICATIONS)
        page(SettingsDestination.HISTORY)
        page(SettingsDestination.SECURITY)
        page(SettingsDestination.INTEGRATIONS)
        page(SettingsDestination.SYNC)
        page(SettingsDestination.BACKUP)
    }
    group(key = "home.av", header = R.string.settings_group_av) {
        page(SettingsDestination.QUALITY)
        page(SettingsDestination.PLAYBACK)
        page(SettingsDestination.CONTENT)
        page(SettingsDestination.NETWORK)
        page(SettingsDestination.DOWNLOADS)
        page(SettingsDestination.APPEARANCE)
        page(SettingsDestination.WIDGETS)
    }
    // TV Home has no logo to long-press.
    val deepFlowHint = R.string.deep_flow_long_press_hint.takeUnless { onTv }
    group(key = "home.engine", header = R.string.settings_flow_engine_header, footer = deepFlowHint) {
        row(HomeIndex.deepFlow.key) { shape ->
            FlowSwitchRow(
                title = stringResource(HomeIndex.deepFlow.title),
                supportingText = deepFlowStatus(state.deepFlow) ?: stringResource(R.string.deep_flow_mode_subtitle),
                checked = state.deepFlow.active,
                onCheckedChange = actions.onDeepFlowChange,
                leadingIcon = HomeRowIcons.DeepFlow,
                shape = shape,
            )
        }
        row(HomeIndex.deepFlowDuration.key) { shape ->
            FlowNavRow(
                title = stringResource(HomeIndex.deepFlowDuration.title),
                supportingText = deepFlowDurationLabel(state.deepFlow.expireHours),
                onClick = actions.onDurationClick,
                leadingIcon = HomeRowIcons.DeepFlowDuration,
                shape = shape,
            )
        }
        switch(
            HomeIndex.deepFlowHistory,
            checked = state.deepFlow.saveToHistory,
            onCheckedChange = actions.onSaveHistoryChange,
            icon = HomeRowIcons.DeepFlowHistory,
        )
        switch(
            HomeIndex.deepFlowScrobble,
            checked = state.deepFlow.scrobble,
            onCheckedChange = actions.onScrobbleChange,
            icon = HomeRowIcons.DeepFlowScrobble,
        )
        switch(
            HomeIndex.deepFlowOnSearch,
            checked = state.deepFlow.showOnSearch,
            onCheckedChange = actions.onShowOnSearchChange,
            icon = HomeRowIcons.DeepFlowOnSearch,
        )
        page(SettingsDestination.TOPICS)
    }
    group(key = "home.help", header = R.string.settings_group_help) {
        page(SettingsDestination.ABOUT)
        page(SettingsDestination.DIAGNOSTICS)
        if (BuildConfig.UPDATER_ENABLED) {
            nav(
                HomeIndex.checkForUpdates,
                onClick = actions.onCheckForUpdates,
                value = state.updateCheckingLabel,
                enabled = state.updateCheckingLabel == null,
                showChevron = false,
                icon = HomeRowIcons.Updates,
            )
        }
        nav(HomeIndex.support, onClick = actions.onOpenDonations, icon = HomeRowIcons.Support)
    }
}

private fun SettingsHomeState.selectedFocusModifier(destination: SettingsDestination): Modifier =
    selectedRowFocus?.takeIf { selected == destination }?.let { Modifier.focusRequester(it) } ?: Modifier
