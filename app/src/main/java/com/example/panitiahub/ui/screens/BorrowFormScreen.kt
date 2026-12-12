package com.example.panitiahub.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.panitiahub.data.repository.LoanDraft
import com.example.panitiahub.data.featureError
import com.example.panitiahub.ui.viewmodel.LogisticsViewModel
import kotlinx.coroutines.CancellationException
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale
import java.util.UUID
import com.example.panitiahub.ui.components.WarningAlertBox
import com.example.panitiahub.ui.theme.AppBackground
import com.example.panitiahub.ui.theme.PanitiaHubTheme
import com.example.panitiahub.ui.theme.PrimaryBlue
import com.example.panitiahub.ui.theme.TextPrimary
import com.example.panitiahub.ui.theme.TextSecondary

private val loanDateFormat = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm", Locale.ROOT)
    .withResolverStyle(ResolverStyle.STRICT)

@Composable
fun BorrowFormScreen(viewModel: LogisticsViewModel, onBackClick: () -> Unit, editId: String? = null) {
    val owner = rememberSaveable { UUID.randomUUID().toString() }
    val error = logisticsFeedback(viewModel, owner, onBackClick)
    var original by remember(editId) { mutableStateOf<LoanDraft?>(null) }
    var readError by remember(editId) { mutableStateOf<String?>(null) }
    LaunchedEffect(editId, viewModel) {
        if (editId != null) {
            try {
                original = viewModel.loadDraft(editId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                readError = featureError(e)
            }
        }
    }
    if (editId != null && original == null) {
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Text(readError ?: "Memuat peminjaman…")
            Button(onClick = onBackClick) { Text("Kembali") }
        }
        return
    }
    BorrowFormScreen(
        draftId = editId ?: owner,
        original = original,
        onBackClick = onBackClick,
        onSubmit = { draft ->
            if (editId == null) viewModel.addLogistics(draft) else viewModel.updateLogistics(draft, owner)
        },
        isSaving = viewModel.isSaving,
        error = error
    )
}

private fun displayLoanTime(timestamp: String): String =
    OffsetDateTime.parse(timestamp).atZoneSameInstant(ZoneId.systemDefault()).format(loanDateFormat)

