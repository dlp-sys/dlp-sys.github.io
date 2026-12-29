package com.movie.ticket.ui.admin

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movie.ticket.AppGraph
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors

/** 当前登录账号是否具备管理员角色 */
fun adminAccess(): Boolean =
    AppGraph.session.isLoggedIn && AppGraph.session.user?.isAdmin == true

/** 非管理员访问管理页面时的提示页 */
@Composable
fun AdminDenied(
    title: String,
    onBack: (() -> Unit)?,
    onLogin: () -> Unit,
    subtitle: String? = "仅管理员可访问"
) {
    ScreenScaffold(title = title, subtitle = subtitle, onBack = onBack) { padding ->
        Column(Modifier.padding(padding)) {
            EmptyView(
                title = "需要管理员权限",
                description = "请使用管理员账号登录后再进入后台",
                actionText = "去登录",
                onAction = onLogin
            )
        }
    }
}

@Composable
fun AdminStatCard(
    label: String,
    value: String,
    hint: String? = null,
    modifier: Modifier = Modifier
) {
    SurfaceCard(modifier = modifier) {
        Text(label, fontSize = 11.sp, color = CinemaColors.TextMuted)
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = CinemaColors.PriceLight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!hint.isNullOrBlank()) {
            Text(
                text = hint,
                fontSize = 9.sp,
                color = CinemaColors.TextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AdminEntry(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = CinemaColors.Primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CinemaColors.TextPrimary)
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = CinemaColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TextButton(onClick = onClick) {
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = CinemaColors.TextDim,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun AdminSearchBar(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    onSearch: () -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, fontSize = 12.sp, color = CinemaColors.TextDim) },
        singleLine = true,
        textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, color = CinemaColors.TextPrimary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        trailingIcon = {
            IconButton(onClick = onSearch) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = "搜索",
                    tint = CinemaColors.Info,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    )
}

/** 分页列表底部「加载更多」 */
@Composable
fun AdminLoadMore(visible: Boolean, onClick: () -> Unit) {
    if (!visible) return
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text("加载更多", fontSize = 12.sp, color = CinemaColors.Info)
    }
}
