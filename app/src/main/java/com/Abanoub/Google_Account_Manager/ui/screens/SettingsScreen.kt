package com.Abanoub.Google_Account_Manager.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.Abanoub.Google_Account_Manager.BuildConfig
import com.Abanoub.Google_Account_Manager.data.preferences.ThemeMode
import com.Abanoub.Google_Account_Manager.ui.components.SoftFilterChip
import com.Abanoub.Google_Account_Manager.ui.theme.StatusDanger
import com.Abanoub.Google_Account_Manager.ui.theme.StatusInfo
import com.Abanoub.Google_Account_Manager.ui.theme.StatusSuccess
import com.Abanoub.Google_Account_Manager.ui.theme.StatusWarning
import com.Abanoub.Google_Account_Manager.ui.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel
) {
    val settings by viewModel.settings.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showPinDialog by remember { mutableStateOf(false) }
    var showBackupPassDialog by remember { mutableStateOf<Boolean?>(null) }
    var pendingBackupUri by remember { mutableStateOf<Uri?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            snackbarHostState.showSnackbar(statusMessage!!)
            viewModel.clearMessage()
        }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            pendingBackupUri = uri
            showBackupPassDialog = true
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingBackupUri = uri
            showBackupPassDialog = false
        }
    }

    if (showPinDialog) {
        var newPin by remember { mutableStateOf("") }
        ModernSettingsDialog(
            onDismiss = { showPinDialog = false },
            icon = Icons.Rounded.Lock,
            iconTint = MaterialTheme.colorScheme.primary,
            title = "تعيين رمز PIN",
            subtitle = "أدخل رمزاً مكوناً من 4 إلى 6 أرقام لحماية التطبيق"
        ) {
            OutlinedTextField(
                value = newPin,
                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPin = it },
                label = { Text("رمز PIN الجديد") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showPinDialog = false },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("إلغاء") }
                Button(
                    onClick = {
                        viewModel.setPin(newPin)
                        showPinDialog = false
                    },
                    enabled = newPin.length >= 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("حفظ الرمز") }
            }
        }
    }

    if (showBackupPassDialog != null && pendingBackupUri != null) {
        val isExport = showBackupPassDialog == true
        var passphrase by remember { mutableStateOf("") }
        var confirmPassphrase by remember { mutableStateOf("") }
        var showPassword by remember { mutableStateOf(false) }
        val mismatch = isExport && confirmPassphrase.isNotEmpty() && passphrase != confirmPassphrase
        val canSubmit = passphrase.length >= 4 && (!isExport || passphrase == confirmPassphrase)

        ModernSettingsDialog(
            onDismiss = { showBackupPassDialog = null },
            icon = if (isExport) Icons.Rounded.Backup else Icons.Rounded.Restore,
            iconTint = if (isExport) MaterialTheme.colorScheme.primary else StatusSuccess,
            title = if (isExport) "تشفير النسخة الاحتياطية" else "استعادة النسخة الاحتياطية",
            subtitle = if (isExport) {
                "أنشئ كلمة مرور قوية لحماية جميع الحسابات والأرباح والصور (4 أحرف على الأقل)"
            } else {
                "أدخل كلمة المرور المستخدمة عند إنشاء ملف النسخة الاحتياطية"
            }
        ) {
            OutlinedTextField(
                value = passphrase,
                onValueChange = { passphrase = it },
                label = { Text("كلمة المرور") },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null
                        )
                    }
                },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (isExport) {
                OutlinedTextField(
                    value = confirmPassphrase,
                    onValueChange = { confirmPassphrase = it },
                    label = { Text("تأكيد كلمة المرور") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    isError = mismatch,
                    supportingText = if (mismatch) {
                        { Text("كلمتا المرور غير متطابقتين") }
                    } else null,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showBackupPassDialog = null },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("إلغاء") }
                Button(
                    onClick = {
                        val uri = pendingBackupUri!!
                        if (isExport) viewModel.exportBackup(uri, passphrase)
                        else viewModel.restoreBackup(uri, passphrase)
                        showBackupPassDialog = null
                        pendingBackupUri = null
                    },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) { Text(if (isExport) "تشفير وحفظ" else "استعادة الآن") }
            }
        }
    }

    if (showClearConfirm) {
        ModernSettingsDialog(
            onDismiss = { showClearConfirm = false },
            icon = Icons.Rounded.WarningAmber,
            iconTint = StatusDanger,
            title = "حذف جميع البيانات",
            subtitle = "هذا الإجراء نهائي ولا يمكن التراجع عنه"
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = StatusDanger.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "سيتم حذف جميع الحسابات، التطبيقات، المعاملات المالية والأرباح، سجلات الاختبار، والإشعارات والصور المحفوظة نهائياً.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusDanger,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showClearConfirm = false },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("إلغاء") }
                Button(
                    onClick = {
                        showClearConfirm = false
                        viewModel.clearAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusDanger),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("حذف الكل نهائياً") }
            }
        }
    }

    if (showAboutDialog) {
        ModernSettingsDialog(
            onDismiss = { showAboutDialog = false },
            icon = Icons.Rounded.Apps,
            iconTint = MaterialTheme.colorScheme.primary,
            title = "حساباتي",
            subtitle = "Play Console Manager"
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "الإصدار ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "تطبيق شخصي آمن لإدارة حسابات Google Play Console، متابعة التطبيقات، إدارة اختبارات الـ 14 يوماً المغلقة، جدولة التحديثات، تتبع المصروفات وصافي الأرباح، والنسخ الاحتياطي المشفر والطباعة المباشرة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Button(
                onClick = { showAboutDialog = false },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) { Text("إغلاق") }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        "الإعدادات",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "تخصيص المظهر، الأمان، النسخ الاحتياطي والتصدير",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Theme Section
            item {
                SectionTitle("المظهر والتخصيص")
                Spacer(Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SoftIconBadge(Icons.Rounded.DarkMode, StatusInfo)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("وضع العرض", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "اختر الوضع الفاتح أو الداكن أو التلقائي",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val shortLabel = when (mode) {
                                    ThemeMode.SYSTEM -> "تلقائي"
                                    ThemeMode.LIGHT -> "فاتح"
                                    ThemeMode.DARK -> "داكن"
                                }
                                SoftFilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    label = { Text(shortLabel) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Security & Notifications Section
            item {
                SectionTitle("الأمان والتنبيهات")
                Spacer(Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                SoftIconBadge(Icons.Rounded.Lock, StatusWarning)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("قفل التطبيق برمز PIN", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "حماية البيانات عند فتح التطبيق",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = settings.appLockEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) showPinDialog = true else viewModel.disableAppLock()
                                }
                            )
                        }

                        if (settings.appLockEnabled) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    SoftIconBadge(Icons.Rounded.Fingerprint, StatusSuccess)
                                    Spacer(Modifier.width(12.dp))
                                    Text("فتح التطبيق ببصمة الإصبع", style = MaterialTheme.typography.titleMedium)
                                }
                                Switch(
                                    checked = settings.biometricEnabled,
                                    onCheckedChange = viewModel::setBiometricEnabled
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                SoftIconBadge(Icons.Rounded.Notifications, StatusInfo)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("تفعيل الإشعارات", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "تنبيهات التحديثات واختبار 14 يوماً",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = settings.notificationsEnabled,
                                onCheckedChange = viewModel::setNotificationsEnabled
                            )
                        }
                    }
                }
            }

            // Backup & Export Section
            item {
                SectionTitle("النسخ الاحتياطي والتصدير")
                Spacer(Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Backup,
                            accent = StatusInfo,
                            title = "إنشاء نسخة احتياطية مشفرة",
                            subtitle = "حفظ جميع الحسابات والتطبيقات والصور في ملف آمن",
                            onClick = {
                                createBackupLauncher.launch("Hisabati_Backup_${System.currentTimeMillis()}.gambak")
                            }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsActionRow(
                            icon = Icons.Rounded.Restore,
                            accent = StatusSuccess,
                            title = "استعادة نسخة احتياطية مشفرة",
                            subtitle = "استيراد البيانات من ملف .gambak",
                            onClick = { openBackupLauncher.launch(arrayOf("*/*")) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsActionRow(
                            icon = Icons.Rounded.TableChart,
                            accent = Color(0xFF0F766E),
                            title = "تصدير إلى Excel (.xlsx)",
                            subtitle = "جدول منسق بالكامل شامل كلمات المرور والتطبيقات",
                            onClick = viewModel::exportExcel
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsActionRow(
                            icon = Icons.Rounded.PictureAsPdf,
                            accent = StatusWarning,
                            title = "تصدير إلى PDF",
                            subtitle = "تقرير منسق بالكامل شامل كلمات المرور والأرباح",
                            onClick = viewModel::exportPdf
                        )
                    }
                }
            }

            // System & Danger Zone
            item {
                SectionTitle("النظام والبيانات")
                Spacer(Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Info,
                            accent = StatusInfo,
                            title = "معلومات عن التطبيق",
                            subtitle = "الإصدار ${BuildConfig.VERSION_NAME} • حساباتي",
                            onClick = { showAboutDialog = true }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsActionRow(
                            icon = Icons.Rounded.DeleteForever,
                            accent = StatusDanger,
                            title = "حذف جميع البيانات",
                            subtitle = "مسح قاعدة البيانات والصور نهائياً",
                            isDanger = true,
                            onClick = { showClearConfirm = true }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SoftIconBadge(icon: ImageVector, color: Color) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    isDanger: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SoftIconBadge(icon, accent)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isDanger) StatusDanger else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronLeft,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ModernSettingsDialog(
    onDismiss: () -> Unit,
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                content()
            }
        }
    }
}
