package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppLanguage
import com.example.data.model.AppRole
import com.example.data.model.Branch
import com.example.data.model.CustomerMembership
import com.example.data.model.LoyaltyCardTemplate
import com.example.data.model.OfferCampaign
import com.example.data.model.StampEvent
import com.example.data.model.Store
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.preferences.UserPrefsDataStore
import com.example.data.repository.MonaasbaRepository
import com.example.geofence.GeofenceManager
import com.example.geofence.NotificationHelper
import android.content.Context
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MonaasbaViewModel(
    private val repository: MonaasbaRepository,
    private val prefsDataStore: UserPrefsDataStore,
    private val geofenceManager: GeofenceManager,
    private val currentUserId: String,
    private val initialDisplayName: String?
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents = _toastEvents.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy = _isBusy.asStateFlow()

    val language: StateFlow<AppLanguage> = prefsDataStore.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), AppLanguage.AR)

    val role: StateFlow<AppRole> = prefsDataStore.roleFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), AppRole.CUSTOMER)

    val geofenceArmed: StateFlow<Boolean> = prefsDataStore.geofenceActiveFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), false)

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("profile")

    val merchantStoresState: StateFlow<UiState<List<Store>>> =
        repository.observeMerchantStores(currentUserId).toUiState("merchantStores")

    val activeStoresState: StateFlow<UiState<List<Store>>> =
        repository.observeActiveStores(currentUserId).toUiState("activeStores")

    val merchantBranchesState: StateFlow<UiState<List<Branch>>> =
        repository.observeMerchantBranches(currentUserId).toUiState("merchantBranches")

    val activeBranchesState: StateFlow<UiState<List<Branch>>> =
        repository.observeActiveBranches(currentUserId).toUiState("activeBranches")

    val merchantCardsState: StateFlow<UiState<List<LoyaltyCardTemplate>>> =
        repository.observeMerchantCards(currentUserId).toUiState("merchantCards")

    val activeCardsState: StateFlow<UiState<List<LoyaltyCardTemplate>>> =
        repository.observeActiveCards(currentUserId).toUiState("activeCards")

    val merchantMembershipsState: StateFlow<UiState<List<CustomerMembership>>> =
        repository.observeMerchantMemberships(currentUserId).toUiState("merchantMemberships")

    val customerMembershipsState: StateFlow<UiState<List<CustomerMembership>>> =
        repository.observeCustomerMemberships(currentUserId).toUiState("customerMemberships")

    val merchantOffersState: StateFlow<UiState<List<OfferCampaign>>> =
        repository.observeMerchantOffers(currentUserId).toUiState("merchantOffers")

    val activeOffersState: StateFlow<UiState<List<OfferCampaign>>> =
        repository.observeActiveOffers(currentUserId).toUiState("activeOffers")

    val merchantEventsState: StateFlow<UiState<List<StampEvent>>> =
        repository.observeMerchantStampEvents(currentUserId).toUiState("merchantEvents")

    val customerEventsState: StateFlow<UiState<List<StampEvent>>> =
        repository.observeCustomerStampEvents(currentUserId).toUiState("customerEvents")

    init {
        viewModelScope.launch {
            repository.ensureUserProfileAndSeedDemo(initialDisplayName)
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT),
                initialValue = UiState.Loading
            )

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            prefsDataStore.setLanguage(lang)
            repository.updateUserPreferences(preferredLanguage = lang.code)
        }
    }

    fun setRole(nextRole: AppRole) {
        viewModelScope.launch {
            prefsDataStore.setRole(nextRole)
            repository.updateUserPreferences(preferredRole = nextRole.code)
        }
    }

    fun updateGlobalPrivacy(marketingOptIn: Boolean, locationOptIn: Boolean) {
        viewModelScope.launch {
            repository.updateUserPreferences(
                marketingOptIn = marketingOptIn,
                locationOptIn = locationOptIn
            ).onSuccess {
                val isAr = language.value == AppLanguage.AR
                _toastEvents.tryEmit(
                    if (isAr) "تم تحديث تفضيلات الخصوصية والإشعارات"
                    else "Privacy & notification preferences updated"
                )
            }
        }
    }

    fun updateMembershipAlerts(
        membership: CustomerMembership,
        notificationsEnabled: Boolean,
        geofencingEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.updateMembershipPreferences(
                membershipId = membership.id,
                notificationsEnabled = notificationsEnabled,
                geofencingEnabled = geofencingEnabled
            ).onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Error updating alert preferences")
            }
        }
    }

    fun scanQrAndStamp(qrRaw: String, branch: Branch?) {
        viewModelScope.launch {
            _isBusy.value = true
            val isAr = language.value == AppLanguage.AR
            repository.scanQrAndStampCustomer(qrRaw, branch)
                .onSuccess { msg ->
                    _toastEvents.tryEmit(
                        if (isAr) "تم تسجيل الختم: $msg" else "Stamp recorded: $msg"
                    )
                }
                .onFailure { err ->
                    _toastEvents.tryEmit(err.localizedMessage ?: "Invalid QR code")
                }
            _isBusy.value = false
        }
    }

    fun redeemReward(membership: CustomerMembership, branch: Branch?) {
        viewModelScope.launch {
            _isBusy.value = true
            val isAr = language.value == AppLanguage.AR
            repository.redeemCustomerReward(membership, branch)
                .onSuccess {
                    _toastEvents.tryEmit(
                        if (isAr) "تم استبدال المكافأة لـ ${membership.customerName}"
                        else "Reward redeemed for ${membership.customerName}"
                    )
                }
                .onFailure { err ->
                    _toastEvents.tryEmit(err.localizedMessage ?: "Redeem failed")
                }
            _isBusy.value = false
        }
    }

    fun joinStoreByQr(qrRaw: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val isAr = language.value == AppLanguage.AR
            val name = (userProfileState.value as? UiState.Success)?.data?.displayName
                ?: initialDisplayName
                ?: "أحمد"
            repository.joinStoreByQr(qrRaw, name)
                .onSuccess { storeName ->
                    _toastEvents.tryEmit(
                        if (isAr) "تم الانضمام لبرنامج ولاء $storeName"
                        else "Joined $storeName loyalty program"
                    )
                }
                .onFailure { err ->
                    _toastEvents.tryEmit(err.localizedMessage ?: "Could not join store")
                }
            _isBusy.value = false
        }
    }

    fun saveLoyaltyCard(
        store: Store,
        existingCardId: String?,
        titleAr: String,
        titleEn: String,
        rewardTitleAr: String,
        rewardTitleEn: String,
        stampsRequired: Int,
        primaryColorHex: String,
        accentColorHex: String,
        iconType: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val isAr = language.value == AppLanguage.AR
            repository.saveLoyaltyCard(
                store = store,
                existingCardId = existingCardId,
                titleAr = titleAr,
                titleEn = titleEn,
                rewardTitleAr = rewardTitleAr,
                rewardTitleEn = rewardTitleEn,
                stampsRequired = stampsRequired,
                primaryColorHex = primaryColorHex,
                accentColorHex = accentColorHex,
                iconType = iconType,
                active = true
            ).onSuccess {
                _toastEvents.tryEmit(
                    if (isAr) "تم حفظ كارت الولاء بنجاح" else "Loyalty card saved"
                )
            }.onFailure { err ->
                _toastEvents.tryEmit(err.localizedMessage ?: "Failed to save card")
            }
            _isBusy.value = false
        }
    }

    fun toggleCardActive(card: LoyaltyCardTemplate) {
        viewModelScope.launch {
            repository.toggleLoyaltyCardActive(card)
        }
    }

    fun saveBranch(
        store: Store,
        existingBranchId: String?,
        nameAr: String,
        nameEn: String,
        districtAr: String,
        districtEn: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Int,
        proximityMessageAr: String,
        proximityMessageEn: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val isAr = language.value == AppLanguage.AR
            repository.saveBranch(
                store = store,
                existingBranchId = existingBranchId,
                nameAr = nameAr,
                nameEn = nameEn,
                districtAr = districtAr,
                districtEn = districtEn,
                latitude = latitude,
                longitude = longitude,
                radiusMeters = radiusMeters,
                proximityMessageAr = proximityMessageAr,
                proximityMessageEn = proximityMessageEn,
                active = true
            ).onSuccess {
                _toastEvents.tryEmit(
                    if (isAr) "تم حفظ بيانات الفرع والنطاق الجغرافي"
                    else "Branch & geofence saved"
                )
            }.onFailure { err ->
                _toastEvents.tryEmit(err.localizedMessage ?: "Failed to save branch")
            }
            _isBusy.value = false
        }
    }

    fun saveOfferCampaign(
        store: Store,
        branch: Branch?,
        titleAr: String,
        titleEn: String,
        messageTemplateAr: String,
        messageTemplateEn: String,
        triggerType: String,
        scheduledTimeLabel: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val isAr = language.value == AppLanguage.AR
            repository.saveOfferCampaign(
                store = store,
                branch = branch,
                titleAr = titleAr,
                titleEn = titleEn,
                messageTemplateAr = messageTemplateAr,
                messageTemplateEn = messageTemplateEn,
                triggerType = triggerType,
                scheduledTimeLabel = scheduledTimeLabel
            ).onSuccess {
                _toastEvents.tryEmit(
                    if (isAr) "تم إطلاق الحملة التسويقية بنجاح"
                    else "Campaign launched"
                )
            }.onFailure { err ->
                _toastEvents.tryEmit(err.localizedMessage ?: "Failed to create offer")
            }
            _isBusy.value = false
        }
    }

    fun armAndroidGeofences(branches: List<Branch>) {
        viewModelScope.launch {
            val isAr = language.value == AppLanguage.AR
            val name = (userProfileState.value as? UiState.Success)?.data?.displayName
                ?: initialDisplayName
                ?: "أحمد"
            geofenceManager.registerBranchGeofences(branches, name, isAr)
                .onSuccess { count ->
                    prefsDataStore.setGeofenceActive(true)
                    _toastEvents.tryEmit(
                        if (isAr) "تم تفعيل التنبيه الجغرافي لـ $count فروع"
                        else "Geofencing active for $count branches"
                    )
                }
                .onFailure { err ->
                    // Even on emulators without Google Play location settings enabled, keep user opt-in recorded gracefully
                    prefsDataStore.setGeofenceActive(false)
                    _toastEvents.tryEmit(
                        if (isAr) "تأكد من تفعيل خدمة الموقع على الجهاز (${err.localizedMessage})"
                        else "Enable device location services (${err.localizedMessage})"
                    )
                }
        }
    }

    fun disarmAndroidGeofences() {
        viewModelScope.launch {
            geofenceManager.unregisterAllGeofences()
            prefsDataStore.setGeofenceActive(false)
            val isAr = language.value == AppLanguage.AR
            _toastEvents.tryEmit(
                if (isAr) "تم إيقاف التنبيهات الجغرافية"
                else "Geofencing paused"
            )
        }
    }

    fun triggerProximityPreview(
        context: Context,
        branch: Branch,
        membership: CustomerMembership?
    ) {
        viewModelScope.launch {
            val isAr = language.value == AppLanguage.AR
            val customerName = membership?.customerName
                ?: (userProfileState.value as? UiState.Success)?.data?.displayName
                ?: initialDisplayName
                ?: "أحمد"
            val template = if (isAr) branch.proximityMessageAr else branch.proximityMessageEn
            val personalized = template
                .replace("[اسم العميل]", customerName)
                .replace("[Customer]", customerName)
            val title = if (isAr) {
                "مناسبة • ${branch.nameAr} (${branch.radiusMeters}م)"
            } else {
                "Monaasba • ${branch.nameEn} (${branch.radiusMeters}m)"
            }
            val posted = NotificationHelper.showProximityNotification(
                context = context,
                notificationId = branch.id.hashCode(),
                title = title,
                message = personalized
            )
            if (membership != null) {
                repository.logGeofenceAlertEvent(membership, branch)
            }
            _toastEvents.tryEmit(
                if (posted) {
                    if (isAr) "تم إرسال إشعار الاقتراب: $personalized" else "Proximity alert sent: $personalized"
                } else {
                    personalized
                }
            )
        }
    }

    private companion object {
        const val TAG = "MonaasbaVM"
        const val STOP_TIMEOUT = 5000L
    }
}
