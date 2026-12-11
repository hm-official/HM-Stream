package io.github.aedev.flow.ui.screens.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aedev.flow.R

/**
 * The top of the You tab, laid out like YouTube's: a large avatar and name, then two pill buttons.
 * Downloads takes the light pill and Settings the dark one, where YouTube has View channel and Get Premium.
 */
@Composable
internal fun LibraryYouHeader(
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ink = MaterialTheme.colorScheme.onBackground
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.AccountCircle,
                contentDescription = null,
                tint = ink.copy(alpha = 0.6f),
                modifier = Modifier.size(80.dp),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, fontSize = 28.sp),
                color = ink,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onOpenDownloads,
                modifier = Modifier.weight(1f).height(44.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = ink,
                        contentColor = MaterialTheme.colorScheme.background,
                    ),
            ) { Text(stringResource(R.string.you_downloads), fontWeight = FontWeight.Medium) }
            Button(
                onClick = onOpenSettings,
                modifier = Modifier.weight(1f).height(44.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = ink.copy(alpha = 0.1f),
                        contentColor = ink,
                    ),
            ) { Text(stringResource(R.string.you_settings), fontWeight = FontWeight.Medium) }
        }
    }
}
