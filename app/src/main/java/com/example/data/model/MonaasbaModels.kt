package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(val code: String) {
    AR("ar"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: AR
    }
}

enum class AppRole(val code: String) {
    CUSTOMER("customer"),
    MERCHANT("merchant");

    companion object {
        fun fromCode(code: String?): AppRole =
            entries.firstOrNull { it.code == code } ?: CUSTOMER
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val preferredRole: String = "customer",
    val preferredLanguage: String = "ar",
    val marketingOptIn: Boolean = true,
    val locationOptIn: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Store(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val category: String = "cafe",
    val planTier: String = "growth",
    val primaryColorHex: String = "#123524",
    val accentColorHex: String = "#D4AF37",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Branch(
    @DocumentId val id: String = "",
    val storeId: String = "",
    val ownerId: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val districtAr: String = "",
    val districtEn: String = "",
    val latitude: Double = 29.9602,
    val longitude: Double = 31.2569,
    val radiusMeters: Int = 300,
    val proximityMessageAr: String = "",
    val proximityMessageEn: String = "",
    val active: Boolean = true,
    val visitsCount: Int = 0,
    val alertsSentCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LoyaltyCardTemplate(
    @DocumentId val id: String = "",
    val storeId: String = "",
    val ownerId: String = "",
    val storeNameAr: String = "",
    val storeNameEn: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val rewardTitleAr: String = "",
    val rewardTitleEn: String = "",
    val stampsRequired: Int = 10,
    val primaryColorHex: String = "#123524",
    val accentColorHex: String = "#D4AF37",
    val iconType: String = "coffee",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerMembership(
    @DocumentId val id: String = "",
    val storeId: String = "",
    val cardId: String = "",
    val ownerId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val storeNameAr: String = "",
    val storeNameEn: String = "",
    val rewardTitleAr: String = "",
    val rewardTitleEn: String = "",
    val primaryColorHex: String = "#123524",
    val accentColorHex: String = "#D4AF37",
    val qrToken: String = "",
    val stampsCount: Int = 0,
    val stampsRequired: Int = 10,
    val rewardsEarned: Int = 0,
    val rewardsRedeemed: Int = 0,
    val notificationsEnabled: Boolean = true,
    val geofencingEnabled: Boolean = true,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val lastVisitAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val availableRewards: Int
        get() = (rewardsEarned - rewardsRedeemed).coerceAtLeast(0)
}

@Keep
@IgnoreExtraProperties
data class OfferCampaign(
    @DocumentId val id: String = "",
    val storeId: String = "",
    val ownerId: String = "",
    val branchId: String = "all",
    val branchNameAr: String = "",
    val branchNameEn: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val messageTemplateAr: String = "",
    val messageTemplateEn: String = "",
    val triggerType: String = "proximity",
    val scheduledTimeLabel: String = "",
    val active: Boolean = true,
    val sentCount: Int = 0,
    val redeemedCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StampEvent(
    @DocumentId val id: String = "",
    val storeId: String = "",
    val ownerId: String = "",
    val customerId: String = "",
    val membershipId: String = "",
    val branchId: String = "",
    val branchNameAr: String = "",
    val branchNameEn: String = "",
    val customerName: String = "",
    val eventType: String = "stamp",
    val delta: Int = 1,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class PricingPlan(
    val id: String,
    val name: String,
    val priceAr: String,
    val priceEn: String,
    val featuresAr: List<String>,
    val featuresEn: List<String>,
    val highlighted: Boolean = false
)

object MonaasbaPricingCatalog {
    val plans = listOf(
        PricingPlan(
            id = "starter",
            name = "Starter",
            priceAr = "199 جنيه/شهر",
            priceEn = "199 EGP / mo",
            featuresAr = listOf("كارت ولاء رقمي واحد", "فرع واحد + رمز QR", "لوحة متابعة أساسية"),
            featuresEn = listOf("1 Digital Loyalty Card", "1 Branch + QR Join", "Core Merchant Overview")
        ),
        PricingPlan(
            id = "growth",
            name = "Growth",
            priceAr = "399 جنيه/شهر",
            priceEn = "399 EGP / mo",
            featuresAr = listOf("كروت ولاء غير محدودة", "تنبيهات جغرافية ذكية", "عروض مخصصة وتحليلات"),
            featuresEn = listOf("Unlimited Loyalty Cards", "Smart Geofencing Alerts", "Campaigns & Analytics"),
            highlighted = true
        ),
        PricingPlan(
            id = "business",
            name = "Business",
            priceAr = "699 جنيه/شهر",
            priceEn = "699 EGP / mo",
            featuresAr = listOf("تعدد الفروع بنطاق مستقل", "مقارنة أداء الفروع", "تقارير عودة العملاء"),
            featuresEn = listOf("Multi-Branch Geofences", "Branch Comparison Reports", "Retention & ROI Insights")
        ),
        PricingPlan(
            id = "enterprise",
            name = "Enterprise",
            priceAr = "حسب الاتفاق",
            priceEn = "Custom Pricing",
            featuresAr = listOf("سلاسل تجارية كبرى", "تكامل مع أنظمة POS", "دعم فني مخصص"),
            featuresEn = listOf("Large Retail Chains", "POS System Integration", "Dedicated Account Team")
        )
    )
}
