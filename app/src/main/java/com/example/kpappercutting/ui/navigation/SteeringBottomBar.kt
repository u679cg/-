package com.example.kpappercutting.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kpappercutting.ui.Screen
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.shadow
import com.example.kpappercutting.R
import com.example.kpappercutting.ui.ambientShadow
import com.example.kpappercutting.ui.theme.CreamYellow
import com.example.kpappercutting.ui.theme.KPappercuttingTheme


@Composable
fun SteeringBottomBar(current: Screen, onSelect: (Screen) -> Unit) {
    // visual dimensions
    val barHeight: Dp = 50.dp
    val barShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    Surface(
        modifier = Modifier.fillMaxWidth()
            .shadow(8.dp, barShape),
        color = MaterialTheme.colorScheme.surface,
        shape = barShape
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallNavItem(
                    label = "首页",
                    iconResId= R.drawable.ic_home,
                    selectedIconResId = R.drawable.ic_home2,
                    selected = current == Screen.Home,
                    onClick = { onSelect(Screen.Home) })
                SmallNavItem(
                    label = "文化",
                    iconResId = R.drawable.ic_culture,
                    selectedIconResId = R.drawable.ic_culture2,
                    selected = current == Screen.Culture,
                    onClick = { onSelect(Screen.Culture) })

                // placeholder space for center circular button
                Spacer(modifier = Modifier.width(80.dp))

                SmallNavItem(
                    label = "社区",
                    iconResId = R.drawable.ic_community,
                    selectedIconResId = R.drawable.ic_community2,
                    selected = current == Screen.Community,
                    onClick = { onSelect(Screen.Community) }
                )
                SmallNavItem(
                    label = "我的",
                    iconResId = R.drawable.ic_profile,
                    selectedIconResId = R.drawable.ic_profile2,
                    selected = current == Screen.Profile,
                    onClick = { onSelect(Screen.Profile) })
            }

            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}

@Composable
fun CreateNavButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .size(62.dp)
            .border(4.dp,CreamYellow,CircleShape)
            .ambientShadow(8.dp, CircleShape)
            .background(color = colorResource(id = R.color.primary), shape = CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_create),
            contentDescription = "Create",
            tint = Color.White,
            modifier = Modifier.size(32.dp)
        )
    }
}

@Composable
private fun SmallNavItem(
    label: String,
    iconResId: Int,
    selectedIconResId: Int? = null,
    selected: Boolean,
    onClick: () -> Unit
) {
    val itemColor = if (selected) colorResource(id = R.color.primary) else Color.Gray

    val finalIconResId = if (selected && selectedIconResId != null) {
        selectedIconResId
    } else {
        iconResId
    }

    Column(
        modifier = Modifier
            .clickable { onClick() }
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(id = finalIconResId),
            contentDescription = label,
            tint = itemColor,
            modifier = Modifier.size(24.dp)
        )

        Text(
            text = label,
            fontSize = 12.sp,
            color = itemColor
        )
    }
}

// Preview helpers - 便于在 Android Studio 中使用 Compose Preview
@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
fun SteeringBottomBarPreviewLight() {
    // 使用原项目的 MaterialTheme
    KPappercuttingTheme(darkTheme = false) {
        SteeringBottomBar(current = Screen.Home, onSelect = {})
    }
}

@Preview(showBackground = true)
@Composable
fun SteeringBottomBarPreviewDark() {
    KPappercuttingTheme() {
        SteeringBottomBar(current = Screen.Profile, onSelect = {})
    }
}
