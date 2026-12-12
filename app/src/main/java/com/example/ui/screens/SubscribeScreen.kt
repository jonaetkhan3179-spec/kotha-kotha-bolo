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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.UiStrings
import com.example.model.AppConfig
import com.example.model.CoinPackage
import com.example.model.PaymentMethod
import com.example.model.SubscribePackage
import com.example.model.UserPrivate
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.KothaPink
import com.example.ui.theme.KothaPurple
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubscribeScreen(
    user: UserPrivate,
    appConfig: AppConfig,
    strings: UiStrings,
    busy: Boolean,
    onBuyCoins: (CoinPackage, Int, PaymentMethod) -> Unit,
    onBuySubscribe: (SubscribePackage, Int, PaymentMethod) -> Unit,
    onCancelSubscription: () -> Unit
) {
    var selectedMethod by remember { mutableStateOf(PaymentMethod.BKASH) }
    val hasTopTalkerDiscount = user.isTopTalkerDiscountEligible()
    val isSubscriber = user.isSubscriptionValidNow()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Banner Artwork
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_subscribe_banner),
                    contentDescription = "Subscribe and Coins Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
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
                            text = "Coins: ${user.coinBalance} • Status: ${if (isSubscriber) strings.subscriberBadge else strings.freeUserBadge}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            }
        }

        // Top Talker 10% Discount Banner
        if (hasTopTalkerDiscount) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Verified Top Talker Bonus: 10% OFF applied on all Coin & Subscribe Packages!",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Active Subscription status & Cancel anytime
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
                            Text("Active VIP (${user.subscriptionPlanDays} Days)", fontWeight = FontWeight.Bold)
                            Text(
                                text = if (user.subscriptionCancelled) "Cancelled • Works until $endDate" else "Valid until $endDate (Auto-renew OFF)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (!user.subscriptionCancelled) {
                            OutlinedButton(onClick = onCancelSubscription) {
                                Text("Cancel")
                            }
                        }
                    }
                }
            }
        }

        // Payment Method Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Payment Method (Auto-renew OFF)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = selectedMethod == method,
                            onClick = { selectedMethod = method },
                            label = { Text(method.label) }
                        )
                    }
                }
            }
        }

        // Subscribe Packages
        item {
            Text(
                text = strings.subscribePackagesTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "Unlimited Audio & Video Calls",
                    "Unlimited Chat Messages",
                    "Random Match Priority + No Ads",
                    "Beauty + Voice Filters Unlocked"
                ).forEach { benefit ->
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
                        modifier = Modifier.fillMaxWidth()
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
                                    Text("${pkg.days} Days VIP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Validity: ${pkg.days} Days • No auto-renew", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Button(
                                onClick = { onBuySubscribe(pkg, finalPrice, selectedMethod) },
                                enabled = !busy,
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = KothaPink),
                                modifier = Modifier.testTag("buy_sub_${pkg.days}")
                            ) {
                                Text("$finalPrice Tk", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Coin Packages
        item {
            Text(
                text = strings.coinPackagesTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "More money = More bonus + More validity. Unused coins expire after validity ends.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
                            .clickable(enabled = !busy) { onBuyCoins(pkg, finalPrice, selectedMethod) }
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
                                    Text("${pkg.coins} Coins", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Validity: ${pkg.validityDays} Days", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Button(
                                onClick = { onBuyCoins(pkg, finalPrice, selectedMethod) },
                                enabled = !busy,
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = KothaPurple),
                                modifier = Modifier.testTag("buy_coin_${pkg.coins}")
                            ) {
                                Text("$finalPrice Tk", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
