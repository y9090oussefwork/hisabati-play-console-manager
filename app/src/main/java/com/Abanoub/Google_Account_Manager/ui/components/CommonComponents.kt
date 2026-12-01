package com.Abanoub.Google_Account_Manager.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.rememberAsyncImagePainter
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountType
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountWithDetails
import com.Abanoub.Google_Account_Manager.data.local.entity.AppStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.TestStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.TransactionCategory
import com.Abanoub.Google_Account_Manager.data.local.entity.TransactionType
import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateIntervalType
import com.Abanoub.Google_Account_Manager.data.repository.AppDraft
import com.Abanoub.Google_Account_Manager.security.SecureImageStorage
import com.Abanoub.Google_Account_Manager.ui.theme.StatusDanger
import com.Abanoub.Google_Account_Manager.ui.theme.StatusInfo
import com.Abanoub.Google_Account_Manager.ui.theme.StatusSuccess
import com.Abanoub.Google_Account_Manager.ui.theme.StatusWarning
import com.Abanoub.Google_Account_Manager.util.DateUtils
import java.io.File

@Composable
fun StatMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AccountSummaryCard(
    item: AccountWithDetails,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val account = item.account
    val displayImagePath = account.developerImagePath
        ?: item.apps.firstOrNull { !it.app.appImagePath.isNullOrBlank() }?.app?.appImagePath
    val latestTest = item.latestTestSession
    val testStatus = latestTest?.let {
        runCatching { TestStatus.valueOf(it.status) }.getOrDefault(TestStatus.NOT_STARTED)
    } ?: TestStatus.NOT_STARTED

    val accountType = runCatching { AccountType.valueOf(account.accountType) }
        .getOrDefault(AccountType.NEW)
    val accountStatus = runCatching { AccountStatus.valueOf(account.accountStatus) }
        .getOrDefault(AccountStatus.ACTIVE)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (!displayImagePath.isNullOrBlank() && File(displayImagePath).exists()) {
                    Image(
                        painter = rememberAsyncImagePainter(File(displayImagePath)),
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.DeveloperMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account.ownerName.ifBlank { account.email.ifBlank { "حساب بدون اسم" } },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "المطور: ${account.developerName.ifBlank { "غير محدد" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusChip(
                        text = if (accountType == AccountType.OLD) "قديم" else "جديد",
                        color = if (accountType == AccountType.OLD) Color(0xFF0F766E) else StatusInfo
                    )
                    StatusChip(
                        text = "${item.apps.size} تطبيق",
                        color = StatusInfo
                    )
                    if (accountType == AccountType.NEW) {
                        val testChipColor = when (testStatus) {
                            TestStatus.IN_PROGRESS -> StatusWarning
                            TestStatus.COMPLETED -> StatusSuccess
                            TestStatus.NOT_STARTED -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val testLabel = if (testStatus == TestStatus.IN_PROGRESS && latestTest != null) {
                            val daysLeft = DateUtils.calculateRemainingDays(latestTest.endDate)
                            "اختبار: $daysLeft ي"
                        } else {
                            testStatus.labelAr
                        }
                        StatusChip(text = testLabel, color = testChipColor)
                    }
                    if (accountStatus == AccountStatus.SUSPENDED ||
                        accountStatus == AccountStatus.DELETED ||
                        accountStatus == AccountStatus.SOLD
                    ) {
                        StatusChip(
                            text = accountStatus.labelAr,
                            color = if (accountStatus == AccountStatus.SOLD) StatusInfo else StatusDanger
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SoftFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        border = null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

@Composable
fun StatusChip(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArabicDatePickerDialog(
    initialMillis: Long?,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis ?: System.currentTimeMillis()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let(onDateSelected)
                onDismiss()
            }) {
                Text("تأكيد")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostponeDurationDialog(
    initialDateMillis: Long,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var showManualPicker by remember { mutableStateOf(false) }

    if (showManualPicker) {
        ArabicDatePickerDialog(
            initialMillis = initialDateMillis,
            onDateSelected = {
                onDateSelected(it)
                onDismiss()
            },
            onDismiss = { showManualPicker = false }
        )
    }

    val now = System.currentTimeMillis()
    val presets = listOf(
        "3 أيام" to 3,
        "5 أيام" to 5,
        "أسبوع" to 7,
        "أسبوعين" to 14,
        "شهر" to 30
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تأجيل موعد التحديث") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "اختر مدة التأجيل، وسيتم إرسال إشعار جديد عند انتهاء المدة:",
                    style = MaterialTheme.typography.bodyMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { (label, days) ->
                        SoftFilterChip(
                            selected = false,
                            onClick = {
                                onDateSelected(DateUtils.addDays(now, days))
                                onDismiss()
                            },
                            label = { Text("بعد $label") }
                        )
                    }
                }
                OutlinedButton(
                    onClick = { showManualPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("تحديد تاريخ يدوي")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorDialog(
    onSave: (TransactionCategory, Double, Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
    val categories = remember(selectedType) {
        TransactionCategory.entries.filter { it.type == selectedType }
    }
    var selectedCategory by remember(selectedType) { mutableStateOf(categories.first()) }
    var amountText by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("1") }
    var notes by remember { mutableStateOf("") }
    var amountError by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header with Close button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "إضافة مصروفات أو دخل",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Expense vs Income Segmented Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TransactionType.entries.forEach { type ->
                            SoftFilterChip(
                                selected = selectedType == type,
                                onClick = { selectedType = type },
                                label = { Text(type.labelAr) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text(
                        text = "اختر البند:",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Neat 2-column category grid
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        categories.chunked(2).forEach { rowCats ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowCats.forEach { cat ->
                                    SoftFilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        label = {
                                            Text(
                                                text = cat.labelAr,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowCats.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = it
                            amountError = false
                        },
                        label = { Text("المبلغ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = amountError,
                        supportingText = if (amountError) {
                            { Text("يرجى إدخال مبلغ صحيح أكبر من 0") }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (selectedCategory == TransactionCategory.TOP_UP) {
                        OutlinedTextField(
                            value = quantityText,
                            onValueChange = { if (it.all(Char::isDigit)) quantityText = it },
                            label = { Text("عدد مرات الشحن") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("ملاحظات (اختياري)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = {
                            val amount = amountText.toDoubleOrNull()
                            if (amount == null || amount <= 0.0) {
                                amountError = true
                                return@Button
                            }
                            val qty = quantityText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                            onSave(selectedCategory, amount, qty, notes)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text("حفظ")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppEditorDialog(
    initialDraft: AppDraft?,
    onSave: (AppDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var appName by remember { mutableStateOf(initialDraft?.appName ?: "") }
    var appUrl by remember { mutableStateOf(initialDraft?.appUrl ?: "") }
    var appImagePath by remember { mutableStateOf(initialDraft?.appImagePath) }
    var publishDate by remember { mutableStateOf(initialDraft?.publishDate) }
    var appStatus by remember { mutableStateOf(initialDraft?.appStatus ?: AppStatus.CLOSED_TEST) }
    var statusNote by remember { mutableStateOf(initialDraft?.statusNote ?: "") }
    var hasSchedule by remember { mutableStateOf(initialDraft?.hasUpdateSchedule ?: true) }
    var intervalType by remember {
        mutableStateOf(initialDraft?.updateIntervalType ?: UpdateIntervalType.THREE_DAYS)
    }
    var trackingStartDate by remember {
        mutableStateOf(initialDraft?.trackingStartDate ?: System.currentTimeMillis())
    }
    var manualUpdateDate by remember { mutableStateOf(initialDraft?.manualUpdateDate) }

    var showPublishDatePicker by remember { mutableStateOf(false) }
    var showManualDatePicker by remember { mutableStateOf(false) }
    var statusExpanded by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            SecureImageStorage.saveFromUri(context, uri, "app")?.let {
                appImagePath = it
            }
        }
    }

    if (showPublishDatePicker) {
        ArabicDatePickerDialog(
            initialMillis = publishDate,
            onDateSelected = { publishDate = it },
            onDismiss = { showPublishDatePicker = false }
        )
    }

    if (showManualDatePicker) {
        ArabicDatePickerDialog(
            initialMillis = manualUpdateDate,
            onDateSelected = { manualUpdateDate = it },
            onDismiss = { showManualDatePicker = false }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Clear Header with Prominent Close Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (initialDraft == null) "إضافة تطبيق جديد" else "تعديل بيانات التطبيق",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // App Icon Card
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .clickable {
                                        imagePicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                val path = appImagePath
                                if (!path.isNullOrBlank() && File(path).exists()) {
                                    Image(
                                        painter = rememberAsyncImagePainter(File(path)),
                                        contentDescription = null,
                                        modifier = Modifier.size(64.dp),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = "اختر صورة التطبيق",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("صورة التطبيق (اختيارية)", style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = {
                                    imagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }) {
                                    Text("اختيار من المعرض")
                                }
                            }
                            if (appImagePath != null) {
                                IconButton(onClick = { appImagePath = null }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "إزالة")
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = appName,
                        onValueChange = {
                            appName = it
                            nameError = false
                        },
                        label = { Text("اسم التطبيق المنشور *") },
                        isError = nameError,
                        supportingText = if (nameError) {
                            { Text("يرجى إدخال اسم التطبيق") }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = appUrl,
                        onValueChange = { appUrl = it },
                        label = { Text("رابط التطبيق على Google Play (اختياري)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = { showPublishDatePicker = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("تاريخ النشر: ${DateUtils.formatDate(publishDate)}")
                    }

                    ExposedDropdownMenuBox(
                        expanded = statusExpanded,
                        onExpandedChange = { statusExpanded = !statusExpanded }
                    ) {
                        OutlinedTextField(
                            value = appStatus.labelAr,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("مرحلة / حالة التطبيق") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = statusExpanded,
                            onDismissRequest = { statusExpanded = false }
                        ) {
                            AppStatus.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.labelAr) },
                                    onClick = {
                                        appStatus = st
                                        statusExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    if (appStatus == AppStatus.UNPUBLISHED ||
                        appStatus == AppStatus.DELETED ||
                        appStatus == AppStatus.REMOVED_BY_GOOGLE ||
                        appStatus == AppStatus.REJECTED
                    ) {
                        OutlinedTextField(
                            value = statusNote,
                            onValueChange = { statusNote = it },
                            label = { Text("سبب / ملاحظة (${appStatus.labelAr})") },
                            minLines = 2,
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("تفعيل تنبيه موعد التحديث", style = MaterialTheme.typography.titleMedium)
                                Switch(checked = hasSchedule, onCheckedChange = { hasSchedule = it })
                            }

                            if (hasSchedule) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    UpdateIntervalType.entries.forEach { option ->
                                        SoftFilterChip(
                                            selected = intervalType == option,
                                            onClick = {
                                                intervalType = option
                                                if (option == UpdateIntervalType.MANUAL && manualUpdateDate == null) {
                                                    showManualDatePicker = true
                                                }
                                            },
                                            label = { Text(option.labelAr) }
                                        )
                                    }
                                }

                                if (intervalType == UpdateIntervalType.MANUAL) {
                                    OutlinedButton(
                                        onClick = { showManualDatePicker = true },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Schedule, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("الموعد اليدوي: ${DateUtils.formatDate(manualUpdateDate)}")
                                    }
                                } else {
                                    val previewDate = DateUtils.calculateNextUpdateDate(
                                        intervalType,
                                        trackingStartDate,
                                        manualUpdateDate
                                    )
                                    Text(
                                        text = "موعد التحديث القادم: ${DateUtils.formatDate(previewDate)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("إغلاق")
                    }
                    Button(
                        onClick = {
                            if (appName.isBlank()) {
                                nameError = true
                                return@Button
                            }
                            onSave(
                                AppDraft(
                                    id = initialDraft?.id ?: 0L,
                                    appName = appName.trim(),
                                    appImagePath = appImagePath,
                                    appUrl = appUrl.trim(),
                                    publishDate = publishDate,
                                    lastUpdatedAt = initialDraft?.lastUpdatedAt,
                                    appStatus = appStatus,
                                    statusNote = statusNote.trim(),
                                    updateIntervalType = intervalType,
                                    trackingStartDate = trackingStartDate,
                                    manualUpdateDate = manualUpdateDate,
                                    hasUpdateSchedule = hasSchedule
                                )
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text("حفظ التطبيق")
                    }
                }
            }
        }
    }
}
