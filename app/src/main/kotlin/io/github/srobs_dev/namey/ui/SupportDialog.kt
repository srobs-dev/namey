package io.github.srobs_dev.namey.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import io.github.srobs_dev.namey.Donation
import io.github.srobs_dev.namey.R

@Composable
fun SupportDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var donation by rememberSaveable { mutableStateOf(Donation.LIGHTNING) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.support_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.support_text))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Donation.entries.forEachIndexed { index, it ->
                        SegmentedButton(
                            selected = it == donation,
                            onClick = { donation = it },
                            shape = SegmentedButtonDefaults.itemShape(index, Donation.entries.size),
                        ) {
                            Text(stringResource(it.label), maxLines = 1)
                        }
                    }
                }
                QrCode(donation.uri, Modifier.align(Alignment.CenterHorizontally))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(donation.addressLabel),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = donation.address,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = { context.copy(donation.address) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_copy),
                            contentDescription = stringResource(R.string.support_copy),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Button(
                    onClick = { context.openWallet(donation.uri) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_wallet), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.support_open))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        },
    )
}

private val Donation.label: Int
    get() = when (this) {
        Donation.LIGHTNING -> R.string.support_lightning
        Donation.BITCOIN -> R.string.support_bitcoin
    }

private val Donation.addressLabel: Int
    get() = when (this) {
        Donation.LIGHTNING -> R.string.support_lightning_address
        Donation.BITCOIN -> R.string.support_bitcoin_address
    }

/** Black on white in both looks, so that every camera can read it. */
@Composable
private fun QrCode(content: String, modifier: Modifier = Modifier) {
    val matrix = remember(content) {
        QRCodeWriter().encode(
            content,
            BarcodeFormat.QR_CODE,
            0,
            0,
            mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M),
        )
    }
    val description = stringResource(R.string.support_qr)
    // On short screens the button below it has to stay in sight.
    val big = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } >= 800.dp
    Box(
        modifier = modifier
            .size(if (big) 216.dp else 176.dp)
            .background(Color.White, RoundedCornerShape(16.dp))
            .padding(if (big) 18.dp else 14.dp)
            .semantics {
                contentDescription = description
                role = Role.Image
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cell = size.width / matrix.width
            // A little overlap, so that no thin lines show between the squares.
            val square = Size(cell + 0.5f, cell + 0.5f)
            for (y in 0 until matrix.height) {
                for (x in 0 until matrix.width) {
                    if (matrix[x, y]) drawRect(Color.Black, Offset(x * cell, y * cell), square)
                }
            }
        }
    }
}

private fun Context.copy(address: String) {
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(address, address))
    // Android 13 and newer show their own message.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(this, R.string.support_copied, Toast.LENGTH_SHORT).show()
    }
}

private fun Context.openWallet(uri: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, uri.toUri()))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.support_no_wallet, Toast.LENGTH_LONG).show()
    }
}
