package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Male
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.ContentValidator
import com.google.firebase.auth.FirebaseUser

@Composable
fun OnboardingScreen(
    firebaseUser: FirebaseUser,
    busy: Boolean,
    onSubmit: (
        displayName: String,
        email: String,
        avatarUrl: String,
        gender: String,
        age: Int,
        dateOfBirth: String,
        phoneNumber: String
    ) -> Unit
) {
    val googleName = firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: "Kotha Friend"
    val googleEmail = firebaseUser.email.orEmpty()
    val googlePhoto = firebaseUser.photoUrl?.toString().orEmpty()

    var gender by remember { mutableStateOf("MALE") }
    var birthYear by remember { mutableIntStateOf(2002) }
    var birthMonth by remember { mutableIntStateOf(6) }
    var birthDay by remember { mutableIntStateOf(15) }
    var phoneNumber by remember { mutableStateOf("") }

    var showYearMenu by remember { mutableStateOf(false) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var showDayMenu by remember { mutableStateOf(false) }

    val age = remember(birthYear, birthMonth, birthDay) {
        ContentValidator.calculateAge(birthYear, birthMonth, birthDay)
    }
    val isUnderAge = age < 18
    val dobString = "%04d-%02d-%02d".format(birthYear, birthMonth, birthDay)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = "Complete Your Profile",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "18+ Only • Your Google details are ready",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Google fetched profile card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    UserAvatar(avatarUrl = googlePhoto, size = 60.dp)
                    Column {
                        Text(
                            text = googleName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (googleEmail.isNotBlank()) {
                            Text(
                                text = googleEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Gender selection
            Text(
                text = "Gender *",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                listOf("MALE" to Icons.Filled.Male, "FEMALE" to Icons.Filled.Female).forEach { (value, icon) ->
                    val selected = gender == value
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("gender_${value.lowercase()}")
                            .clickable { gender = value }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = value,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.padding(4.dp))
                            Text(
                                text = if (value == "MALE") "Male" else "Female",
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Date of Birth / Age
            Text(
                text = "Date of Birth / Age * (Age: $age)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1.2f)) {
                    OutlinedButton(
                        onClick = { showYearMenu = true },
                        modifier = Modifier.fillMaxWidth().testTag("dob_year_button")
                    ) {
                        Text("Year: $birthYear")
                    }
                    DropdownMenu(expanded = showYearMenu, onDismissRequest = { showYearMenu = false }) {
                        (2016 downTo 1950).forEach { yr ->
                            DropdownMenuItem(
                                text = { Text(yr.toString()) },
                                onClick = {
                                    birthYear = yr
                                    showYearMenu = false
                                }
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { showMonthMenu = true },
                        modifier = Modifier.fillMaxWidth().testTag("dob_month_button")
                    ) {
                        Text("Mo: $birthMonth")
                    }
                    DropdownMenu(expanded = showMonthMenu, onDismissRequest = { showMonthMenu = false }) {
                        (1..12).forEach { mo ->
                            DropdownMenuItem(
                                text = { Text(mo.toString()) },
                                onClick = {
                                    birthMonth = mo
                                    showMonthMenu = false
                                }
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { showDayMenu = true },
                        modifier = Modifier.fillMaxWidth().testTag("dob_day_button")
                    ) {
                        Text("Day: $birthDay")
                    }
                    DropdownMenu(expanded = showDayMenu, onDismissRequest = { showDayMenu = false }) {
                        (1..31).forEach { dy ->
                            DropdownMenuItem(
                                text = { Text(dy.toString()) },
                                onClick = {
                                    birthDay = dy
                                    showDayMenu = false
                                }
                            )
                        }
                    }
                }
            }

            if (isUnderAge) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Age restriction",
                            tint = MaterialTheme.colorScheme.error
                        )
                        Column {
                            Text(
                                text = "Sorry, you must be 18+ to use this app",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "Tumi ekhono choto, 18 hoile aso",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Optional Phone Number
            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { phoneNumber = it.take(30) },
                label = { Text("Phone Number (Optional - Skip allowed)") },
                supportingText = {
                    Text("Needed only at Withdraw time to receive money via bKash / Nagad / Rocket.")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("onboarding_phone_input")
            )

            Spacer(Modifier.height(8.dp))

            if (!isUnderAge) {
                BigPinkButton(
                    text = "Start",
                    loading = busy,
                    testTag = "onboarding_start_button",
                    onClick = {
                        onSubmit(
                            googleName,
                            googleEmail,
                            googlePhoto,
                            gender,
                            age,
                            dobString,
                            phoneNumber
                        )
                    }
                )
            }
        }
    }
}
