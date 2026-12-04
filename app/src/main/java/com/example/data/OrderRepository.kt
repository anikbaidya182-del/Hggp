package com.example.data

import android.content.Context
import com.example.R
import com.example.model.BkashAccountType
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.PaymentSettings
import com.example.model.ProjectType
import com.example.model.ServicePackage
import com.example.model.SiteConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

enum class AdminAccessState {
    CHECKING,
    AUTHORIZED,
    DENIED,
}

class OrderRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Google Sign-In required before accessing Firestore.")
    }

    fun observeAdminAccess(userId: String, email: String?, isEmailVerified: Boolean): Flow<AdminAccessState> {
        if (userId.isBlank()) return flowOf(AdminAccessState.DENIED)
        if (isEmailVerified && email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
            return flowOf(AdminAccessState.AUTHORIZED)
        }
        val path = "$COLLECTION_ADMINS/$userId"
        return db.collection(COLLECTION_ADMINS).document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) AdminAccessState.AUTHORIZED else AdminAccessState.DENIED
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                }
                emit(AdminAccessState.DENIED)
            }
    }

    fun observePaymentSettings(): Flow<PaymentSettings?> = flow {
        val uid = requireUserId()
        val path = "$COLLECTION_SETTINGS/$DOC_BKASH"
        emitAll(
            db.collection(COLLECTION_SETTINGS).document(DOC_BKASH)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PaymentSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSiteConfig(): Flow<SiteConfig?> = flow {
        val uid = requireUserId()
        val path = "$COLLECTION_SETTINGS/$DOC_SITE"
        emitAll(
            db.collection(COLLECTION_SETTINGS).document(DOC_SITE)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            SiteConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllServices(): Flow<List<ServicePackage>> = flow {
        val uid = requireUserId()
        val path = COLLECTION_SERVICES
        emitAll(
            db.collection(COLLECTION_SERVICES)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ServicePackage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllOrders(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val path = COLLECTION_ORDERS
        emitAll(
            db.collection(COLLECTION_ORDERS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Order::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun deleteOrder(orderId: String): Result<Unit> {
        val docPath = "$COLLECTION_ORDERS/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID cannot be blank" }
            db.collection(COLLECTION_ORDERS).document(orderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reviewOrder(
        orderId: String,
        newStatus: OrderStatus,
        adminNote: String = "",
    ): Result<Unit> {
        val docPath = "$COLLECTION_ORDERS/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID cannot be blank" }
            val cleanNote = adminNote.trim().take(500)
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanNote.isNotEmpty()) {
                updates["adminNote"] = cleanNote
            }
            db.collection(COLLECTION_ORDERS).document(orderId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePaymentSettings(
        bkashNumber: String,
        accountType: BkashAccountType,
        instructions: String,
    ): Result<Unit> {
        val docPath = "$COLLECTION_SETTINGS/$DOC_BKASH"
        return try {
            val uid = requireUserId()
            val cleanNumber = bkashNumber.trim()
            val cleanInstructions = instructions.trim().take(300)
            require(cleanNumber.length in 6..25) { "সঠিক বিকাশ নম্বর লিখুন" }

            val payload = mapOf(
                "bkashNumber" to cleanNumber,
                "accountType" to accountType.name,
                "instructions" to cleanInstructions.takeIf { it.isNotEmpty() },
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            db.collection(COLLECTION_SETTINGS).document(DOC_BKASH)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveSiteConfig(
        ordersOpen: Boolean,
        announcement: String,
        supportContact: String,
    ): Result<Unit> {
        val docPath = "$COLLECTION_SETTINGS/$DOC_SITE"
        return try {
            val uid = requireUserId()
            val cleanAnnouncement = announcement.trim().take(300)
            val cleanSupport = supportContact.trim().take(80)

            val payload = mapOf(
                "ordersOpen" to ordersOpen,
                "announcement" to cleanAnnouncement.takeIf { it.isNotEmpty() },
                "supportContact" to cleanSupport.takeIf { it.isNotEmpty() },
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            db.collection(COLLECTION_SETTINGS).document(DOC_SITE)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveServicePackage(
        serviceId: String?,
        title: String,
        projectType: ProjectType,
        description: String,
        price: Long,
        active: Boolean,
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        var docPath = COLLECTION_SERVICES
        return try {
            val uid = requireUserId()
            require(cleanTitle.length in 1..80) { "প্যাকেজের নাম লিখুন (সর্বোচ্চ ৮০ অক্ষর)" }
            require(cleanDesc.length in 1..500) { "প্যাকেজের বিবরণ লিখুন (সর্বোচ্চ ৫০০ অক্ষর)" }
            require(price in 1L..10_000_000L) { "সঠিক মূল্য লিখুন" }

            if (serviceId.isNullOrBlank()) {
                val docRef = db.collection(COLLECTION_SERVICES).document()
                docPath = docRef.path
                val payload = mapOf(
                    "title" to cleanTitle,
                    "projectType" to projectType.name,
                    "description" to cleanDesc,
                    "price" to price,
                    "active" to active,
                    "updatedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                docPath = "$COLLECTION_SERVICES/$serviceId"
                db.collection(COLLECTION_SERVICES).document(serviceId)
                    .update(
                        mapOf(
                            "title" to cleanTitle,
                            "projectType" to projectType.name,
                            "description" to cleanDesc,
                            "price" to price,
                            "active" to active,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleServiceActive(serviceId: String, active: Boolean): Result<Unit> {
        val docPath = "$COLLECTION_SERVICES/$serviceId"
        return try {
            val uid = requireUserId()
            require(serviceId.isNotBlank()) { "Service ID cannot be blank" }
            db.collection(COLLECTION_SERVICES).document(serviceId)
                .update(
                    mapOf(
                        "active" to active,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteServicePackage(serviceId: String): Result<Unit> {
        val docPath = "$COLLECTION_SERVICES/$serviceId"
        return try {
            requireUserId()
            require(serviceId.isNotBlank()) { "Service ID cannot be blank" }
            db.collection(COLLECTION_SERVICES).document(serviceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "anikbaidy67@gmail.com"
        private const val COLLECTION_ORDERS = "orders"
        private const val COLLECTION_SETTINGS = "settings"
        private const val COLLECTION_SERVICES = "services"
        private const val COLLECTION_ADMINS = "admins"
        private const val DOC_BKASH = "bkash"
        private const val DOC_SITE = "site"
    }
}