private fun parseLoanTime(value: String, original: String?): Instant {
    if (original != null && value == displayLoanTime(original)) return OffsetDateTime.parse(original).toInstant()
    return LocalDateTime.parse(value, loanDateFormat).atZone(ZoneId.systemDefault()).toInstant()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BorrowFormScreen(
    draftId: String,
    onBackClick: () -> Unit,
    onSubmit: (LoanDraft) -> Unit,
    original: LoanDraft? = null,
    isSaving: Boolean = false,
    error: String? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = isSaving) {}
    var selectedItemName by rememberSaveable { mutableStateOf(original?.name.orEmpty()) }
    var itemQuantity by rememberSaveable { mutableStateOf(original?.quantity?.toString() ?: "1") }
    var borrowerName by rememberSaveable { mutableStateOf(original?.borrowerName.orEmpty()) }
    var selectedDivision by rememberSaveable { mutableStateOf(original?.division.orEmpty()) }
    var borrowDateTime by rememberSaveable {
        mutableStateOf(original?.borrowedAt?.let(::displayLoanTime) ?: LocalDateTime.now().format(loanDateFormat))
    }
    var dueDateTime by rememberSaveable { mutableStateOf(original?.dueAt?.let(::displayLoanTime).orEmpty()) }
    var contactNumber by rememberSaveable { mutableStateOf(original?.contactNumber.orEmpty()) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    var isItemDropdownExpanded by remember { mutableStateOf(false) }
    var isDivisionDropdownExpanded by remember { mutableStateOf(false) }

    val itemOptions = listOf(
        "HT Motorola 04" to "HT-004",
        "Kabel Roll 25 Meter" to "KBL-002",
        "Pointer Presentasi" to "PTR-001",
        "Megaphone Toa" to "MGP-001",
        "Projector Epson" to "PRJ-003"
    )

    val divisionOptions = listOf(
        "Sie Acara",
        "Sie Perlengkapan",
        "Sie HPD",
        "Sie Humas",
        "Sie Konsumsi",
        "Sie Keamanan",
        "Sie Transkop"
    )

    val textFieldShape = RoundedCornerShape(14.dp)
    val customTextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color(0xFFF9FAFC),
        unfocusedContainerColor = Color(0xFFF9FAFC),
        disabledContainerColor = Color(0xFFF9FAFC),
        focusedBorderColor = PrimaryBlue,
        unfocusedBorderColor = Color(0xFFE5E7EB),
        focusedLabelColor = TextPrimary,
        unfocusedLabelColor = TextPrimary
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (original == null) "Form Pinjam Logistik" else "Ubah Peminjaman",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick, enabled = !isSaving) {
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppBackground)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                (validationError ?: error)?.let {
                    Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(6.dp))
                }
                Button(
                    enabled = !isSaving,
                    onClick = {
                        val quantity = itemQuantity.trim().toIntOrNull()
                        val code = if (original?.name == selectedItemName) original.code
                            else itemOptions.firstOrNull { it.first == selectedItemName }?.second
                        validationError = when {
                            selectedItemName.isBlank() -> "Pilih barang yang akan dipinjam."
                            quantity == null || quantity <= 0 -> "Jumlah unit harus berupa bilangan bulat lebih dari nol."
                            borrowerName.isBlank() -> "Isi nama peminjam."
                            selectedDivision.isBlank() -> "Pilih divisi peminjam."
                            else -> null
                        }
                        if (validationError != null || quantity == null) return@Button
                        try {
                            val borrowed = parseLoanTime(borrowDateTime.trim(), original?.borrowedAt)
                            val due = dueDateTime.trim().takeIf { it.isNotEmpty() }?.let {
                                parseLoanTime(it, original?.dueAt)
                            }
                            if (due != null && due < borrowed) {
                                validationError = "Rencana pengembalian harus pada atau setelah waktu pinjam."
                                return@Button
                            }
                            onSubmit(LoanDraft(
                                id = draftId,
                                name = selectedItemName,
                                code = code,
                                borrowerName = borrowerName.trim(),
                                division = selectedDivision,
                                quantity = quantity,
                                contactNumber = contactNumber.trim().ifEmpty { null },
                                borrowedAt = borrowed.toString(),
                                dueAt = due?.toString()
                            ))
                        } catch (e: DateTimeParseException) {
                            validationError = "Isi tanggal dan jam dengan format DD/MM/YYYY HH:mm."
                        }
                    },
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
                        text = if (isSaving) "Menyimpan…" else if (original != null) "Simpan Perubahan" else "Simpan & Konfirmasi Peminjaman",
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

            // Form Title & Subtitle
            Text(
                text = "Catat alat sebelum dibawa",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Satu catatan untuk satu jenis barang.",
                fontSize = 14.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Field 1: Nama Barang / Alat (Dropdown)
            Text(
                text = "Nama Barang / Alat",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box {
                OutlinedTextField(
                    value = selectedItemName,
                    onValueChange = {},
                    readOnly = true,
                    placeholder = {
                        Text(
                            text = "Pilih HT, kabel roll, pointer...",
                            fontSize = 14.sp,
                            color = TextSecondary
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Pilih Barang",
                            tint = TextSecondary,
                            modifier = Modifier.clickable { isItemDropdownExpanded = true }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isItemDropdownExpanded = true },
                    shape = textFieldShape,
                    colors = customTextFieldColors,
                    singleLine = true
                )

                DropdownMenu(
                    expanded = isItemDropdownExpanded,
                    onDismissRequest = { isItemDropdownExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    itemOptions.forEach { (itemName, _) ->
                        DropdownMenuItem(
                            text = { Text(text = itemName, fontSize = 14.sp) },
                            onClick = {
                                selectedItemName = itemName
                                isItemDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Field 2: Jumlah Unit
            Text(
                text = "Jumlah Unit",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = itemQuantity,
                onValueChange = { itemQuantity = it },
                modifier = Modifier.fillMaxWidth(),
                shape = textFieldShape,
                colors = customTextFieldColors,
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Field 3: Nama Peminjam
            Text(
                text = "Nama Peminjam",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = borrowerName,
                onValueChange = { borrowerName = it },
                placeholder = {
                    Text(
                        text = "Nama lengkap panitia",
                        fontSize = 14.sp,
                        color = TextSecondary
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = textFieldShape,
                colors = customTextFieldColors,
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Field 4: Divisi (Dropdown)
            Text(
                text = "Divisi",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box {
                OutlinedTextField(
                    value = selectedDivision,
                    onValueChange = {},
                    readOnly = true,
                    placeholder = {
                        Text(
                            text = "Pilih divisi peminjam",
                            fontSize = 14.sp,
                            color = TextSecondary
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Pilih Divisi",
                            tint = TextSecondary,
                            modifier = Modifier.clickable { isDivisionDropdownExpanded = true }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isDivisionDropdownExpanded = true },
                    shape = textFieldShape,
                    colors = customTextFieldColors,
                    singleLine = true
                )

                DropdownMenu(
                    expanded = isDivisionDropdownExpanded,
                    onDismissRequest = { isDivisionDropdownExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    divisionOptions.forEach { division ->
                        DropdownMenuItem(
                            text = { Text(text = division, fontSize = 14.sp) },
                            onClick = {
                                selectedDivision = division
                                isDivisionDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Field 5: Tanggal & Jam Pinjam
            Text(
                text = "Tanggal & Jam Pinjam",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                supportingText = { Text("DD/MM/YYYY HH:mm · waktu perangkat") },
                value = borrowDateTime,
                onValueChange = { borrowDateTime = it },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = "Tanggal & Jam",
                        tint = TextSecondary
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = textFieldShape,
                colors = customTextFieldColors,
                singleLine = true
            )

            Spacer(modifier = Modifier.height(24.dp))

            OutlinedTextField(
                value = dueDateTime,
                onValueChange = { dueDateTime = it },
                label = { Text("Rencana pengembalian (opsional)") },
                supportingText = { Text("DD/MM/YYYY HH:mm · waktu perangkat") },
                modifier = Modifier.fillMaxWidth(),
                shape = textFieldShape,
                colors = customTextFieldColors,
                singleLine = true
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = contactNumber,
                onValueChange = { contactNumber = it },
                label = { Text("Nomor kontak (opsional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = textFieldShape,
                colors = customTextFieldColors,
                singleLine = true
            )
            Spacer(modifier = Modifier.height(24.dp))

            // Warning Alert Box
            WarningAlertBox(
                message = "Cek kondisi barang bersama peminjam sebelum diserahkan."
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
fun BorrowFormScreenPreview() {
    PanitiaHubTheme {
        BorrowFormScreen(
            draftId = "preview",
            onBackClick = {},
            onSubmit = {}
        )
    }
}
