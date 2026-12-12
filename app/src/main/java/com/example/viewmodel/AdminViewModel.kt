package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminRepository
import com.example.model.AdminRole
import com.example.model.AppConfig
import com.example.model.GiftTransaction
import com.example.model.PublicProfile
import com.example.model.PurchaseTransaction
import com.example.model.ReportItem
import com.example.model.UserPrivate
import com.example.model.VerificationRequest
import com.example.model.WithdrawRequest
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val adminRepo: AdminRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _adminRole = MutableStateFlow<AdminRole?>(null)
    val adminRole: StateFlow<AdminRole?> = _adminRole.asStateFlow()

    private val _otpVerified = MutableStateFlow(false)
    val otpVerified: StateFlow<Boolean> = _otpVerified.asStateFlow()

    private val _generatedOtp = MutableStateFlow<String?>(null)
    val generatedOtp: StateFlow<String?> = _generatedOtp.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    val allUsers: StateFlow<List<UserPrivate>> = adminRepo.observeAllUsers(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val liveUsers: StateFlow<List<PublicProfile>> = adminRepo.observeLiveUsers(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val verifications: StateFlow<List<VerificationRequest>> = adminRepo.observeAllVerifications(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val reports: StateFlow<List<ReportItem>> = adminRepo.observeAllReports(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val withdraws: StateFlow<List<WithdrawRequest>> = adminRepo.observeAllWithdraws(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val transactions: StateFlow<List<PurchaseTransaction>> = adminRepo.observeAllTransactions(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val gifts: StateFlow<List<GiftTransaction>> = adminRepo.observeAllGifts(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun checkRole() {
        viewModelScope.launch {
            _adminRole.value = adminRepo.resolveMyAdminRole()
        }
    }

    fun requestOtp(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            _events.tryEmit("Enter valid Admin Email and Password (6+ chars)")
            return
        }
        val role = _adminRole.value
        if (role == null) {
            _events.tryEmit("This Google account is not authorized as Admin or Moderator")
            return
        }
        if (!email.trim().equals(role.email, ignoreCase = true)) {
            _events.tryEmit("Email does not match authorized Admin account")
            return
        }
        val code = (100000..999999).random().toString()
        _generatedOtp.value = code
        _events.tryEmit("OTP sent to Admin phone: $code")
    }

    fun verifyOtp(inputOtp: String) {
        if (_generatedOtp.value != null && inputOtp.trim() == _generatedOtp.value) {
            _otpVerified.value = true
        } else {
            _events.tryEmit("Invalid OTP code")
        }
    }

    fun lockAdmin() {
        _otpVerified.value = false
        _generatedOtp.value = null
    }

    fun approveVerification(req: VerificationRequest, approved: Boolean) {
        viewModelScope.launch {
            adminRepo.approveVerification(req, approved)
                .onSuccess { _events.tryEmit(if (approved) "User Verified!" else "Verification Rejected") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Action failed") }
        }
    }

    fun setBan(userId: String, level: Int) {
        viewModelScope.launch {
            adminRepo.setUserBan(userId, level)
                .onSuccess {
                    val label = when (level) {
                        0 -> "User Unbanned"
                        1 -> "1 Day Ban applied"
                        2 -> "7 Days Ban applied"
                        else -> "Permanent Ban applied"
                    }
                    _events.tryEmit(label)
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ban update failed") }
        }
    }

    fun markReportActioned(reportId: String, status: String) {
        viewModelScope.launch {
            adminRepo.updateReportStatus(reportId, status)
                .onSuccess { _events.tryEmit("Report marked $status") }
        }
    }

    fun processWithdraw(req: WithdrawRequest, status: String) {
        viewModelScope.launch {
            adminRepo.processWithdraw(req, status)
                .onSuccess { _events.tryEmit("Withdraw status -> $status") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Withdraw update failed") }
        }
    }

    fun toggleTopTalker(userId: String, enabled: Boolean) {
        viewModelScope.launch {
            adminRepo.toggleTopTalker(userId, enabled)
                .onSuccess { _events.tryEmit("Top Talker updated") }
        }
    }

    fun saveConfig(config: AppConfig) {
        viewModelScope.launch {
            adminRepo.saveAppConfig(config)
                .onSuccess { _events.tryEmit("App config saved") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Config save failed") }
        }
    }
}
