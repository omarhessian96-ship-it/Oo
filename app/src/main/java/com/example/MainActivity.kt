package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.AppLanguage
import com.example.data.model.AppRole
import com.example.data.preferences.UserPrefsDataStore
import com.example.data.repository.MonaasbaRepository
import com.example.geofence.GeofenceManager
import com.example.geofence.NotificationHelper
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutFromMonaasba
import com.example.ui.components.MonaasbaTopHeader
import com.example.ui.customer.CustomerExperienceScreen
import com.example.ui.merchant.MerchantDashboardScreen
import com.example.ui.theme.MonaasbaTheme
import com.example.ui.theme.WarmBeige
import com.example.ui.viewmodel.MonaasbaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        setContent {
            MonaasbaTheme {
                MonaasbaAppRoot()
            }
        }
    }
}

@Composable
fun MonaasbaAppRoot() {
    val context = LocalContext.current
    val prefsDataStore = remember(context) { UserPrefsDataStore(context) }
    val language by prefsDataStore.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.AR)
    val scope = rememberCoroutineScope()

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            language = language,
            onToggleLanguage = {
                scope.launch {
                    val next = if (language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
                    prefsDataStore.setLanguage(next)
                }
            },
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        key(user.uid) {
            MonaasbaAuthenticatedShell(
                currentUserId = user.uid,
                displayName = user.displayName ?: user.email ?: "أحمد",
                prefsDataStore = prefsDataStore
            )
        }
    }
}

@Composable
private fun MonaasbaAuthenticatedShell(
    currentUserId: String,
    displayName: String,
    prefsDataStore: UserPrefsDataStore
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: MonaasbaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MonaasbaViewModel(
                    repository = MonaasbaRepository(db),
                    prefsDataStore = prefsDataStore,
                    geofenceManager = GeofenceManager(app),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName
                )
            }
        }
    )

    val language by viewModel.language.collectAsStateWithLifecycle()
    val role by viewModel.role.collectAsStateWithLifecycle()
    val geofenceArmed by viewModel.geofenceArmed.collectAsStateWithLifecycle()

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val merchantStoresState by viewModel.merchantStoresState.collectAsStateWithLifecycle()
    val activeStoresState by viewModel.activeStoresState.collectAsStateWithLifecycle()
    val merchantBranchesState by viewModel.merchantBranchesState.collectAsStateWithLifecycle()
    val activeBranchesState by viewModel.activeBranchesState.collectAsStateWithLifecycle()
    val merchantCardsState by viewModel.merchantCardsState.collectAsStateWithLifecycle()
    val merchantMembershipsState by viewModel.merchantMembershipsState.collectAsStateWithLifecycle()
    val customerMembershipsState by viewModel.customerMembershipsState.collectAsStateWithLifecycle()
    val merchantOffersState by viewModel.merchantOffersState.collectAsStateWithLifecycle()
    val activeOffersState by viewModel.activeOffersState.collectAsStateWithLifecycle()
    val merchantEventsState by viewModel.merchantEventsState.collectAsStateWithLifecycle()
    val customerEventsState by viewModel.customerEventsState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val isAr = language == AppLanguage.AR
    CompositionLocalProvider(
        LocalLayoutDirection provides if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Scaffold(
            containerColor = WarmBeige,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                MonaasbaTopHeader(
                    language = language,
                    role = role,
                    userName = displayName,
                    onRoleSelected = viewModel::setRole,
                    onToggleLanguage = {
                        viewModel.setLanguage(if (isAr) AppLanguage.EN else AppLanguage.AR)
                    },
                    onSignOut = {
                        signOutFromMonaasba(
                            credentialManager = credentialManager,
                            scope = scope
                        )
                    }
                )

                when (role) {
                    AppRole.CUSTOMER -> CustomerExperienceScreen(
                        language = language,
                        userProfileState = profileState,
                        membershipsState = customerMembershipsState,
                        activeStoresState = activeStoresState,
                        activeBranchesState = activeBranchesState,
                        activeOffersState = activeOffersState,
                        eventsState = customerEventsState,
                        geofenceArmed = geofenceArmed,
                        onJoinStoreQr = viewModel::joinStoreByQr,
                        onRedeemReward = viewModel::redeemReward,
                        onUpdateMembershipAlerts = viewModel::updateMembershipAlerts,
                        onUpdateGlobalPrivacy = viewModel::updateGlobalPrivacy,
                        onArmGeofences = viewModel::armAndroidGeofences,
                        onDisarmGeofences = viewModel::disarmAndroidGeofences,
                        onSimulateProximity = { branch, membership ->
                            viewModel.triggerProximityPreview(context, branch, membership)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AppRole.MERCHANT -> MerchantDashboardScreen(
                        language = language,
                        storesState = merchantStoresState,
                        branchesState = merchantBranchesState,
                        cardsState = merchantCardsState,
                        membershipsState = merchantMembershipsState,
                        offersState = merchantOffersState,
                        eventsState = merchantEventsState,
                        onScanCustomerQr = viewModel::scanQrAndStamp,
                        onRedeemReward = viewModel::redeemReward,
                        onSaveLoyaltyCard = viewModel::saveLoyaltyCard,
                        onToggleCardActive = viewModel::toggleCardActive,
                        onSaveBranch = viewModel::saveBranch,
                        onSaveOffer = viewModel::saveOfferCampaign,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
