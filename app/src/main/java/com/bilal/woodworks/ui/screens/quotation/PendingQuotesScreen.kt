package com.bilal.woodworks.ui.screens.quotation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.ClientEntity
import com.bilal.woodworks.data.local.db.DesignEntity
import com.bilal.woodworks.data.local.db.OrderEntity
import com.bilal.woodworks.data.local.db.QuotationEntity
import com.bilal.woodworks.feature.clients.QuotesTabContent
import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.glassSurface

/**
 * Thin compatibility wrapper delegating to [QuotesTabContent] (merged into `Clients > Quotes` in Phase 2).
 */
@Composable
fun PendingQuotesScreen(
    quotations: List<QuotationEntity>,
    designs: List<DesignEntity>,
    orders: List<OrderEntity>,
    clients: List<ClientEntity>,
    currencySymbol: String,
    onBack: () -> Unit,
    onOpenQuoteForDesign: (String) -> Unit,
    onOpenDesign3D: (String) -> Unit,
    onOpenClient: (String) -> Unit,
    onStartNewDesign: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .glassSurface(
                        shape = RoundedCornerShape(16.dp),
                        variant = GlassVariant.OVERLAY,
                        borderWidth = 1.dp
                    )
                    .testTag("pending_quotes_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = stringResource(R.string.pending_quotes_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
            ) {
                Text(
                    text = quotations.size.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        QuotesTabContent(
            quotations = quotations,
            designs = designs,
            orders = orders,
            clients = clients,
            currencySymbol = currencySymbol,
            onOpenQuoteForDesign = onOpenQuoteForDesign,
            onOpenDesign3D = onOpenDesign3D,
            onOpenClient = onOpenClient,
            onStartNewDesign = onStartNewDesign,
            bottomPaddingDp = 28
        )
    }
}
