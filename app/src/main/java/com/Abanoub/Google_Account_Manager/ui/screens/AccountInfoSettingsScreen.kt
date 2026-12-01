package com.Abanoub.Google_Account_Manager.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountType
import com.Abanoub.Google_Account_Manager.security.CryptoManager
import com.Abanoub.Google_Account_Manager.security.SecureImageStorage
import com.Abanoub.Google_Account_Manager.ui.components.StatusChip
import com.Abanoub.Google_Account_Manager.ui.theme.StatusDanger
import com.Abanoub.Google_Account_Manager.ui.theme.StatusInfo
import com.Abanoub.Google_Account_Manager.ui.theme.StatusSuccess
import com.Abanoub.Google_Account_Manager.ui.theme.StatusWarning
import com.Abanoub.Google_Account_Manager.ui.viewmodel.AccountDetailViewModel
import com.Abanoub.Google_Account_Manager.util.DateUtils
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountInfoSettingsScreen(
    viewModel: AccountDetailViewModel,
    onBack: () -> Unit,
    onEditAccount: (Long) -> Unit,
    onPrintQr: (Long) -> Unit,
    onReplaceQr: (Long) -> Unit
) {
    val details by viewModel.accountDetails.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showPassword by remember { mutableStateOf(false) }
    var previewIdCardPair by remember { mutableStateOf<Pair<String, String>?>(null) }

    if (previewIdCardPair != null) {
        val (title, path) = previewIdCardPair!!
        AlertDialog(
            onDismissRequest = { previewIdCardPair = null },
            title = { Text(title) },
            text = {
                Image(
                    painter = rememberAsyncImagePainter(File(path)),
                    contentDescription = title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Fit
                )
            },
            confirmButton = {
                Button(onClick = {
                    val saved = SecureImageStorage.exportToGallery(context, path, "Hisabati_ID")
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (saved) "تم حفظ صورة البطاقة في المعرض بنجاح"
                            else "تعذر حفظ الصورة"
                        )
                    }
                    previewIdCardPair = null
                }) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تنزيل للجهاز")
                }
            },
            dismissButton = {
                TextButton(onClick = { previewIdCardPair = null }) { Text("إغلاق") }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text("بيانات وإعدادات الحساب") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        val item = details
        if (item == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val acc = item.account
        val accountType = runCatching { AccountType.valueOf(acc.accountType) }
            .getOrDefault(AccountType.NEW)
        val accStatus = runCatching { AccountStatus.valueOf(acc.accountStatus) }
            .getOrDefault(AccountStatus.ACTIVE)
        val decryptedPass = remember(acc.encryptedPassword) {
            CryptoManager.decrypt(acc.encryptedPassword)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // QR & Edit Actions
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onPrintQr(acc.id) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("طباعة الباركود", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = { onReplaceQr(acc.id) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تغيير الباركود", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = { onEditAccount(acc.id) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تعديل بيانات الحساب")
                }
            }

            // Full Account Details Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "المعلومات الشخصية",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusChip(
                                text = if (accountType == AccountType.OLD) "حساب قديم" else "حساب جديد",
                                color = StatusInfo
                            )
                            StatusChip(
                                text = accStatus.labelAr,
                                color = when (accStatus) {
                                    AccountStatus.ACTIVE -> StatusSuccess
                                    AccountStatus.SOLD -> StatusInfo
                                    AccountStatus.TESTING, AccountStatus.REVIEW -> StatusWarning
                                    AccountStatus.SUSPENDED, AccountStatus.DELETED -> StatusDanger
                                }
                            )
                        }
                    }

                    InfoFieldRow("اسم صاحب الحساب", acc.ownerName.ifBlank { "غير محدد" })
                    InfoFieldRow("اسم المطور", acc.developerName.ifBlank { "غير محدد" })
                    InfoFieldRow(
                        label = "البريد الإلكتروني",
                        value = acc.email.ifBlank { "غير محدد" },
                        onCopy = if (acc.email.isNotBlank()) {
                            {
                                clipboard.setText(AnnotatedString(acc.email))
                                scope.launch { snackbarHostState.showSnackbar("تم نسخ البريد الإلكتروني") }
                            }
                        } else null
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "كلمة المرور",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (decryptedPass.isBlank()) "غير محفوظة"
                                else if (showPassword) decryptedPass else "••••••••••••",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        if (decryptedPass.isNotBlank()) {
                            Row {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "إظهار/إخفاء"
                                    )
                                }
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString(decryptedPass))
                                    scope.launch { snackbarHostState.showSnackbar("تم نسخ كلمة المرور") }
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ")
                                }
                            }
                        }
                    }

                    InfoFieldRow("رقم الهاتف", acc.phoneNumber.ifBlank { "غير محدد" })
                    InfoFieldRow("نوع الهاتف", acc.phoneType.ifBlank { "غير محدد" })
                    InfoFieldRow("تاريخ إنشاء الحساب", DateUtils.formatDate(acc.accountCreatedDate))
                    InfoFieldRow("عمر الحساب", DateUtils.formatAccountAge(acc.accountCreatedDate ?: acc.createdAt))
                    if (acc.notes.isNotBlank()) {
                        InfoFieldRow("ملاحظات", acc.notes)
                    }

                    if (acc.developerUrl.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(acc.developerUrl))
                                        )
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "فتح صفحة المطور على Google Play",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            // ID Card Buttons
            val hasFront = !acc.idCardFrontImagePath.isNullOrBlank() && File(acc.idCardFrontImagePath).exists()
            val hasBack = !acc.idCardBackImagePath.isNullOrBlank() && File(acc.idCardBackImagePath).exists()
            if (hasFront || hasBack) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasFront) {
                        OutlinedButton(
                            onClick = { previewIdCardPair = "صورة البطاقة (وش)" to acc.idCardFrontImagePath!! },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("البطاقة (وش)")
                        }
                    }
                    if (hasBack) {
                        OutlinedButton(
                            onClick = { previewIdCardPair = "صورة البطاقة (ظهر)" to acc.idCardBackImagePath!! },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("البطاقة (ظهر)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoFieldRow(
    label: String,
    value: String,
    onCopy: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(text = value, style = MaterialTheme.typography.bodyLarge)
        }
        if (onCopy != null) {
            IconButton(onClick = onCopy) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ")
            }
        }
    }
}
