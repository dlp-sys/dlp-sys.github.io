<template>
  <div>
    <AdminPageHeader
      title="电子票核验"
      description="输入核销码或扫码内容检票；仅展示可核验电子票，已过期/已退票不可核验且不出现在核销列表"
    />

    <div class="admin-stat-grid ticket-stat-grid">
      <StatCard label="有效待核验" :value="stats.valid" color="#4F46E5" icon="Ticket" :loading="loading" foot="可正常检票入场" />
      <StatCard label="已检票" :value="stats.checked" color="#22C55E" icon="CircleCheck" :loading="loading" foot="已完成核验" />
      <StatCard label="已过期" :value="stats.expired" color="#F59E0B" icon="Clock" :loading="loading" foot="超时未核验自动过期" />
      <StatCard label="已退票" :value="stats.refunded" color="#EF4444" icon="RefreshLeft" :loading="loading" foot="不可再核验" />
    </div>

    <div class="verify-panel admin-card">
      <div class="verify-panel-head">
        <div>
          <h3 class="verify-title">现场核销</h3>
          <p class="verify-desc">
            支持电子票编号（如 TK…）或二维码内容（MOVIETICKET|票号|座位）；当前服务器日期：<b>{{ dateTime(stats.serverTime) }}</b>
          </p>
        </div>
        <div class="verify-rule">
          过期规则：场次结束时间 + {{ stats.graceMinutes ?? 0 }} 分钟宽限，超时未核验自动过期
        </div>
      </div>
      <div class="verify-form">
        <el-input
          v-model="verifyCode"
          placeholder="请输入核销码或扫码内容，如 TK202612230001"
          clearable
          size="large"
          class="verify-input"
          @keyup.enter="handleVerifyByCode"
        >
          <template #prefix><el-icon><Scan /></el-icon></template>
        </el-input>
        <el-button type="primary" size="large" :loading="verifying" @click="handleVerifyByCode">立即核验</el-button>
        <el-button size="large" :loading="expiring" @click="handleExpireScan">扫描过期票</el-button>
      </div>
    </div>

    <AdminTable
      v-model:pageNum="pageNum"
      v-model:pageSize="pageSize"
      :data="list"
      :columns="columns"
      :loading="tableLoading"
      :total="total"
      storage-key="admin_tickets"
      export-name="电子票核验记录"
      :operation-width="110"
      @change="loadTickets"
      @refresh="loadAll"
    >
      <template #toolbar>
        <el-radio-group v-model="query.verifiableOnly" size="default" @change="handleVerifiableModeChange">
          <el-radio-button :value="true">核销列表（仅可核验）</el-radio-button>
          <el-radio-button :value="false">全部记录</el-radio-button>
        </el-radio-group>
        <el-input v-model="query.keyword" placeholder="搜索票号/订单号/座位/用户" clearable style="width: 230px" @keyup.enter="handleSearch" />
        <el-select
          v-model="query.status"
          :placeholder="query.verifiableOnly ? '仅可核验（有效）' : '全部票状态'"
          :disabled="query.verifiableOnly"
          clearable
          style="width: 150px"
          @change="handleSearch"
        >
          <el-option label="待出票" :value="0" />
          <el-option label="有效" :value="1" />
          <el-option label="已检票" :value="2" />
          <el-option label="已退票" :value="3" />
          <el-option label="已过期" :value="4" />
        </el-select>
        <el-date-picker
          v-model="query.date"
          type="date"
          placeholder="场次日期"
          value-format="YYYY-MM-DD"
          style="width: 150px"
          @change="handleSearch"
        />
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </template>

      <template #col-ticketStatus="{ row }">
        <el-tag size="small" :type="statusMeta[row.ticketStatus]?.type || 'info'" effect="dark">
          {{ statusMeta[row.ticketStatus]?.text || '未知' }}
        </el-tag>
      </template>
      <template #col-cinemaName="{ row }">
        {{ row.cinemaName || '-' }}<span v-if="row.hallName" class="cell-sub"> · {{ row.hallName }}</span>
      </template>
      <template #col-startTime="{ row }">
        <div>{{ fmt(row.startTime) }}</div>
        <div v-if="row.endTime" class="cell-sub">散场 {{ fmt(row.endTime) }}</div>
      </template>
      <template #col-verifyDeadline="{ row }">
        <div :class="{ 'text-overdue': row.overdue }">{{ fmt(row.verifyDeadline) }}</div>
        <div v-if="row.overdue" class="cell-sub text-overdue">已超时</div>
      </template>
      <template #col-checkTime="{ row }">
        {{ row.checkTime ? fmt(row.checkTime) : '-' }}
      </template>
      <template #operation="{ row }">
        <el-button
          v-if="row.verifiable"
          link
          type="success"
          @click="handleVerifyById(row)"
        >核验</el-button>
        <el-tooltip v-else :content="row.verifyLockReason || '当前状态不可核验'" placement="top">
          <span class="verify-disabled">不可核验</span>
        </el-tooltip>
      </template>
    </AdminTable>

    <el-dialog v-model="resultVisible" title="核验通过" width="460px" align-center>
      <div v-if="verifyResult" class="result-body">
        <el-result icon="success" title="电子票核验成功" sub-title="请引导观众入场观影" />
        <div class="result-grid">
          <div><span>电子票号</span><b>{{ verifyResult.ticketNo }}</b></div>
          <div><span>影片</span><b>{{ verifyResult.movieName || '-' }}</b></div>
          <div><span>影院影厅</span><b>{{ (verifyResult.cinemaName || '-') + (verifyResult.hallName ? ' · ' + verifyResult.hallName : '') }}</b></div>
          <div><span>座位</span><b>{{ verifyResult.seatCode || '-' }}</b></div>
          <div><span>场次时间</span><b>{{ fmt(verifyResult.startTime) }}</b></div>
          <div><span>持票人</span><b>{{ verifyResult.username || '-' }}</b></div>
          <div><span>检票时间</span><b>{{ dateTime(verifyResult.checkTime) }}</b></div>
          <div><span>订单号</span><b>{{ verifyResult.orderNo || '-' }}</b></div>
        </div>
      </div>
      <template #footer>
        <el-button type="primary" @click="resultVisible = false">完成</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import AdminPageHeader from '@/components/admin/AdminPageHeader.vue'
