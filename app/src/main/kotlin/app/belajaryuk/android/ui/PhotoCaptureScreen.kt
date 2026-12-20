package app.belajaryuk.android.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.util.Log
import android.view.OrientationEventListener
import android.view.Surface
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
import app.belajaryuk.android.data.AuthStore
import app.belajaryuk.android.data.PendingPhotos
import app.belajaryuk.android.data.Sync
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

/** Prefix of the camera's full-size temp file in cacheDir; leftovers are removed when the screen opens. */
private const val TEMP_PREFIX = "capture"
private const val TEMP_SUFFIX = ".jpg"

internal fun pendingPhotos(context: Context) = PendingPhotos(File(context.filesDir, PENDING_PHOTOS_DIR))

/**
 * Photographs a board and keeps the downscaled photo in [PendingPhotos] until it is used. Inside the lock ([inLock]) it
 * never asks for the camera or opens settings: both would leave the lock.
 */
@Composable
fun PhotoCaptureScreen(onSaved: () -> Unit, onBack: () -> Unit, inLock: Boolean = false) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val pending = remember(context) { pendingPhotos(context) }
    fun isGranted() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    fun readRationale() = activity?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true

    var granted by remember { mutableStateOf(isGranted()) }
    // Held as state: a second denial changes only this, and it must still move the screen on to OpenSettings.
    var rationale by remember { mutableStateOf(readRationale()) }
    var requestedBefore by rememberSaveable { mutableStateOf(false) }
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var cleaned by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        requestedBefore = true
        granted = it
        rationale = readRationale()
    }
    fun discardPhoto() {
        photoPath?.let { Sync.forgetPhoto(File(it)) }
        photoPath = null
    }
    // Leaving without "Use photo" drops the unconfirmed photo, as Retake does.
    BackHandler {
        discardPhoto()
        onBack()
    }
    // Once per visit (not per rotation): leftovers from a capture that was cut off.
    LaunchedEffect(Unit) {
        if (cleaned) return@LaunchedEffect
        cleaned = true
        withContext(Dispatchers.IO) {
            context.cacheDir.listFiles { f -> f.name.startsWith(TEMP_PREFIX) && f.name.endsWith(TEMP_SUFFIX) }?.forEach { it.delete() }
            pending.clearUnfinished()
        }
    }
    // Back from the app's settings page: the permission may have changed there.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = isGranted()
                rationale = readRationale()
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    val step = captureStep(
        hasCamera = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY),
        granted = granted,
        requestedBefore = requestedBefore,
        shouldShowRationale = rationale,
        hasPhoto = photoPath?.let { File(it).exists() } == true,
        inLock = inLock,
    )
    val imageCapture = remember {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
    }
    var cameraFailed by remember { mutableStateOf(false) }
    var shooting by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    ScreenWithBottomBar(
        bottomBar = {
            when (step) {
                CaptureStep.NoCamera, CaptureStep.NotAllowedInLock ->
                    TextButton(onBack, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.course_back)) }
                CaptureStep.AskPermission, CaptureStep.Explain -> PrimaryButton(R.string.capture_ask_permission) {
                    launcher.launch(Manifest.permission.CAMERA)
                }
                CaptureStep.OpenSettings -> PrimaryButton(R.string.capture_open_settings) {
                    context.openAppInfo()
                }
                CaptureStep.Live -> if (cameraFailed) {
                    TextButton(onBack, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.course_back)) }
                } else {
                    PrimaryButton(R.string.capture_shoot, enabled = !shooting) {
                        failed = false
                        val temp = try {
                            File.createTempFile(TEMP_PREFIX, TEMP_SUFFIX, context.cacheDir)
                        } catch (e: IOException) {
                            Log.w(TAG, "No room for a photo", e)
                            failed = true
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
                                            withContext(Dispatchers.IO) {
                                                downscaleJpeg(temp, target)
                                                // Who took it decides which account may ever send it; without a record it waits as unowned.
                                                try {
                                                    Sync.recordOwner(target, AuthStore(context).captureOwner)
                                                } catch (e: IOException) {
                                                    target.delete()
                                                    throw e
                                                }
                                            }
                                            photoPath = target.path
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            Log.w(TAG, "Downscale failed", e)
                                            failed = true
                                        } catch (e: OutOfMemoryError) {
                                            Log.w(TAG, "Downscale ran out of memory", e)
                                            failed = true
                                        } finally {
                                            shooting = false
                                        }
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    Log.w(TAG, "Capture failed", exception)
                                    temp.delete()
                                    failed = true
                                    shooting = false
                                }
                            },
                        )
                    }
                }
                CaptureStep.Review -> {
                    PrimaryButton(R.string.capture_use, onClick = onSaved)
                    TextButton(
                        onClick = ::discardPhoto,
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
            CaptureStep.NotAllowedInLock -> BodyText(R.string.capture_no_permission_in_lock)
            CaptureStep.AskPermission, CaptureStep.Explain, CaptureStep.OpenSettings -> BodyText(R.string.capture_explain_permission)
            CaptureStep.Live -> if (cameraFailed) {
                BodyText(R.string.capture_no_camera)
            } else {
                LiveCamera(imageCapture) { cameraFailed = true }
                if (failed) Text(stringResource(R.string.capture_failed), color = MaterialTheme.colorScheme.error)
            }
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
    // With rotation lock on, the activity never turns; the photo follows how the phone is held.
    DisposableEffect(imageCapture) {
        val listener = object : OrientationEventListener(context) {
            override fun onOrientationChanged(orientation: Int) {
                if (orientation == ORIENTATION_UNKNOWN) return
                imageCapture.targetRotation = when (orientation) {
                    in 45 until 135 -> Surface.ROTATION_270
                    in 135 until 225 -> Surface.ROTATION_180
                    in 225 until 315 -> Surface.ROTATION_90
                    else -> Surface.ROTATION_0
                }
            }
        }
        listener.enable()
        onDispose { listener.disable() }
    }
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
        Image(it, contentDescription = stringResource(R.string.capture_photo_description), modifier = Modifier.fillMaxWidth().aspectRatio(PHOTO_FRAME_RATIO), contentScale = ContentScale.Fit)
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
