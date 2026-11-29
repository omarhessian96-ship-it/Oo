package com.example.ui.merchant

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.AppLanguage
import com.example.data.model.Branch
import com.example.data.model.CustomerMembership
import com.example.data.model.LoyaltyCardTemplate
import com.example.data.model.MonaasbaPricingCatalog
import com.example.data.model.OfferCampaign
import com.example.data.model.StampEvent
import com.example.data.model.Store
import com.example.data.model.UiState
import com.example.ui.components.BranchComparisonChart
import com.example.ui.components.DigitalLoyaltyCard
import com.example.ui.components.QrDisplayDialog
import com.example.ui.components.QrScannerDialog
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldContainer
import com.example.ui.theme.SoftSand
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarmBeige

@Composable
fun MerchantDashboardScreen(
    language: AppLanguage,
    storesState: UiState<List<Store>>,
    branchesState: UiState<List<Branch>>,
    cardsState: UiState<List<LoyaltyCardTemplate>>,
    membershipsState: UiState<List<CustomerMembership>>,
    offersState: UiState<List<OfferCampaign>>,
    eventsState: UiState<List<StampEvent>>,
    onScanCustomerQr: (String, Branch?) -> Unit,
    onRedeemReward: (CustomerMembership, Branch?) -> Unit,
    onSaveLoyaltyCard: (
        store: Store,
        existingCardId: String?,
        titleAr: String,
        titleEn: String,
        rewardTitleAr: String,
        rewardTitleEn: String,
        stampsRequired: Int,
        primaryHex: String,
        accentHex: String,
        iconType: String
    ) -> Unit,
    onToggleCardActive: (LoyaltyCardTemplate) -> Unit,
    onSaveBranch: (
        store: Store,
        existingBranchId: String?,
        nameAr: String,
        nameEn: String,
        districtAr: String,
        districtEn: String,
        lat: Double,
        lng: Double,
        radius: Int,
        msgAr: String,
        msgEn: String
    ) -> Unit,
    onSaveOffer: (
        store: Store,
        branch: Branch?,
        titleAr: String,
        titleEn: String,
        msgAr: String,
        msgEn: String,
        triggerType: String,
        scheduleLabel: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = language == AppLanguage.AR
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showQrScanner by remember { mutableStateOf(false) }
    var showStorePosterQr by remember { mutableStateOf(false) }
    var showCreateCardDialog by remember { mutableStateOf(false) }
    var showCreateBranchDialog by remember { mutableStateOf(false) }
    var showCreateOfferDialog by remember { mutableStateOf(false) }

    val stores = (storesState as? UiState.Success)?.data.orEmpty()
    val primaryStore = stores.firstOrNull()
    val branches = (branchesState as? UiState.Success)?.data.orEmpty()
    val cards = (cardsState as? UiState.Success)?.data.orEmpty()
    val memberships = (membershipsState as? UiState.Success)?.data.orEmpty()
    val offers = (offersState as? UiState.Success)?.data.orEmpty()
    val events = (eventsState as? UiState.Success)?.data.orEmpty()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp
        val tabs = if (isAr) {
            listOf("الرئيسية", "الكروت", "العملاء", "الفروع", "العروض")
        } else {
            listOf("Overview", "Cards", "Customers", "Branches", "Offers")
        }
        val icons = listOf(
            Icons.Filled.Dashboard,
            Icons.Filled.CreditCard,
            Icons.Filled.People,
            Icons.Filled.LocationOn,
            Icons.Filled.Campaign
        )

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(containerColor = CrispWhite) {
                    tabs.forEachIndexed { index, label ->
                        NavigationRailItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(icons[index], contentDescription = label) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            Scaffold(
                containerColor = WarmBeige,
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = {
                            when (selectedTab) {
                                1 -> if (primaryStore != null) showCreateCardDialog = true
                                3 -> if (primaryStore != null) showCreateBranchDialog = true
                                4 -> if (primaryStore != null) showCreateOfferDialog = true
                                else -> showQrScanner = true
                            }
                        },
                        containerColor = ForestGreen,
                        contentColor = LuxuryGold,
                        modifier = Modifier.testTag("merchant_primary_fab")
                    ) {
                        Icon(
                            imageVector = if (selectedTab in listOf(1, 3, 4)) Icons.Filled.Add else Icons.Filled.QrCodeScanner,
                            contentDescription = if (isAr) "إجراء سريع" else "Quick Action"
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(containerColor = CrispWhite) {
                            tabs.forEachIndexed { index, label ->
                                NavigationBarItem(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    icon = { Icon(icons[index], contentDescription = label) },
                                    label = {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("merchant_tab_$index")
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
                        0 -> MerchantOverviewTab(
                            isAr = isAr,
                            store = primaryStore,
                            cards = cards,
                            memberships = memberships,
                            branches = branches,
                            events = events,
                            offers = offers,
                            onOpenScanner = { showQrScanner = true },
                            onOpenStorePoster = { showStorePosterQr = true }
                        )
                        1 -> MerchantCardsTab(
                            isAr = isAr,
                            cards = cards,
                            onCreateCard = { if (primaryStore != null) showCreateCardDialog = true },
                            onToggleActive = onToggleCardActive,
                            onOpenStorePoster = { showStorePosterQr = true }
                        )
                        2 -> MerchantCustomersTab(
                            isAr = isAr,
                            memberships = memberships,
                            branches = branches,
                            onStampCustomer = { mem -> onScanCustomerQr(mem.qrToken, branches.firstOrNull()) },
                            onRedeemCustomer = { mem -> onRedeemReward(mem, branches.firstOrNull()) },
                            onOpenScanner = { showQrScanner = true }
                        )
                        3 -> MerchantBranchesTab(
                            isAr = isAr,
                            branches = branches,
                            onAddBranch = { if (primaryStore != null) showCreateBranchDialog = true }
                        )
                        else -> MerchantOffersAndPlansTab(
                            isAr = isAr,
                            offers = offers,
                            currentPlan = primaryStore?.planTier ?: "growth",
                            onAddOffer = { if (primaryStore != null) showCreateOfferDialog = true }
                        )
                    }
                }
            }
        }
    }

    if (showQrScanner) {
        val quickTokens = memberships.map { mem ->
            "${mem.customerName} (${mem.stampsCount}/${mem.stampsRequired})" to mem.qrToken
        }
        QrScannerDialog(
            title = if (isAr) "مسح كارت العميل (ختم فوري)" else "Scan Customer QR (Stamp)",
            hint = if (isAr) {
                "امسح رمز QR على هاتف العميل لإضافة ختم جديد وتحديث لوحة الإحصائيات"
            } else {
                "Scan the customer's digital pass QR to award a stamp instantly"
            },
            quickTokens = quickTokens,
            isArabic = isAr,
            onQrScanned = { token -> onScanCustomerQr(token, branches.firstOrNull()) },
            onDismiss = { showQrScanner = false }
        )
    }

    if (showStorePosterQr && primaryStore != null) {
        QrDisplayDialog(
            title = if (isAr) "رمز انضمام العملاء • ${primaryStore.nameAr}" else "Store Join QR • ${primaryStore.nameEn}",
            subtitle = if (isAr) {
                "اطبع هذا الرمز على الكاشير ليمسحه العميل وينضم فوراً لكارت الولاء"
            } else {
                "Display at checkout so walk-in customers join your loyalty card in one scan"
            },
            qrContent = "MONAASBA_STORE:${primaryStore.id}",
            isArabic = isAr,
            onDismiss = { showStorePosterQr = false }
        )
    }

    if (showCreateCardDialog && primaryStore != null) {
        CreateLoyaltyCardDialog(
            isAr = isAr,
            store = primaryStore,
            onSave = { titleAr, titleEn, rewardAr, rewardEn, stamps, primaryHex, accentHex ->
                onSaveLoyaltyCard(
                    primaryStore, null, titleAr, titleEn, rewardAr, rewardEn, stamps, primaryHex, accentHex, "coffee"
                )
                showCreateCardDialog = false
            },
            onDismiss = { showCreateCardDialog = false }
        )
    }

    if (showCreateBranchDialog && primaryStore != null) {
        CreateBranchDialog(
            isAr = isAr,
            onSave = { nameAr, nameEn, distAr, distEn, lat, lng, radius, msgAr, msgEn ->
                onSaveBranch(
                    primaryStore, null, nameAr, nameEn, distAr, distEn, lat, lng, radius, msgAr, msgEn
                )
                showCreateBranchDialog = false
            },
            onDismiss = { showCreateBranchDialog = false }
        )
    }

    if (showCreateOfferDialog && primaryStore != null) {
        CreateOfferDialog(
            isAr = isAr,
            branches = branches,
            onSave = { branch, titleAr, titleEn, msgAr, msgEn, trigger, schedule ->
                onSaveOffer(primaryStore, branch, titleAr, titleEn, msgAr, msgEn, trigger, schedule)
                showCreateOfferDialog = false
            },
            onDismiss = { showCreateOfferDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MerchantOverviewTab(
    isAr: Boolean,
    store: Store?,
    cards: List<LoyaltyCardTemplate>,
    memberships: List<CustomerMembership>,
    branches: List<Branch>,
    events: List<StampEvent>,
    offers: List<OfferCampaign>,
    onOpenScanner: () -> Unit,
    onOpenStorePoster: () -> Unit
) {
    val totalStamps = memberships.sumOf { it.stampsCount + it.rewardsEarned * it.stampsRequired }
    val totalRedeemed = memberships.sumOf { it.rewardsRedeemed }
    val alertsSent = branches.sumOf { it.alertsSentCount } + offers.sumOf { it.sentCount }
    val activeCardsCount = cards.count { it.active }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 780.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                color = ForestGreen,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) store?.nameAr ?: "ركنة كافيه" else store?.nameEn ?: "Roknah Cafe",
                                style = MaterialTheme.typography.headlineSmall,
                                color = CrispWhite
                            )
                            Text(
                                text = if (isAr) "لوحة تحكم التاجر • باقة Growth" else "Merchant SaaS • Growth Plan",
                                style = MaterialTheme.typography.labelMedium,
                                color = LuxuryGold
                            )
                        }
                        Surface(
                            color = CrispWhite.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .clickable(onClick = onOpenStorePoster)
                                .testTag("merchant_store_qr_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.QrCode2, contentDescription = null, tint = CrispWhite, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAr) "QR الانضمام" else "Store QR", color = CrispWhite, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    Button(
                        onClick = onOpenScanner,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LuxuryGold,
                            contentColor = ForestGreen
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("merchant_scan_qr_cta")
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isAr) "مسح QR عميل لإضافة ختم" else "Scan Customer QR to Stamp",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 2,
                modifier = Modifier.fillMaxWidth()
            ) {
                KpiCard(
                    title = if (isAr) "إجمالي العملاء" else "Total Customers",
                    value = "${memberships.size}",
                    accent = ForestGreen,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = if (isAr) "الكروت المفعّلة" else "Active Cards",
                    value = "$activeCardsCount",
                    accent = LuxuryGold,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = if (isAr) "الأختام المسجلة" else "Stamps Issued",
                    value = "$totalStamps",
                    accent = SuccessEmerald,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = if (isAr) "المكافآت والإشعارات" else "Redeemed / Alerts",
                    value = "$totalRedeemed / $alertsSent",
                    accent = ForestGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            BranchComparisonChart(branches = branches, isArabic = isAr)
        }

        item {
            Text(
                text = if (isAr) "آخر التفاعلات والأختام" else "Recent Activity",
                style = MaterialTheme.typography.titleMedium,
                color = ForestGreen
            )
        }

        items(events.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(6), key = { it.id }) { evt ->
            Surface(
                color = CrispWhite,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(LuxuryGoldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (evt.eventType == "redeem") Icons.Filled.CardGiftcard else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = ForestGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(evt.customerName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${if (isAr) evt.branchNameAr else evt.branchNameEn} • ${evt.note}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CrispWhite,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MerchantCardsTab(
    isAr: Boolean,
    cards: List<LoyaltyCardTemplate>,
    onCreateCard: () -> Unit,
    onToggleActive: (LoyaltyCardTemplate) -> Unit,
    onOpenStorePoster: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAr) "إدارة كروت الولاء" else "Loyalty Cards",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ForestGreen
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenStorePoster, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("QR")
                    }
                    Button(
                        onClick = onCreateCard,
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "كارت جديد" else "New Card")
                    }
                }
            }
        }

        items(cards, key = { it.id }) { card ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DigitalLoyaltyCard(
                    storeName = if (isAr) card.storeNameAr else card.storeNameEn,
                    cardSubtitle = if (isAr) card.titleAr else card.titleEn,
                    rewardTitle = if (isAr) card.rewardTitleAr else card.rewardTitleEn,
                    stampsCount = (card.stampsRequired * 7) / 10,
                    stampsRequired = card.stampsRequired,
                    availableRewards = 0,
                    primaryColorHex = card.primaryColorHex,
                    accentColorHex = card.accentColorHex,
                    isArabic = isAr
                )
                Surface(
                    color = CrispWhite,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (card.active) {
                                if (isAr) "حالة الكارت: مفعّل للعملاء" else "Status: Active"
                            } else {
                                if (isAr) "حالة الكارت: متوقف مؤقتاً" else "Status: Paused"
                            },
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Switch(
                            checked = card.active,
                            onCheckedChange = { onToggleActive(card) },
                            colors = SwitchDefaults.colors(checkedTrackColor = ForestGreen)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MerchantCustomersTab(
    isAr: Boolean,
    memberships: List<CustomerMembership>,
    branches: List<Branch>,
    onStampCustomer: (CustomerMembership) -> Unit,
    onRedeemCustomer: (CustomerMembership) -> Unit,
    onOpenScanner: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(memberships, searchQuery) {
        if (searchQuery.isBlank()) memberships
        else memberships.filter {
            it.customerName.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAr) "العملاء (${memberships.size})" else "Customers (${memberships.size})",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ForestGreen
                )
                FilledTonalButton(onClick = onOpenScanner, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAr) "مسح QR" else "Scan QR")
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                label = { Text(if (isAr) "ابحث باسم العميل..." else "Search by customer name...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filtered, key = { it.id }) { mem ->
            Surface(
                color = CrispWhite,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mem.customerName, style = MaterialTheme.typography.titleMedium, color = ForestGreen)
                            Text(
                                text = if (isAr) {
                                    "الأختام: ${mem.stampsCount}/${mem.stampsRequired} • مستحقة: ${mem.availableRewards} • مستبدلة: ${mem.rewardsRedeemed}"
                                } else {
                                    "Stamps: ${mem.stampsCount}/${mem.stampsRequired} • Available: ${mem.availableRewards} • Used: ${mem.rewardsRedeemed}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onStampCustomer(mem) },
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("stamp_customer_${mem.id}")
                        ) {
                            Text(if (isAr) "+1 ختم" else "+1 Stamp")
                        }
                        if (mem.availableRewards > 0) {
                            FilledTonalButton(
                                onClick = { onRedeemCustomer(mem) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Text(if (isAr) "استبدال مكافأة" else "Redeem")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MerchantBranchesTab(
    isAr: Boolean,
    branches: List<Branch>,
    onAddBranch: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAr) "إدارة الفروع والنطاق الجغرافي" else "Multi-Branch & Geofences",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ForestGreen,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onAddBranch,
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "فرع جديد" else "Add Branch")
                }
            }
        }

        items(branches, key = { it.id }) { branch ->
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
                                text = "${if (isAr) branch.districtAr else branch.districtEn} • (${String.format("%.4f", branch.latitude)}, ${String.format("%.4f", branch.longitude)})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(color = LuxuryGoldContainer, shape = RoundedCornerShape(50)) {
                            Text(
                                text = "${branch.radiusMeters}m",
                                style = MaterialTheme.typography.labelMedium,
                                color = ForestGreen,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Surface(color = SoftSand, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (isAr) branch.proximityMessageAr else branch.proximityMessageEn,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isAr) "الزيارات: ${branch.visitsCount}" else "Visits: ${branch.visitsCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ForestGreen
                        )
                        Text(
                            text = if (isAr) "إشعارات القرب: ${branch.alertsSentCount}" else "Geo Alerts: ${branch.alertsSentCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = LuxuryGold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MerchantOffersAndPlansTab(
    isAr: Boolean,
    offers: List<OfferCampaign>,
    currentPlan: String,
    onAddOffer: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAr) "العروض والحملات التسويقية" else "Offers & Campaigns",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ForestGreen
                )
                Button(
                    onClick = onAddOffer,
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "حملة جديدة" else "New Offer")
                }
            }
        }

        items(offers, key = { it.id }) { offer ->
            Surface(
                color = CrispWhite,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isAr) offer.titleAr else offer.titleEn,
                            style = MaterialTheme.typography.titleMedium,
                            color = ForestGreen
                        )
                        Surface(color = LuxuryGoldContainer, shape = RoundedCornerShape(50)) {
                            Text(
                                text = offer.triggerType.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = ForestGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isAr) offer.messageTemplateAr else offer.messageTemplateEn,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = if (isAr) {
                            "${offer.branchNameAr} • أُرسلت ${offer.sentCount} • استفاد منها ${offer.redeemedCount}"
                        } else {
                            "${offer.branchNameEn} • Sent ${offer.sentCount} • Redeemed ${offer.redeemedCount}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (isAr) "باقات اشتراك مناسبة (SaaS)" else "Monaasba Subscription Plans",
                style = MaterialTheme.typography.titleLarge,
                color = ForestGreen
            )
        }

        items(MonaasbaPricingCatalog.plans, key = { it.id }) { plan ->
            val isCurrent = plan.id == currentPlan
            Surface(
                color = if (plan.highlighted) ForestGreen else CrispWhite,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (isCurrent) 2.dp else 1.dp,
                        color = if (isCurrent) LuxuryGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(18.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = plan.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = if (plan.highlighted) LuxuryGold else ForestGreen
                        )
                        Text(
                            text = if (isAr) plan.priceAr else plan.priceEn,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (plan.highlighted) CrispWhite else ForestGreen
                        )
                    }
                    val feats = if (isAr) plan.featuresAr else plan.featuresEn
                    feats.forEach { feat ->
                        Text(
                            text = "• $feat",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (plan.highlighted) CrispWhite.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateLoyaltyCardDialog(
    isAr: Boolean,
    store: Store,
    onSave: (String, String, String, String, Int, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var titleAr by remember { mutableStateOf("كارت الولاء الذهبي") }
    var titleEn by remember { mutableStateOf("Gold Loyalty Pass") }
    var rewardAr by remember { mutableStateOf("مشروب مجاني") }
    var rewardEn by remember { mutableStateOf("Free Signature Drink") }
    var stamps by remember { mutableIntStateOf(10) }
    var selectedPalette by remember { mutableIntStateOf(0) }
    val palettes = listOf(
        "#123524" to "#D4AF37",
        "#1B4332" to "#E9C46A",
        "#2D241E" to "#D4A373"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = CrispWhite) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isAr) "تصميم كارت ولاء جديد" else "Design New Loyalty Card",
                    style = MaterialTheme.typography.titleLarge,
                    color = ForestGreen
                )
                OutlinedTextField(
                    value = titleAr,
                    onValueChange = { titleAr = it },
                    label = { Text(if (isAr) "عنوان الكارت (عربي)" else "Card Title (AR)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rewardAr,
                    onValueChange = { rewardAr = it },
                    label = { Text(if (isAr) "المكافأة" else "Reward") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (isAr) "عدد الأختام المطلوبة: $stamps" else "Required Stamps: $stamps",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = stamps.toFloat(),
                    onValueChange = { stamps = it.toInt().coerceIn(3, 15) },
                    valueRange = 3f..15f,
                    colors = SliderDefaults.colors(thumbColor = ForestGreen, activeTrackColor = LuxuryGold)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palettes.forEachIndexed { idx, (pHex, _) ->
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(android.graphics.Color.parseColor(pHex)))
                                .border(
                                    width = if (selectedPalette == idx) 3.dp else 1.dp,
                                    color = if (selectedPalette == idx) LuxuryGold else SoftSand,
                                    shape = CircleShape
                                )
                                .clickable { selectedPalette = idx }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") }
                    Button(
                        onClick = {
                            val (pHex, aHex) = palettes[selectedPalette]
                            onSave(titleAr, titleEn, rewardAr, rewardEn, stamps, pHex, aHex)
                        },
                        enabled = titleAr.isNotBlank() && rewardAr.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                    ) {
                        Text(if (isAr) "حفظ الكارت" else "Save Card")
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateBranchDialog(
    isAr: Boolean,
    onSave: (String, String, String, String, Double, Double, Int, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameAr by remember { mutableStateOf("فرع الزمالك") }
    var districtAr by remember { mutableStateOf("الزمالك") }
    var radius by remember { mutableIntStateOf(300) }
    var msgAr by remember { mutableStateOf("يا [اسم العميل]، إحنا قريبين منك في الزمالك، مستنيين زيارتك!") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = CrispWhite) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isAr) "إضافة فرع ونطاق جغرافي" else "Add Branch & Geofence",
                    style = MaterialTheme.typography.titleLarge,
                    color = ForestGreen
                )
                OutlinedTextField(
                    value = nameAr,
                    onValueChange = { nameAr = it },
                    label = { Text(if (isAr) "اسم الفرع" else "Branch Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = districtAr,
                    onValueChange = { districtAr = it },
                    label = { Text(if (isAr) "المنطقة" else "District") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (isAr) "النطاق الجغرافي: $radius متر" else "Geofence Radius: ${radius}m",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = radius.toFloat(),
                    onValueChange = { radius = ((it.toInt() / 50) * 50).coerceIn(100, 1500) },
                    valueRange = 100f..1500f,
                    colors = SliderDefaults.colors(thumbColor = ForestGreen, activeTrackColor = LuxuryGold)
                )
                OutlinedTextField(
                    value = msgAr,
                    onValueChange = { msgAr = it },
                    label = { Text(if (isAr) "رسالة الاقتراب (استخدم [اسم العميل])" else "Proximity Message") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") }
                    Button(
                        onClick = {
                            onSave(
                                nameAr,
                                nameAr,
                                districtAr,
                                districtAr,
                                30.0609,
                                31.2197,
                                radius,
                                msgAr,
                                "Hey [Customer], we're nearby at $nameAr!"
                            )
                        },
                        enabled = nameAr.isNotBlank() && districtAr.isNotBlank() && msgAr.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                    ) {
                        Text(if (isAr) "حفظ الفرع" else "Save Branch")
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateOfferDialog(
    isAr: Boolean,
    branches: List<Branch>,
    onSave: (Branch?, String, String, String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var titleAr by remember { mutableStateOf("عرض الساعة السعيدة") }
    var msgAr by remember { mutableStateOf("يا [اسم العميل]، خصم 15% عند زيارتك لنا خلال ساعتين!") }
    var triggerType by remember { mutableStateOf("proximity") }
    val selectedBranch = branches.firstOrNull()

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = CrispWhite) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isAr) "إنشاء عرض تسويقي" else "Create Promotional Offer",
                    style = MaterialTheme.typography.titleLarge,
                    color = ForestGreen
                )
                OutlinedTextField(
                    value = titleAr,
                    onValueChange = { titleAr = it },
                    label = { Text(if (isAr) "عنوان العرض" else "Offer Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = msgAr,
                    onValueChange = { msgAr = it },
                    label = { Text(if (isAr) "نص الرسالة المخصصة" else "Message Template") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("proximity" to if (isAr) "قرب جغرافي" else "Proximity",
                        "scheduled" to if (isAr) "مجدول" else "Scheduled").forEach { (key, label) ->
                        FilledTonalButton(
                            onClick = { triggerType = key },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (triggerType == key) ForestGreen else SoftSand,
                                contentColor = if (triggerType == key) CrispWhite else ForestGreen
                            )
                        ) {
                            Text(label)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") }
                    Button(
                        onClick = {
                            onSave(
                                selectedBranch,
                                titleAr,
                                titleAr,
                                msgAr,
                                msgAr,
                                triggerType,
                                if (triggerType == "proximity") "300m Radius" else "Today 5 PM"
                            )
                        },
                        enabled = titleAr.isNotBlank() && msgAr.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                    ) {
                        Text(if (isAr) "إطلاق العرض" else "Launch Offer")
                    }
                }
            }
        }
    }
}
