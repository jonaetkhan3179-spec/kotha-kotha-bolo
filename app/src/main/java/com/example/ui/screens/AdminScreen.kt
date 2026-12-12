package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppConfig
import com.example.model.CoinPackage
import com.example.model.SubscribePackage
import com.example.ui.theme.KothaPink
import com.example.ui.theme.KothaPurple
import com.example.viewmodel.AdminViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(
    adminViewModel: AdminViewModel,
    appConfig: AppConfig,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    LaunchedEffect(Unit) {
        adminViewModel.checkRole()
        adminViewModel.events.collect { msg -> onShowMessage(msg) }
    }

    val adminRole by adminViewModel.adminRole.collectAsStateWithLifecycle()
    val otpVerified by adminViewModel.otpVerified.collectAsStateWithLifecycle()
    val generatedOtp by adminViewModel.generatedOtp.collectAsStateWithLifecycle()

    val allUsers by adminViewModel.allUsers.collectAsStateWithLifecycle()
    val liveUsers by adminViewModel.liveUsers.collectAsStateWithLifecycle()
    val verifications by adminViewModel.verifications.collectAsStateWithLifecycle()
    val reports by adminViewModel.reports.collectAsStateWithLifecycle()
    val withdraws by adminViewModel.withdraws.collectAsStateWithLifecycle()
    val transactions by adminViewModel.transactions.collectAsStateWithLifecycle()
    val gifts by adminViewModel.gifts.collectAsStateWithLifecycle()

    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = KothaPurple)
                    Text("Kotha Admin", fontWeight = FontWeight.Bold)
                }
            },
            navigationIcon = {
                IconButton(onClick = {
                    adminViewModel.lockAdmin()
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        if (!otpVerified) {
            // Email + Password + OTP Lock Gate
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = KothaPink)
                                Text("Admin Security Lock", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = when (adminRole?.role) {
                                    "MAIN_ADMIN" -> "Authorized Role: Main Admin (${adminRole?.email})"
                                    "MODERATOR" -> "Authorized Role: Moderator (${adminRole?.email})"
                                    else -> "Protected /admin panel. Sign in with an authorized Main Admin or Moderator Google account."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Admin Email") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_email_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text("Admin Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_password_input")
                    )
                }
                item {
                    Button(
                        onClick = { adminViewModel.requestOtp(emailInput, passwordInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = KothaPurple),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_send_otp_btn")
                    ) {
                        Text("Send OTP to Admin Phone", fontWeight = FontWeight.Bold)
                    }
                }

                if (generatedOtp != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Verification OTP Code: $generatedOtp",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = otpInput,
                            onValueChange = { otpInput = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text("Enter 6-digit OTP") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("admin_otp_input")
                        )
                    }
                    item {
                        BigPinkButton(
                            text = "Unlock Admin Panel",
                            testTag = "admin_unlock_btn",
                            onClick = { adminViewModel.verifyOtp(otpInput) }
                        )
                    }
                }
            }
            return
        }

        val isMainAdmin = adminRole?.role == "MAIN_ADMIN"
        val tabs = if (isMainAdmin) {
            listOf("Dashboard", "Users", "Verify", "Reports", "Live", "Money", "Withdraw", "Controls")
        } else {
            // Section 12H: Moderator has ONLY Verify, Report, Live Users
            listOf("Verify", "Reports", "Live")
        }
        var selectedTabIdx by remember(tabs.size) { mutableIntStateOf(0) }
        val activeTab = tabs.getOrElse(selectedTabIdx) { tabs.first() }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tabs.indices.toList()) { idx ->
                FilterChip(
                    selected = selectedTabIdx == idx,
                    onClick = { selectedTabIdx = idx },
                    label = { Text(tabs[idx]) }
                )
            }
        }

        when (activeTab) {
            "Dashboard" -> {
                val startOfDayMs = remember {
                    Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                    }.timeInMillis
                }
                val todayUsers = allUsers.count { (it.createdAt?.toDate()?.time ?: 0L) >= startOfDayMs }
                val coinSellTotal = transactions.filter { it.kind == "COIN" }.sumOf { it.amountTaka }
                val subSellTotal = transactions.filter { it.kind == "SUBSCRIBE" }.sumOf { it.amountTaka }
                val giftOwnerShare = gifts.sumOf { it.ownerTaka }
                val withdrawDone = withdraws.filter { it.status == "MONEY_SENT" }.sumOf { it.amountTaka }
                val withdrawPending = withdraws.filter { it.status == "PENDING" || it.status == "APPROVED" }.sumOf { it.amountTaka }
                val netBalance = (coinSellTotal + subSellTotal + giftOwnerShare) - withdrawDone

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { AdminStatCard("Today New Users", "$todayUsers") }
                    item { AdminStatCard("Total Registered Users", "${allUsers.size}") }
                    item { AdminStatCard("Today & Total Coin Sales", "$coinSellTotal Taka") }
                    item { AdminStatCard("Subscribe Sales", "$subSellTotal Taka") }
                    item { AdminStatCard("Gift Owner Share (60%)", "$giftOwnerShare Taka") }
                    item { AdminStatCard("Withdraw Completed / Pending", "$withdrawDone Tk / $withdrawPending Tk") }
                    item { AdminStatCard("Estimated Net Balance", "$netBalance Taka", highlight = true) }
                }
            }

            "Users" -> {
                var query by remember { mutableStateOf("") }
                val filtered = allUsers.filter {
                    query.isBlank() ||
                        it.displayName.contains(query, ignoreCase = true) ||
                        it.phoneNumber.contains(query, ignoreCase = true)
                }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("Search by Name or Phone") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(filtered, key = { it.userId }) { u ->
                        val userTxCount = transactions.count { it.userId == u.userId }
                        val userGiftCount = gifts.count { it.senderId == u.userId || it.receiverId == u.userId }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                VerifiedNameRow(name = "${u.displayName} (${u.age})", verified = u.verified)
                                Text("Phone: ${u.phoneNumber.ifBlank { "None" }} • Coins: ${u.coinBalance} • Reports: ${u.reportCount}")
                                Text("History: $userTxCount purchases • $userGiftCount gifts • Talk: ${u.totalTalkMinutes}m", style = MaterialTheme.typography.bodySmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = u.topTalker,
                                        onClick = { adminViewModel.toggleTopTalker(u.userId, !u.topTalker) },
                                        label = { Text(if (u.topTalker) "Top Talker ✓" else "Make Top Talker") }
                                    )
                                    OutlinedButton(onClick = { adminViewModel.setBan(u.userId, 1) }) { Text("1d Ban") }
                                    OutlinedButton(onClick = { adminViewModel.setBan(u.userId, 2) }) { Text("7d Ban") }
                                    OutlinedButton(onClick = { adminViewModel.setBan(u.userId, 3) }) { Text("Perm Ban") }
                                    if (u.banLevel > 0) {
                                        Button(onClick = { adminViewModel.setBan(u.userId, 0) }) { Text("Unban") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Verify" -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (verifications.isEmpty()) {
                        item { Text("No verification requests yet.") }
                    } else {
                        items(verifications, key = { it.id }) { req ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${req.userName} (${req.age}) • ${req.docType}", fontWeight = FontWeight.Bold)
                                    Text("Status: ${req.status} • Live Selfie: ${req.selfieCaptured}", style = MaterialTheme.typography.bodySmall)
                                    Text("Doc: ${req.docSummary}", style = MaterialTheme.typography.bodySmall)
                                    Text("AI Assessment: ${req.aiAssessment}", style = MaterialTheme.typography.bodySmall, color = KothaPurple)
                                    if (req.status == "PENDING") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button(
                                                onClick = { adminViewModel.approveVerification(req, true) },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                                            ) { Text("Approve") }
                                            OutlinedButton(
                                                onClick = { adminViewModel.approveVerification(req, false) }
                                            ) { Text("Reject", color = MaterialTheme.colorScheme.error) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Reports" -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (reports.isEmpty()) {
                        item { Text("No reports submitted.") }
                    } else {
                        items(reports, key = { it.id }) { rep ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${rep.reportedUserName} • ${rep.reason} (${rep.source})", fontWeight = FontWeight.Bold)
                                    Text("Status: ${rep.status}", style = MaterialTheme.typography.labelSmall, color = KothaPink)
                                    if (rep.reportedChatExcerpt.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Reported Excerpt Only:\n${rep.reportedChatExcerpt}",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = {
                                            adminViewModel.setBan(rep.reportedUserId, 1)
                                            adminViewModel.markReportActioned(rep.id, "ACTIONED")
                                        }) { Text("1d Ban") }
                                        OutlinedButton(onClick = {
                                            adminViewModel.setBan(rep.reportedUserId, 2)
                                            adminViewModel.markReportActioned(rep.id, "ACTIONED")
                                        }) { Text("7d Ban") }
                                        OutlinedButton(onClick = {
                                            adminViewModel.markReportActioned(rep.id, "DISMISSED")
                                        }) { Text("Dismiss") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Live" -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text("Live Users Online Now (${liveUsers.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(liveUsers, key = { it.userId }) { p ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    VerifiedNameRow(name = "${p.displayName}, ${p.age}", verified = p.verified)
                                    Text("${p.country} • ${p.ownLanguage} • Free: ${p.freeNow}", style = MaterialTheme.typography.bodySmall)
                                }
                                OutlinedButton(onClick = { adminViewModel.setBan(p.userId, 1) }) {
                                    Text("Ban 1d")
                                }
                            }
                        }
                    }
                }
            }

            "Money" -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { Text("Coin & Subscribe Purchases", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    items(transactions, key = { it.id }) { tx ->
                        AdminStatCard("${tx.userName} • ${tx.packageName}", "${tx.amountTaka} Tk via ${tx.paymentMethod}")
                    }
                    item { Spacer(Modifier.height(6.dp)) }
                    item { Text("Gift Split (40% Receiver / 60% Owner)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    items(gifts, key = { it.id }) { g ->
                        AdminStatCard(
                            "${g.senderName} -> ${g.receiverName} (${g.giftName})",
                            "Owner: ${g.ownerTaka} Tk • Receiver: ${g.receiverTaka} Tk"
                        )
                    }
                }
            }

            "Withdraw" -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (withdraws.isEmpty()) {
                        item { Text("No withdraw requests yet.") }
                    } else {
                        items(withdraws, key = { it.id }) { req ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${req.userName} • ${req.amountTaka} Taka", fontWeight = FontWeight.Bold)
                                    Text("${req.method}: ${req.accountDetail} • Status: ${req.status}", style = MaterialTheme.typography.bodySmall)
                                    if (req.status == "PENDING" || req.status == "APPROVED") {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (req.status == "PENDING") {
                                                OutlinedButton(onClick = { adminViewModel.processWithdraw(req, "APPROVED") }) {
                                                    Text("Approve")
                                                }
                                            }
                                            Button(
                                                onClick = { adminViewModel.processWithdraw(req, "MONEY_SENT") },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                                            ) {
                                                Text("Money Sent")
                                            }
                                            OutlinedButton(onClick = { adminViewModel.processWithdraw(req, "REJECTED") }) {
                                                Text("Reject", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Controls" -> {
                var maintenance by remember(appConfig) { mutableStateOf(appConfig.maintenanceMode) }
                var maintMsg by remember(appConfig) { mutableStateOf(appConfig.maintenanceMessage) }
                var notice by remember(appConfig) { mutableStateOf(appConfig.noticeBanner) }
                var coinPricesText by remember(appConfig) {
                    mutableStateOf(appConfig.coinPackagePrices.joinToString(","))
                }
                var subPricesText by remember(appConfig) {
                    mutableStateOf(appConfig.subscribePackagePrices.joinToString(","))
                }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("App Maintenance Mode (ON / OFF)", fontWeight = FontWeight.Bold)
                                    Text("Shows maintenance notice to all users", style = MaterialTheme.typography.bodySmall)
                                }
                                Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = maintMsg,
                            onValueChange = { maintMsg = it },
                            label = { Text("Maintenance Message") },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = notice,
                            onValueChange = { notice = it },
                            label = { Text("Home Notice Banner") },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = coinPricesText,
                            onValueChange = { coinPricesText = it },
                            label = { Text("Coin Prices (6 comma-separated Taka values)") },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = subPricesText,
                            onValueChange = { subPricesText = it },
                            label = { Text("Subscribe Prices (4 comma-separated Taka values)") },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        BigPinkButton(
                            text = "Save Live App Controls",
                            onClick = {
                                val parsedCoins = coinPricesText.split(",")
                                    .mapNotNull { it.trim().toLongOrNull() }
                                    .takeIf { it.size == 6 }
                                    ?: CoinPackage.DEFAULTS.map { it.defaultPriceTaka.toLong() }
                                val parsedSubs = subPricesText.split(",")
                                    .mapNotNull { it.trim().toLongOrNull() }
                                    .takeIf { it.size == 4 }
                                    ?: SubscribePackage.DEFAULTS.map { it.defaultPriceTaka.toLong() }
                                adminViewModel.saveConfig(
                                    appConfig.copy(
                                        maintenanceMode = maintenance,
                                        maintenanceMessage = maintMsg,
                                        noticeBanner = notice,
                                        coinPackagePrices = parsedCoins,
                                        subscribePackagePrices = parsedSubs
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatCard(title: String, value: String, highlight: Boolean = false) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = KothaPink)
        }
    }
}
