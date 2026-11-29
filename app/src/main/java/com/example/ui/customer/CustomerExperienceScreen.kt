package com.example.ui.customer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.Branch
import com.example.data.model.CustomerMembership
import com.example.data.model.OfferCampaign
import com.example.data.model.StampEvent
import com.example.data.model.Store
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.DigitalLoyaltyCard
import com.example.ui.components.QrDisplayDialog
import com.example.ui.components.QrScannerDialog
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldContainer
import com.example.ui.theme.SoftSand
import com.example.ui.theme.WarmBeige

@Composable
fun CustomerExperienceScreen(
    language: AppLanguage,
    userProfileState: UiState<UserProfile?>,
    membershipsState: UiState<List<CustomerMembership>>,
    activeStoresState: UiState<List<Store>>,
    activeBranchesState: UiState<List<Branch>>,
    activeOffersState: UiState<List<OfferCampaign>>,
    eventsState: UiState<List<StampEvent>>,
    geofenceArmed: Boolean,
    onShowCustomerQr: () -> Unit = {},
    onJoinStoreQr: (String) -> Unit,
    onRedeemReward: (CustomerMembership, Branch?) -> Unit,
    onUpdateMembershipAlerts: (CustomerMembership, Boolean, Boolean) -> Unit,
    onUpdateGlobalPrivacy: (Boolean, Boolean) -> Unit,
    onArmGeofences: (List<Branch>) -> Unit,
    onDisarmGeofences: () -> Unit,
    onSimulateProximity: (Branch, CustomerMembership?) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = language == AppLanguage.AR
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var activeQrMembership by remember { mutableStateOf<CustomerMembership?>(null) }
    var showJoinScanner by remember { mutableStateOf(false) }

    val memberships = (membershipsState as? UiState.Success)?.data.orEmpty()
    val stores = (activeStoresState as? UiState.Success)?.data.orEmpty()
    val branches = (activeBranchesState as? UiState.Success)?.data.orEmpty()
    val offers = (activeOffersState as? UiState.Success)?.data.orEmpty()
    val events = (eventsState as? UiState.Success)?.data.orEmpty()
    val profile = (userProfileState as? UiState.Success)?.data

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        val tabTitles = if (isAr) {
            listOf("كروتي", "الفروع والموقع", "العروض والسجل")
        } else {
            listOf("My Cards", "Nearby & Geo", "Offers & Log")
        }
        val tabIcons = listOf(
            Icons.Filled.CardGiftcard,
            Icons.Filled.LocationOn,
            Icons.Filled.LocalOffer
        )

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(containerColor = CrispWhite) {
                    tabTitles.forEachIndexed { index, title ->
                        NavigationRailItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(tabIcons[index], contentDescription = title) },
                            label = { Text(title) }
                        )
                    }
                }
            }

            Scaffold(
                containerColor = WarmBeige,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(containerColor = CrispWhite) {
                            tabTitles.forEachIndexed { index, title ->
                                NavigationBarItem(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    icon = { Icon(tabIcons[index], contentDescription = title) },
                                    label = { Text(title) },
                                    modifier = Modifier.testTag("customer_tab_$index")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (selectedTab) {
                        0 -> CustomerCardsTab(
                            isAr = isAr,
                            membershipsState = membershipsState,
                            branches = branches,
                            onShowQr = {
                                activeQrMembership = it
                                onShowCustomerQr()
                            },
                            onOpenJoinScanner = { showJoinScanner = true },
                            onRedeem = { mem -> onRedeemReward(mem, branches.firstOrNull()) },
                            onToggleCardAlerts = onUpdateMembershipAlerts
                        )
                        1 -> CustomerGeofencingTab(
                            isAr = isAr,
                            profile = profile,
                            branches = branches,
                            memberships = memberships,
                            geofenceArmed = geofenceArmed,
                            onUpdateGlobalPrivacy = onUpdateGlobalPrivacy,
                            onArmGeofences = onArmGeofences,
                            onDisarmGeofences = onDisarmGeofences,
                            onSimulateProximity = onSimulateProximity
                        )
                        else -> CustomerOffersAndHistoryTab(
                            isAr = isAr,
                            offers = offers,
                            events = events,
                            customerName = profile?.displayName ?: "أحمد"
                        )
                    }
                }
            }
        }
    }

    activeQrMembership?.let { mem ->
        QrDisplayDialog(
            title = if (isAr) mem.storeNameAr else mem.storeNameEn,
            subtitle = if (isAr) {
                "اعرض هذا الرمز للكاشير عند الدفع لإضافة ختمك الرقمي"
            } else {
                "Show this QR code to the cashier at checkout to collect your stamp"
            },
            qrContent = mem.qrToken,
            isArabic = isAr,
            onDismiss = { activeQrMembership = null }
        )
    }

    if (showJoinScanner) {
        val quickStores = stores.map { store ->
            val label = if (isAr) "انضم إلى ${store.nameAr}" else "Join ${store.nameEn}"
            label to "MONAASBA_STORE:${store.id}"
        }
        QrScannerDialog(
            title = if (isAr) "مسح QR للانضمام لمتجر" else "Scan Store QR to Join",
            hint = if (isAr) {
                "امسح رمز مناسبة الموجود داخل المتجر لإضافة كارت الولاء إلى محفظتك"
            } else {
                "Scan the in-store Monaasba QR code to add the loyalty card to your wallet"
            },
            quickTokens = quickStores,
            isArabic = isAr,
            onQrScanned = onJoinStoreQr,
            onDismiss = { showJoinScanner = false }
        )
    }
}

