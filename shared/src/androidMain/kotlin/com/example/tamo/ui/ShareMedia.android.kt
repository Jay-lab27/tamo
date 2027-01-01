package com.example.tamo.ui

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.*

@Composable internal actual fun rememberShareMedia(onPhoto:(ImageBitmap)->Unit,onRoute:(ShareRoute)->Unit,onResult:(String)->Unit):ShareMedia {
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    val photoCallback by rememberUpdatedState(onPhoto);val routeCallback by rememberUpdatedState(onRoute);val result by rememberUpdatedState(onResult)
    fun decodeOrientedBitmap(uri: Uri): ImageBitmap {
        fun input() = requireNotNull(context.contentResolver.openInputStream(uri))
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        input().use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Choose a supported photograph." }
        val options = BitmapFactory.Options().apply { inSampleSize = 1 }
        while (maxOf(bounds.outWidth, bounds.outHeight) / options.inSampleSize > 2048) options.inSampleSize *= 2
        val bitmap = try {
            input().use { BitmapFactory.decodeStream(it, null, options) }
        } catch (_: OutOfMemoryError) {
            options.inSampleSize *= 2
            input().use { BitmapFactory.decodeStream(it, null, options) }
        } ?: error("Could not read the photograph.")
        val orientation = runCatching { input().use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) } }.getOrDefault(1)
        val matrix = Matrix().apply {
            when (orientation) {
                2 -> setScale(-1f, 1f); 3 -> setRotate(180f); 4 -> setScale(1f, -1f)
                5 -> { setRotate(90f); postScale(-1f, 1f) }; 6 -> setRotate(90f)
                7 -> { setRotate(270f); postScale(-1f, 1f) }; 8 -> setRotate(270f)
            }
        }
        if (matrix.isIdentity) return bitmap.asImageBitmap()
        val oriented = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (oriented !== bitmap) bitmap.recycle()
        return oriented.asImageBitmap()
    }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    val photo=rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()){uri->
        if(uri!=null)scope.launch {
            runCatching{withContext(Dispatchers.IO){ decodeOrientedBitmap(uri) }}.onSuccess{photoCallback(it);result("Photo added. Drag or pinch to crop.")}.onFailure{result(it.message?:"Could not open the photograph.")}
        }
    }
    val camera=rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()){ok->
        val uri = pendingCaptureUri
        if(ok && uri != null)scope.launch {
            runCatching{withContext(Dispatchers.IO){ decodeOrientedBitmap(uri) }}.onSuccess{photoCallback(it);result("Photo captured. Drag or pinch to crop.")}.onFailure{result(it.message?:"Could not read the captured photo.")}
        }
    }
    val route=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)scope.launch {
            runCatching{withContext(Dispatchers.IO){
                val data=context.contentResolver.openInputStream(uri)?.use{input->
                    val output=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
                    while(true){val count=input.read(buffer);if(count<0)break;require(output.size()+count<=5_000_000){"Choose a GPX file under 5 MB."};output.write(buffer,0,count)}
                    output.toByteArray()
                }?:error("Could not open the route.")
                parseShareGpx(data.toString(Charsets.UTF_8))
            }}.onSuccess{routeCallback(it);result("GPX route added. Your saved measurements are unchanged.")}.onFailure{result(it.message?:"Could not open the route.")}
        }
    }
    fun launchCameraCapture() {
        runCatching {
            val dir = File(context.cacheDir, "share-cards").apply { mkdirs() }
            val file = File(dir, "capture-${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, context.packageName + ".sharefiles", file)
            pendingCaptureUri = uri
            camera.launch(uri)
        }.onFailure { result("Camera is unavailable on this device.") }
    }
    fun launchGalleryPicker() {
        runCatching { photo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            .onFailure { result("Gallery picker is unavailable on this device.") }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCameraCapture()
        else result("Camera permission denied. Allow Camera in Settings → App permissions.")
    }
    val galleryPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        val allowed = grants.values.any { it } || hasAndroidGalleryPermission(context)
        if (allowed || Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            launchGalleryPicker()
        } else {
            result("Photos permission denied. Allow Photos & gallery in Settings → App permissions.")
        }
    }
    return remember(context, photo, camera, route, cameraPermissionLauncher, galleryPermissionLauncher) { object : ShareMedia {
        override val supported = true
        override fun choosePhoto() {
            if (hasAndroidGalleryPermission(context)) {
                launchGalleryPicker()
            } else {
                runCatching { galleryPermissionLauncher.launch(androidGalleryRequestPermissions()) }
                    .onFailure { launchGalleryPicker() }
            }
        }
        override fun takePhoto() {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchCameraCapture()
            } else {
                runCatching { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) }
                    .onFailure { result("Could not request camera permission.") }
            }
        }
        override fun chooseRoute(){
            runCatching { route.launch(arrayOf("*/*")) }
                .onFailure { result("File picker is unavailable on this device.") }
        }
        override suspend fun export(image:ImageBitmap,width:Int,height:Int,share:Boolean):String {
            val name="TAMO-${System.currentTimeMillis()}.png"
            val src = image.asAndroidBitmap()
            require(src.width > 0 && src.height > 0) { "Preview is not ready yet." }
            val bitmap=withContext(Dispatchers.Default){Bitmap.createScaledBitmap(src,width,height,true)}
            if(share){
                val file=withContext(Dispatchers.IO){
                    val dir=File(context.cacheDir,"share-cards").apply{mkdirs()}
                    dir.listFiles()?.filter{it.lastModified()<System.currentTimeMillis()-86400000}?.forEach{it.delete()}
                    File(dir,name).also{file->file.outputStream().use{check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it))}}
                }
                val uri=FileProvider.getUriForFile(context,context.packageName+".sharefiles",file)
                withContext(Dispatchers.Main){context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{
                    type="image/png";putExtra(Intent.EXTRA_STREAM,uri);clipData=ClipData.newRawUri("TAMO share card",uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                },"Share your TAMO story"))}
                return "Share sheet opened."
            }
            withContext(Dispatchers.IO){
                val resolver=context.contentResolver
                val values=ContentValues().apply{put(MediaStore.Images.Media.DISPLAY_NAME,name);put(MediaStore.Images.Media.MIME_TYPE,"image/png");put(MediaStore.Images.Media.RELATIVE_PATH,Environment.DIRECTORY_PICTURES+"/TAMO");put(MediaStore.Images.Media.IS_PENDING,1)}
                val uri=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values)?:error("Could not create the image.")
                try{
                    resolver.openOutputStream(uri)?.use{check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it))}?:error("Could not save the image.")
                    resolver.update(uri,ContentValues().apply{put(MediaStore.Images.Media.IS_PENDING,0)},null,null)
                }catch(t:Throwable){runCatching{resolver.delete(uri,null,null)};throw t}
            }
            return "Saved to Pictures / TAMO · $width × $height"
        }
    }}
}
