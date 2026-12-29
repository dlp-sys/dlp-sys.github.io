<template>
  <div class="card-panel">
    <div class="toolbar">
      <div class="toolbar-left">
        <h3>订单管理</h3>
        <el-select v-model="orderStatus" placeholder="全部状态" clearable style="width: 150px" @change="handleStatusChange">
          <el-option label="待支付" :value="1" />
          <el-option label="已支付" :value="2" />
          <el-option label="已取消" :value="3" />
          <el-option label="已退票" :value="4" />
          <el-option label="已完成" :value="5" />
          <el-option label="已过期" value="expired" />
        </el-select>
        <el-button type="danger" plain :disabled="!selectedRows.length" @click="handleDeleteSelected">
          删除选定订单（{{ selectedRows.length }}）
        </el-button>
      </div>
      <el-button type="danger" plain :disabled="!expiredPreview.count" @click="handleCleanupExpired">
        清理过期订单（{{ expiredPreview.count }}）
      </el-button>
    </div>

    <el-table
      ref="tableRef"
      v-loading="loading"
      :data="orders"
      :row-key="id => id"
      border
      stripe
      @selection-change="onSelectionChange"
    >
      <el-table-column type="selection" width="46" :selectable="row => row.deletable !== false" />
      <el-table-column prop="orderNo" label="订单号" width="190">
        <template #default="{ row }">
          <div>{{ row.orderNo }}</div>
          <div v-if="row.deleteLockReason" class="cell-lock">{{ row.deleteLockReason }}</div>
        </template>
      </el-table-column>
      <el-table-column prop="userId" label="用户ID" width="90" />
      <el-table-column prop="movieName" label="电影" min-width="130" />
      <el-table-column prop="cinemaName" label="影院" min-width="150" />
      <el-table-column label="场次时间" width="160">
        <template #default="{ row }">
          <div>{{ fmt(row.startTime) }}</div>
          <div v-if="row.endTime" class="cell-sub">散场 {{ fmt(row.endTime) }}</div>
        </template>
      </el-table-column>
      <el-table-column label="座位" min-width="120">
        <template #default="{ row }">{{ (row.items || []).map(i => i.seatCode).join('、') }}</template>
      </el-table-column>
      <el-table-column prop="payAmount" label="支付金额(¥)" width="120" />
      <el-table-column prop="refundAmount" label="退款金额(¥)" width="120" />
      <el-table-column label="订单状态" width="120">
        <template #default="{ row }">
          <el-tooltip :content="displayStatusTip(row)" placement="top">
            <span>
              <el-tag :type="displayStatusTag(row)">{{ displayStatusText(row) }}</el-tag>
            </span>
          </el-tooltip>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="下单时间" width="170" />
      <el-table-column label="操作" width="90" fixed="right">
        <template #default="{ row }">
          <el-tooltip :content="row.deleteLockReason || '删除该订单'" placement="top">
            <span>
              <el-button link type="danger" :disabled="row.deletable === false" @click="performDelete([row])">
                删除
              </el-button>
            </span>
          </el-tooltip>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20]"
        layout="total, sizes, prev, pager, next"
        @size-change="loadOrders"
        @current-change="loadOrders"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getAdminOrders, getAdminExpiredOrdersPreview, cleanupAdminExpiredOrders, deleteAdminOrders
} from '@/api/admin'

const loading = ref(false)
const tableRef = ref(null)
const selectedRows = ref([])
const orders = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const orderStatus = ref(null)
const expiredPreview = reactive({ count: 0, deletable: 0, archivable: 0, skipped: 0, totalAmount: 0 })

function statusText(s) {
  return { 1: '待支付', 2: '已支付', 3: '已取消', 4: '已退票', 5: '已完成' }[s] || '未知'
}
function fmt(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '-' }
function isExpired(row) {
  return Boolean(row.expired) && (row.orderStatus === 1 || row.orderStatus === 2)
}
function displayStatusText(row) {
  return isExpired(row) ? '已过期' : statusText(row.orderStatus)
}
function displayStatusTag(row) {
  if (isExpired(row)) return 'warning'
  return row.orderStatus === 1 ? 'warning' : row.orderStatus === 2 ? 'success' : 'info'
}
function displayStatusTip(row) {
  const base = `原始状态：${statusText(row.orderStatus)}`
  return row.expireReason ? `${base}；${row.expireReason}` : base
}

