package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminAccessState
import com.example.data.OrderRepository
import com.example.model.BkashAccountType
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.PaymentSettings
import com.example.model.ProjectType
import com.example.model.ServicePackage
import com.example.model.SiteConfig
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class OrderViewModel(
    private val repository: OrderRepository,
    private val currentUserId: String,
    private val userEmail: String?,
    private val isEmailVerified: Boolean,
) : ViewModel() {

    val adminAccessState: StateFlow<AdminAccessState> = repository
        .observeAdminAccess(currentUserId, userEmail, isEmailVerified)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = if (isEmailVerified &&
                userEmail.equals(OrderRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
            ) {
                AdminAccessState.AUTHORIZED
            } else {
                AdminAccessState.CHECKING
            }
        )

    val paymentSettings: StateFlow<PaymentSettings?> = adminAccessState
        .flatMapLatest { access ->
            if (access != AdminAccessState.AUTHORIZED) {
                flowOf(null)
            } else {
                repository.observePaymentSettings()
                    .catch { error ->
                        val firestoreError = unwrapFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing payment settings", firestoreError ?: error)
                        emit(null)
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val siteConfig: StateFlow<SiteConfig?> = adminAccessState
        .flatMapLatest { access ->
            if (access != AdminAccessState.AUTHORIZED) {
                flowOf(null)
            } else {
                repository.observeSiteConfig()
                    .catch { error ->
                        val firestoreError = unwrapFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing site config", firestoreError ?: error)
                        emit(null)
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val adminServicesState: StateFlow<UiState<List<ServicePackage>>> = adminAccessState
        .flatMapLatest { access ->
            if (access != AdminAccessState.AUTHORIZED) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeAllServices()
                    .map<List<ServicePackage>, UiState<List<ServicePackage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = unwrapFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing admin services", rootError)
                        emit(UiState.Error(rootError.localizedMessage ?: "প্যাকেজ লোড করা যায়নি"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val adminOrdersState: StateFlow<UiState<List<Order>>> = adminAccessState
        .flatMapLatest { access ->
            if (access != AdminAccessState.AUTHORIZED) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeAllOrders()
                    .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = unwrapFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing admin orders", rootError)
                        emit(UiState.Error(rootError.localizedMessage ?: "অর্ডার লোড করা যায়নি"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun clearFeedbackMessage() {
        _feedbackMessage.value = null
    }

    fun deleteOrder(orderId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteOrder(orderId)
            _isBusy.value = false
            result.fold(
                onSuccess = { _feedbackMessage.value = "অর্ডার মুছে ফেলা হয়েছে" },
                onFailure = { err -> _feedbackMessage.value = err.localizedMessage ?: "মুছে ফেলা যায়নি" }
            )
        }
    }

    fun reviewOrder(orderId: String, newStatus: OrderStatus, adminNote: String = "") {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.reviewOrder(orderId, newStatus, adminNote)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = when (newStatus) {
                        OrderStatus.APPROVED -> "অর্ডার অনুমোদিত হয়েছে ✅"
                        OrderStatus.REJECTED -> "অর্ডার বাতিল করা হয়েছে"
                        OrderStatus.PENDING -> "স্ট্যাটাস অপেক্ষমাণ করা হয়েছে"
                    }
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "স্ট্যাটাস পরিবর্তন করা যায়নি"
                }
            )
        }
    }

    fun savePaymentSettings(
        bkashNumber: String,
        accountType: BkashAccountType,
        instructions: String,
    ) {
        if (bkashNumber.trim().length < 6) {
            _feedbackMessage.value = "সঠিক বিকাশ নম্বর লিখুন"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.savePaymentSettings(bkashNumber, accountType, instructions)
            _isBusy.value = false
            result.fold(
                onSuccess = { _feedbackMessage.value = "বিকাশ পেমেন্ট সেটিংস সেভ হয়েছে" },
                onFailure = { err -> _feedbackMessage.value = err.localizedMessage ?: "সেভ করা যায়নি" }
            )
        }
    }

    fun saveSiteConfig(
        ordersOpen: Boolean,
        announcement: String,
        supportContact: String,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveSiteConfig(ordersOpen, announcement, supportContact)
            _isBusy.value = false
            result.fold(
                onSuccess = { _feedbackMessage.value = "ওয়েবসাইট কন্ট্রোল সেটিংস আপডেট হয়েছে" },
                onFailure = { err -> _feedbackMessage.value = err.localizedMessage ?: "আপডেট করা যায়নি" }
            )
        }
    }

    fun saveServicePackage(
        serviceId: String?,
        title: String,
        projectType: ProjectType,
        description: String,
        priceText: String,
        active: Boolean,
        onSuccess: () -> Unit,
    ) {
        val price = priceText.trim().toLongOrNull()
        if (title.trim().isEmpty() || description.trim().isEmpty() || price == null || price <= 0L) {
            _feedbackMessage.value = "প্যাকেজের নাম, বিবরণ ও সঠিক মূল্য লিখুন"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveServicePackage(
                serviceId = serviceId,
                title = title,
                projectType = projectType,
                description = description,
                price = price,
                active = active,
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "সার্ভিস প্যাকেজ সেভ হয়েছে"
                    onSuccess()
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "প্যাকেজ সেভ করা যায়নি"
                }
            )
        }
    }

    fun toggleServiceActive(serviceId: String, active: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.toggleServiceActive(serviceId, active)
            _isBusy.value = false
            result.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "আপডেট করা যায়নি"
            }
        }
    }

    fun deleteServicePackage(serviceId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteServicePackage(serviceId)
            _isBusy.value = false
            result.fold(
                onSuccess = { _feedbackMessage.value = "প্যাকেজ মুছে ফেলা হয়েছে" },
                onFailure = { err -> _feedbackMessage.value = err.localizedMessage ?: "মুছে ফেলা যায়নি" }
            )
        }
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "OrderVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