import AdminTable from '@/components/admin/AdminTable.vue'
import StatCard from '@/components/admin/StatCard.vue'
import {
  getAdminTicketStats,
  getAdminTickets,
  verifyTicketByCode,
  verifyTicketById,
  expireOverdueTickets
} from '@/api/ticket'
import { dateTime } from '@/utils/format'

const statusMeta = {
  0: { text: '待出票', type: 'info' },
  1: { text: '有效', type: 'success' },
  2: { text: '已检票', type: 'primary' },
  3: { text: '已退票', type: 'danger' },
  4: { text: '已过期', type: 'warning' }
}

const loading = ref(false)
const tableLoading = ref(false)
const verifying = ref(false)
const expiring = ref(false)
const verifyCode = ref('')
const resultVisible = ref(false)
const verifyResult = ref(null)
const stats = reactive({ total: 0, pendingIssue: 0, valid: 0, checked: 0, refunded: 0, expired: 0, graceMinutes: 0, serverTime: '' })
const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const query = reactive({ keyword: '', status: null, date: '', verifiableOnly: true })

const columns = [
  { prop: 'ticketNo', label: '电子票号', width: 160 },
  { prop: 'movieName', label: '影片', minWidth: 100 },
  { prop: 'cinemaName', label: '影院影厅', minWidth: 140 },
  { prop: 'startTime', label: '场次时间', width: 135 },
  { prop: 'verifyDeadline', label: '核验截止', width: 135 },
  { prop: 'ticketStatus', label: '票状态', width: 85 },
  { prop: 'seatCode', label: '座位', width: 70 },
  { prop: 'orderNo', label: '订单号', width: 180 },
  { prop: 'username', label: '持票人', width: 95 },
  { prop: 'checkTime', label: '检票时间', width: 145 }
]