function handleStatusChange() {
  pageNum.value = 1
  loadOrders()
}

async function loadOrders() {
  loading.value = true
  try {
    const params = {
      pageNum: pageNum.value,
      pageSize: pageSize.value
    }
    if (orderStatus.value === 'expired') {
      params.expiredOnly = true
    } else if (orderStatus.value != null) {
      params.orderStatus = orderStatus.value
    }
    const data = await getAdminOrders(params)
    orders.value = data.records || []
    total.value = data.total || 0
    selectedRows.value = []
    tableRef.value?.clearSelection?.()
    await loadExpiredPreview()
  } catch (e) {
    // 统一由响应拦截器提示
  } finally {
    loading.value = false
  }
}

async function loadExpiredPreview() {
  Object.assign(expiredPreview, await getAdminExpiredOrdersPreview())
}

function onSelectionChange(rows) {
  selectedRows.value = rows || []
}

async function handleDeleteSelected() {
  await performDelete(selectedRows.value)
}

async function performDelete(rows) {
  const list = rows || []
  if (!list.length) return
  const deletable = list.filter(r => r.deletable !== false)
  const locked = list.filter(r => r.deletable === false)
  if (!deletable.length) {
    ElMessage.warning('所选订单均受删除保护，请先处理锁定原因')
    return
  }
  const tip =
    `将删除 ${deletable.length} 笔订单（支付、电子票与退款记录保留用于对账）` +
    (locked.length
      ? `；\n跳过 ${locked.length} 笔受保护订单：\n${locked.map(r => `· ${r.orderNo}：${r.deleteLockReason}`).join('\n')}`
      : '') +
    '。确定继续？'
  try {
    await ElMessageBox.confirm(tip, '删除选定订单', {
      type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消', confirmButtonClass: 'el-button--danger'
    })
  } catch (e) {
    return
  }
  try {
    const res = await deleteAdminOrders(deletable.map(r => r.id))
    ElMessage.success(
      `已删除 ${res.deletedCount ?? 0} 笔订单` +
      `${res.releasedSeats ? `，释放 ${res.releasedSeats} 个座位` : ''}` +
      `${res.skipped ? `，跳过 ${res.skipped} 笔` : ''}`
    )
    await loadOrders()
  } catch (e) { /* 统一由响应拦截器提示 */ }
}

async function handleCleanupExpired() {
  const amount = Number(expiredPreview.totalAmount || 0).toFixed(2)
  await ElMessageBox.confirm(
    `共检测到 ${expiredPreview.count} 笔过期订单（按场次放映结束时间或支付时限判定，涉及金额 ¥${amount}）。` +
    `将清理 ${expiredPreview.deletable} 笔未支付/已取消占位单（释放残余锁座并退回优惠券），` +
    `归档 ${expiredPreview.archivable} 笔已放映的已支付订单为「已完成」（支付、出票与退款记录完整保留），` +
    `跳过 ${expiredPreview.skipped} 笔（存在财务记录或审核中退票申请）。确定继续？`,
    '清理过期订单', { type: 'warning', confirmButtonText: '确定处理', cancelButtonText: '取消' }
  )
  const res = await cleanupAdminExpiredOrders()
  ElMessage.success(
    `已清理 ${res.deletedCount ?? 0} 笔过期订单，归档 ${res.archivedCount ?? 0} 笔已放映订单，释放 ${res.releasedSeats ?? 0} 个座位` +
    `${res.skipped ? `，跳过 ${res.skipped} 笔` : ''}`
  )
  await loadOrders()
}

onMounted(loadOrders)
</script>

<style scoped>
.toolbar { display: flex; justify-content: space-between; align-items: center; gap: 12px; margin-bottom: 16px; }
.toolbar-left { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
h3 { margin: 0; font-size: 17px; }
.cell-sub { color: var(--text-muted-light); font-size: 12px; }
.cell-lock { color: var(--color-error-text); font-size: 11px; line-height: 1.4; margin-top: 2px; }
.pagination-wrap { display: flex; justify-content: center; margin-top: 20px; }
</style>
