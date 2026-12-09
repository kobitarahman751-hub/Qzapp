package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.UserProfile
import com.example.ui.components.QzGradientButton
import com.example.ui.theme.QzBackground
import com.example.ui.theme.QzBlack
import com.example.ui.theme.QzCardBg
import com.example.ui.theme.QzMuted
import com.example.ui.theme.QzOrange
import com.example.ui.theme.QzOrangeDeep
import com.example.ui.theme.QzOutline
import com.example.ui.theme.QzPeachGradient
import com.example.ui.theme.QzRed
import com.example.ui.theme.QzRedSoft
import com.example.ui.theme.QzWarmTint
import com.example.ui.theme.QzWhite
import com.example.ui.viewmodel.AdminPanelUiState

@Composable
fun AdminScreen(
    adminState: AdminPanelUiState,
    currentUserId: String,
    onBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchUser: (String?) -> Unit,
    onDeductAmountChange: (String) -> Unit,
    onDeductCoins: () -> Unit,
    onResetLevel: () -> Unit,
    onSendVerificationEmail: () -> Unit,
    onRefreshVerification: () -> Unit
) {
    val focusManager = LocalFocusManager.current

    Scaffold(
        containerColor = QzBackground,
        topBar = {
            Surface(color = QzBackground, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = QzBlack
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.admin_panel_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = QzBlack
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(QzBackground)
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!adminState.isAdmin) {
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = QzCardBg),
                            border = BorderStroke(1.2.dp, QzOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Admin Access Restricted",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = QzBlack
                                )
                                Text(
                                    text = "Please sign in with the authorized admin account to manage player coins and levels.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = QzMuted
                                )
                            }
                        }
                    }
                } else {
                    if (!adminState.isAdminVerified) {
                        item {
                            AdminVerificationBanner(
                                isLoading = adminState.isVerificationSending,
                                onSendVerification = onSendVerificationEmail,
                                onRefresh = onRefreshVerification
                            )
                        }
                    }

                    item {
                        SearchUserCard(
                            searchQuery = adminState.searchQuery,
                            currentUserId = currentUserId,
                            isSearching = adminState.isSearching,
                            onSearchQueryChange = onSearchQueryChange,
                            onSearch = {
                                focusManager.clearFocus()
                                onSearchUser(null)
                            },
                            onUseMyId = {
                                focusManager.clearFocus()
                                onSearchUser(currentUserId)
                            }
                        )
                    }

                    adminState.statusMessage?.let { msg ->
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (adminState.isErrorStatus) QzRedSoft else QzWarmTint,
                                border = BorderStroke(
                                    1.2.dp,
                                    if (adminState.isErrorStatus) QzRed.copy(alpha = 0.45f) else QzOrange.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_status_banner")
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (adminState.isErrorStatus) QzRed else QzOrangeDeep,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    adminState.searchedUser?.let { user ->
                        item {
                            AdminUserManageCard(
                                user = user,
                                deductAmountInput = adminState.deductAmountInput,
                                isProcessing = adminState.isProcessingAction,
                                onDeductAmountChange = onDeductAmountChange,
                                onDeductCoins = {
                                    focusManager.clearFocus()
                                    onDeductCoins()
                                },
                                onResetLevel = {
                                    focusManager.clearFocus()
                                    onResetLevel()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminVerificationBanner(
    isLoading: Boolean,
    onSendVerification: () -> Unit,
    onRefresh: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = QzWarmTint),
        border = BorderStroke(1.2.dp, QzOrange.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = QzOrangeDeep,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Verify Admin Email to Deduct Coins",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = QzBlack
                )
            }
            Text(
                text = "For account protection, email-password admin sessions must verify their email before updating other players.",
                style = MaterialTheme.typography.bodySmall,
                color = QzMuted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onSendVerification,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, QzOrange),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MarkEmailRead,
                        contentDescription = null,
                        tint = QzOrangeDeep,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Send Email", color = QzOrangeDeep, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, QzOutline),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Refresh Status", color = QzBlack, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SearchUserCard(
    searchQuery: String,
    currentUserId: String,
    isSearching: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onUseMyId: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = QzCardBg),
        border = BorderStroke(1.2.dp, QzOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(QzPeachGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = QzWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Search Player",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = QzBlack
                        )
                        Text(
                            text = "Find any user by their User ID",
                            style = MaterialTheme.typography.bodySmall,
                            color = QzMuted
                        )
                    }
                }
                if (currentUserId.isNotBlank()) {
                    TextButton(onClick = onUseMyId) {
                        Text(
                            text = "Use My ID",
                            color = QzOrangeDeep,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                singleLine = true,
                label = { Text(stringResource(R.string.admin_search_hint)) },
                placeholder = { Text("Paste player User ID") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = QzOrange
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear User ID",
                                tint = QzMuted
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = QzOrange,
                    unfocusedBorderColor = QzOutline,
                    focusedLabelColor = QzOrangeDeep,
                    cursorColor = QzOrange
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_search_user_id_input")
            )

            QzGradientButton(
                text = if (isSearching) "Searching..." else stringResource(R.string.admin_search_button),
                onClick = onSearch,
                enabled = !isSearching,
                isLoading = isSearching,
                leadingIcon = Icons.Rounded.Search,
                shapeRadius = 16.dp,
                height = 50.dp,
                modifier = Modifier.testTag("admin_search_button")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUserManageCard(
    user: UserProfile,
    deductAmountInput: String,
    isProcessing: Boolean,
    onDeductAmountChange: (String) -> Unit,
    onDeductCoins: () -> Unit,
    onResetLevel: () -> Unit
) {
    val quickAmounts = listOf("100", "500", "1000", "10000")

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = QzCardBg),
        border = BorderStroke(1.4.dp, QzOrange.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_user_manage_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(QzPeachGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = user.displayName.firstOrNull()?.uppercase() ?: "Q",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = QzWhite
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = QzBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!user.email.isNullOrBlank()) {
                        Text(
                            text = user.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = QzMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "ID: ${user.userId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = QzOrangeDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = QzWarmTint,
                    border = BorderStroke(1.dp, QzOrange.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = QzOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Main Coins",
                                style = MaterialTheme.typography.labelSmall,
                                color = QzMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${user.coins}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = QzOrangeDeep,
                            modifier = Modifier.testTag("admin_user_coins_value")
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = QzWarmTint,
                    border = BorderStroke(1.dp, QzOrange.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MilitaryTech,
                                contentDescription = null,
                                tint = QzOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Current Level",
                                style = MaterialTheme.typography.labelSmall,
                                color = QzMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Level ${user.level.coerceAtLeast(0L)}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = QzBlack,
                            modifier = Modifier.testTag("admin_user_level_value")
                        )
                    }
                }
            }

            HorizontalDivider(color = QzOutline.copy(alpha = 0.7f))

            Text(
                text = "Deduct Coins",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = QzBlack
            )

            OutlinedTextField(
                value = deductAmountInput,
                onValueChange = onDeductAmountChange,
                singleLine = true,
                label = { Text(stringResource(R.string.admin_deduct_hint)) },
                placeholder = { Text("10000") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.RemoveCircleOutline,
                        contentDescription = null,
                        tint = QzOrange
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onDeductCoins() }),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = QzOrange,
                    unfocusedBorderColor = QzOutline,
                    focusedLabelColor = QzOrangeDeep,
                    cursorColor = QzOrange
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_deduct_amount_input")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickAmounts.forEach { preset ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = QzWarmTint,
                        border = BorderStroke(1.dp, QzOrange.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = !isProcessing) {
                                onDeductAmountChange(preset)
                            }
                    ) {
                        Text(
                            text = "-$preset",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = QzOrangeDeep,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            QzGradientButton(
                text = if (isProcessing) "Processing..." else "Deduct",
                onClick = onDeductCoins,
                enabled = !isProcessing,
                isLoading = isProcessing,
                leadingIcon = Icons.Rounded.RemoveCircleOutline,
                shapeRadius = 16.dp,
                height = 50.dp,
                modifier = Modifier.testTag("admin_deduct_button")
            )

            HorizontalDivider(color = QzOutline.copy(alpha = 0.7f))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Player Level Control",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = QzBlack
                )
                Text(
                    text = "Reset this user's level to Level 0.",
                    style = MaterialTheme.typography.bodySmall,
                    color = QzMuted
                )
                OutlinedButton(
                    onClick = onResetLevel,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.4.dp, QzOrange),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = QzOrangeDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_reset_level_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        tint = QzOrangeDeep,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.admin_reset_level_button),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = QzOrangeDeep
                    )
                }
            }
        }
    }
}