function fmt(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '-' }

async function loadStats() { Object.assign(stats, await getAdminTicketStats()) }
async function loadTickets() {
  tableLoading.value = true
  try {
    const payload = { ...query, pageNum: pageNum.value, pageSize: pageSize.value }
    if (!payload.date) delete payload.date
    const res = await getAdminTickets(payload)
    list.value = res.records || []
    total.value = res.total || 0
  } finally { tableLoading.value = false }
}
async function loadAll() {
  loading.value = true
  try { await Promise.all([loadStats(), loadTickets()]) } finally { loading.value = false }
}
function handleSearch() { pageNum.value = 1; loadTickets() }
function handleVerifiableModeChange(val) {
  if (val) query.status = null
  handleSearch()
}
function handleReset() {
  query.keyword = ''
  query.status = null
  query.date = ''
  query.verifiableOnly = true
  handleSearch()
}

async function handleVerifyByCode() {
  const code = verifyCode.value.trim()
  if (!code) {
    ElMessage.warning('请输入核销码或二维码内容')
    return
  }
  verifying.value = true
  try {
    const res = await verifyTicketByCode(code)
    verifyResult.value = res
    resultVisible.value = true
    verifyCode.value = ''
    await loadAll()
  } catch (e) {
    // 业务错误由响应拦截器提示（重复核验 / 已过期 / 已退票等）
  } finally {
    verifying.value = false
  }
}

async function handleVerifyById(row) {
  try {
    await ElMessageBox.confirm(
      `确认核验「${row.ticketNo}」（${row.movieName || '影片'} · ${row.seatCode} 座）吗？核验后不可撤销。`,
      '电子票核验', { type: 'warning', confirmButtonText: '确认核验' }
    )
  } catch (e) { return }
  try {
    const res = await verifyTicketById(row.id)
    verifyResult.value = res
    resultVisible.value = true
    await loadAll()
  } catch (e) {
    // 业务错误由响应拦截器提示
  }
}

async function handleExpireScan() {
  expiring.value = true
  try {
    const res = await expireOverdueTickets()
    ElMessage.success(res?.expired ? `已自动过期 ${res.expired} 张超时未核验电子票` : '当前没有需要自动过期的电子票')
    await loadAll()
  } catch (e) {
    // 统一由响应拦截器提示
  } finally {
    expiring.value = false
  }
}

onMounted(loadAll)
</script>

<style scoped>
.ticket-stat-grid { margin-bottom: 16px; }
.verify-panel { margin-bottom: 16px; padding: 18px 20px; }
.verify-panel-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; flex-wrap: wrap; margin-bottom: 14px; }
.verify-title { margin: 0 0 4px; font-size: 16px; }
.verify-desc { margin: 0; font-size: 12px; color: var(--text-muted); }
.verify-rule { font-size: 12px; color: var(--text-muted-light); background: rgba(79, 70, 229, 0.07); border: 1px solid rgba(79, 70, 229, 0.14); padding: 6px 12px; border-radius: 6px; }
.verify-form { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; }
.verify-input { flex: 1; min-width: 280px; max-width: 560px; }
.cell-sub { color: var(--text-muted-light); font-size: 12px; }
.text-overdue { color: #F59E0B; }
.verify-disabled { color: var(--text-muted-light); font-size: 12px; cursor: not-allowed; }
.result-body :deep(.el-result) { padding-bottom: 8px; }
.result-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px 16px; font-size: 13px; }
.result-grid > div { display: flex; flex-direction: column; gap: 2px; }
.result-grid span { color: var(--text-muted-light); font-size: 12px; }
.result-grid b { color: var(--text-primary-light); font-weight: 600; word-break: break-all; }
</style>
