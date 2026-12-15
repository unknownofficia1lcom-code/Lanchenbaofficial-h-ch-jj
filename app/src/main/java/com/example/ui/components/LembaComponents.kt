package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.PaymentStatus
import com.example.data.model.RegistrationStatus
import com.example.data.model.Tournament
import com.example.data.model.TournamentStatus
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonStroke
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.CrimsonPulse
import com.example.ui.theme.CrimsonRejected
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.PitchObsidian
import com.example.ui.theme.PureWhite
import com.example.util.ImageCompressorUtil

enum class InfoTopic(val title: String) {
    ABOUT("About LEMBAOFFIAL"),
    CONTACT("Contact Organizer"),
    RULES("Tournament Rules"),
    HELP("Help & Support"),
    PRIVACY("Privacy Policy"),
    TERMS("Terms and Conditions")
}

@Composable
fun LembaTopHeader(
    isAdmin: Boolean,
    onOpenAdmin: () -> Unit,
    onOpenCompletedArchive: () -> Unit,
    onSelectInfoTopic: (InfoTopic) -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PitchObsidian, CarbonSurface.copy(alpha = 0.92f))
                )
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, CrimsonNeon, RoundedCornerShape(10.dp))
                    .background(PitchObsidian)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_lembaoffial_crest),
                    contentDescription = "LEMBAOFFIAL Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = PureWhite, fontWeight = FontWeight.Bold)) {
                            append("LEMBA")
                        }
                        withStyle(SpanStyle(color = CrimsonNeon, fontWeight = FontWeight.Bold)) {
                            append("OFFIAL")
                        }
                    },
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "MLBB 5v5 ESPORTS ARENA",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolSlate,
                    maxLines = 1
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isAdmin) {
                Surface(
                    onClick = onOpenAdmin,
                    color = CrimsonNeon.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CrimsonNeon),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("top_admin_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Admin Dashboard",
                            tint = CrimsonNeon,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "ADMIN",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("app_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Open LEMBAOFFIAL Menu",
                        tint = PureWhite
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = CarbonElevated
                ) {
                    if (isAdmin) {
                        DropdownMenuItem(
                            text = { Text("Admin Dashboard", color = CrimsonPulse, fontWeight = FontWeight.Bold) },
                            leadingIcon = {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = CrimsonNeon)
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenAdmin()
                            }
                        )
                        HorizontalDivider(color = CarbonStroke)
                    }
                    DropdownMenuItem(
                        text = { Text("Completed Tournaments", color = PureWhite) },
                        leadingIcon = {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = AmberPending)
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenCompletedArchive()
                        }
                    )
                    HorizontalDivider(color = CarbonStroke)
                    InfoTopic.entries.forEach { topic ->
                        DropdownMenuItem(
                            text = { Text(topic.title, color = PureWhite) },
                            leadingIcon = {
                                Icon(Icons.Default.Info, contentDescription = null, tint = CoolSlate)
                            },
                            onClick = {
                                menuExpanded = false
                                onSelectInfoTopic(topic)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NeonCard(
    modifier: Modifier = Modifier,
    highlightCrimson: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val borderBrush = if (highlightCrimson) {
        Brush.linearGradient(listOf(CrimsonNeon, CrimsonPulse, CrimsonDeep))
    } else {
        Brush.linearGradient(listOf(CarbonStroke, CarbonStroke))
    }
    val shape = RoundedCornerShape(14.dp)
    val baseMod = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(
            Brush.verticalGradient(
                colors = if (highlightCrimson) {
                    listOf(CarbonElevated, CarbonSurface)
                } else {
                    listOf(CarbonSurface, CarbonSurface)
                }
            )
        )
        .border(width = if (highlightCrimson) 1.5.dp else 1.dp, brush = borderBrush, shape = shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Column(
        modifier = baseMod.padding(contentPadding),
        content = content
    )
}

@Composable
fun NeonPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    testTag: String? = null
) {
    val tagMod = if (testTag != null) modifier.testTag(testTag) else modifier
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = CrimsonNeon,
            contentColor = PureWhite,
            disabledContainerColor = CrimsonDeep.copy(alpha = 0.45f),
            disabledContentColor = CoolSlate
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        modifier = tagMod.heightIn(min = 48.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = PureWhite,
                strokeWidth = 2.dp
            )
        } else {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(text = text.uppercase(), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun NeonOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = PureWhite,
    icon: ImageVector? = null,
    testTag: String? = null
) {
    val tagMod = if (testTag != null) modifier.testTag(testTag) else modifier
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, if (enabled) accentColor.copy(alpha = 0.7f) else CarbonStroke),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = accentColor),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = tagMod.heightIn(min = 48.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text = text.uppercase(), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun StatusBadge(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.85f)),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

fun tournamentStatusColor(status: TournamentStatus): Color = when (status) {
    TournamentStatus.REGISTRATION_OPEN -> EmeraldVerified
    TournamentStatus.UPCOMING -> AmberPending
    TournamentStatus.ONGOING -> CrimsonNeon
    TournamentStatus.REGISTRATION_CLOSED -> CoolSlate
    TournamentStatus.COMPLETED -> Color(0xFF90A4AE)
}

fun registrationStatusColor(status: RegistrationStatus): Color = when (status) {
    RegistrationStatus.APPROVED -> EmeraldVerified
    RegistrationStatus.PENDING -> AmberPending
    RegistrationStatus.REJECTED -> CrimsonRejected
}

fun paymentStatusColor(status: PaymentStatus): Color = when (status) {
    PaymentStatus.VERIFIED -> EmeraldVerified
    PaymentStatus.PENDING -> AmberPending
    PaymentStatus.REJECTED -> CrimsonRejected
}

@Composable
fun TournamentBannerImage(
    bannerData: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    height: Dp = 170.dp
) {
    val decodedBitmap = remember(bannerData) {
        if (bannerData.startsWith("data:image")) {
            ImageCompressorUtil.decodeBase64ImageBitmap(bannerData)
        } else null
    }
    val presetRes = when (bannerData) {
        Tournament.BANNER_PRESET_HERO_2 -> R.drawable.img_tournament_hero_2
        Tournament.BANNER_PRESET_CHAMPION -> R.drawable.img_tournament_champion
        else -> R.drawable.img_tournament_hero_1
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(12.dp))
            .background(CarbonElevated)
    ) {
        when {
            decodedBitmap != null -> {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            bannerData.startsWith("http") -> {
                AsyncImage(
                    model = bannerData,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Image(
                    painter = painterResource(id = presetRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, PitchObsidian.copy(alpha = 0.85f))
                    )
                )
        )
    }
}

@Composable
fun ImageDataView(
    imageData: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    allowZoom: Boolean = true
) {
    var showFull by remember { mutableStateOf(false) }
    val bitmap = remember(imageData) { ImageCompressorUtil.decodeBase64ImageBitmap(imageData) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(PitchObsidian)
            .border(1.dp, CarbonStroke, RoundedCornerShape(10.dp))
            .let { if (allowZoom && (bitmap != null || imageData.startsWith("http"))) it.clickable { showFull = true } else it },
        contentAlignment = Alignment.Center
    ) {
        when {
            bitmap != null -> {
                Image(
                    bitmap = bitmap,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            imageData.startsWith("http") -> {
                AsyncImage(
                    model = imageData,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = null,
                        tint = CoolSlate,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "No image uploaded",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolSlate
                    )
                }
            }
        }
    }

    if (showFull) {
        Dialog(onDismissRequest = { showFull = false }) {
            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, CrimsonNeon)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(contentDescription, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        IconButton(onClick = { showFull = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close preview", tint = PureWhite)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = contentDescription,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 460.dp)
                        )
                    } else if (imageData.startsWith("http")) {
                        AsyncImage(
                            model = imageData,
                            contentDescription = contentDescription,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 460.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeading(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(20.dp)
                    .background(CrimsonNeon, RoundedCornerShape(2.dp))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite
            )
        }
        if (actionLabel != null && onActionClick != null) {
            Surface(
                onClick = onActionClick,
                color = Color.Transparent,
                modifier = Modifier.heightIn(min = 40.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = actionLabel.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = CrimsonPulse
                    )
                }
            }
        }
    }
}

@Composable
fun TeamEmblemBadge(
    logoKey: String,
    size: Dp = 38.dp
) {
    val icon = when (logoKey.lowercase()) {
        "phoenix" -> Icons.Default.Bolt
        "crown" -> Icons.Default.EmojiEvents
        else -> Icons.Default.Shield
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(CrimsonNeon.copy(alpha = 0.16f))
            .border(1.dp, CrimsonNeon, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "Team Emblem",
            tint = CrimsonPulse,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}

@Composable
fun LembaEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    NeonCard(modifier = Modifier.padding(vertical = 8.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CrimsonPulse,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
            if (actionText != null && onAction != null) {
                Spacer(modifier = Modifier.height(12.dp))
                NeonPrimaryButton(text = actionText, onClick = onAction)
            }
        }
    }
}

@Composable
fun LembaErrorState(
    message: String,
    onRetry: (() -> Unit)? = null
) {
    NeonCard(highlightCrimson = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = "Error",
                tint = CrimsonRejected,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("SYNC NOTICE", style = MaterialTheme.typography.labelMedium, color = CrimsonRejected)
                Text(message, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
            }
            if (onRetry != null) {
                IconButton(onClick = onRetry) {
                    Icon(Icons.Default.Refresh, contentDescription = "Retry", tint = PureWhite)
                }
            }
        }
    }
}

@Composable
fun LembaLoadingIndicator(label: String = "Syncing LEMBAOFFIAL Arena...") {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = CrimsonNeon, strokeWidth = 3.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
        }
    }
}
