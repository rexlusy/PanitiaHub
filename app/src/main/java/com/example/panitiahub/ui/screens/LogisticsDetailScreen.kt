package com.example.panitiahub.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID
import com.example.panitiahub.ui.viewmodel.LogisticsViewModel
import com.example.panitiahub.data.LogisticsItem
import com.example.panitiahub.data.SampleData
import com.example.panitiahub.ui.components.LogisticsIconCanvas
import com.example.panitiahub.ui.components.StatusBadge
import com.example.panitiahub.ui.theme.AppBackground
import com.example.panitiahub.ui.theme.BadgeOrangeBg
import com.example.panitiahub.ui.theme.BadgeOrangeText
import com.example.panitiahub.ui.theme.CardBackground
import com.example.panitiahub.ui.theme.PanitiaHubTheme
import com.example.panitiahub.ui.theme.PrimaryBlue
import com.example.panitiahub.ui.theme.TextDestructive
import com.example.panitiahub.ui.theme.TextPrimary
import com.example.panitiahub.ui.theme.TextSecondary

@Composable
fun LogisticsDetailScreen(viewModel: LogisticsViewModel, itemId: String, onBackClick: () -> Unit) {
    var editing by rememberSaveable(itemId) { mutableStateOf(false) }
    if (editing) {
        BackHandler { editing = false }
        BorrowFormScreen(viewModel, onBackClick = { editing = false }, editId = itemId)
        return
    }
    val owner = rememberSaveable { UUID.randomUUID().toString() }
    val error = logisticsFeedback(viewModel, owner, onBackClick)
    LaunchedEffect(viewModel, itemId) { viewModel.loadItems() }
    val item = viewModel.items.find { it.id == itemId }
    if (item == null) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            Text(viewModel.loadError ?: if (viewModel.isLoading) "Memuat peminjaman…" else "Peminjaman tidak ditemukan.")
            TextButton(onClick = viewModel::loadItems) { Text("Muat ulang") }
            TextButton(onClick = onBackClick) { Text("Kembali") }
        }
        return
    }
    LogisticsDetailScreen(
        item = item,
        onEditClick = { editing = true },
        onBackClick = onBackClick,
        onConfirmReturnClick = { viewModel.markAsReturned(itemId, owner) },
        onCancelItemClick = { viewModel.deleteLogistics(itemId, owner) },
        isSaving = viewModel.isSaving,
        error = error ?: viewModel.loadError
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogisticsDetailScreen(
    item: LogisticsItem,
    onBackClick: () -> Unit,
    onConfirmReturnClick: () -> Unit,
    onCancelItemClick: () -> Unit,
    onEditClick: () -> Unit = {},
    isSaving: Boolean = false,
    error: String? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = isSaving) {}
    var confirmDelete by rememberSaveable(item.id) { mutableStateOf(false) }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus peminjaman?") },
            text = { Text("Catatan ${item.name} atas nama ${item.borrowerName} akan dihapus.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onCancelItemClick()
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
                        text = "Detail Peminjaman",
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppBackground)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Button(
                    onClick = onConfirmReturnClick,
                    enabled = !isSaving && !item.isReturned,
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
                        text = if (item.isReturned) "Barang Sudah Dikembalikan" else "Konfirmasi Pengembalian Barang",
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

            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            // Card 1: Item Image / Header Box
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // Image Container Box (Light Peach)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(BadgeOrangeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        LogisticsIconCanvas(
                            iconType = item.iconType,
                            modifier = Modifier.size(60.dp),
                            strokeColor = BadgeOrangeText
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Status Badge
                    StatusBadge(isReturned = item.isReturned)

                    Spacer(modifier = Modifier.height(10.dp))

                    // Item Title
                    Text(
                        text = item.name,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Code & Quantity Subtitle
                    Text(
                        text = "Kode serial ${item.code} · ${item.quantity} ${item.unitLabel}",
                        fontSize = 14.sp,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Card 2: Information Details List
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
                    DetailInfoRow(
                        icon = Icons.Outlined.Person,
                        label = "Peminjam",
                        value = "${item.borrowerName} · ${item.division}"
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    DetailInfoRow(
                        icon = Icons.Outlined.Phone,
                        label = "Nomor Kontak",
                        value = item.contactNumber
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    DetailInfoRow(
                        icon = Icons.Outlined.Schedule,
                        label = "Waktu Pengambilan",
                        value = item.borrowDateTime
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    DetailInfoRow(
                        icon = Icons.Outlined.CalendarToday,
                        label = "Rencana Pengembalian",
                        value = item.returnDateTime
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            TextButton(onClick = onEditClick, enabled = !isSaving, modifier = Modifier.fillMaxWidth()) {
                Text("Ubah Peminjaman")
            }
            Text(
                text = "Batalkan / Hapus Catatan",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDestructive,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !isSaving) { confirmDelete = true }
                    .padding(8.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DetailInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = TextSecondary,
            modifier = Modifier
                .size(22.dp)
                .padding(top = 2.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column {
            Text(
                text = label,
                fontSize = 12.sp,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
fun LogisticsDetailScreenPreview() {
    PanitiaHubTheme {
        LogisticsDetailScreen(
            item = SampleData.initialItems[0],
            onBackClick = {},
            onConfirmReturnClick = {},
            onCancelItemClick = {}
        )
    }
}
