package com.Abanoub.Google_Account_Manager.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardType
import com.Abanoub.Google_Account_Manager.util.ExportManager
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.Abanoub.Google_Account_Manager.ui.components.SoftFilterChip
import com.Abanoub.Google_Account_Manager.ui.theme.StatusSuccess
import com.Abanoub.Google_Account_Manager.ui.viewmodel.AccountDetailViewModel
import com.Abanoub.Google_Account_Manager.util.PrinterState
import com.Abanoub.Google_Account_Manager.util.QrCodeHelper
import com.Abanoub.Google_Account_Manager.util.ThermalPrinterManager
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrDisplayScreen(
    isBlankMode: Boolean,
    viewModel: AccountDetailViewModel?,
    onBack: () -> Unit
) {
    val detailsState = viewModel?.accountDetails?.collectAsState()
    val details = detailsState?.value
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var blankUid by remember { mutableStateOf(UUID.randomUUID().toString()) }
    var includeDetails by remember { mutableStateOf(!isBlankMode) }

    val printerManager = remember { ThermalPrinterManager(context) }
    val discoveredPrinters by printerManager.printers.collectAsState()
    val printerState by printerManager.state.collectAsState()
    var showBluetoothDialog by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { printerManager.stopScan() }
    }

    val btPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) {
            showBluetoothDialog = true
            printerManager.startScan()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("يرجى منح أذونات البلوتوث للبحث عن الطابعة")
            }
        }
    }

    fun openBluetoothPrinterDialog() {
        val allGranted = btPermissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (allGranted) {
            printerManager.resetState()
            showBluetoothDialog = true
            printerManager.startScan()
        } else {
            btPermissionLauncher.launch(btPermissions)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(if (isBlankMode) "باركود حساب فارغ" else "باركود الحساب (QR Code)")
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    if (isBlankMode) {
                        IconButton(onClick = { blankUid = UUID.randomUUID().toString() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "توليد باركود جديد")
                        }
                    }
                }
            )
        }
    ) { padding ->
        val acc = details?.account
        if (!isBlankMode && acc == null) {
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

        val activeUid = if (isBlankMode) blankUid else acc!!.accountUid
        val qrBitmap = remember(activeUid) {
            QrCodeHelper.generateQrBitmap(activeUid, 600)
        }

        if (showBluetoothDialog) {
            AlertDialog(
                onDismissRequest = {
                    printerManager.stopScan()
                    showBluetoothDialog = false
                },
                title = { Text("الطباعة المباشرة بالطابعة الحرارية") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        when (val st = printerState) {
                            is PrinterState.Printing -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                    Text(st.progressText)
                                }
                            }
                            is PrinterState.Success -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusSuccess)
                                    Text("تمت الطباعة بنجاح!", color = StatusSuccess, fontWeight = FontWeight.Bold)
                                }
                            }
                            is PrinterState.Error -> {
                                Text(st.message, color = MaterialTheme.colorScheme.error)
                            }
                            is PrinterState.Scanning -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("جاري البحث عن طابعات البلوتوث القريبة...")
                                }
                            }
                            PrinterState.Idle -> {}
                        }

                        if (printerState !is PrinterState.Printing && printerState !is PrinterState.Success) {
                            if (discoveredPrinters.isEmpty()) {
                                Text(
                                    text = "تأكد من تشغيل الطابعة الصغيرة وقربها من الهاتف.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text("اختر الطابعة للطباعة فوراً:", style = MaterialTheme.typography.titleMedium)
                                LazyColumn(
                                    modifier = Modifier.height(220.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(discoveredPrinters, key = { it.address }) { printer ->
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    val cardBitmap = QrCodeHelper.createPrintableCardBitmap(
                                                        activeUid,
                                                        acc,
                                                        includeDetails
                                                    )
                                                    scope.launch {
                                                        printerManager.printBitmap(printer, cardBitmap)
                                                    }
                                                },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Bluetooth,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Column {
                                                    Text(printer.name, style = MaterialTheme.typography.titleMedium)
                                                    Text(
                                                        printer.address,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    if (printerState is PrinterState.Error || printerState is PrinterState.Idle) {
                        TextButton(onClick = { printerManager.startScan() }) {
                            Text("إعادة البحث")
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        printerManager.stopScan()
                        showBluetoothDialog = false
                    }) {
                        Text("إغلاق")
                    }
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoftFilterChip(
                    selected = includeDetails,
                    onClick = { includeDetails = true },
                    label = {
                        Text(if (isBlankMode) "مع نص توضيحي" else "طباعة مع البيانات")
                    },
                    modifier = Modifier.weight(1f)
                )
                SoftFilterChip(
                    selected = !includeDetails,
                    onClick = { includeDetails = false },
                    label = { Text("باركود فقط (بدون بيانات)") },
                    modifier = Modifier.weight(1f)
                )
            }

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (includeDetails && acc != null) {
                        Text(
                            text = "حساباتي – Play Console",
                            fontSize = 22.sp,
                            color = Color.Black,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(250.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(8.dp)
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "QR Code",
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (includeDetails) {
                        if (acc != null) {
                            Text(
                                text = "المطور: ${acc.developerName.ifBlank { "غير محدد" }}",
                                fontSize = 20.sp,
                                color = Color.Black,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "صاحب الحساب: ${acc.ownerName.ifBlank { "غير محدد" }}",
                                fontSize = 18.sp,
                                color = Color.Black,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "الهاتف: ${acc.phoneNumber.ifBlank { "غير محدد" }}",
                                fontSize = 18.sp,
                                color = Color.Black,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "باركود حساب فارغ - امسح من أي هاتف لربط البيانات",
                                fontSize = 17.sp,
                                color = Color.Black,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Direct Bluetooth Thermal Printer Button (No iPrint app needed!)
            Button(
                onClick = { openBluetoothPrinterDialog() },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Icon(Icons.Rounded.Bluetooth, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("طباعة مباشرة بالطابعة الحرارية (بلوتوث)")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val saved = QrCodeHelper.saveCardToGallery(
                            context,
                            activeUid,
                            acc,
                            includeDetails
                        )
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (saved) "تم حفظ بطاقة الباركود في المعرض بنجاح"
                                else "تعذر حفظ الصورة"
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("حفظ كصورة")
                }

                FilledTonalButton(
                    onClick = {
                        QrCodeHelper.shareCard(context, activeUid, acc, includeDetails)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("مشاركة")
                }
            }

            OutlinedButton(
                onClick = {
                    QrCodeHelper.printCard(context, activeUid, acc, includeDetails)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Rounded.Print, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("طباعة على ورقة (نظام الطباعة)")
            }

            // 4x8 Sticker Grid PDF Export (for PC & Printers)
            var stickerCountText by remember { mutableStateOf(if (isBlankMode) "32" else "32") }
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.GridView,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "طباعة ملصقات 4×8 (صفحة A4 للكمبيوتر)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (isBlankMode) {
                            "يتم توليد باركود فريد مختلف لكل ملصق (32 ملصق في الصفحة) في ملف PDF جاهز للطباعة من الكمبيوتر."
                        } else {
                            "تكرار باركود هذا الحساب في شبكة 4×8 ملصقات في ملف PDF جاهز للطباعة."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = stickerCountText,
                        onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) stickerCountText = it },
                        label = { Text("عدد الملصقات المطلوب (مثلاً 32 أو 50 أو 100)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val count = stickerCountText.toIntOrNull()?.coerceIn(1, 500) ?: 32
                            val pdfFile = QrCodeHelper.exportBarcodeLabel2x4CmPdf(
                                context = context,
                                fixedAccountUid = if (isBlankMode) null else activeUid,
                                account = acc,
                                isBlankMode = isBlankMode,
                                totalCount = count,
                                includeDetails = includeDetails
                            )
                            ExportManager.shareExportedFile(
                                context = context,
                                file = pdfFile,
                                mimeType = "application/pdf",
                                chooserTitle = "ملصق باركود 2×4 سم / 40×20 مم ($count ملصق)"
                            )
                            scope.launch {
                                snackbarHostState.showSnackbar("تم إنشاء ملف ملصق 2×4 سم (40×20 مم) لـ $count ملصق")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("استخراج لطابعة الباركود 2×4 (مقاس الاستيكر المضبوط)")
                    }
                    FilledTonalButton(
                        onClick = {
                            val count = stickerCountText.toIntOrNull()?.coerceIn(1, 500) ?: 32
                            val pdfFile = QrCodeHelper.exportBarcodeLabel4x8cmPdf(
                                context = context,
                                fixedAccountUid = if (isBlankMode) null else activeUid,
                                account = acc,
                                isBlankMode = isBlankMode,
                                totalCount = count,
                                includeDetails = includeDetails
                            )
                            ExportManager.shareExportedFile(
                                context = context,
                                file = pdfFile,
                                mimeType = "application/pdf",
                                chooserTitle = "ملصق باركود 4×8 سم ($count ملصق)"
                            )
                            scope.launch {
                                snackbarHostState.showSnackbar("تم إنشاء ملف ملصق 4×8 سم لـ $count ملصق (جاهز لطابعة الباركود)")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("استخراج لطابعة الباركود 4×8 سم (PDF)")
                    }
                    OutlinedButton(
                        onClick = {
                            val count = stickerCountText.toIntOrNull()?.coerceIn(1, 500) ?: 32
                            val pdfFile = QrCodeHelper.exportStickerSheet4x8Pdf(
                                context = context,
                                fixedAccountUid = if (isBlankMode) null else activeUid,
                                account = acc,
                                isBlankMode = isBlankMode,
                                totalCount = count,
                                includeDetails = includeDetails
                            )
                            ExportManager.shareExportedFile(
                                context = context,
                                file = pdfFile,
                                mimeType = "application/pdf",
                                chooserTitle = "شبكة ملصقات 4×8 على A4 ($count ملصق)"
                            )
                            scope.launch {
                                snackbarHostState.showSnackbar("تم إنشاء ملف A4 شبكة 4×8 لـ $count ملصق")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.GridView, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("استخراج شبكة 4×8 على ورق A4 (PDF)")
                    }
                }
            }
        }
    }
}
