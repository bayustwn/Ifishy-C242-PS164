package com.ifishy.ui.activity.scan

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.Surface
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.ifishy.R
import com.ifishy.databinding.ActivityScanGuestBinding
import com.ifishy.ui.activity.result.ResultActivity
import com.ifishy.ui.dialog.ScanResultDialog
import com.ifishy.ui.viewmodel.scan.ScanViewModel
import com.ifishy.utils.Dialog
import com.ifishy.utils.ImageProcessing
import com.ifishy.utils.ResponseState
import com.ifishy.utils.ScanConfidence
import com.yalantis.ucrop.UCrop
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

@AndroidEntryPoint
class ScanGuestActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScanGuestBinding
    private var imageCapture: ImageCapture? = null
    private val scanViewModel: ScanViewModel by viewModels()
    private var resultDialog: ScanResultDialog? = null
    private var isProcessing = false

    private val uCropLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val resultUri = result.data?.let { UCrop.getOutput(it) }
            if (resultUri != null) {
                scanViewModel.imageScan = resultUri
                predict(resultUri)
            } else {
                resetControls()
            }
        } else {
            if (result.resultCode == UCrop.RESULT_ERROR) {
                Toast.makeText(this, R.string.no_image_selected, Toast.LENGTH_SHORT).show()
            }
            resetControls()
        }
    }

    private val cameraPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isAllowed ->
        if (isAllowed) {
            startCamera()
        } else {
            Toast.makeText(this, getString(R.string.camera_must_allowed), Toast.LENGTH_SHORT).show()
        }
    }

    private val lauchPicker = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            cropImage(uri)
        } else {
            Toast.makeText(this, R.string.no_image_selected, Toast.LENGTH_SHORT).show()
            resetControls()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        binding = ActivityScanGuestBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupObservers()
        checkPermission()

        binding.back.setOnClickListener {
            finish()
        }

        binding.take.setOnClickListener {
            if (isProcessing) return@setOnClickListener
            setControlsEnabled(false)
            takePhoto()
        }

        binding.gallery.setOnClickListener {
            if (isProcessing) return@setOnClickListener
            setControlsEnabled(false)
            lauchPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    private fun setupObservers() {
        scanViewModel.predictResult.observe(this) { event ->
            val response = event.getContentIfNotHandled() ?: return@observe
            when (response) {
                is ResponseState.Loading -> {
                    val image = scanViewModel.imageScan
                    if (image != null) {
                        resultDialog = Dialog.resultDialog(supportFragmentManager, image)
                    }
                }
                is ResponseState.Success -> {
                    val image = scanViewModel.imageScan
                    if (!ScanConfidence.isConfident(response.data.confidence) || image == null) {
                        showScanFailure(getString(R.string.ikan_tidak_terdeteksi))
                    } else {
                        resultDialog?.dismiss()
                        val intent = Intent(this@ScanGuestActivity, ResultActivity::class.java)
                            .putExtra(ResultActivity.DISEASE_IMAGE, image.toString())
                            .putExtra(ResultActivity.DISEASE_NAME, response.data.disease)
                            .putExtra(ResultActivity.DISEASE_CAUSE, response.data.details.penyebab)
                            .putExtra(ResultActivity.DISEASE_TREATMENT, response.data.details.rekomendasiPengobatan)
                            .putExtra(ResultActivity.VALIDATION, response.data.details.validasi)
                            .putExtra(ResultActivity.PERCENTAGE, response.data.confidence)
                        resetControls()
                        startActivity(intent)
                    }
                }
                is ResponseState.Error -> showScanFailure(response.message)
            }
        }
    }

    private fun predict(uri: Uri) {
        if (isProcessing) return
        isProcessing = true
        setControlsEnabled(false)

        lifecycleScope.launch {
            val file = withContext(Dispatchers.IO) {
                ImageProcessing.prepareImage(
                    applicationContext,
                    uri,
                    File(cacheDir, "scan_predict.jpg"),
                    targetWidth = 224,
                    targetHeight = 224,
                    quality = 90
                )
            }
            if (file == null) {
                showScanFailure(getString(R.string.ikan_tidak_terdeteksi))
                return@launch
            }
            val image = MultipartBody.Part.createFormData(
                "file",
                file.name,
                file.asRequestBody("image/jpeg".toMediaTypeOrNull())
            )
            scanViewModel.predict(image)
        }
    }

    private fun showScanFailure(message: String) {
        resultDialog?.dismiss()
        resetControls()
        Dialog.messageDialog(
            supportFragmentManager,
            getString(R.string.scanning_error),
            message
        )
    }

    private fun resetControls() {
        isProcessing = false
        setControlsEnabled(true)
    }

    private fun setControlsEnabled(enabled: Boolean) {
        binding.take.isEnabled = enabled
        binding.gallery.isEnabled = enabled
    }

    private fun cropImage(uri: Uri) {
        val destinationUri = Uri.fromFile(File(cacheDir, "classification_crop.jpg"))
        val options = UCrop.Options()
        options.setActiveControlsWidgetColor(ContextCompat.getColor(this, R.color.primary_light))
        val intent = UCrop.of(uri, destinationUri)
            .withOptions(options)
            .getIntent(this)
        uCropLauncher.launch(intent)
    }

    private fun takePhoto() {
        val capture = imageCapture
        if (capture == null) {
            resetControls()
            Toast.makeText(this, getString(R.string.failed_to_start_camera), Toast.LENGTH_SHORT).show()
            return
        }
        val photoFile = File(cacheDir, "classification.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
        capture.targetRotation = Surface.ROTATION_0
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    cropImage(Uri.fromFile(photoFile))
                }

                override fun onError(exception: ImageCaptureException) {
                    resetControls()
                    Toast.makeText(
                        this@ScanGuestActivity,
                        getString(R.string.error_while_take_photo),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder()
                .build()
                .also {
                    it.surfaceProvider = binding.camera.surfaceProvider
                }

            imageCapture = ImageCapture.Builder().build()

            val cameraFace = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    cameraFace,
                    preview,
                    imageCapture
                )
            } catch (e: Exception) {
                Toast.makeText(this, getString(R.string.failed_to_start_camera), Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun checkPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED
        ) {
            getCameraPermission()
        } else {
            startCamera()
        }
    }

    private fun getCameraPermission() {
        cameraPermission.launch(Manifest.permission.CAMERA)
    }
}
