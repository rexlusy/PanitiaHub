package com.example.panitiahub.ui.screens

import android.app.DatePickerDialog
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.panitiahub.data.ExpenseItem
import com.example.panitiahub.data.repository.ExpenseDraft
import com.example.panitiahub.data.repository.ReceiptSelection
import com.example.panitiahub.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseFormScreen(
    formId: String,
    initialItem: ExpenseItem? = null,
    onBackClick: () -> Unit,
    onSubmit: (ExpenseDraft) -> Unit,
    modifier: Modifier = Modifier,
    saving: Boolean = false,
    errorMessage: String? = null
) {
    val context = LocalContext.current
    var title by rememberSaveable(formId) { mutableStateOf(initialItem?.title.orEmpty()) }
    var picName by rememberSaveable(formId) { mutableStateOf(initialItem?.picName.orEmpty()) }
    var category by rememberSaveable(formId) { mutableStateOf(initialItem?.category ?: "Perlengkapan") }
    var amount by rememberSaveable(formId) { mutableStateOf(initialItem?.amount?.toString().orEmpty()) }
    var description by rememberSaveable(formId) { mutableStateOf(initialItem?.note.orEmpty()) }
    var date by rememberSaveable(formId) { mutableStateOf(initialItem?.date.orEmpty()) }
    var photoUri by rememberSaveable(formId) { mutableStateOf<Uri?>(null) }
    var cameraUri by rememberSaveable(formId) { mutableStateOf<Uri?>(null) }
    var validationError by rememberSaveable(formId) { mutableStateOf<String?>(null) }
    var selectedName by remember(photoUri) { mutableStateOf<String?>(null) }
    var selectedMime by remember(photoUri) { mutableStateOf<String?>(null) }
    var categoryMenu by remember { mutableStateOf(false) }

    LaunchedEffect(photoUri) {
        val uri = photoUri ?: return@LaunchedEffect
        try {
            val (name, mime) = withContext(Dispatchers.IO) {
                val resolver = context.contentResolver
                val displayName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                    if (it.moveToFirst()) it.getString(0) else null
                }
                (displayName ?: "Foto nota") to resolver.getType(uri)
            }
            selectedName = name
            selectedMime = mime
            if (mime?.startsWith("image/") != true) validationError = "Pilih file yang berisi foto."
        } catch (e: SecurityException) {
            validationError = "Foto tidak dapat dibaca. Pilih kembali foto nota."
        } catch (e: java.io.IOException) {
            validationError = "Foto tidak dapat dibaca. Pilih kembali foto nota."
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            photoUri = uri
            validationError = null
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            photoUri = cameraUri
            validationError = null
        }
        cameraUri = null
    }
    val submit: () -> Unit = {
        try {
            require(title.isNotBlank()) { "Isi judul pengeluaran." }
            require(picName.isNotBlank()) { "Isi nama PIC pengeluaran." }
            val rupiah = amount.toLongOrNull()
            require(rupiah != null && rupiah > 0L) { "Nominal harus berupa jumlah rupiah bulat dan lebih dari nol." }
            val spentAt = if (date.isBlank() || date == initialItem?.date) null else {
                LocalDate.parse(date.trim()).atStartOfDay(ZoneId.systemDefault()).toInstant().toString()
            }
            val photo = photoUri?.let {
                val mime = selectedMime
                require(mime != null && mime.startsWith("image/")) { "Foto belum terbaca. Pilih kembali foto nota." }
                ReceiptSelection(it, selectedName ?: "Foto nota", mime)
            }
            require(photo != null || initialItem?.receiptPath != null) { "Pilih atau ambil foto nota terlebih dahulu." }
            validationError = null
            onSubmit(ExpenseDraft(formId, initialItem, title, category, picName, rupiah, description, spentAt, photo))
        } catch (_: java.time.format.DateTimeParseException) {
            validationError = "Gunakan tanggal yang valid dengan format YYYY-MM-DD."
        } catch (e: IllegalArgumentException) {
            validationError = e.message
        }
    }

    BackHandler(enabled = saving) {}
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            TopAppBar(
                title = { Text(if (initialItem == null) "Catat Pengeluaran" else "Ubah Pengeluaran", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(enabled = !saving, onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        },
        bottomBar = {
            Column(Modifier.fillMaxWidth().background(AppBackground).padding(horizontal = 20.dp, vertical = 12.dp)) {
                (validationError ?: errorMessage)?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp))
                }
                Button(
                    enabled = !saving,
                    onClick = submit,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                ) { Text(if (saving) "Menyimpan…" else "Simpan Pengeluaran & Upload Struk", color = Color.White) }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Belanja apa hari ini?", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), enabled = !saving, singleLine = true,
                label = { Text("Judul Pengeluaran") })
            OutlinedTextField(picName, { picName = it }, Modifier.fillMaxWidth(), enabled = !saving, singleLine = true,
                label = { Text("Nama PIC / Penanggung Jawab") })
            Box {
                OutlinedButton(onClick = { categoryMenu = true }, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
                    Text("Kategori · $category", Modifier.weight(1f))
                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null)
                }
                DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                    listOf("Perlengkapan", "Konsumsi", "PDD", "Transportasi", "Lain-lain").forEach {
                        DropdownMenuItem(text = { Text(it) }, onClick = { category = it; categoryMenu = false })
                    }
                }
            }
            OutlinedTextField(amount, { amount = it }, Modifier.fillMaxWidth(), enabled = !saving,
                label = { Text("Nominal Rupiah") }, prefix = { Text("Rp ") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), enabled = !saving, singleLine = true,
                label = { Text("Tanggal (opsional)") }, placeholder = { Text("YYYY-MM-DD") },
                trailingIcon = {
                    IconButton(enabled = !saving, onClick = {
                        val start = runCatching { LocalDate.parse(date) }.getOrDefault(LocalDate.now())
                        DatePickerDialog(context, { _, y, m, d -> date = LocalDate.of(y, m + 1, d).toString() },
                            start.year, start.monthValue - 1, start.dayOfMonth).show()
                    }) { Icon(Icons.Outlined.CalendarMonth, contentDescription = "Pilih tanggal") }
                })
            OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), enabled = !saving,
                label = { Text("Deskripsi (opsional)") })
            Text("Foto Struk / Nota", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(enabled = !saving, modifier = Modifier.weight(1f), onClick = {
                    try {
                        val folder = File(context.cacheDir, "receipt-camera").apply { mkdirs() }
                        val file = File.createTempFile("nota-", ".jpg", folder)
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.receipts", file)
                        cameraUri = uri
                        camera.launch(uri)
                    } catch (_: android.content.ActivityNotFoundException) {
                        validationError = "Kamera tidak tersedia. Pilih foto dari galeri."
                    } catch (_: java.io.IOException) {
                        validationError = "Penyimpanan kamera tidak tersedia. Pilih foto dari galeri."
                    }
                }) { Text("Kamera") }
                OutlinedButton(enabled = !saving, modifier = Modifier.weight(1f),
                    onClick = { gallery.launch("image/*") }) { Text("Galeri") }
            }
            Text(
                if (photoUri != null) selectedName ?: "Membaca foto…"
                else initialItem?.receiptFileName ?: if (initialItem?.receiptPath != null) "Nota tersimpan" else "Belum ada foto nota",
                color = TextSecondary
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ExpenseFormScreenPreview() {
    PanitiaHubTheme { ExpenseFormScreen(formId = "preview", onBackClick = {}, onSubmit = {}) }
}
