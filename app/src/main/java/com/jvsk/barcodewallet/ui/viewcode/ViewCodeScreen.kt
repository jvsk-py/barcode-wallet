package com.example.barcodewallet.ui.viewcode

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.barcodewallet.data.CodeType
import com.example.barcodewallet.viewmodel.CodeViewModel
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.WriterException
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewCodeScreen(
    codeId: Int?,
    viewModel: CodeViewModel,
    onNavigateBack: () -> Unit
) {
    val allCodes by viewModel.allCodes.collectAsState()
    val code = remember(allCodes, codeId) {
        allCodes.find { it.id == codeId }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(code?.name ?: "View Code") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->

        if (code == null) {
            // Should not normally be visible — safety fallback
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Code not found.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            // Name
            Text(
                text = code.name,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (code.type == CodeType.QR) "QR Code" else "Barcode  •  ${code.format}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Generated code image
            val bitmap = remember(code) {
                generateCodeBitmap(
                    data = code.data,
                    formatName = code.format,
                    isQr = code.type == CodeType.QR
                )
            }

            if (bitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = androidx.compose.ui.graphics.Color.White,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val aspectRatio = if (code.type == CodeType.QR) 1f else 2.5f
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Generated code for ${code.name}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(aspectRatio)
                    )
                }
            } else {
                // Generation failure fallback
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .background(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Could not generate code.\nThe stored data may be invalid.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Raw data (helpful for transparency)
            Text(
                text = code.data,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 3
            )
        }
    }
}

// ---------------------------------------------------------------------------
// ZXing code generation
// ---------------------------------------------------------------------------

/**
 * Generates a [Bitmap] for the given [data] using ZXing.
 *
 * [formatName] is stored at scan time (e.g. "EAN_13", "QR_CODE") so we always
 * regenerate the *exact* same format that was originally scanned.
 *
 * Returns null if encoding fails (e.g. invalid data for the chosen format).
 */
private fun generateCodeBitmap(
    data: String,
    formatName: String,
    isQr: Boolean
): Bitmap? {
    // Choose sensible output dimensions
    val width = if (isQr) 600 else 900
    val height = if (isQr) 600 else 300

    val hints = mapOf<EncodeHintType, Any>(
        EncodeHintType.MARGIN to if (isQr) 1 else 10,
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M
    )

    return try {
        val barcodeFormat = BarcodeFormat.valueOf(formatName)
        val bitMatrix = MultiFormatWriter().encode(data, barcodeFormat, width, height, hints)

        Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565).apply {
            for (x in 0 until width) {
                for (y in 0 until height) {
                    setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
        }
    } catch (e: WriterException) {
        // Invalid data for this format — show the error state
        null
    } catch (e: IllegalArgumentException) {
        // BarcodeFormat.valueOf() failed for an unknown format name
        null
    }
}
