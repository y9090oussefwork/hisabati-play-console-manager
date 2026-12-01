package com.Abanoub.Google_Account_Manager.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountType
import com.Abanoub.Google_Account_Manager.data.local.entity.AppStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.TestStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.TransactionCategory
import com.Abanoub.Google_Account_Manager.data.local.entity.TransactionType
import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateIntervalType
import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateScheduleEntity
import com.Abanoub.Google_Account_Manager.data.repository.AppDraft
import com.Abanoub.Google_Account_Manager.ui.components.AppEditorDialog
import com.Abanoub.Google_Account_Manager.ui.components.FilterDropdownColumn
import com.Abanoub.Google_Account_Manager.ui.components.PostponeDurationDialog
import com.Abanoub.Google_Account_Manager.ui.components.StatusChip
import com.Abanoub.Google_Account_Manager.ui.components.TransactionEditorDialog
import com.Abanoub.Google_Account_Manager.ui.components.appStatusDotColor
import com.Abanoub.Google_Account_Manager.ui.theme.StatusDanger
import com.Abanoub.Google_Account_Manager.ui.theme.StatusInfo
import com.Abanoub.Google_Account_Manager.ui.theme.StatusSuccess
import com.Abanoub.Google_Account_Manager.ui.theme.StatusWarning
import com.Abanoub.Google_Account_Manager.ui.viewmodel.AccountDetailViewModel
import com.Abanoub.Google_Account_Manager.util.DateUtils
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AccountDetailScreen(
    viewModel: AccountDetailViewModel,
    onBack: () -> Unit,
    onEditAccount: (Long) -> Unit,
    onOpenAccountSettings: (Long) -> Unit
) {
    val details by viewModel.accountDetails.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var restartTestTarget by remember { mutableStateOf<Pair<Long?, String>?>(null) }
    var showAddAppDialog by remember { mutableStateOf(false) }
    var editingAppDraft by remember { mutableStateOf<AppDraft?>(null) }
    var postponeTarget by remember { mutableStateOf<UpdateScheduleEntity?>(null) }
    var showTransactionDialog by remember { mutableStateOf(false) }

    var showAppFilterPanel by remember { mutableStateOf(false) }
    var appFilterQuery by remember { mutableStateOf("") }
    var selectedAppStatusFilter by remember { mutableStateOf<AppStatus?>(null) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("تأكيد حذف الحساب") },
            text = { Text("هل أنت متأكد من حذف هذا الحساب وجميع التطبيقات وسجل الاختبارات المرتبطة به؟ لا يمكن التراجع عن هذه العملية.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteAccount(onBack)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C))
                ) {
                    Text("حذف نهائي")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("إلغاء") }
            }
        )
    }

    if (showAddAppDialog) {
        AppEditorDialog(
            initialDraft = editingAppDraft,
            onSave = { draft ->
                viewModel.addOrUpdateApp(draft)
                showAddAppDialog = false
                editingAppDraft = null
            },
            onDismiss = {
                showAddAppDialog = false
                editingAppDraft = null
            }
        )
    }

    if (postponeTarget != null) {
        PostponeDurationDialog(
            initialDateMillis = postponeTarget!!.nextUpdateDate,
            onDateSelected = { newDate ->
                viewModel.postponeUpdate(postponeTarget!!, newDate)
                scope.launch { snackbarHostState.showSnackbar("تم تأجيل موعد التحديث بنجاح") }
            },
            onDismiss = { postponeTarget = null }
        )
    }

    if (showTransactionDialog) {
        TransactionEditorDialog(
            onSave = { category, amount, qty, notes ->
                viewModel.addTransaction(category, amount, qty, notes)
            },
            onDismiss = { showTransactionDialog = false }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                }
                Text(
                    text = "تفاصيل الحساب",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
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
        val latestTest = item.latestTestSession
        val testStatus = latestTest?.let {
            runCatching { TestStatus.valueOf(it.status) }.getOrDefault(TestStatus.NOT_STARTED)
        } ?: TestStatus.NOT_STARTED

        if (restartTestTarget != null) {
            val (targetAppId, targetAppName) = restartTestTarget!!
            AlertDialog(
                onDismissRequest = { restartTestTarget = null },
                title = { Text("تنبيه إعادة الاختبار") },
                text = {
                    Text(
                        "لم تنتهِ مدة الـ 14 يوماً بعد. عند الضغط على موافق سوف يُعاد الاختبار ويبدأ وقت جديد (14 يوماً) من الآن. هل تريد المتابعة؟"
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        restartTestTarget = null
                        viewModel.startFourteenDayTest(
                            appId = targetAppId,
                            appName = targetAppName
                        )
                    }) { Text("موافق") }
                },
                dismissButton = {
                    TextButton(onClick = { restartTestTarget = null }) { Text("رفض") }
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Minimal Account Identity Strip (Logo + Owner + Developer + Settings Gear)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenAccountSettings(acc.id) },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!acc.developerImagePath.isNullOrBlank() && File(acc.developerImagePath).exists()) {
                            Image(
                                painter = rememberAsyncImagePainter(File(acc.developerImagePath)),
                                contentDescription = null,
                                modifier = Modifier.size(50.dp),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                Icons.Rounded.DeveloperMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = acc.ownerName.ifBlank { acc.email.ifBlank { "حساب بدون اسم" } },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "المطور: ${acc.developerName.ifBlank { "غير محدد" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onEditAccount(acc.id) }) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "تعديل الحساب",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "حذف الحساب",
                                tint = Color(0xFFB91C1C)
                            )
                        }
                        IconButton(onClick = { onOpenAccountSettings(acc.id) }) {
                            Icon(
                                Icons.Rounded.Settings,
                                contentDescription = "إعدادات وبيانات الحساب",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Financial & Expenses Management Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("المصروفات والأرباح", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        FilledTonalButton(onClick = { showTransactionDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إضافة")
                        }
                    }

                    val isProfit = item.netProfit >= 0.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("المصروفات", style = MaterialTheme.typography.labelMedium)
                            Text(
                                "%.2f".format(item.totalExpenses),
                                style = MaterialTheme.typography.titleMedium,
                                color = StatusDanger
                            )
                        }
                        Column {
                            Text("الدخل", style = MaterialTheme.typography.labelMedium)
                            Text(
                                "%.2f".format(item.totalIncome),
                                style = MaterialTheme.typography.titleMedium,
                                color = StatusSuccess
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("الصافي", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = (if (isProfit) "+" else "") + "%.2f".format(item.netProfit),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isProfit) StatusSuccess else StatusDanger
                            )
                        }
                    }

                    item.transactions.forEach { tx ->
                        val cat = runCatching { TransactionCategory.valueOf(tx.category).labelAr }
                            .getOrDefault(tx.category)
                        val isExp = tx.type == TransactionType.EXPENSE.name
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (tx.quantity > 1) "$cat (${tx.quantity} مرات)" else cat,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${DateUtils.formatDate(tx.date)}${if (tx.notes.isNotBlank()) " • ${tx.notes}" else ""}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = (if (isExp) "-" else "+") + "%.2f".format(tx.amount),
                                    color = if (isExp) StatusDanger else StatusSuccess,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { viewModel.deleteTransaction(tx) }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "حذف",
                                        modifier = Modifier.size(18.dp),
                                        tint = Color(0xFFB91C1C)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compact Expandable 14-Day Closed Test Management Card
            val testingApps = item.apps.filter { it.app.appStatus == AppStatus.CLOSED_TEST.name }
            val showTestCard = accountType == AccountType.NEW ||
                testStatus == TestStatus.IN_PROGRESS ||
                testingApps.isNotEmpty()
            if (showTestCard) {
                var testCardExpanded by remember { mutableStateOf(false) }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { testCardExpanded = !testCardExpanded }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "إدارة الاختبار المغلق (14 يوماً)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (testingApps.isNotEmpty()) {
                                        "عدد التطبيقات قيد الاختبار: ${testingApps.size}"
                                    } else {
                                        "لا توجد تطبيقات في الاختبار حالياً"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (testingApps.isNotEmpty()) StatusWarning
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (testingApps.isNotEmpty()) {
                                    StatusChip(
                                        text = "${testingApps.size} قيد الاختبار",
                                        color = StatusWarning
                                    )
                                }
                                IconButton(onClick = { testCardExpanded = !testCardExpanded }) {
                                    Icon(
                                        imageVector = if (testCardExpanded) Icons.Rounded.KeyboardArrowUp
                                        else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "عرض تطبيقات الاختبار"
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = testCardExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (testingApps.isEmpty()) {
                                    val linkedApp = item.apps.firstOrNull()?.app
                                    Button(
                                        onClick = {
                                            if (testStatus == TestStatus.IN_PROGRESS) {
                                                restartTestTarget = linkedApp?.id to (linkedApp?.appName ?: "")
                                            } else {
                                                viewModel.startFourteenDayTest(
                                                    appId = linkedApp?.id,
                                                    appName = linkedApp?.appName ?: ""
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = if (testStatus == TestStatus.NOT_STARTED) Icons.Rounded.PlayArrow
                                            else Icons.Rounded.Replay,
                                            contentDescription = null
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (testStatus == TestStatus.NOT_STARTED) "بدء الاختبار"
                                            else "إعادة الاختبار (14 يوماً)"
                                        )
                                    }
                                } else {
                                    testingApps.forEach { appWithSchedule ->
                                        val app = appWithSchedule.app
                                        val session = item.testSessions
                                            .filter { it.appId == app.id }
                                            .maxByOrNull { it.createdAt }
                                        val sStatus = session?.let {
                                            runCatching { TestStatus.valueOf(it.status) }.getOrDefault(TestStatus.NOT_STARTED)
                                        } ?: TestStatus.NOT_STARTED

                                        Card(
                                            shape = RoundedCornerShape(14.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = app.appName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (session != null) {
                                                    val rem = DateUtils.calculateRemainingDays(session.endDate)
                                                    val prog = ((14 - rem).coerceIn(0, 14)) / 14f
                                                    LinearProgressIndicator(
                                                        progress = { prog },
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(6.dp)
                                                            .clip(RoundedCornerShape(3.dp))
                                                    )
                                                    Text(
                                                        text = "المتبقي: $rem يوم • البدء: ${DateUtils.formatDate(session.startDate)} • الانتهاء: ${DateUtils.formatDate(session.endDate)}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                FilledTonalButton(
                                                    onClick = {
                                                        if (sStatus == TestStatus.IN_PROGRESS && session != null) {
                                                            restartTestTarget = app.id to app.appName
                                                        } else {
                                                            viewModel.startFourteenDayTest(app.id, app.appName)
                                                        }
                                                    },
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Icon(
                                                        imageVector = if (session == null) Icons.Rounded.PlayArrow else Icons.Rounded.Replay,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(if (session == null) "بدء الاختبار (14 يوماً)" else "إعادة الاختبار")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Apps Header + Add App + Filter/Search Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "التطبيقات (${item.apps.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = { showAppFilterPanel = !showAppFilterPanel }) {
                        Icon(
                            Icons.Rounded.FilterList,
                            contentDescription = "بحث وتصفية التطبيقات",
                            tint = if (showAppFilterPanel || selectedAppStatusFilter != null || appFilterQuery.isNotBlank()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                    FilledTonalButton(onClick = {
                        editingAppDraft = null
                        showAddAppDialog = true
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إضافة تطبيق")
                    }
                }
            }

            AnimatedVisibility(visible = showAppFilterPanel) {
                val hasActiveAppFilter = selectedAppStatusFilter != null || appFilterQuery.isNotBlank()
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FilterList,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "تصفية التطبيقات",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (selectedAppStatusFilter != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "1 نشط",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            if (hasActiveAppFilter) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            selectedAppStatusFilter = null
                                            appFilterQuery = ""
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Clear,
                                            contentDescription = null,
                                            tint = StatusDanger,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "إعادة ضبط",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = StatusDanger
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            OutlinedTextField(
                                value = appFilterQuery,
                                onValueChange = { appFilterQuery = it },
                                placeholder = {
                                    Text(
                                        text = "ابحث باسم التطبيق...",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = if (appFilterQuery.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { appFilterQuery = "" }) {
                                            Icon(
                                                Icons.Rounded.Clear,
                                                contentDescription = "مسح البحث",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                } else null,
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1.35f)
                            )

                            FilterDropdownColumn(
                                title = "حالة التطبيق",
                                selectedOption = selectedAppStatusFilter,
                                selectedLabel = selectedAppStatusFilter?.labelAr ?: "الكل",
                                options = listOf<AppStatus?>(null) + AppStatus.entries,
                                optionLabel = { it?.labelAr ?: "الكل" },
                                optionDotColor = ::appStatusDotColor,
                                isActive = selectedAppStatusFilter != null,
                                onSelect = { selectedAppStatusFilter = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            val visibleApps = remember(item.apps, selectedAppStatusFilter, appFilterQuery) {
                val q = appFilterQuery.trim().lowercase()
                item.apps.filter { aws ->
                    val app = aws.app
                    val st = runCatching { AppStatus.valueOf(app.appStatus) }
                        .getOrDefault(AppStatus.CLOSED_TEST)
                    val matchesStatus = selectedAppStatusFilter == null || st == selectedAppStatusFilter
                    val matchesQuery = q.isEmpty() ||
                        app.appName.lowercase().contains(q) ||
                        st.labelAr.lowercase().contains(q)
                    matchesStatus && matchesQuery
                }
            }

            if (visibleApps.isEmpty()) {
                Text(
                    text = "لا توجد تطبيقات مطابقة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                visibleApps.forEach { appWithSchedule ->
                    val app = appWithSchedule.app
                    val schedule = appWithSchedule.activeSchedule
                    val appStatus = runCatching { AppStatus.valueOf(app.appStatus) }
                        .getOrDefault(AppStatus.CLOSED_TEST)
                    val appTestSession = item.testSessions
                        .filter { it.appId == app.id }
                        .maxByOrNull { it.createdAt }
                    val isAppInClosedTest = appStatus == AppStatus.CLOSED_TEST
                    val appTestStatus = if (isAppInClosedTest) {
                        appTestSession?.let {
                            runCatching { TestStatus.valueOf(it.status) }.getOrDefault(TestStatus.NOT_STARTED)
                        } ?: TestStatus.IN_PROGRESS
                    } else {
                        TestStatus.NOT_STARTED
                    }
                    var expanded by remember(app.id) { mutableStateOf(false) }

                    val isRemovedByGoogle = appStatus == AppStatus.REMOVED_BY_GOOGLE
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isRemovedByGoogle) {
                                StatusDanger.copy(alpha = 0.12f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expanded = !expanded }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (!app.appImagePath.isNullOrBlank() && File(app.appImagePath).exists()) {
                                    Image(
                                        painter = rememberAsyncImagePainter(File(app.appImagePath)),
                                        contentDescription = app.appName,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = appStatus.labelAr,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = when (appStatus) {
                                                AppStatus.PUBLISHED -> StatusSuccess
                                                AppStatus.CLOSED_TEST, AppStatus.IN_REVIEW, AppStatus.PRODUCTION -> StatusWarning
                                                AppStatus.REMOVED_BY_GOOGLE, AppStatus.DELETED, AppStatus.REJECTED -> StatusDanger
                                                else -> StatusInfo
                                            },
                                            fontWeight = if (isRemovedByGoogle) FontWeight.Bold else FontWeight.Normal
                                        )
                                        if (isAppInClosedTest && appTestStatus == TestStatus.IN_PROGRESS) {
                                            val daysLeft = appTestSession?.let {
                                                DateUtils.calculateRemainingDays(it.endDate)
                                            } ?: 14
                                            StatusChip(
                                                text = "قيد الاختبار • $daysLeft يوم",
                                                color = StatusWarning
                                            )
                                        }
                                        if (schedule != null) {
                                            Text(
                                                text = "• التحديث: ${DateUtils.formatDate(schedule.nextUpdateDate)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = { expanded = !expanded }) {
                                    Icon(
                                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp
                                        else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "توسيع"
                                    )
                                }
                            }

                            AnimatedVisibility(visible = expanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "تاريخ النشر: ${DateUtils.formatDate(app.publishDate)} • آخر تحديث: ${DateUtils.formatDate(app.lastUpdatedAt)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (app.statusNote.isNotBlank()) {
                                        Text(
                                            text = "سبب الحالة: ${app.statusNote}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isRemovedByGoogle) StatusDanger else MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    if (isAppInClosedTest && appTestSession != null) {
                                        val rem = DateUtils.calculateRemainingDays(appTestSession.endDate)
                                        val prog = ((14 - rem).coerceIn(0, 14)) / 14f
                                        LinearProgressIndicator(
                                            progress = { prog },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                        )
                                        Text(
                                            text = if (appTestStatus == TestStatus.IN_PROGRESS) {
                                                "اختبار التطبيق: متبقي $rem يوم (ينتهي ${DateUtils.formatDate(appTestSession.endDate)})"
                                            } else {
                                                "اكتمل اختبار الـ 14 يوماً لهذا التطبيق"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = StatusWarning
                                        )
                                    }

                                    if (isAppInClosedTest) {
                                        FilledTonalButton(
                                            onClick = {
                                                if (appTestStatus == TestStatus.IN_PROGRESS && appTestSession != null) {
                                                    restartTestTarget = app.id to app.appName
                                                } else {
                                                    viewModel.startFourteenDayTest(app.id, app.appName)
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (appTestSession == null) "بدء الاختبار (14 يوماً)" else "إعادة الاختبار")
                                        }
                                    }

                                    if (schedule != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { postponeTarget = schedule },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("تأجيل الموعد", maxLines = 1)
                                            }
                                            FilledTonalButton(
                                                onClick = { viewModel.markUpdateDone(schedule) },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("تم التحديث", maxLines = 1)
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (app.appUrl.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(
                                                            Intent(Intent.ACTION_VIEW, Uri.parse(app.appUrl))
                                                        )
                                                    }
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("فتح الرابط", maxLines = 1)
                                            }
                                        } else {
                                            Spacer(Modifier.weight(1f))
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                editingAppDraft = AppDraft(
                                                    id = app.id,
                                                    appName = app.appName,
                                                    appImagePath = app.appImagePath,
                                                    appUrl = app.appUrl,
                                                    publishDate = app.publishDate,
                                                    lastUpdatedAt = app.lastUpdatedAt,
                                                    appStatus = appStatus,
                                                    statusNote = app.statusNote,
                                                    updateIntervalType = schedule?.let {
                                                        runCatching { UpdateIntervalType.valueOf(it.intervalType) }
                                                            .getOrDefault(UpdateIntervalType.THREE_DAYS)
                                                    } ?: UpdateIntervalType.THREE_DAYS,
                                                    trackingStartDate = schedule?.trackingStartDate ?: System.currentTimeMillis(),
                                                    manualUpdateDate = schedule?.nextUpdateDate,
                                                    hasUpdateSchedule = schedule != null
                                                )
                                                showAddAppDialog = true
                                            },
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("تعديل")
                                        }
                                        IconButton(onClick = { viewModel.deleteApp(app) }) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = "حذف",
                                                tint = Color(0xFFB91C1C)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