@Composable
private fun CustomerCardsTab(
    isAr: Boolean,
    membershipsState: UiState<List<CustomerMembership>>,
    branches: List<Branch>,
    onShowQr: (CustomerMembership) -> Unit,
    onOpenJoinScanner: () -> Unit,
    onRedeem: (CustomerMembership) -> Unit,
    onToggleCardAlerts: (CustomerMembership, Boolean, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAr) "محفظة الولاء الرقمية" else "My Loyalty Wallet",
                        style = MaterialTheme.typography.headlineSmall,
                        color = ForestGreen
                    )
                    Text(
                        text = if (isAr) "اجمع الأختام واستبدل مكافآتك بسهولة" else "Collect stamps & unlock instant rewards",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onOpenJoinScanner,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("customer_join_qr_button")
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAr) "انضم بـ QR" else "Join QR")
                }
            }
        }

        when (membershipsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ForestGreen)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = membershipsState.message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val list = membershipsState.data
                if (list.isEmpty()) {
                    item {
                        Surface(
                            color = CrispWhite,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.QrCode2,
                                    contentDescription = null,
                                    tint = ForestGreen,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = if (isAr) "لا توجد كروت ولاء بعد" else "No loyalty cards yet",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Button(
                                    onClick = onOpenJoinScanner,
                                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                                ) {
                                    Text(if (isAr) "امسح QR متجر الآن" else "Scan a Store QR")
                                }
                            }
                        }
                    }
                } else {
                    items(list, key = { it.id }) { mem ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DigitalLoyaltyCard(
                                storeName = if (isAr) mem.storeNameAr else mem.storeNameEn,
                                cardSubtitle = if (isAr) "كارت الولاء الرقمي • LOYALTY" else "DIGITAL LOYALTY PASS",
                                rewardTitle = if (isAr) mem.rewardTitleAr else mem.rewardTitleEn,
                                stampsCount = mem.stampsCount,
                                stampsRequired = mem.stampsRequired,
                                availableRewards = mem.availableRewards,
                                primaryColorHex = mem.primaryColorHex,
                                accentColorHex = mem.accentColorHex,
                                isArabic = isAr,
                                onShowQrClick = { onShowQr(mem) },
                                onRedeemClick = if (mem.availableRewards > 0) {
                                    { onRedeem(mem) }
                                } else null
                            )

                            Surface(
                                color = CrispWhite,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.NotificationsActive,
                                            contentDescription = null,
                                            tint = ForestGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isAr) "تنبيهات وعروض هذا الكارت" else "Card alerts & proximity offers",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    Switch(
                                        checked = mem.notificationsEnabled && mem.geofencingEnabled,
                                        onCheckedChange = { enabled ->
                                            onToggleCardAlerts(mem, enabled, enabled)
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = CrispWhite,
                                            checkedTrackColor = ForestGreen
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerGeofencingTab(
    isAr: Boolean,
    profile: UserProfile?,
    branches: List<Branch>,
    memberships: List<CustomerMembership>,
    geofenceArmed: Boolean,
    onUpdateGlobalPrivacy: (Boolean, Boolean) -> Unit,
    onArmGeofences: (List<Branch>) -> Unit,
    onDisarmGeofences: () -> Unit,
    onSimulateProximity: (Branch, CustomerMembership?) -> Unit
) {
    val context = LocalContext.current
    var hasLocation by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasNotification by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasLocation = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            hasLocation
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasNotification = results[Manifest.permission.POST_NOTIFICATIONS] == true || hasNotification
        }
        if (hasLocation) {
            onArmGeofences(branches)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                color = CrispWhite,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_geofence_radar),
                        contentDescription = "Geofencing Radar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isAr) "التنبيه الذكي بالقرب من الفروع" else "Smart Proximity Geofencing",
                            style = MaterialTheme.typography.titleLarge,
                            color = ForestGreen
                        )
                        Text(
                            text = if (isAr) {
                                "عند تفعيل الموقع والإشعارات بموافقتك، يصلك تذكير لطيف عند مرورك قرب أحد الفروع المشترك بها."
                            } else {
                                "With your consent, Monaasba alerts you with personalized offers when you pass near your favorite branches."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isAr) "الموافقة على التنبيهات التسويقية" else "Marketing Notifications Opt-in",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Switch(
                                checked = profile?.marketingOptIn ?: true,
                                onCheckedChange = { optIn ->
                                    onUpdateGlobalPrivacy(optIn, profile?.locationOptIn ?: true)
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isAr) "مشاركة الموقع للنطاق الجغرافي" else "Location Geofencing Consent",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Switch(
                                checked = profile?.locationOptIn ?: true,
                                onCheckedChange = { locIn ->
                                    onUpdateGlobalPrivacy(profile?.marketingOptIn ?: true, locIn)
                                    if (!locIn) onDisarmGeofences()
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen)
                            )
                        }

                        Button(
                            onClick = {
                                if (!hasLocation || !hasNotification) {
                                    val perms = mutableListOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        perms.add(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    permLauncher.launch(perms.toTypedArray())
                                } else if (geofenceArmed) {
                                    onDisarmGeofences()
                                } else {
                                    onArmGeofences(branches)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (geofenceArmed) LuxuryGold else ForestGreen,
                                contentColor = if (geofenceArmed) ForestGreen else CrispWhite
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("arm_geofence_button")
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    !hasLocation -> if (isAr) "تفعيل أذونات الموقع والإشعارات" else "Grant Location & Notification Access"
                                    geofenceArmed -> if (isAr) "التنبيه الجغرافي مفعّل (إيقاف مؤقت)" else "Geofencing Active (Pause)"
                                    else -> if (isAr) "تفعيل مراقبة الفروع القريبة" else "Activate Branch Geofences"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = if (isAr) "الفروع المتاحة والمحاكاة" else "Store Branches & Proximity Test",
                style = MaterialTheme.typography.titleMedium,
                color = ForestGreen
            )
        }

        items(branches, key = { it.id }) { branch ->
            val customerMem = memberships.firstOrNull { it.storeId == branch.storeId }
            val name = customerMem?.customerName ?: profile?.displayName ?: "أحمد"
            val previewMsg = (if (isAr) branch.proximityMessageAr else branch.proximityMessageEn)
                .replace("[اسم العميل]", name)
                .replace("[Customer]", name)

            Surface(
                color = CrispWhite,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) branch.nameAr else branch.nameEn,
                                style = MaterialTheme.typography.titleMedium,
                                color = ForestGreen
                            )
                            Text(
                                text = if (isAr) {
                                    "${branch.districtAr} • نطاق ${branch.radiusMeters} متر"
                                } else {
                                    "${branch.districtEn} • ${branch.radiusMeters}m radius"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = LuxuryGoldContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "${branch.radiusMeters}m",
                                style = MaterialTheme.typography.labelMedium,
                                color = ForestGreen,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Surface(
                        color = SoftSand,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "“$previewMsg”",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ForestGreen,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = { onSimulateProximity(branch, customerMem) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("simulate_geofence_${branch.id}")
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "محاكاة الاقتراب من الفرع (إشعار فوري)" else "Simulate Entering Branch Radius")
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerOffersAndHistoryTab(
    isAr: Boolean,
    offers: List<OfferCampaign>,
    events: List<StampEvent>,
    customerName: String
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = if (isAr) "العروض المتاحة لك" else "Available Offers",
                style = MaterialTheme.typography.titleLarge,
                color = ForestGreen
            )
        }

        items(offers, key = { it.id }) { offer ->
            val personalized = (if (isAr) offer.messageTemplateAr else offer.messageTemplateEn)
                .replace("[اسم العميل]", customerName)
                .replace("[Customer]", customerName)
            Surface(
                color = CrispWhite,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(LuxuryGoldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = ForestGreen)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isAr) offer.titleAr else offer.titleEn,
                            style = MaterialTheme.typography.titleMedium,
                            color = ForestGreen
                        )
                        Text(
                            text = personalized,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = if (isAr) "${offer.branchNameAr} • ${offer.scheduledTimeLabel}" else "${offer.branchNameEn} • ${offer.scheduledTimeLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (isAr) "سجل الزيارات والأختام" else "Visit & Stamp History",
                style = MaterialTheme.typography.titleLarge,
                color = ForestGreen
            )
        }

        if (events.isEmpty()) {
            item {
                Text(
                    text = if (isAr) "لا يوجد سجل زيارات بعد." else "No visits recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(events.sortedByDescending { it.createdAt?.seconds ?: 0L }, key = { it.id }) { evt ->
                Surface(
                    color = CrispWhite,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = LuxuryGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) evt.branchNameAr else evt.branchNameEn,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = evt.note,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (evt.delta > 0) {
                            Surface(
                                color = ForestGreen,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "+${evt.delta}",
                                    color = CrispWhite,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = SoftSand)
            }
        }
    }
}
