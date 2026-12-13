package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.UiStrings
import com.example.model.AppConfig
import com.example.model.CoinPackage
import com.example.model.PaymentMethod
import com.example.model.PaymentRequest
import com.example.model.SubscribePackage
import com.example.model.UserPrivate
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.KothaPink
import com.example.ui.theme.KothaPurple
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface CheckoutSelection {
    data class Coins(val pkg: CoinPackage, val finalPrice: Int) : CheckoutSelection
    data class Vip(val pkg: SubscribePackage, val finalPrice: Int) : CheckoutSelection
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubscribeScreen(
    user: UserPrivate,
    appConfig: AppConfig,
    myPaymentRequests: List<PaymentRequest>,
    strings: UiStrings,
    busy: Boolean,
    onBuyCoinsInstant: (CoinPackage, Int, PaymentMethod, String) -> Unit,
    onBuySubscribeInstant: (SubscribePackage, Int, PaymentMethod, String) -> Unit,
    onSubmitPersonalPayment: (
        kind: String,
        packageId: String,
        packageName: String,
        amountTaka: Int,
        coinsAdded: Int,
        validityDays: Int,
        method: PaymentMethod,
        trxId: String,
        senderNumber: String,
        onSubmitted: () -> Unit
    ) -> Unit,
    onCancelSubscription: () -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    var activeCheckout by remember { mutableStateOf<CheckoutSelection?>(null) }
    val hasTopTalkerDiscount = user.isTopTalkerDiscountEligible()
    val isSubscriber = user.isSubscriptionValidNow()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_subscribe_banner),
                    contentDescription = strings.subscribeBannerTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.38f))
                        .padding(18.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Column {
                        Text(
                            text = strings.subscribeBannerTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${strings.coinsLabel}: ${user.coinBalance} • ${if (isSubscriber) strings.subscriberBadge else strings.freeUserBadge}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            }
        }

        if (hasTopTalkerDiscount) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.topTalkerDiscountBanner,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        if (isSubscriber) {
            item {
                val endDate = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(user.subscriptionEndDateMs))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.activeVipFormat(user.subscriptionPlanDays), fontWeight = FontWeight.Bold)
                            Text(
                                text = if (user.subscriptionCancelled) strings.cancelledUntilFormat(endDate)
                                else strings.validUntilFormat(endDate),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (!user.subscriptionCancelled) {
                            OutlinedButton(onClick = onCancelSubscription) {
                                Text(strings.cancelLabel)
                            }
                        }
                    }
                }
            }
        }

        if (myPaymentRequests.isNotEmpty()) {
            item {
                Text(
                    text = strings.paymentRequestsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(myPaymentRequests.take(5), key = { it.id }) { req ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${req.packageName} • ${req.amountTaka} ${strings.takaUnit}",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "${strings.paymentMethodShort(req.paymentMethod)} • TrxID: ${req.trxId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (req.status == "REJECTED" && req.rejectReason.isNotBlank()) {
                                Text(
                                    text = req.rejectReason,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        PillBadge(
                            text = strings.paymentReqStatusDisplay(req.status),
                            containerColor = when (req.status) {
                                "APPROVED" -> Color(0xFFD1FAE5)
                                "REJECTED" -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.secondaryContainer
                            },
                            contentColor = when (req.status) {
                                "APPROVED" -> Color(0xFF065F46)
                                "REJECTED" -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.secondary
                            }
                        )
                    }
                }
            }
        }

        // TOP: COIN PACKAGES
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.coinPackagesTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.coinPackagesSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CoinPackage.DEFAULTS.forEachIndexed { idx, pkg ->
                    val basePrice = appConfig.coinPackagePrices.getOrNull(idx)?.toInt() ?: pkg.defaultPriceTaka
                    val finalPrice = if (hasTopTalkerDiscount) (basePrice * 90) / 100 else basePrice
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !busy) { activeCheckout = CheckoutSelection.Coins(pkg, finalPrice) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(28.dp))
                                Column {
                                    Text("${pkg.coins} ${strings.coinsLabel}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(strings.validityDaysFormat(pkg.validityDays), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Button(
                                onClick = { activeCheckout = CheckoutSelection.Coins(pkg, finalPrice) },
                                enabled = !busy,
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = KothaPurple),
                                modifier = Modifier.testTag("buy_coin_${pkg.coins}")
                            ) {
                                Text("$finalPrice ${strings.takaUnit}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // BOTTOM: SUBSCRIBE PACKAGES
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.subscribePackagesTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                strings.subscribeBenefits.forEach { benefit ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = KothaPink, modifier = Modifier.size(16.dp))
                        Text(benefit, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SubscribePackage.DEFAULTS.forEachIndexed { idx, pkg ->
                    val basePrice = appConfig.subscribePackagePrices.getOrNull(idx)?.toInt() ?: pkg.defaultPriceTaka
                    val finalPrice = if (hasTopTalkerDiscount) (basePrice * 90) / 100 else basePrice
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, KothaPurple.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !busy) { activeCheckout = CheckoutSelection.Vip(pkg, finalPrice) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = KothaPurple, modifier = Modifier.size(28.dp))
                                Column {
                                    Text(strings.daysVipFormat(pkg.days), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(strings.validityDaysFormat(pkg.days), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Button(
                                onClick = { activeCheckout = CheckoutSelection.Vip(pkg, finalPrice) },
                                enabled = !busy,
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = KothaPink),
                                modifier = Modifier.testTag("buy_sub_${pkg.days}")
                            ) {
                                Text("$finalPrice ${strings.takaUnit}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Checkout Bottom Sheet (9 Methods: Mobile/Bank + Visa & Mastercard Card Transfer)
    val checkout = activeCheckout
    if (checkout != null) {
        val clipboardManager = LocalClipboardManager.current
        var selectedMethod by remember(checkout) { mutableStateOf(PaymentMethod.BKASH) }
        var selectedChannel by remember(checkout) { mutableStateOf("MERCHANT") }
        var trxId by remember(checkout) { mutableStateOf("") }
        var senderNumber by remember(checkout) { mutableStateOf(user.phoneNumber) }

        val effectiveChannel = when {
            selectedMethod.isCardTransfer -> "CARD"
            !selectedMethod.supportsMerchant -> "PERSONAL"
            else -> selectedChannel
        }

        val adminNumber = when (effectiveChannel) {
            "MERCHANT" -> appConfig.merchantNumberFor(selectedMethod)
            "PERSONAL" -> appConfig.personalNumberFor(selectedMethod)
            else -> ""
        }
        val adminCardNumber = if (selectedMethod.isCardTransfer) appConfig.cardNumberFor(selectedMethod) else ""

        val packageTitle = when (checkout) {
            is CheckoutSelection.Coins -> "${checkout.pkg.coins} ${strings.coinsLabel}"
            is CheckoutSelection.Vip -> strings.daysVipFormat(checkout.pkg.days)
        }
        val finalPrice = when (checkout) {
            is CheckoutSelection.Coins -> checkout.finalPrice
            is CheckoutSelection.Vip -> checkout.finalPrice
        }

        ModalBottomSheet(onDismissRequest = { activeCheckout = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "$packageTitle • $finalPrice ${strings.takaUnit}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                PillBadge(
                    text = strings.zeroFeeLabel,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = strings.selectPaymentMethodTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = selectedMethod == method,
                            onClick = {
                                selectedMethod = method
                                selectedChannel = when {
                                    method.isCardTransfer -> "CARD"
                                    !method.supportsMerchant -> "PERSONAL"
                                    selectedChannel !in listOf("MERCHANT", "PERSONAL") -> "MERCHANT"
                                    else -> selectedChannel
                                }
                            },
                            label = { Text(strings.paymentMethodDisplay(method)) }
                        )
                    }
                }

                if (selectedMethod.isCardTransfer) {
                    if (adminCardNumber.isBlank()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.cardDetailsMissingMsg,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.paymentMethodDisplay(selectedMethod),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                CardDetailRow(
                                    label = strings.cardBankNameLabel,
                                    value = appConfig.cardBankName.ifBlank { strings.notSetLabel }
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.cardNumberLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                        )
                                        Text(
                                            text = adminCardNumber,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(adminCardNumber))
                                            onShowMessage(strings.copiedMsg)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("checkout_copy_card_number")
                                    ) {
                                        Icon(
                                            Icons.Filled.ContentCopy,
                                            contentDescription = strings.copyLabel,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.size(6.dp))
                                        Text(strings.copyLabel, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                CardDetailRow(
                                    label = strings.cardHolderNameLabel,
                                    value = appConfig.cardHolderName.ifBlank { strings.notSetLabel }
                                )
                                CardDetailRow(
                                    label = strings.cardSwiftCodeLabel,
                                    value = appConfig.cardSwiftCode.ifBlank { strings.notSetLabel }
                                )
                                CardDetailRow(
                                    label = strings.amountToSendLabel,
                                    value = "$finalPrice ${strings.takaUnit}"
                                )
                            }
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = strings.cardTransferInstructionTitle,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = strings.cardTransferInstructionBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    OutlinedTextField(
                        value = trxId,
                        onValueChange = { trxId = it.take(60) },
                        label = { Text(strings.cardTrxRefIdLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_card_trxid_input")
                    )
                    OutlinedTextField(
                        value = senderNumber,
                        onValueChange = { senderNumber = it.take(40) },
                        label = { Text(strings.cardSenderOptionalLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_card_sender_input")
                    )
                    BigPinkButton(
                        text = strings.submitPaymentRequestLabel,
                        enabled = adminCardNumber.isNotBlank(),
                        loading = busy,
                        testTag = "checkout_submit_card",
                        onClick = {
                            val (kind, pkgId, pkgName, coins, days) = when (checkout) {
                                is CheckoutSelection.Coins -> FiveTuple("COIN", checkout.pkg.id, "${checkout.pkg.coins} Coins", checkout.pkg.coins, checkout.pkg.validityDays)
                                is CheckoutSelection.Vip -> FiveTuple("SUBSCRIBE", checkout.pkg.id, "${checkout.pkg.days} Days VIP", 0, checkout.pkg.days)
                            }
                            onSubmitPersonalPayment(
                                kind,
                                pkgId,
                                pkgName,
                                finalPrice,
                                coins,
                                days,
                                selectedMethod,
                                trxId,
                                senderNumber
                            ) {
                                activeCheckout = null
                            }
                        }
                    )
                } else {
                    if (selectedMethod.supportsMerchant) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, if (effectiveChannel == "MERCHANT") KothaPink else MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedChannel = "MERCHANT" }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = effectiveChannel == "MERCHANT", onClick = { selectedChannel = "MERCHANT" })
                                    Column {
                                        Text(strings.merchantChannelTitle, fontWeight = FontWeight.Bold)
                                        Text(strings.merchantChannelDesc, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, if (effectiveChannel == "PERSONAL") KothaPurple else MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedChannel = "PERSONAL" }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = effectiveChannel == "PERSONAL", onClick = { selectedChannel = "PERSONAL" })
                                    Column {
                                        Text(strings.personalChannelTitle, fontWeight = FontWeight.Bold)
                                        Text(strings.personalChannelDesc, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    } else {
                        Text(strings.personalChannelDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    if (adminNumber.isBlank()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.paymentNumberMissingMsg,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${strings.adminAccountNumberLabel} (${strings.paymentMethodDisplay(selectedMethod)})",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = adminNumber,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (effectiveChannel == "MERCHANT") {
                        BigPinkButton(
                            text = strings.confirmAndPayLabel,
                            enabled = adminNumber.isNotBlank(),
                            loading = busy,
                            testTag = "checkout_confirm_merchant",
                            onClick = {
                                when (checkout) {
                                    is CheckoutSelection.Coins -> onBuyCoinsInstant(checkout.pkg, checkout.finalPrice, selectedMethod, "MERCHANT")
                                    is CheckoutSelection.Vip -> onBuySubscribeInstant(checkout.pkg, checkout.finalPrice, selectedMethod, "MERCHANT")
                                }
                                activeCheckout = null
                            }
                        )
                    } else {
                        OutlinedTextField(
                            value = trxId,
                            onValueChange = { trxId = it.take(40) },
                            label = { Text(strings.trxIdLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("checkout_trxid_input")
                        )
                        OutlinedTextField(
                            value = senderNumber,
                            onValueChange = { senderNumber = it.take(30) },
                            label = { Text(strings.senderNumberLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("checkout_sender_input")
                        )
                        BigPinkButton(
                            text = strings.submitPaymentRequestLabel,
                            enabled = adminNumber.isNotBlank(),
                            loading = busy,
                            testTag = "checkout_submit_personal",
                            onClick = {
                                val (kind, pkgId, pkgName, coins, days) = when (checkout) {
                                    is CheckoutSelection.Coins -> FiveTuple("COIN", checkout.pkg.id, "${checkout.pkg.coins} Coins", checkout.pkg.coins, checkout.pkg.validityDays)
                                    is CheckoutSelection.Vip -> FiveTuple("SUBSCRIBE", checkout.pkg.id, "${checkout.pkg.days} Days VIP", 0, checkout.pkg.days)
                                }
                                onSubmitPersonalPayment(
                                    kind,
                                    pkgId,
                                    pkgName,
                                    finalPrice,
                                    coins,
                                    days,
                                    selectedMethod,
                                    trxId,
                                    senderNumber
                                ) {
                                    activeCheckout = null
                                }
                            }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CardDetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

private data class FiveTuple(
    val kind: String,
    val pkgId: String,
    val pkgName: String,
    val coins: Int,
    val days: Int
)
