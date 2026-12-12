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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import com.example.panitiahub.data.NoticeItem
import com.example.panitiahub.data.NoticeDraft
import com.example.panitiahub.data.noticePriorities
import com.example.panitiahub.ui.theme.AppBackground
import com.example.panitiahub.ui.theme.BorderGray
import com.example.panitiahub.ui.theme.PanitiaHubTheme
import com.example.panitiahub.ui.theme.PrimaryBlue
import com.example.panitiahub.ui.theme.TextPrimary
import com.example.panitiahub.ui.theme.TextSecondary
import com.example.panitiahub.ui.theme.TextDestructive
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoticeFormScreen(
    onBackClick: () -> Unit,
    onSubmit: (NoticeDraft) -> Unit,
    initialItem: NoticeItem? = null,
    isSaving: Boolean = false,
    errorMessage: String? = null,
    publishedId: String? = null,
    onPublished: (String) -> Unit = {},
    activeSenderName: String = "",
    activeSenderRole: String = "",
    modifier: Modifier = Modifier
) {
    val draftId = rememberSaveable(initialItem?.id) { UUID.randomUUID().toString() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(draftId, publishedId, lifecycle) {
        if (publishedId == draftId) {
            lifecycle.withResumed { onPublished(draftId) }
        }
    }
    var title by rememberSaveable(draftId) { mutableStateOf(initialItem?.title.orEmpty()) }
    var content by rememberSaveable(draftId) { mutableStateOf(initialItem?.content.orEmpty()) }
    var selectedPriority by rememberSaveable(draftId) { mutableStateOf(initialItem?.priority ?: "Normal") }
    var senderName by rememberSaveable(draftId) {
        mutableStateOf(activeSenderName.ifBlank { initialItem?.senderName.orEmpty() })
    }
    var senderRole by rememberSaveable(draftId) {
        mutableStateOf(activeSenderRole.ifBlank { initialItem?.senderRole.orEmpty() })
    }

    var isPriorityDropdownExpanded by remember { mutableStateOf(false) }

    BackHandler(enabled = isSaving) {}

    val textFieldShape = RoundedCornerShape(14.dp)
    val customTextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color(0xFFF9FAFC),
        unfocusedContainerColor = Color(0xFFF9FAFC),
        focusedBorderColor = PrimaryBlue,
        unfocusedBorderColor = BorderGray,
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
                        text = if (initialItem == null) "Buat Siaran Pengumuman" else "Ubah Pengumuman",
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
                if (errorMessage != null) {
                    Text(errorMessage, color = TextDestructive, modifier = Modifier.padding(bottom = 8.dp))
                }
                Button(
                    enabled = !isSaving && publishedId != draftId && title.isNotBlank() && content.isNotBlank() &&
                        senderName.isNotBlank() && senderRole.isNotBlank(),
                    onClick = { onSubmit(NoticeDraft(draftId, title, content, selectedPriority, senderName, senderRole)) },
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
                        text = if (isSaving) "Menyimpan…" else if (initialItem == null) "Terbitkan" else "Simpan Perubahan",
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

            OutlinedTextField(
                value = senderName,
                onValueChange = { if (activeSenderName.isBlank()) senderName = it },
                label = { Text("Nama pengirim") },
                enabled = !isSaving,
                readOnly = activeSenderName.isNotBlank(),
                singleLine = true,
                shape = textFieldShape,
                colors = customTextFieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = senderRole,
                onValueChange = { if (activeSenderRole.isBlank()) senderRole = it },
                label = { Text("Jabatan atau divisi pengirim") },
                enabled = !isSaving,
                readOnly = activeSenderRole.isNotBlank(),
                singleLine = true,
                shape = textFieldShape,
                colors = customTextFieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(20.dp))

            // Judul Siaran
            Text(text = "Judul Siaran / Pengumuman", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                enabled = !isSaving,
                placeholder = { Text("Contoh: Gladi Bersih Dimulai Pukul 16.30 WIB", fontSize = 14.sp, color = TextSecondary) },
                modifier = Modifier.fillMaxWidth(),
                shape = textFieldShape,
                colors = customTextFieldColors,
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Tingkat Urgensi (Dropdown)
            Text(text = "Tingkat Urgensi", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Box {
                OutlinedTextField(
                    value = selectedPriority,
                    onValueChange = {},
                    enabled = !isSaving,
                    readOnly = true,
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Pilih Urgensi",
                            tint = TextSecondary,
                            modifier = Modifier.clickable(enabled = !isSaving) { isPriorityDropdownExpanded = true }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isSaving) { isPriorityDropdownExpanded = true },
                    shape = textFieldShape,
                    colors = customTextFieldColors,
                    singleLine = true
                )

                DropdownMenu(
                    expanded = isPriorityDropdownExpanded,
                    onDismissRequest = { isPriorityDropdownExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    noticePriorities.forEach { priority ->
                        DropdownMenuItem(
                            text = { Text(text = priority, fontSize = 14.sp) },
                            onClick = {
                                selectedPriority = priority
                                isPriorityDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Isi Siaran / Instruksi
            Text(text = "Isi Siaran / Instruksi Lengkap", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                enabled = !isSaving,
                placeholder = { Text("Tuliskan instruksi atau pengumuman secara detail...", fontSize = 14.sp, color = TextSecondary) },
                modifier = Modifier.fillMaxWidth(),
                shape = textFieldShape,
                colors = customTextFieldColors,
                minLines = 4
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
fun NoticeFormScreenPreview() {
    PanitiaHubTheme {
        NoticeFormScreen(
            onBackClick = {},
            onSubmit = {}
        )
    }
}
