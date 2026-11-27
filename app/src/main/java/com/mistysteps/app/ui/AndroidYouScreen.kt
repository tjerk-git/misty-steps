package com.mistysteps.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.mistysteps.app.BuildConfig
import com.mistysteps.app.data.FogSettings
import com.mistysteps.app.data.FogStore

/** The shared "You" page on Android: your character and the settings, with the cards that need files and downloads. */
@Composable
fun AndroidYouScreen(
    onClose: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenPicker: () -> Unit,
) {
    val context = LocalContext.current
    val catalog by rememberCatalog()
    val packManager = rememberPackManager()
    YouScreen(
        slots = YouSlots(
            mapsCard = { YourMapsCard(catalog?.provinces, packManager, onOpenPicker) },
            backupCard = { onImported -> BackupCard(rememberAndroidBackupHost(), onImported) },
            radiusCard = {
                var radius by remember { mutableStateOf(FogSettings.clearRadiusM) }
                ClearRadiusCard(radius) {
                    radius = it
                    FogStore.setClearRadius(context, it)
                }
            },
            usageCard = { UsageCountsSwitch() },
            onFeedback = { sendFeedback(context) },
        ),
        versionName = BuildConfig.VERSION_NAME,
        onClose = onClose,
        onOpenAbout = onOpenAbout,
    )
}
