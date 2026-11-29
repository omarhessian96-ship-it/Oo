package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Loyalty
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.AppRole
import com.example.data.model.Branch
import com.example.data.model.CustomerMembership
import com.example.qr.QrCodeUtils
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.ForestGreenLight
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldBright
import com.example.ui.theme.LuxuryGoldContainer
import com.example.ui.theme.SoftSand
import java.util.concurrent.Executors

fun parseHexColor(hex: String?, fallback: Color): Color {
    return try {
        if (hex.isNullOrBlank()) fallback else Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

@Composable
fun MonaasbaTopHeader(
    language: AppLanguage,
    role: AppRole,
    userName: String,
    onRoleSelected: (AppRole) -> Unit,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = language == AppLanguage.AR
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(ForestGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Loyalty,
                            contentDescription = null,
                            tint = LuxuryGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isAr) "مناسبة" else "MONAASBA",
                            style = MaterialTheme.typography.titleMedium,
                            color = ForestGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = userName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = onToggleLanguage,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("header_language_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = if (isAr) "تغيير اللغة" else "Toggle Language",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "EN" else "عربي")
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = if (isAr) "تسجيل الخروج" else "Sign Out",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Role switcher pill (Customer Experience vs Merchant Dashboard)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SoftSand)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RolePillTab(
                    selected = role == AppRole.CUSTOMER,
                    label = if (isAr) "واجهة العميل" else "Customer Pass",
                    icon = Icons.Filled.Coffee,
                    onClick = { onRoleSelected(AppRole.CUSTOMER) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("role_customer_tab")
                )
                RolePillTab(
                    selected = role == AppRole.MERCHANT,
                    label = if (isAr) "لوحة التاجر" else "Merchant SaaS",
                    icon = Icons.Filled.Storefront,
                    onClick = { onRoleSelected(AppRole.MERCHANT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("role_merchant_tab")
                )
            }
        }
    }
}

@Composable
private fun RolePillTab(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) ForestGreen else Color.Transparent,
        shape = RoundedCornerShape(11.dp),
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) LuxuryGold else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) CrispWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DigitalLoyaltyCard(
    storeName: String,
    cardSubtitle: String,
    rewardTitle: String,
    stampsCount: Int,
    stampsRequired: Int,
    availableRewards: Int,
    primaryColorHex: String,
    accentColorHex: String,
    isArabic: Boolean,
    onShowQrClick: (() -> Unit)? = null,
    onRedeemClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val primary = parseHexColor(primaryColorHex, ForestGreen)
    val accent = parseHexColor(accentColorHex, LuxuryGold)
    val safeRequired = stampsRequired.coerceIn(1, 30)
    val safeStamps = stampsCount.coerceIn(0, safeRequired)
    val remaining = (safeRequired - safeStamps).coerceAtLeast(0)

    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(containerColor = primary),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(primary, ForestGreenDark.copy(alpha = 0.88f))
                    )
                )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_cafe_roknah),
                            contentDescription = storeName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.5.dp, accent, RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = storeName,
                                style = MaterialTheme.typography.titleLarge,
                                color = CrispWhite
                            )
                            Text(
                                text = cardSubtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = accent
                            )
                        }
                    }

                    if (onShowQrClick != null) {
                        Surface(
                            color = CrispWhite.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onShowQrClick)
                                .testTag("card_show_qr_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.QrCode2,
                                    contentDescription = if (isArabic) "عرض رمز QR" else "Show QR",
                                    tint = CrispWhite,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "$safeStamps / $safeRequired",
                        style = MaterialTheme.typography.displaySmall,
                        color = CrispWhite
                    )
                    Surface(
                        color = accent.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(50))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CardGiftcard,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = rewardTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = CrispWhite
                            )
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { safeStamps.toFloat() / safeRequired.toFloat() },
                    color = accent,
                    trackColor = CrispWhite.copy(alpha = 0.18f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )

                // Stamp seals grid
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (index in 1..safeRequired) {
                        val filled = index <= safeStamps
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) accent else CrispWhite.copy(alpha = 0.10f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (filled) accent else CrispWhite.copy(alpha = 0.32f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (filled) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = ForestGreenDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = index.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrispWhite.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = if (isArabic) {
                        if (remaining == 0) "مبارك! يمكنك استبدال مكافأتك الآن ($rewardTitle)"
                        else "فاضلك $remaining أختام لتحصل على $rewardTitle"
                    } else {
                        if (remaining == 0) "Congrats! Reward unlocked ($rewardTitle)"
                        else "$remaining more stamps to earn $rewardTitle"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrispWhite.copy(alpha = 0.9f)
                )

                if (availableRewards > 0 && onRedeemClick != null) {
                    Button(
                        onClick = onRedeemClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = ForestGreenDark
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("redeem_reward_button")
                    ) {
                        Icon(Icons.Filled.CardGiftcard, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isArabic) {
                                "لديك $availableRewards مكافأة متاحة — استبدل الآن"
                            } else {
                                "$availableRewards Reward Ready — Redeem"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QrDisplayDialog(
    title: String,
    subtitle: String,
    qrContent: String,
    isArabic: Boolean,
    onDismiss: () -> Unit
) {
    val qrBitmap = remember(qrContent) {
        QrCodeUtils.generateQrBitmap(qrContent, sizePx = 640)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CrispWhite,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = ForestGreen
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = if (isArabic) "إغلاق" else "Close"
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (qrBitmap != null) {
                    Box(
                        modifier = Modifier
                            .size(230.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(2.dp, LuxuryGold, RoundedCornerShape(20.dp))
                            .background(CrispWhite)
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = qrContent,
                            modifier = Modifier.size(200.dp)
                        )
                    }
                }
                Surface(
                    color = SoftSand,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = qrContent,
                        style = MaterialTheme.typography.labelMedium,
                        color = ForestGreen,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(if (isArabic) "تم" else "Done")
                }
            }
        }
    }
}

@Composable
fun QrScannerDialog(
    title: String,
    hint: String,
    quickTokens: List<Pair<String, String>>,
    isArabic: Boolean,
    onQrScanned: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var manualCode by remember { mutableStateOf("") }
    var useCamera by remember { mutableStateOf(hasCameraPermission) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        useCamera = granted
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CrispWhite,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = null,
                            tint = ForestGreen
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = ForestGreen
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (hasCameraPermission && useCamera) {
                    CameraQrPreviewBox(
                        onCodeDetected = { detected ->
                            onQrScanned(detected)
                            onDismiss()
                        }
                    )
                } else {
                    Surface(
                        color = SoftSand,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isArabic) {
                                    "يمكنك تفعيل الكاميرا للمسح المباشر أو اختيار رمز سريع للاختبار"
                                } else {
                                    "Enable camera for live QR scan or pick a quick code below"
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            OutlinedButton(
                                onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isArabic) "تفعيل الكاميرا" else "Enable Camera")
                            }
                        }
                    }
                }

                if (quickTokens.isNotEmpty()) {
                    Text(
                        text = if (isArabic) "مسح سريع لبطاقة مسجلة:" else "Quick Scan Registered Pass:",
                        style = MaterialTheme.typography.labelLarge,
                        color = ForestGreen
                    )
                    quickTokens.take(3).forEach { (label, token) ->
                        OutlinedButton(
                            onClick = {
                                onQrScanned(token)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_scan_option")
                        ) {
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = manualCode,
                    onValueChange = { manualCode = it },
                    label = { Text(if (isArabic) "أو أدخل كود QR يدوياً" else "Or enter QR code manually") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(if (isArabic) "إلغاء" else "Cancel")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (manualCode.isNotBlank()) {
                                onQrScanned(manualCode.trim())
                                onDismiss()
                            }
                        },
                        enabled = manualCode.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                    ) {
                        Text(if (isArabic) "تأكيد المسح" else "Confirm Scan")
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraQrPreviewBox(
    onCodeDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    var detectedOnce by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(2.dp, LuxuryGold, RoundedCornerShape(16.dp))
    ) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setTargetResolution(Size(640, 480))
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            if (!detectedOnce) {
                                val buffer = imageProxy.planes[0].buffer
                                val bytes = ByteArray(buffer.remaining())
                                buffer.get(bytes)
                                val decoded = QrCodeUtils.decodeYuvQr(
                                    yuvBytes = bytes,
                                    width = imageProxy.width,
                                    height = imageProxy.height
                                )
                                if (!decoded.isNullOrBlank()) {
                                    detectedOnce = true
                                    previewView.post { onCodeDetected(decoded) }
                                }
                            }
                            imageProxy.close()
                        }
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis
                        )
                    } catch (_: Exception) {
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.matchParentSize()
        )
    }
}

@Composable
fun BranchComparisonChart(
    branches: List<Branch>,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val maxVisits = (branches.maxOfOrNull { it.visitsCount } ?: 1).coerceAtLeast(1)
    Surface(
        color = CrispWhite,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isArabic) "أداء الفروع (الزيارات والتنبيهات)" else "Branch Performance (Visits & Alerts)",
                style = MaterialTheme.typography.titleMedium,
                color = ForestGreen
            )
            if (branches.isEmpty()) {
                Text(
                    text = if (isArabic) "لا توجد فروع بعد" else "No branches yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val barCount = branches.size
                    val slotWidth = size.width / barCount.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.28f).coerceIn(14f, 44f)
                    val chartHeight = size.height - 16f

                    branches.forEachIndexed { index, branch ->
                        val centerX = slotWidth * index + slotWidth / 2f
                        val visitRatio = branch.visitsCount.toFloat() / maxVisits.toFloat()
                        val alertRatio = branch.alertsSentCount.toFloat() / maxVisits.toFloat()

                        val visitH = (chartHeight * visitRatio).coerceAtLeast(8f)
                        val alertH = (chartHeight * alertRatio).coerceAtLeast(8f)

                        drawRoundRect(
                            color = ForestGreen,
                            topLeft = Offset(centerX - barWidth - 4f, size.height - visitH),
                            size = androidx.compose.ui.geometry.Size(barWidth, visitH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawRoundRect(
                            color = LuxuryGoldBright,
                            topLeft = Offset(centerX + 4f, size.height - alertH),
                            size = androidx.compose.ui.geometry.Size(barWidth, alertH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    branches.forEach { branch ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isArabic) branch.districtAr else branch.districtEn,
                                style = MaterialTheme.typography.labelMedium,
                                color = ForestGreen
                            )
                            Text(
                                text = "${branch.visitsCount} / ${branch.alertsSentCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(ForestGreen, if (isArabic) "زيارات مسجلة" else "Visits")
                    LegendDot(LuxuryGoldBright, if (isArabic) "تنبيهات جغرافية" else "Geofence Alerts")
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
