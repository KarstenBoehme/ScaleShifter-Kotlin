package com.scaleshifter.kotlin.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scaleshifter.kotlin.ui.theme.Border
import com.scaleshifter.kotlin.ui.theme.Canvas
import com.scaleshifter.kotlin.ui.theme.Mint
import com.scaleshifter.kotlin.ui.theme.Raised
import com.scaleshifter.kotlin.ui.theme.TextPrimary

@Composable
internal fun Pill(
    text: String,
    modifier: Modifier = Modifier.fillMaxHeight(),
    description: String? = null,
    emphasized: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(25.dp)
    Box(
        modifier.clip(shape)
            .background(if (emphasized) Mint else Raised)
            .then(
                if (emphasized) Modifier else Modifier.border(1.dp, Border, shape)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                if (description != null) contentDescription = description
            }
            .padding(horizontal = if (description == null) 14.dp else 0.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (emphasized) Canvas else TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
internal fun IconPill(
    icon: Int,
    description: String,
    sign: String? = null,
    emphasized: Boolean = false,
    buttonWidth: Dp = 48.dp,
    iconWidth: Dp = 24.dp,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(25.dp)
    val color = if (emphasized) Canvas else TextPrimary
    Row(
        Modifier.width(buttonWidth)
            .fillMaxHeight()
            .clip(shape)
            .background(if (emphasized) Mint else Raised)
            .then(
                if (emphasized) Modifier else Modifier.border(1.dp, Border, shape)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        Image(
            painterResource(icon),
            null,
            Modifier.width(iconWidth)
                .fillMaxHeight()
                .padding(vertical = 8.dp),
            colorFilter = ColorFilter.tint(color)
        )
        if (sign != null) {
            Text(
                sign,
                color = color,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(16.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}
