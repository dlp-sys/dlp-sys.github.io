package com.movie.ticket.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.movie.ticket.AppGraph
import com.movie.ticket.data.model.RefundRecord
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SelectChip
import com.movie.ticket.ui.components.StatusChip
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.order.ConfirmDialog
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.dateTimeText
import com.movie.ticket.util.money
import com.movie.ticket.util.refundStatusText

/**
 * 管理员退款审核：按状态筛选退票申请，通过即退款、驳回需二次确认。
 */
@Composable
fun AdminRefundScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit
) {
    if (!adminAccess()) {
        AdminDenied(title = "退款审核", onBack = onBack, onLogin = onLogin)
        return
    }

    val viewModel: AdminRefundViewModel = viewModel(
        factory = viewModelFactory { initializer { AdminRefundViewModel(AppGraph.adminRepository) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load(reset = true) }

    var approveTarget by remember { mutableStateOf<RefundRecord?>(null) }
    var rejectTarget by remember { mutableStateOf<RefundRecord?>(null) }

    val tabs = listOf(
        null to "全部",
        0 to "待审核",
        1 to "已退款",
        2 to "已驳回"
    )

    ScreenScaffold(
        title = "退款审核",
        subtitle = "共 ${state.total} 条退票申请",
        onBack = onBack,
        actions = {
            TextButton(onClick = { viewModel.load(reset = true) }) {
                Text("刷新", fontSize = 12.sp, color = CinemaColors.Info)
            }
        },
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs) { tab ->
                    SelectChip(
                        text = tab.second,
                        selected = state.status == tab.first,
                        onClick = { viewModel.setStatus(tab.first) }
                    )
                }
            }

            when {
                state.loading && state.refunds.isEmpty() -> LoadingView()
                !state.error.isNullOrBlank() && state.refunds.isEmpty() ->
                    EmptyView(state.error.orEmpty(), actionText = "重新加载", onAction = { viewModel.load(true) })
                state.refunds.isEmpty() -> EmptyView("暂无退票申请", "用户提交退票后会进入待审核列表")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.refunds) { refund ->
                        RefundCard(
                            refund = refund,
                            busy = state.busyId == refund.id,
                            onApprove = { approveTarget = refund },
                            onReject = { rejectTarget = refund }
                        )
                    }
                    item {
                        AdminLoadMore(
                            visible = state.refunds.size < state.total,
                            onClick = { viewModel.load(reset = false) }
                        )
                    }
                }
            }
        }
    }

    approveTarget?.let { refund ->
        ConfirmDialog(
            title = "通过退票",
            text = "确认通过订单 ${refund.orderNo} 的退票申请吗？将立即退款 ${refund.amount.money()}，" +
                "并释放座位、作废电子票，操作不可撤销。",
            confirmText = "确认通过",
            onConfirm = {
                viewModel.audit(refund, true)
                approveTarget = null
            },
            onDismiss = { approveTarget = null }
        )
    }

    rejectTarget?.let { refund ->
        ConfirmDialog(
            title = "驳回退票",
            text = "确认驳回订单 ${refund.orderNo} 的退票申请吗？驳回后用户可重新申请或删除订单。",
            confirmText = "确认驳回",
            onConfirm = {
                viewModel.audit(refund, false)
                rejectTarget = null
            },
            onDismiss = { rejectTarget = null }
        )
    }
}

@Composable
private fun RefundCard(
    refund: RefundRecord,
    busy: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val statusColor = when (refund.refundStatus) {
        0 -> CinemaColors.Warning
        1 -> CinemaColors.Success
        2 -> CinemaColors.Danger
        else -> CinemaColors.TextMuted
    }
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = refund.refundNo ?: "退票申请",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            StatusChip(refundStatusText(refund.refundStatus), statusColor)
        }
        Text(
            text = "订单 ${refund.orderNo ?: "-"}",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = CinemaColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            text = "退款金额 ${refund.expectedAmount.money()} · 手续费 ${refund.fee.money()} · 实退 ${refund.amount.money()}",
            fontSize = 11.sp,
            color = CinemaColors.TextSecondary
        )
        Text(
            text = "用户 ${refund.userId ?: "-"} · 申请 ${refund.createTime.dateTimeText()}",
            fontSize = 9.sp,
            color = CinemaColors.TextDim
        )
        Text(
            text = "退票原因 ${refund.refundReason?.takeIf { it.isNotBlank() } ?: "未填写"}",
            fontSize = 10.sp,
            color = CinemaColors.TextMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (refund.auditTime != null) {
            Text(
                text = "审核时间 ${refund.auditTime.dateTimeText()}",
                fontSize = 9.sp,
                color = CinemaColors.TextDim
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.weight(1f))
            if (refund.refundStatus == 0) {
                TextButton(onClick = onReject, enabled = !busy) {
                    Text("驳回", fontSize = 11.sp, color = CinemaColors.Danger)
                }
                Spacer(Modifier.width(4.dp))
                TextButton(onClick = onApprove, enabled = !busy) {
                    Text("通过并退款", fontSize = 11.sp, color = CinemaColors.Success)
                }
            } else {
                Text("已处理", fontSize = 10.sp, color = CinemaColors.TextDim)
            }
        }
    }
}
