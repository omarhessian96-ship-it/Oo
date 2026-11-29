package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.Branch
import com.example.data.model.CustomerMembership
import com.example.data.model.LoyaltyCardTemplate
import com.example.data.model.OfferCampaign
import com.example.data.model.StampEvent
import com.example.data.model.Store
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MonaasbaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun safeIdSuffix(uid: String): String =
        uid.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(16)

    private inline fun <reified T> observeCollection(
        uid: String,
        path: String,
        crossinline queryProvider: () -> com.google.firebase.firestore.Query
    ): Flow<List<T>> = flow {
        emitAll(
            queryProvider()
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(T::class.java, ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeMerchantStores(uid: String): Flow<List<Store>> =
        observeCollection(uid, "stores") {
            db.collection("stores").whereEqualTo("ownerId", uid)
        }

    fun observeActiveStores(uid: String): Flow<List<Store>> =
        observeCollection(uid, "stores") {
            db.collection("stores").whereEqualTo("active", true)
        }

    fun observeMerchantBranches(uid: String): Flow<List<Branch>> =
        observeCollection(uid, "branches") {
            db.collection("branches").whereEqualTo("ownerId", uid)
        }

    fun observeActiveBranches(uid: String): Flow<List<Branch>> =
        observeCollection(uid, "branches") {
            db.collection("branches").whereEqualTo("active", true)
        }

    fun observeMerchantCards(uid: String): Flow<List<LoyaltyCardTemplate>> =
        observeCollection(uid, "loyalty_cards") {
            db.collection("loyalty_cards").whereEqualTo("ownerId", uid)
        }

    fun observeActiveCards(uid: String): Flow<List<LoyaltyCardTemplate>> =
        observeCollection(uid, "loyalty_cards") {
            db.collection("loyalty_cards").whereEqualTo("active", true)
        }

    fun observeMerchantMemberships(uid: String): Flow<List<CustomerMembership>> =
        observeCollection(uid, "memberships") {
            db.collection("memberships").whereEqualTo("ownerId", uid)
        }

    fun observeCustomerMemberships(uid: String): Flow<List<CustomerMembership>> =
        observeCollection(uid, "memberships") {
            db.collection("memberships").whereEqualTo("customerId", uid)
        }

    fun observeMerchantOffers(uid: String): Flow<List<OfferCampaign>> =
        observeCollection(uid, "offers") {
            db.collection("offers").whereEqualTo("ownerId", uid)
        }

    fun observeActiveOffers(uid: String): Flow<List<OfferCampaign>> =
        observeCollection(uid, "offers") {
            db.collection("offers").whereEqualTo("active", true)
        }

    fun observeMerchantStampEvents(uid: String): Flow<List<StampEvent>> =
        observeCollection(uid, "stamp_events") {
            db.collection("stamp_events").whereEqualTo("ownerId", uid)
        }

    fun observeCustomerStampEvents(uid: String): Flow<List<StampEvent>> =
        observeCollection(uid, "stamp_events") {
            db.collection("stamp_events").whereEqualTo("customerId", uid)
        }

    suspend fun ensureUserProfileAndSeedDemo(
        displayNameRaw: String?
    ): Result<Unit> {
        val currentUid = auth.currentUser?.uid
        val path = "users/${currentUid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayNameRaw?.trim()?.take(80).takeUnless { it.isNullOrBlank() } ?: "أحمد"
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "preferredRole" to "customer",
                        "preferredLanguage" to "ar",
                        "marketingOptIn" to true,
                        "locationOptIn" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val existingStores = db.collection("stores")
                .whereEqualTo("ownerId", uid)
                .limit(1)
                .get()
                .await()

            if (existingStores.isEmpty) {
                seedDemoWorkspaceInternal(uid, cleanName)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedDemoWorkspaceInternal(uid: String, customerName: String) {
        val suffix = safeIdSuffix(uid)
        val storeId = "store_roknah_$suffix"
        val cardId = "card_roknah_$suffix"
        val branchMaadiId = "branch_maadi_$suffix"
        val branchDokkiId = "branch_dokki_$suffix"
        val branchNasrId = "branch_nasr_$suffix"

        // 1. Create parent Store first so security rule exists() checks pass on child resources
        db.collection("stores").document(storeId).set(
            mapOf(
                "ownerId" to uid,
                "nameAr" to "ركنة كافيه",
                "nameEn" to "Roknah Cafe",
                "category" to "cafe",
                "planTier" to "growth",
                "primaryColorHex" to "#123524",
                "accentColorHex" to "#D4AF37",
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        // 2. Create Branches, Loyalty Card, Offers, and Customer Memberships
        val batch = db.batch()

        batch.set(
            db.collection("branches").document(branchMaadiId),
            mapOf(
                "storeId" to storeId,
                "ownerId" to uid,
                "nameAr" to "فرع المعادي",
                "nameEn" to "Maadi Branch",
                "districtAr" to "المعادي",
                "districtEn" to "Maadi",
                "latitude" to 29.9602,
                "longitude" to 31.2569,
                "radiusMeters" to 300,
                "proximityMessageAr" to "يا [اسم العميل]، إحنا قريبين منك في المعادي، قهوتك مستنياك!",
                "proximityMessageEn" to "Hey [Customer], we're near you in Maadi—your coffee awaits!",
                "active" to true,
                "visitsCount" to 148,
                "alertsSentCount" to 64,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("branches").document(branchDokkiId),
            mapOf(
                "storeId" to storeId,
                "ownerId" to uid,
                "nameAr" to "فرع الدقي",
                "nameEn" to "Dokki Branch",
                "districtAr" to "الدقي",
                "districtEn" to "Dokki",
                "latitude" to 30.0385,
                "longitude" to 31.2121,
                "radiusMeters" to 250,
                "proximityMessageAr" to "يا [اسم العميل]، معدي جنب فرع الدقي؟ استمتع بختم إضافي اليوم!",
                "proximityMessageEn" to "Passing by Dokki, [Customer]? Drop in for a bonus stamp today!",
                "active" to true,
                "visitsCount" to 112,
                "alertsSentCount" to 49,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("branches").document(branchNasrId),
            mapOf(
                "storeId" to storeId,
                "ownerId" to uid,
                "nameAr" to "فرع مدينة نصر",
                "nameEn" to "Nasr City Branch",
                "districtAr" to "مدينة نصر",
                "districtEn" to "Nasr City",
                "latitude" to 30.0511,
                "longitude" to 31.3656,
                "radiusMeters" to 400,
                "proximityMessageAr" to "يا [اسم العميل]، خصم 20% على القهوة المختصة في فرع مدينة نصر!",
                "proximityMessageEn" to "Hey [Customer], 20% off specialty brews at Nasr City branch!",
                "active" to true,
                "visitsCount" to 96,
                "alertsSentCount" to 38,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        batch.set(
            db.collection("loyalty_cards").document(cardId),
            mapOf(
                "storeId" to storeId,
                "ownerId" to uid,
                "storeNameAr" to "ركنة كافيه",
                "storeNameEn" to "Roknah Cafe",
                "titleAr" to "كارت الولاء الرقمي",
                "titleEn" to "Digital Loyalty Card",
                "rewardTitleAr" to "قهوة مجانية",
                "rewardTitleEn" to "Free Specialty Coffee",
                "stampsRequired" to 10,
                "primaryColorHex" to "#123524",
                "accentColorHex" to "#D4AF37",
                "iconType" to "coffee",
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        batch.set(
            db.collection("offers").document("offer_prox_$suffix"),
            mapOf(
                "storeId" to storeId,
                "ownerId" to uid,
                "branchId" to branchMaadiId,
                "branchNameAr" to "فرع المعادي",
                "branchNameEn" to "Maadi Branch",
                "titleAr" to "عرض الاقتراب الصباحي",
                "titleEn" to "Morning Proximity Offer",
                "messageTemplateAr" to "يا [اسم العميل]، معدي جنبنا؟ قهوتك مستنياك وختمك جاهز!",
                "messageTemplateEn" to "Hey [Customer], passing nearby? Your coffee & next stamp await!",
                "triggerType" to "proximity",
                "scheduledTimeLabel" to "300m Radius",
                "active" to true,
                "sentCount" to 64,
                "redeemedCount" to 28,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        batch.set(
            db.collection("offers").document("offer_weekend_$suffix"),
            mapOf(
                "storeId" to storeId,
                "ownerId" to uid,
                "branchId" to "all",
                "branchNameAr" to "جميع الفروع",
                "branchNameEn" to "All Branches",
                "titleAr" to "مضاعفة الأختام في الويك إند",
                "titleEn" to "Double Stamps Weekend",
                "messageTemplateAr" to "يا [اسم العميل]، كل مشروب يوم الجمعة والسبت بختمين في ركنة كافيه.",
                "messageTemplateEn" to "Hey [Customer], earn 2x stamps on every drink this weekend at Roknah.",
                "triggerType" to "scheduled",
                "scheduledTimeLabel" to "Fri - Sat • 10 AM",
                "active" to true,
                "sentCount" to 185,
                "redeemedCount" to 72,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val primaryMemId = "mem_primary_$suffix"
        batch.set(
            db.collection("memberships").document(primaryMemId),
            mapOf(
                "storeId" to storeId,
                "cardId" to cardId,
                "ownerId" to uid,
                "customerId" to uid,
                "customerName" to customerName,
                "storeNameAr" to "ركنة كافيه",
                "storeNameEn" to "Roknah Cafe",
                "rewardTitleAr" to "قهوة مجانية",
                "rewardTitleEn" to "Free Specialty Coffee",
                "primaryColorHex" to "#123524",
                "accentColorHex" to "#D4AF37",
                "qrToken" to "MONAASBA:$primaryMemId",
                "stampsCount" to 7,
                "stampsRequired" to 10,
                "rewardsEarned" to 1,
                "rewardsRedeemed" to 0,
                "notificationsEnabled" to true,
                "geofencingEnabled" to true,
                "joinedAt" to FieldValue.serverTimestamp(),
                "lastVisitAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val cust2Id = "mem_sara_$suffix"
        batch.set(
            db.collection("memberships").document(cust2Id),
            mapOf(
                "storeId" to storeId,
                "cardId" to cardId,
                "ownerId" to uid,
                "customerId" to "demo_sara_$suffix",
                "customerName" to "سارة محمود",
                "storeNameAr" to "ركنة كافيه",
                "storeNameEn" to "Roknah Cafe",
                "rewardTitleAr" to "قهوة مجانية",
                "rewardTitleEn" to "Free Specialty Coffee",
                "primaryColorHex" to "#123524",
                "accentColorHex" to "#D4AF37",
                "qrToken" to "MONAASBA:$cust2Id",
                "stampsCount" to 9,
                "stampsRequired" to 10,
                "rewardsEarned" to 2,
                "rewardsRedeemed" to 1,
                "notificationsEnabled" to true,
                "geofencingEnabled" to true,
                "joinedAt" to FieldValue.serverTimestamp(),
                "lastVisitAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val cust3Id = "mem_omar_$suffix"
        batch.set(
            db.collection("memberships").document(cust3Id),
            mapOf(
                "storeId" to storeId,
                "cardId" to cardId,
                "ownerId" to uid,
                "customerId" to "demo_omar_$suffix",
                "customerName" to "عمر حسن",
                "storeNameAr" to "ركنة كافيه",
                "storeNameEn" to "Roknah Cafe",
                "rewardTitleAr" to "قهوة مجانية",
                "rewardTitleEn" to "Free Specialty Coffee",
                "primaryColorHex" to "#123524",
                "accentColorHex" to "#D4AF37",
                "qrToken" to "MONAASBA:$cust3Id",
                "stampsCount" to 4,
                "stampsRequired" to 10,
                "rewardsEarned" to 0,
                "rewardsRedeemed" to 0,
                "notificationsEnabled" to true,
                "geofencingEnabled" to true,
                "joinedAt" to FieldValue.serverTimestamp(),
                "lastVisitAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        batch.commit().await()

        // 3. Create initial stamp audit events after memberships exist
        val eventsBatch = db.batch()
        eventsBatch.set(
            db.collection("stamp_events").document("evt_1_$suffix"),
            mapOf(
                "storeId" to storeId,
                "ownerId" to uid,
                "customerId" to uid,
                "membershipId" to primaryMemId,
                "branchId" to branchMaadiId,
                "branchNameAr" to "فرع المعادي",
                "branchNameEn" to "Maadi Branch",
                "customerName" to customerName,
                "eventType" to "stamp",
                "delta" to 1,
                "note" to "QR Scan • Iced Latte",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        eventsBatch.set(
            db.collection("stamp_events").document("evt_2_$suffix"),
            mapOf(
                "storeId" to storeId,
                "ownerId" to uid,
                "customerId" to "demo_sara_$suffix",
                "membershipId" to cust2Id,
                "branchId" to branchDokkiId,
                "branchNameAr" to "فرع الدقي",
                "branchNameEn" to "Dokki Branch",
                "customerName" to "سارة محمود",
                "eventType" to "redeem",
                "delta" to 0,
                "note" to "Free Specialty Coffee Redeemed",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        eventsBatch.commit().await()
    }

    suspend fun updateUserPreferences(
        preferredRole: String? = null,
        preferredLanguage: String? = null,
        marketingOptIn: Boolean? = null,
        locationOptIn: Boolean? = null
    ): Result<Unit> {
        val currentUid = auth.currentUser?.uid
        val path = "users/${currentUid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            preferredRole?.let { updates["preferredRole"] = it }
            preferredLanguage?.let { updates["preferredLanguage"] = it }
            marketingOptIn?.let { updates["marketingOptIn"] = it }
            locationOptIn?.let { updates["locationOptIn"] = it }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMembershipPreferences(
        membershipId: String,
        notificationsEnabled: Boolean,
        geofencingEnabled: Boolean
    ): Result<Unit> {
        val path = "memberships/$membershipId"
        return try {
            requireUserId()
            require(membershipId.isNotBlank())
            db.collection("memberships").document(membershipId).update(
                mapOf(
                    "notificationsEnabled" to notificationsEnabled,
                    "geofencingEnabled" to geofencingEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun scanQrAndStampCustomer(
        qrRaw: String,
        branch: Branch?
    ): Result<String> {
        val cleanToken = qrRaw.trim()
        val membershipId = when {
            cleanToken.startsWith("MONAASBA:") -> cleanToken.removePrefix("MONAASBA:").trim()
            else -> cleanToken
        }
        val path = "memberships/$membershipId"
        return try {
            val uid = requireUserId()
            require(membershipId.isNotBlank()) { "QR code is empty" }

            val memRef = db.collection("memberships").document(membershipId)
            val memSnap = memRef.get().await()
            val membership = memSnap.toObject(CustomerMembership::class.java, ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("لم يتم العثور على كارت العميل لهذا الرمز"))

            if (membership.ownerId != uid) {
                return Result.failure(IllegalAccessException("هذا الكارت يتبع نشاطاً تجارياً آخر"))
            }

            val required = membership.stampsRequired.coerceAtLeast(1)
            val incremented = membership.stampsCount + 1
            val earnedReward = incremented >= required
            val nextStamps = if (earnedReward) incremented - required else incremented
            val nextRewardsEarned = if (earnedReward) membership.rewardsEarned + 1 else membership.rewardsEarned

            val batch = db.batch()
            batch.update(
                memRef,
                mapOf(
                    "stampsCount" to nextStamps,
                    "rewardsEarned" to nextRewardsEarned,
                    "lastVisitAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (branch != null && branch.ownerId == uid) {
                batch.update(
                    db.collection("branches").document(branch.id),
                    mapOf(
                        "visitsCount" to (branch.visitsCount + 1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val eventRef = db.collection("stamp_events").document()
            batch.set(
                eventRef,
                mapOf(
                    "storeId" to membership.storeId,
                    "ownerId" to uid,
                    "customerId" to membership.customerId,
                    "membershipId" to membership.id,
                    "branchId" to (branch?.id ?: "main"),
                    "branchNameAr" to (branch?.nameAr ?: "الفرع الرئيسي"),
                    "branchNameEn" to (branch?.nameEn ?: "Main Branch"),
                    "customerName" to membership.customerName,
                    "eventType" to "stamp",
                    "delta" to 1,
                    "note" to if (earnedReward) "Completed card! Reward unlocked" else "QR Stamp ($nextStamps/$required)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            val summary = if (earnedReward) {
                "${membership.customerName} • 🎁 مكافأة جديدة مستحقة!"
            } else {
                "${membership.customerName} • $nextStamps / $required"
            }
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemCustomerReward(
        membership: CustomerMembership,
        branch: Branch?
    ): Result<Unit> {
        val path = "memberships/${membership.id}"
        return try {
            val uid = requireUserId()
            require(membership.availableRewards > 0) { "No available rewards to redeem" }

            val batch = db.batch()
            batch.update(
                db.collection("memberships").document(membership.id),
                mapOf(
                    "rewardsRedeemed" to (membership.rewardsRedeemed + 1),
                    "lastVisitAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val eventRef = db.collection("stamp_events").document()
            batch.set(
                eventRef,
                mapOf(
                    "storeId" to membership.storeId,
                    "ownerId" to uid,
                    "customerId" to membership.customerId,
                    "membershipId" to membership.id,
                    "branchId" to (branch?.id ?: "main"),
                    "branchNameAr" to (branch?.nameAr ?: "الفرع الرئيسي"),
                    "branchNameEn" to (branch?.nameEn ?: "Main Branch"),
                    "customerName" to membership.customerName,
                    "eventType" to "redeem",
                    "delta" to 0,
                    "note" to "Reward redeemed: ${membership.rewardTitleAr}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinStoreByQr(
        qrRaw: String,
        customerName: String
    ): Result<String> {
        val clean = qrRaw.trim()
        val storeId = clean.removePrefix("MONAASBA_STORE:").trim()
        val path = "memberships"
        return try {
            val uid = requireUserId()
            require(storeId.isNotBlank()) { "Store QR is empty" }

            val storeSnap = db.collection("stores").document(storeId).get().await()
            val store = storeSnap.toObject(Store::class.java, ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("Store not found"))

            val existing = db.collection("memberships")
                .whereEqualTo("customerId", uid)
                .get()
                .await()
                .toObjects(CustomerMembership::class.java, ServerTimestampBehavior.ESTIMATE)
                .firstOrNull { it.storeId == storeId }

            if (existing != null) {
                return Result.success(store.nameAr)
            }

            val cardSnap = db.collection("loyalty_cards")
                .whereEqualTo("active", true)
                .get()
                .await()
                .toObjects(LoyaltyCardTemplate::class.java, ServerTimestampBehavior.ESTIMATE)
                .firstOrNull { it.storeId == storeId }

            val memRef = db.collection("memberships").document()
            val memId = memRef.id
            memRef.set(
                mapOf(
                    "storeId" to store.id,
                    "cardId" to (cardSnap?.id ?: "default_card"),
                    "ownerId" to store.ownerId,
                    "customerId" to uid,
                    "customerName" to customerName.ifBlank { "عميل مناسبة" },
                    "storeNameAr" to store.nameAr,
                    "storeNameEn" to store.nameEn,
                    "rewardTitleAr" to (cardSnap?.rewardTitleAr ?: "مكافأة مجانية"),
                    "rewardTitleEn" to (cardSnap?.rewardTitleEn ?: "Free Reward"),
                    "primaryColorHex" to (cardSnap?.primaryColorHex ?: store.primaryColorHex),
                    "accentColorHex" to (cardSnap?.accentColorHex ?: store.accentColorHex),
                    "qrToken" to "MONAASBA:$memId",
                    "stampsCount" to 0,
                    "stampsRequired" to (cardSnap?.stampsRequired ?: 10),
                    "rewardsEarned" to 0,
                    "rewardsRedeemed" to 0,
                    "notificationsEnabled" to true,
                    "geofencingEnabled" to true,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "lastVisitAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("stamp_events").document().set(
                mapOf(
                    "storeId" to store.id,
                    "ownerId" to store.ownerId,
                    "customerId" to uid,
                    "membershipId" to memId,
                    "branchId" to "qr_join",
                    "branchNameAr" to store.nameAr,
                    "branchNameEn" to store.nameEn,
                    "customerName" to customerName.ifBlank { "عميل مناسبة" },
                    "eventType" to "join",
                    "delta" to 0,
                    "note" to "Joined via Store QR",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(store.nameAr)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLoyaltyCard(
        store: Store,
        existingCardId: String?,
        titleAr: String,
        titleEn: String,
        rewardTitleAr: String,
        rewardTitleEn: String,
        stampsRequired: Int,
        primaryColorHex: String,
        accentColorHex: String,
        iconType: String,
        active: Boolean
    ): Result<Unit> {
        val docRef = if (existingCardId.isNullOrBlank()) {
            db.collection("loyalty_cards").document()
        } else {
            db.collection("loyalty_cards").document(existingCardId)
        }
        return try {
            val uid = requireUserId()
            if (existingCardId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "storeId" to store.id,
                        "ownerId" to uid,
                        "storeNameAr" to store.nameAr,
                        "storeNameEn" to store.nameEn,
                        "titleAr" to titleAr.trim().take(80),
                        "titleEn" to titleEn.trim().take(80),
                        "rewardTitleAr" to rewardTitleAr.trim().take(120),
                        "rewardTitleEn" to rewardTitleEn.trim().take(120),
                        "stampsRequired" to stampsRequired.coerceIn(1, 30),
                        "primaryColorHex" to primaryColorHex,
                        "accentColorHex" to accentColorHex,
                        "iconType" to iconType,
                        "active" to active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "titleAr" to titleAr.trim().take(80),
                        "titleEn" to titleEn.trim().take(80),
                        "rewardTitleAr" to rewardTitleAr.trim().take(120),
                        "rewardTitleEn" to rewardTitleEn.trim().take(120),
                        "stampsRequired" to stampsRequired.coerceIn(1, 30),
                        "primaryColorHex" to primaryColorHex,
                        "accentColorHex" to accentColorHex,
                        "iconType" to iconType,
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleLoyaltyCardActive(card: LoyaltyCardTemplate): Result<Unit> {
        val path = "loyalty_cards/${card.id}"
        return try {
            requireUserId()
            db.collection("loyalty_cards").document(card.id).update(
                mapOf(
                    "active" to !card.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBranch(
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
        proximityMessageEn: String,
        active: Boolean
    ): Result<Unit> {
        val docRef = if (existingBranchId.isNullOrBlank()) {
            db.collection("branches").document()
        } else {
            db.collection("branches").document(existingBranchId)
        }
        return try {
            val uid = requireUserId()
            if (existingBranchId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "storeId" to store.id,
                        "ownerId" to uid,
                        "nameAr" to nameAr.trim().take(80),
                        "nameEn" to nameEn.trim().take(80),
                        "districtAr" to districtAr.trim().take(80),
                        "districtEn" to districtEn.trim().take(80),
                        "latitude" to latitude.coerceIn(-90.0, 90.0),
                        "longitude" to longitude.coerceIn(-180.0, 180.0),
                        "radiusMeters" to radiusMeters.coerceIn(50, 5000),
                        "proximityMessageAr" to proximityMessageAr.trim().take(240),
                        "proximityMessageEn" to proximityMessageEn.trim().take(240),
                        "active" to active,
                        "visitsCount" to 0,
                        "alertsSentCount" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "nameAr" to nameAr.trim().take(80),
                        "nameEn" to nameEn.trim().take(80),
                        "districtAr" to districtAr.trim().take(80),
                        "districtEn" to districtEn.trim().take(80),
                        "latitude" to latitude.coerceIn(-90.0, 90.0),
                        "longitude" to longitude.coerceIn(-180.0, 180.0),
                        "radiusMeters" to radiusMeters.coerceIn(50, 5000),
                        "proximityMessageAr" to proximityMessageAr.trim().take(240),
                        "proximityMessageEn" to proximityMessageEn.trim().take(240),
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveOfferCampaign(
        store: Store,
        branch: Branch?,
        titleAr: String,
        titleEn: String,
        messageTemplateAr: String,
        messageTemplateEn: String,
        triggerType: String,
        scheduledTimeLabel: String
    ): Result<Unit> {
        val docRef = db.collection("offers").document()
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "storeId" to store.id,
                    "ownerId" to uid,
                    "branchId" to (branch?.id ?: "all"),
                    "branchNameAr" to (branch?.nameAr ?: "جميع الفروع"),
                    "branchNameEn" to (branch?.nameEn ?: "All Branches"),
                    "titleAr" to titleAr.trim().take(100),
                    "titleEn" to titleEn.trim().take(100),
                    "messageTemplateAr" to messageTemplateAr.trim().take(280),
                    "messageTemplateEn" to messageTemplateEn.trim().take(280),
                    "triggerType" to triggerType,
                    "scheduledTimeLabel" to scheduledTimeLabel.trim().take(60),
                    "active" to true,
                    "sentCount" to 1,
                    "redeemedCount" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun logGeofenceAlertEvent(
        membership: CustomerMembership,
        branch: Branch
    ): Result<Unit> {
        val path = "stamp_events"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val eventRef = db.collection("stamp_events").document()
            batch.set(
                eventRef,
                mapOf(
                    "storeId" to branch.storeId,
                    "ownerId" to branch.ownerId,
                    "customerId" to uid,
                    "membershipId" to membership.id,
                    "branchId" to branch.id,
                    "branchNameAr" to branch.nameAr,
                    "branchNameEn" to branch.nameEn,
                    "customerName" to membership.customerName,
                    "eventType" to "geofence_alert",
                    "delta" to 0,
                    "note" to "Geofence triggered (${branch.radiusMeters}m)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            if (branch.ownerId == uid) {
                batch.update(
                    db.collection("branches").document(branch.id),
                    mapOf(
                        "alertsSentCount" to (branch.alertsSentCount + 1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
