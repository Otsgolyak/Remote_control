package com.remote.control.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.remote.control.BuildConfig
import com.remote.control.data.update.DownloadProgress
import com.remote.control.data.update.UpdateRepository
import com.remote.control.ui.theme.AppTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun AppUpdateDialog(
    showDialog: Boolean,
    availableVersion: String?,
    downloadProgress: DownloadProgress,
    updateRepository: UpdateRepository,
    coroutineScope: CoroutineScope,
    context: Context,
    onDismiss: () -> Unit
) {
    if (!showDialog || availableVersion == null) return

    val colors = AppTheme.colors
    val strings = AppTheme.strings

    AlertDialog(
        onDismissRequest = {
            if (!downloadProgress.isDownloading) {
                onDismiss()
            }
        },
        containerColor = colors.cardBackground,
        shape = RoundedCornerShape(16.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Default.CloudDownload,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    strings.updateAvailableTitle,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.updateAvailableDesc.format(availableVersion, BuildConfig.VERSION_NAME),
                    color = colors.textSecondary,
                    fontSize = 14.sp
                )
                if (downloadProgress.isDownloading) {
                    LinearProgressIndicator(
                        progress = { downloadProgress.percent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = colors.primary,
                        trackColor = colors.divider
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${downloadProgress.percent}%",
                            color = colors.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${downloadProgress.downloadedMb} / ${downloadProgress.totalMb} ${strings.mbUnit}",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (downloadProgress.isDownloading) return@Button
                    if (updateRepository.canInstall()) {
                        coroutineScope.launch {
                            val ok = updateRepository.checkForUpdates()
                            if (!ok) {
                                Toast.makeText(context, strings.updateDownloadError, Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        Toast.makeText(context, strings.allowUnknownSources, Toast.LENGTH_LONG).show()
                        updateRepository.requestInstallPermission(context)
                    }
                },
                enabled = !downloadProgress.isDownloading,
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    if (downloadProgress.isDownloading) strings.updatingBtn else strings.updateNowBtn,
                    color = if (colors.isDark) Color.Black else Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            if (!downloadProgress.isDownloading) {
                TextButton(onClick = onDismiss) {
                    Text(strings.updateLaterBtn, color = colors.textSecondary)
                }
            }
        }
    )
}
