package com.example.barcodewallet.ui.addcode

import android.Manifest
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.barcodewallet.data.CodeItem
import com.example.barcodewallet.data.CodeType
import com.example.barcodewallet.viewmodel.CodeViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

// ---------------------------------------------------------------------------
// Internal screen state machine
// ---------------------------------------------------------------------------

private enum class AddScreenState { INITIAL, CAMERA, REVIEW }

// ---------------------------------------------------------------------------
// Root composable
// ---------------------------------------------------------------------------

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun AddCodeScreen(
    viewModel: CodeViewModel,
    onNavigateBack: () -> Unit
) {
    var screenState by remember { mutableStateOf(AddScreenState.INITIAL) }
    var selectedType by remember { mutableStateOf(CodeType.QR) }
    var scannedData by remember { mutableStateOf("") }
    var scannedFormat by remember { mutableStateOf("QR_CODE") }
    var codeName by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    // Set to true when the user tapped Camera before permission was granted,
    // so we auto-navigate once the OS grants it.
    var pendingCameraOpen by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)

    // Navigate to camera automatically once permission arrives
    LaunchedEffect(cameraPermission.status.isGranted) {
        if (cameraPermission.status.isGranted && pendingCameraOpen) {
            pendingCameraOpen = false
            screenState = AddScreenState.CAMERA
        }
    }

    // Gallery image picker
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            processGalleryImage(
                uri = it,
                context = context,
                onSuccess = { data, format ->
                    scannedData = data
                    scannedFormat = format
                    selectedType = if (format == "QR_CODE") CodeType.QR else CodeType.BARCODE
                    errorMessage = null
                    screenState = AddScreenState.REVIEW
                },
                onError = {
                    errorMessage = "No barcode or QR code found in that image. Try another."
                }
            )
        }
    }

    when (screenState) {

        AddScreenState.INITIAL -> InitialScreen(
            selectedType = selectedType,
            onTypeChange = { selectedType = it },
            errorMessage = errorMessage,
            onCameraClick = {
                errorMessage = null
                if (cameraPermission.status.isGranted) {
                    screenState = AddScreenState.CAMERA
                } else {
                    pendingCameraOpen = true
                    cameraPermission.launchPermissionRequest()
                }
            },
            onGalleryClick = {
                errorMessage = null
                galleryLauncher.launch("image/*")
            },
            onNavigateBack = onNavigateBack
        )

        AddScreenState.CAMERA -> CameraScreen(
            onBarcodeDetected = { data, format ->
                scannedData = data
                scannedFormat = format
                selectedType = if (format == "QR_CODE") CodeType.QR else CodeType.BARCODE
                screenState = AddScreenState.REVIEW
            },
            onDismiss = { screenState = AddScreenState.INITIAL }
        )

        AddScreenState.REVIEW -> ReviewScreen(
            scannedData = scannedData,
            codeType = selectedType,
            codeName = codeName,
            onNameChange = { codeName = it },
            onSave = {
                if (codeName.isNotBlank()) {
                    viewModel.insertCode(
                        CodeItem(
                            name = codeName.trim(),
                            data = scannedData,
                            type = selectedType,
                            format = scannedFormat
                        )
                    )
                    onNavigateBack()
                }
            },
            onRescan = {
                codeName = ""
                screenState = AddScreenState.INITIAL
            },
            onNavigateBack = onNavigateBack
        )
    }
}

