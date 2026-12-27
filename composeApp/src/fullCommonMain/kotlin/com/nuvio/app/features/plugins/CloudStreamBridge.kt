package com.nuvio.app.features.plugins

internal sealed interface CloudStreamSettingsOutcome {
    data object OpenedNative : CloudStreamSettingsOutcome
    data class OpenFallbackDialog(val layoutJson: String) : CloudStreamSettingsOutcome
    data class Error(val message: String) : CloudStreamSettingsOutcome
}
