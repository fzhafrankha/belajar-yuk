package app.belajaryuk.android.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.belajaryuk.android.R
import app.belajaryuk.android.data.PendingPhotos
import app.belajaryuk.android.data.downscaleJpeg
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Folder under filesDir holding photos taken but not yet sent. */
internal const val PENDING_PHOTOS_DIR = "pending_photos"

/** Viewfinder and review frame, width to height: a portrait photo of a board. */
private const val PHOTO_FRAME_RATIO = 3f / 4f

private const val TAG = "PhotoCapture"

internal fun pendingPhotos(context: Context) = PendingPhotos(File(context.filesDir, PENDING_PHOTOS_DIR))

/** Photographs a board and keeps the downscaled photo in [PendingPhotos] until it is used. */
@Composable
fun PhotoCaptureScreen(onSaved: () -> Unit, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val activity = LocalActivity.current
    val pending = remember(context) { pendingPhotos(context) }
    fun isGranted() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    var granted by remember { mutableStateOf(isGranted()) }
    var requestedBefore by rememberSaveable { mutableStateOf(false) }
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        requestedBefore = true
        granted = it
    }
    // Back from the app's settings page: the permission may have changed there.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) granted = isGranted() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    val step = captureStep(
        hasCamera = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY),
        granted = granted,
        requestedBefore = requestedBefore,
        shouldShowRationale = activity?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true,
        hasPhoto = photoPath?.let { File(it).exists() } == true,
    )
    val imageCapture = remember {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
    }
    var cameraFailed by remember { mutableStateOf(false) }
    var shooting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    ScreenWithBottomBar(
        bottomBar = {
            when (step) {
                CaptureStep.NoCamera -> TextButton(onBack, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.course_back)) }
                CaptureStep.AskPermission, CaptureStep.Explain -> PrimaryButton(R.string.capture_ask_permission) {
                    launcher.launch(Manifest.permission.CAMERA)
                }
                CaptureStep.OpenSettings -> PrimaryButton(R.string.capture_open_settings) {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                    )
                }
                CaptureStep.Live -> if (cameraFailed) {
                    TextButton(onBack, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.course_back)) }
                } else {
                    PrimaryButton(R.string.capture_shoot, enabled = !shooting) {
                        val temp = try {
                            File.createTempFile("capture", ".jpg", context.cacheDir)
                        } catch (e: IOException) {
                            Log.w(TAG, "No room for a photo", e)
                            return@PrimaryButton
                        }
                        shooting = true
                        imageCapture.takePicture(
                            ImageCapture.OutputFileOptions.Builder(temp).build(),
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                    scope.launch {
                                        val target = pending.newFile(System.currentTimeMillis())
                                        try {
                                            withContext(Dispatchers.IO) { downscaleJpeg(temp, target) }
                                            photoPath = target.path
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            Log.w(TAG, "Downscale failed", e)
                                        } finally {
                                            shooting = false
                                        }
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    Log.w(TAG, "Capture failed", exception)
                                    temp.delete()
                                    shooting = false
                                }
                            },
                        )
                    }
                }
                CaptureStep.Review -> {
                    PrimaryButton(R.string.capture_use, onClick = onSaved)
                    TextButton(
                        onClick = {
                            photoPath?.let { pending.delete(File(it)) }
                            photoPath = null
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.capture_retake)) }
                }
            }
        },
    ) {
        Text(
            stringResource(R.string.capture_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
        )
        when (step) {
            CaptureStep.NoCamera -> BodyText(R.string.capture_no_camera)
            CaptureStep.AskPermission -> Unit
            CaptureStep.Explain, CaptureStep.OpenSettings -> BodyText(R.string.capture_explain_permission)
            CaptureStep.Live -> if (cameraFailed) BodyText(R.string.capture_no_camera) else LiveCamera(imageCapture) { cameraFailed = true }
            CaptureStep.Review -> photoPath?.let { ReviewPhoto(it) }
        }
    }
}

/** Binds the camera while this is shown and releases it when it leaves, even though the activity stays resumed. */
@Composable
private fun LiveCamera(imageCapture: ImageCapture, onFailed: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    LaunchedEffect(owner) {
        val provider: ProcessCameraProvider
        val preview: Preview
        try {
            // CameraX can fail to start even when the device declares a camera.
            provider = ProcessCameraProvider.awaitInstance(context)
            preview = Preview.Builder().build().apply { setSurfaceProvider { surfaceRequest = it } }
            // FEATURE_CAMERA_ANY is also true on a device with only a front camera.
            val selector = if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
            provider.bindToLifecycle(owner, selector, preview, imageCapture)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Camera bind failed", e)
            onFailed()
            return@LaunchedEffect
        }
        try {
            awaitCancellation()
        } finally {
            provider.unbind(preview, imageCapture)
        }
    }
    surfaceRequest?.let {
        CameraXViewfinder(surfaceRequest = it, modifier = Modifier.fillMaxWidth().aspectRatio(PHOTO_FRAME_RATIO))
    }
}

@Composable
private fun ReviewPhoto(path: String) {
    val bitmap by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(path)?.asImageBitmap() }
    }
    bitmap?.let {
        Image(it, contentDescription = null, modifier = Modifier.fillMaxWidth().aspectRatio(PHOTO_FRAME_RATIO), contentScale = ContentScale.Fit)
    }
}

@Composable
private fun PrimaryButton(label: Int, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = enabled) {
        Text(stringResource(label), style = PrimaryLabel)
    }
}

@Composable
private fun BodyText(text: Int) {
    Text(stringResource(text), color = MaterialTheme.colorScheme.onSurfaceVariant)
}
