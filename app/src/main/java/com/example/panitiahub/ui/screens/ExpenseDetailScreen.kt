package com.example.panitiahub.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.layout.ContentScale
import com.example.panitiahub.data.featureError
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.panitiahub.data.ExpenseItem
import com.example.panitiahub.data.SampleExpenseData
import com.example.panitiahub.ui.theme.AppBackground
import com.example.panitiahub.ui.theme.BadgeOrangeBg
import com.example.panitiahub.ui.theme.BadgeOrangeText
import com.example.panitiahub.ui.theme.CardBackground
import com.example.panitiahub.ui.theme.PanitiaHubTheme
import com.example.panitiahub.ui.theme.PrimaryBlue
import com.example.panitiahub.ui.theme.TextDestructive
import com.example.panitiahub.ui.theme.TextPrimary
import com.example.panitiahub.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseDetailScreen(
    item: ExpenseItem,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    saving: Boolean = false,
    loadPhoto: suspend (String) -> String = { error("Foto tidak tersedia.") }
) {
    BackHandler(enabled = saving) {}
    var confirmDelete by remember(item.id) { mutableStateOf(false) }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus pengeluaran?") },
            text = { Text("Catatan “${item.title}” dan foto notanya akan dihapus.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDeleteClick()
                }) { Text("Hapus", color = TextDestructive) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } }
        )
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Rincian Pengeluaran",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(enabled = !saving, onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Kembali",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppBackground
                )
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppBackground)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Button(
                    enabled = !saving,
                    onClick = onEditClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Ubah Data",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            errorMessage?.let { Text(it, color = TextDestructive, modifier = Modifier.padding(bottom = 8.dp)) }
            // Main Info Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    // Category Badge Pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(BadgeOrangeBg)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = item.category,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BadgeOrangeText
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Title
                    Text(
                        text = item.title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Amount (-Rp75.000)
                    Text(
                        text = "-${formatRupiah(item.amount)}",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextDestructive
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Date & Time
                    Text(
                        text = item.dateTimeFull,
                        fontSize = 14.sp,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (item.note.isNotBlank()) {
                        Text(item.note, color = TextPrimary)
                        Spacer(Modifier.height(8.dp))
                    }
                    // PIC Name
                    Text(
                        text = "PIC Pembeli: ${item.picName}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section Label
            Text(
                text = "Bukti Struk / Nota",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(12.dp))

            ReceiptPhoto(item.receiptPath, loadPhoto)
            OutlinedButton(onClick = onEditClick, enabled = !saving) { Text("Ganti Foto") }

            // Delete Action
            Text(
                text = "Hapus Pengeluaran",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDestructive,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !saving) { confirmDelete = true }
                    .padding(8.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ReceiptPhoto(path: String?, loadPhoto: suspend (String) -> String) {
    if (path.isNullOrBlank()) {
        Text("Foto nota tidak tersedia.", color = TextSecondary)
        return
    }
    val cache = LocalContext.current.cacheDir
    var attempt by remember(path) { mutableIntStateOf(0) }
    var bitmap by remember(path) { mutableStateOf<Bitmap?>(null) }
    var error by remember(path) { mutableStateOf<String?>(null) }
    var fullScreen by remember(path) { mutableStateOf(false) }
    LaunchedEffect(path, attempt) {
        error = null
        try {
            val url = loadPhoto(path)
            bitmap = withContext(Dispatchers.IO) { downloadReceipt(cache, url) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = featureError(e)
        }
    }
    val photo = bitmap
    if (photo != null) {
        Image(photo.asImageBitmap(), contentDescription = "Foto nota",
            modifier = Modifier.fillMaxWidth().height(260.dp).clickable { fullScreen = true }, contentScale = ContentScale.Fit)
        OutlinedButton(onClick = { fullScreen = true }) { Text("Lihat Gambar Penuh") }
        if (fullScreen) {
            Dialog(onDismissRequest = { fullScreen = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                Column(Modifier.fillMaxSize().background(Color.Black)) {
                    Image(photo.asImageBitmap(), contentDescription = "Foto nota penuh",
                        modifier = Modifier.fillMaxWidth().weight(1f), contentScale = ContentScale.Fit)
                    Button(onClick = { fullScreen = false }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Tutup") }
                }
            }
        }
    } else if (error != null) {
        Text(error.orEmpty(), color = TextDestructive)
        OutlinedButton(onClick = { attempt++ }) { Text("Muat ulang foto") }
    } else {
        Text("Memuat foto nota…", color = TextSecondary)
    }
}

private fun downloadReceipt(cache: File, signedUrl: String): Bitmap {
    val temp = File.createTempFile("nota-detail-", ".image", cache)
    val connection = URL(signedUrl).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 15000
        connection.readTimeout = 30000
        connection.useCaches = false
        check(connection.responseCode in 200..299) {
            "Gagal membuka foto nota (HTTP ${connection.responseCode})."
        }
        connection.inputStream.use { input -> temp.outputStream().use { output -> input.copyTo(output) } }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(temp.path, bounds)
        check(bounds.outWidth > 0 && bounds.outHeight > 0) { "Format foto nota tidak dapat dibuka." }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 3000) sample *= 2
        if (Build.VERSION.SDK_INT >= 28) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(temp)) { decoder, _, _ -> decoder.setTargetSampleSize(sample) }
        }
        return BitmapFactory.decodeFile(temp.path, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: error("Format foto nota tidak dapat dibuka.")
    } finally {
        connection.disconnect()
        temp.delete()
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
fun ExpenseDetailScreenPreview() {
    PanitiaHubTheme {
        ExpenseDetailScreen(
            item = SampleExpenseData.initialExpenses[0],
            onBackClick = {},
            onEditClick = {},
            onDeleteClick = {}
        )
    }
}
