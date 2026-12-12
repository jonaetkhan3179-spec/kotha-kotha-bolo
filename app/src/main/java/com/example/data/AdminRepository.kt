package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.AdminRole
import com.example.model.AppConfig
import com.example.model.GiftTransaction
import com.example.model.PublicProfile
import com.example.model.PurchaseTransaction
import com.example.model.ReportItem
import com.example.model.UserPrivate
import com.example.model.VerificationRequest
import com.example.model.WithdrawRequest
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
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

private const val BOOTSTRAPPED_OWNER_EMAIL = "jonaetkhan3179@gmail.com"

class AdminRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun <T> Flow<T>.handleAdminStream(uid: String, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, OperationType.LIST, path)
            }
            throw error
        }

    suspend fun resolveMyAdminRole(): AdminRole? {
        val user = auth.currentUser ?: return null
        return try {
            val snap = db.collection("admins").document(user.uid).get().await()
            if (snap.exists()) {
                snap.toObject(AdminRole::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else if (user.email.equals(BOOTSTRAPPED_OWNER_EMAIL, ignoreCase = true) && user.isEmailVerified) {
                val role = AdminRole(
                    id = user.uid,
                    userId = user.uid,
                    email = user.email.orEmpty(),
                    role = "MAIN_ADMIN",
                    adminPhone = ""
                )
                db.collection("admins").document(user.uid).set(
                    mapOf(
                        "userId" to user.uid,
                        "email" to user.email.orEmpty(),
                        "role" to "MAIN_ADMIN",
                        "adminPhone" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                role
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/${user.uid}")
            null
        }
    }

    fun observeAllUsers(uid: String): Flow<List<UserPrivate>> = flow {
        emitAll(
            db.collection("users").snapshots()
                .map { it.toObjects(UserPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleAdminStream(uid, "users")
        )
    }

    fun observeLiveUsers(uid: String): Flow<List<PublicProfile>> = flow {
        emitAll(
            db.collection("public_profiles").snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.online }
                }
                .handleAdminStream(uid, "public_profiles")
        )
    }

    fun observeAllVerifications(uid: String): Flow<List<VerificationRequest>> = flow {
        emitAll(
            db.collection("verifications").snapshots()
                .map { snap ->
                    snap.toObjects(VerificationRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleAdminStream(uid, "verifications")
        )
    }

    fun observeAllReports(uid: String): Flow<List<ReportItem>> = flow {
        emitAll(
            db.collection("reports").snapshots()
                .map { snap ->
                    snap.toObjects(ReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleAdminStream(uid, "reports")
        )
    }

    fun observeAllWithdraws(uid: String): Flow<List<WithdrawRequest>> = flow {
        emitAll(
            db.collection("withdraw_requests").snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleAdminStream(uid, "withdraw_requests")
        )
    }

    fun observeAllTransactions(uid: String): Flow<List<PurchaseTransaction>> = flow {
        emitAll(
            db.collection("transactions").snapshots()
                .map { snap ->
                    snap.toObjects(PurchaseTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleAdminStream(uid, "transactions")
        )
    }

    fun observeAllGifts(uid: String): Flow<List<GiftTransaction>> = flow {
        emitAll(
            db.collection("gift_transactions").snapshots()
                .map { snap ->
                    snap.toObjects(GiftTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleAdminStream(uid, "gift_transactions")
        )
    }

    suspend fun approveVerification(req: VerificationRequest, approved: Boolean): Result<Unit> {
        val reviewer = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        return try {
            val status = if (approved) "APPROVED" else "REJECTED"
            val batch = db.batch()
            batch.update(
                db.collection("verifications").document(req.id),
                mapOf(
                    "status" to status,
                    "reviewedBy" to reviewer,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(req.userId),
                mapOf(
                    "verified" to approved,
                    "verificationStatus" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("public_profiles").document(req.userId),
                mapOf(
                    "verified" to approved,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "verifications/${req.id}")
            Result.failure(e)
        }
    }

    suspend fun setUserBan(userId: String, banLevel: Int): Result<Unit> {
        return try {
            val nowMs = System.currentTimeMillis()
            val bannedUntilMs = when (banLevel) {
                1 -> nowMs + 1L * 24L * 3600L * 1000L
                2 -> nowMs + 7L * 24L * 3600L * 1000L
                3 -> Long.MAX_VALUE / 2
                else -> 0L
            }
            val warnMsg = when (banLevel) {
                1 -> "Banned for 1 Day due to safety reports"
                2 -> "Banned for 7 Days by Admin"
                3 -> "Permanently Banned by Admin"
                else -> ""
            }
            db.collection("users").document(userId).update(
                mapOf(
                    "banLevel" to banLevel.toLong(),
                    "bannedUntilMs" to bannedUntilMs,
                    "warningMessage" to warnMsg,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
            Result.failure(e)
        }
    }

    suspend fun updateReportStatus(reportId: String, status: String): Result<Unit> {
        return try {
            db.collection("reports").document(reportId).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
            Result.failure(e)
        }
    }

    suspend fun processWithdraw(req: WithdrawRequest, newStatus: String): Result<Unit> {
        return try {
            val userDoc = db.collection("users").document(req.userId).get().await()
            val locked = userDoc.getLong("lockedWithdrawBalanceTaka") ?: 0L
            val available = userDoc.getLong("withdrawBalanceTaka") ?: 0L
            val batch = db.batch()
            batch.update(
                db.collection("withdraw_requests").document(req.id),
                mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
            )
            when (newStatus) {
                "MONEY_SENT" -> {
                    batch.update(
                        db.collection("users").document(req.userId),
                        mapOf(
                            "lockedWithdrawBalanceTaka" to (locked - req.amountTaka).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                "REJECTED" -> {
                    batch.update(
                        db.collection("users").document(req.userId),
                        mapOf(
                            "lockedWithdrawBalanceTaka" to (locked - req.amountTaka).coerceAtLeast(0L),
                            "withdrawBalanceTaka" to (available + req.amountTaka),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "withdraw_requests/${req.id}")
            Result.failure(e)
        }
    }

    suspend fun toggleTopTalker(userId: String, enabled: Boolean): Result<Unit> {
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(userId),
                mapOf("topTalker" to enabled, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("public_profiles").document(userId),
                mapOf("topTalker" to enabled, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
            Result.failure(e)
        }
    }

    suspend fun saveAppConfig(config: AppConfig): Result<Unit> {
        return try {
            db.collection("app_config").document("global").set(
                mapOf(
                    "maintenanceMode" to config.maintenanceMode,
                    "maintenanceMessage" to config.maintenanceMessage.take(200),
                    "noticeBanner" to config.noticeBanner.take(300),
                    "coinPackagePrices" to config.coinPackagePrices,
                    "subscribePackagePrices" to config.subscribePackagePrices,
                    "topTalkerUids" to config.topTalkerUids,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_config/global")
            Result.failure(e)
        }
    }
}
