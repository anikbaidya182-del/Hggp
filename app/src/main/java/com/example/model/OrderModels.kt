package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

enum class ProjectType(val labelBn: String) {
    ANDROID_APP("অ্যান্ড্রয়েড অ্যাপ"),
    WEBSITE("ওয়েবসাইট"),
    BOTH("অ্যাপ + ওয়েব");

    companion object {
        fun fromRaw(raw: String): ProjectType =
            entries.firstOrNull { it.name == raw } ?: ANDROID_APP
    }
}

enum class OrderStatus(val labelBn: String) {
    PENDING("অপেক্ষমাণ"),
    APPROVED("অনুমোদিত"),
    REJECTED("বাতিল");

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class BkashAccountType(val labelBn: String) {
    PERSONAL("Personal"),
    MERCHANT("Merchant"),
    AGENT("Agent");

    companion object {
        fun fromRaw(raw: String): BkashAccountType =
            entries.firstOrNull { it.name == raw } ?: PERSONAL
    }
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerEmail: String = "",
    val customerName: String = "",
    val projectType: String = ProjectType.ANDROID_APP.name,
    val appName: String = "",
    val features: String = "",
    val amount: Long = 0L,
    val trxId: String = "",
    val status: String = OrderStatus.PENDING.name,
    val adminNote: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val parsedProjectType: ProjectType
        get() = ProjectType.fromRaw(projectType)

    val parsedStatus: OrderStatus
        get() = OrderStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class PaymentSettings(
    @DocumentId val id: String = "",
    val bkashNumber: String = "",
    val accountType: String = BkashAccountType.PERSONAL.name,
    val instructions: String = "",
    val updatedBy: String = "",
    val updatedAt: Timestamp? = null,
) {
    val parsedAccountType: BkashAccountType
        get() = BkashAccountType.fromRaw(accountType)
}

@Keep
@IgnoreExtraProperties
data class SiteConfig(
    @DocumentId val id: String = "",
    val ordersOpen: Boolean = true,
    val announcement: String = "",
    val supportContact: String = "",
    val updatedBy: String = "",
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServicePackage(
    @DocumentId val id: String = "",
    val title: String = "",
    val projectType: String = ProjectType.ANDROID_APP.name,
    val description: String = "",
    val price: Long = 0L,
    val active: Boolean = true,
    val updatedBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val parsedProjectType: ProjectType
        get() = ProjectType.fromRaw(projectType)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
