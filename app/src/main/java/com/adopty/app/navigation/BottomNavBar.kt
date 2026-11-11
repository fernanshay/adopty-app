package com.adopty.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.adopty.app.R
import com.adopty.app.core.ui.UnreadDot
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing

/**
 * Barra inferior (Figma 70:3): Inicio · Mapa · Reportar (botón central elevado) · Mensajes · Perfil.
 * La pestaña activa va en terracota y negrita.
 */
@Composable
fun BottomNavBar(
    selected: TopLevelDestination?,
    hasUnreadMessages: Boolean,
    onTabClick: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = Spacing.xl, end = Spacing.xl, top = Spacing.s, bottom = Spacing.xl),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            TopLevelDestination.entries.forEach { destination ->
                val isSelected = destination == selected
                if (destination == TopLevelDestination.REPORT) {
                    ReportTab(isSelected = isSelected, onClick = { onTabClick(destination) })
                } else {
                    NavTab(
                        destination = destination,
                        isSelected = isSelected,
                        showDot = destination == TopLevelDestination.MESSAGES && hasUnreadMessages,
                        onClick = { onTabClick(destination) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NavTab(
    destination: TopLevelDestination,
    isSelected: Boolean,
    showDot: Boolean,
    onClick: () -> Unit,
) {
    val color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val unreadLabel = stringResource(R.string.nav_unread_messages)
    Column(
        modifier = Modifier
            .width(Sizes.reportButton)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics {
                selected = isSelected
                if (showDot) contentDescription = unreadLabel
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Icon(painter = painterResource(destination.iconRes), contentDescription = null, tint = color)
            if (showDot) UnreadDot(modifier = Modifier.align(Alignment.TopEnd).offset(x = Spacing.xs))
        }
        TabLabel(destination = destination, isSelected = isSelected, color = color)
    }
}

@Composable
private fun ReportTab(isSelected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = isSelected }
            .padding(bottom = Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(Sizes.reportButton)
                .shadow(Spacing.m, CircleShape, spotColor = MaterialTheme.colorScheme.primary)
                .border(Spacing.xs, MaterialTheme.colorScheme.background, CircleShape)
                .background(AdoptyTheme.colors.brandGradient, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(TopLevelDestination.REPORT.iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
        // El texto "Reportar" siempre va en terracota, como en el Figma.
        TabLabel(destination = TopLevelDestination.REPORT, isSelected = true, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun TabLabel(destination: TopLevelDestination, isSelected: Boolean, color: Color) {
    Text(
        text = stringResource(destination.labelRes),
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = MaterialTheme.typography.labelLarge.fontFamily,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
        ),
        color = color,
        modifier = Modifier.padding(top = Spacing.xxs),
    )
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun BottomNavBarPreview() {
    AdoptyTheme {
        BottomNavBar(selected = TopLevelDestination.FEED, hasUnreadMessages = true, onTabClick = {})
    }
}