// ---------------------------------------------------------------------------
// Initial screen — toggle + scan/gallery buttons
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InitialScreen(
    selectedType: CodeType,
    onTypeChange: (CodeType) -> Unit,
    errorMessage: String?,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Code") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("What type of code?", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(24.dp))

            // QR / Barcode toggle
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedType == CodeType.QR,
                    onClick = { onTypeChange(CodeType.QR) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) { Text("QR Code") }

                SegmentedButton(
                    selected = selectedType == CodeType.BARCODE,
                    onClick = { onTypeChange(CodeType.BARCODE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) { Text("Barcode") }
            }

            Spacer(modifier = Modifier.height(48.dp))
            Text("Scan using:", style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(20.dp))

            Button(onClick = onCameraClick, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Camera")
            }
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(onClick = onGalleryClick, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Image, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Upload from Gallery")
            }

            errorMessage?.let { msg ->
                Spacer(modifier = Modifier.height(16.dp))
                Text(msg, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Camera screen — live CameraX preview with ML Kit analysis
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CameraScreen(
    onBarcodeDetected: (data: String, format: String) -> Unit,
    onDismiss: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Scan Code") },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Live camera preview
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val mainExecutor = ContextCompat.getMainExecutor(ctx)
                    val analysisExecutor = Executors.newSingleThreadExecutor()
                    val hasDetected = AtomicBoolean(false)

                    ProcessCameraProvider.getInstance(ctx).also { future ->
                        future.addListener({
                            val provider = future.get()

                            val preview = Preview.Builder().build().apply {
                                setSurfaceProvider(previewView.surfaceProvider)
                            }

                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()

                            analysis.setAnalyzer(analysisExecutor,
                                BarcodeAnalyzer { data, format ->
                                    // compareAndSet ensures we call back exactly once
                                    if (hasDetected.compareAndSet(false, true)) {
                                        mainExecutor.execute {
                                            onBarcodeDetected(data, format)
                                        }
                                    }
                                }
                            )

                            try {
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    analysis
                                )
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }, mainExecutor)
                    }
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )

            // Viewfinder overlay
            Box(
                modifier = Modifier
                    .size(260.dp)
                    .align(Alignment.Center)
                    .border(2.dp, Color.White, RoundedCornerShape(16.dp))
            )

            // Hint label
            Text(
                text = "Point at a barcode or QR code",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 52.dp)
                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Review screen — confirm detected data and enter a name
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewScreen(
    scannedData: String,
    codeType: CodeType,
    codeName: String,
    onNameChange: (String) -> Unit,
    onSave: () -> Unit,
    onRescan: () -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Name Your Code") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            // Detection summary card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("✅  Code detected", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Type: ${if (codeType == CodeType.QR) "QR Code" else "Barcode"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    // Show a truncated preview of the data
                    val preview = if (scannedData.length > 60)
                        scannedData.take(60) + "…" else scannedData
                    Text(
                        text = "Data: $preview",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            OutlinedTextField(
                value = codeName,
                onValueChange = onNameChange,
                label = { Text("Name (e.g. Gym Pass, Tesco Clubcard)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSave() })
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onSave,
                enabled = codeName.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Code")
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(onClick = onRescan, modifier = Modifier.fillMaxWidth()) {
                Text("Scan Again")
            }
        }
    }
}

// ---------------------------------------------------------------------------
// ML Kit barcode analyser (runs on a background executor thread)
// ---------------------------------------------------------------------------

@ExperimentalGetImage
private class BarcodeAnalyzer(
    private val onBarcodeDetected: (data: String, format: String) -> Unit
) : ImageAnalysis.Analyzer {

    private val scanner = BarcodeScanning.getClient()
    // Simple boolean flag: the AtomicBoolean in the calling code prevents double-delivery;
    // this prevents us from queuing multiple simultaneous ML Kit tasks.
    private var isProcessing = false

    override fun analyze(imageProxy: ImageProxy) {
        if (isProcessing) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image ?: run {
            imageProxy.close()
            return
        }

        isProcessing = true
        val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

        scanner.process(inputImage)
            .addOnSuccessListener { barcodes ->
                barcodes.firstOrNull()?.let { barcode ->
                    barcode.rawValue?.let { value ->
                        onBarcodeDetected(value, barcode.format.toFormatName())
                    }
                }
            }
            .addOnCompleteListener {
                isProcessing = false
                imageProxy.close()
            }
    }
}

// ---------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------

/** Process a gallery URI with ML Kit's static-image API. */
private fun processGalleryImage(
    uri: Uri,
    context: Context,
    onSuccess: (data: String, format: String) -> Unit,
    onError: () -> Unit
) {
    try {
        val image = InputImage.fromFilePath(context, uri)
        BarcodeScanning.getClient().process(image)
            .addOnSuccessListener { barcodes ->
                val barcode = barcodes.firstOrNull()
                val value = barcode?.rawValue
                if (value != null && barcode != null) {
                    onSuccess(value, barcode.format.toFormatName())
                } else {
                    onError()
                }
            }
            .addOnFailureListener { onError() }
    } catch (e: Exception) {
        onError()
    }
}

/**
 * Maps an ML Kit Barcode.FORMAT_* Int to the matching ZXing BarcodeFormat name.
 * The names must match exactly so ZXing can regenerate the code.
 */
private fun Int.toFormatName(): String = when (this) {
    Barcode.FORMAT_QR_CODE     -> "QR_CODE"
    Barcode.FORMAT_EAN_13      -> "EAN_13"
    Barcode.FORMAT_EAN_8       -> "EAN_8"
    Barcode.FORMAT_CODE_128    -> "CODE_128"
    Barcode.FORMAT_CODE_39     -> "CODE_39"
    Barcode.FORMAT_CODE_93     -> "CODE_93"
    Barcode.FORMAT_UPC_A       -> "UPC_A"
    Barcode.FORMAT_UPC_E       -> "UPC_E"
    Barcode.FORMAT_PDF417      -> "PDF_417"
    Barcode.FORMAT_AZTEC       -> "AZTEC"
    Barcode.FORMAT_DATA_MATRIX -> "DATA_MATRIX"
    Barcode.FORMAT_ITF         -> "ITF"
    Barcode.FORMAT_CODABAR     -> "CODABAR"
    else                       -> "QR_CODE"   // safe fallback
}
