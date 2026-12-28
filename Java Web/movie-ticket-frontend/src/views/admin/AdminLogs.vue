<template>
  <div>
    <AdminPageHeader
      title="操作日志"
      description="自动记录管理端与关键业务操作，支持按模块、操作人、执行状态与时间筛选"
    />

    <div class="admin-stat-grid log-stat-grid">
      <StatCard label="日志总数" :value="stats.total" color="#4F46E5" icon="Document" :loading="loading" foot="全部操作记录" />
      <StatCard label="成功操作" :value="stats.success" color="#22C55E" icon="CircleCheck" :loading="loading" foot="status = 1" />
      <StatCard label="失败操作" :value="stats.failed" color="#F87171" icon="CircleClose" :loading="loading" foot="status = 0" />
      <StatCard label="今日操作" :value="stats.today" color="#F59E0B" icon="Clock" :loading="loading" :foot="`平均耗时 ${stats.avgCost || 0} ms`" />
    </div>

    <AdminTable
      v-model:pageNum="pageNum"
      v-model:pageSize="pageSize"
      :data="list"
      :columns="columns"
      :loading="tableLoading"
      :total="total"
      storage-key="admin_logs"
      export-name="操作日志"
      :operation-width="150"
      @change="loadLogs"
      @refresh="loadAll"
    >
      <template #toolbar>
        <el-input v-model="query.keyword" placeholder="搜索操作人/描述/URL" clearable style="width: 210px" @keyup.enter="handleSearch" />
        <el-select v-model="query.module" placeholder="操作模块" clearable style="width: 140px">
          <el-option v-for="m in modules" :key="m" :label="m" :value="m" />
        </el-select>
        <el-select v-model="query.status" placeholder="执行状态" clearable style="width: 120px">
          <el-option label="成功" :value="1" />
          <el-option label="失败" :value="0" />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
        <el-button type="danger" plain @click="openCleanup">清理历史日志</el-button>
      </template>
      <template #col-status="{ row }">
        <el-tag size="small" :type="row.status === 1 ? 'success' : 'danger'" effect="plain">
          {{ row.status === 1 ? '成功' : '失败' }}
        </el-tag>
      </template>
      <template #operation="{ row }">
        <el-button link type="primary" @click="openDetail(row)">详情</el-button>
        <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
      </template>
    </AdminTable>

    <el-dialog v-model="detailVisible" title="操作日志详情" width="720px">
      <el-descriptions :column="2" border size="small">
        <el-descriptions-item label="日志 ID">{{ detail.id }}</el-descriptions-item>
        <el-descriptions-item label="操作人">{{ detail.username || '-' }}（ID {{ detail.userId || '-' }}）</el-descriptions-item>
        <el-descriptions-item label="模块">{{ detail.module || '-' }}</el-descriptions-item>
        <el-descriptions-item label="操作">{{ detail.operation || '-' }}</el-descriptions-item>
        <el-descriptions-item label="请求 URL" :span="2">{{ detail.requestUrl || '-' }}</el-descriptions-item>
        <el-descriptions-item label="方法" :span="2">{{ detail.method || '-' }}</el-descriptions-item>
        <el-descriptions-item label="客户端 IP">{{ detail.ip || '-' }}</el-descriptions-item>
        <el-descriptions-item label="耗时">{{ detail.costTime || 0 }} ms</el-descriptions-item>
        <el-descriptions-item label="操作时间" :span="2">{{ fmt(detail.createTime) }}</el-descriptions-item>
        <el-descriptions-item v-if="detail.errorMsg" label="错误信息" :span="2">
          <span class="error-text">{{ detail.errorMsg }}</span>
        </el-descriptions-item>
      </el-descriptions>
      <h4 class="detail-subtitle">请求参数</h4>
      <pre class="json-block">{{ pretty(detail.requestParams) }}</pre>
      <h4 class="detail-subtitle">响应摘要</h4>
      <pre class="json-block">{{ pretty(detail.responseResult) }}</pre>
    </el-dialog>

    <!-- 历史日志清理 -->
    <el-dialog v-model="cleanupVisible" title="清理历史操作日志" width="480px" :close-on-click-modal="false">
      <el-form label-width="110px">
        <el-form-item label="保留最近">
          <el-input-number v-model="cleanupDays" :min="1" :max="3650" controls-position="right" style="width: 150px" @change="loadCleanupPreview" />
          <span class="cleanup-tip">天（清除该时间之前的日志）</span>
        </el-form-item>
        <el-form-item label="执行状态">
          <el-select v-model="cleanupStatus" placeholder="全部状态" clearable style="width: 160px" @change="loadCleanupPreview">
            <el-option label="仅成功" :value="1" />
            <el-option label="仅失败" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <div class="cleanup-preview">
        截止 <b>{{ fmt(cleanupPreview.cutoff) }}</b> 之前匹配的日志共
        <b class="cleanup-count">{{ cleanupPreview.count || 0 }}</b> 条，清理后不可恢复。
      </div>
      <template #footer>
        <el-button @click="cleanupVisible = false">取消</el-button>
        <el-button type="danger" :loading="cleaning" :disabled="!cleanupPreview.count" @click="submitCleanup">确定清理</el-button>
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
  getAdminLogStats, getAdminLogModules, getAdminLogs, getAdminLogDetail,
  deleteAdminLog, previewAdminLogCleanup, cleanupAdminLogs
} from '@/api/admin'

const loading = ref(false)
const tableLoading = ref(false)
const stats = reactive({ total: 0, success: 0, failed: 0, today: 0, avgCost: 0 })
const modules = ref([])
const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const query = reactive({ keyword: '', module: '', status: null })
const detailVisible = ref(false)
const detail = ref({})
const cleanupVisible = ref(false)
const cleanupDays = ref(30)
const cleanupStatus = ref(null)
const cleanupPreview = reactive({ cutoff: '', count: 0 })
const cleaning = ref(false)

const columns = [
  { prop: 'id', label: 'ID', width: 85 },
  { prop: 'username', label: '操作人', width: 120 },
  { prop: 'module', label: '模块', width: 110 },
  { prop: 'operation', label: '操作描述', minWidth: 160 },
  { prop: 'requestUrl', label: '请求 URL', minWidth: 220 },
  { prop: 'ip', label: 'IP', width: 130 },
  { prop: 'status', label: '状态', width: 85 },
  { prop: 'costTime', label: '耗时(ms)', width: 95, align: 'right' },
  { prop: 'createTime', label: '时间', width: 165, formatter: v => fmt(v) }
]

function fmt(v) { return v ? String(v).replace('T', ' ').slice(0, 19) : '-' }
function pretty(v) {
  if (!v) return '（无）'
  try { return JSON.stringify(JSON.parse(v), null, 2) } catch (e) { return String(v) }
}

async function loadStats() { Object.assign(stats, await getAdminLogStats()) }
async function loadModules() { modules.value = await getAdminLogModules() }
async function loadLogs() {
  tableLoading.value = true
  try {
    const res = await getAdminLogs({ ...query, pageNum: pageNum.value, pageSize: pageSize.value })
    list.value = res.records || []
    total.value = res.total || 0
  } finally { tableLoading.value = false }
}
async function loadAll() {
  loading.value = true
  try { await Promise.all([loadStats(), loadModules(), loadLogs()]) } finally { loading.value = false }
}
function handleSearch() { pageNum.value = 1; loadLogs() }
function handleReset() { query.keyword = ''; query.module = ''; query.status = null; handleSearch() }

async function openDetail(row) {
  detail.value = await getAdminLogDetail(row.id)
  detailVisible.value = true
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定删除 ID 为 ${row.id} 的操作日志？删除后不可恢复。`,
    '删除确认', { type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消' })
  await deleteAdminLog(row.id)
  ElMessage.success('操作日志已删除')
  await loadAll()
}

async function loadCleanupPreview() {
  Object.assign(cleanupPreview, await previewAdminLogCleanup(cleanupDays.value, cleanupStatus.value))
}

async function openCleanup() {
  cleanupVisible.value = true
  await loadCleanupPreview()
}

async function submitCleanup() {
  await ElMessageBox.confirm(`将清理 ${cleanupPreview.count} 条历史操作日志，清理后不可恢复，确定继续？`,
    '清理确认', { type: 'warning', confirmButtonText: '确定清理', cancelButtonText: '取消' })
  cleaning.value = true
  try {
    const res = await cleanupAdminLogs(cleanupDays.value, cleanupStatus.value)
    ElMessage.success(`已清理 ${res.deletedCount} 条操作日志`)
    cleanupVisible.value = false
    await loadAll()
  } finally { cleaning.value = false }
}

onMounted(loadAll)
</script>

<style scoped>
.log-stat-grid { margin-bottom: 16px; }
.detail-subtitle { margin: 14px 0 6px; font-size: 13px; color: var(--admin-text); }
.json-block { margin: 0; padding: 10px 12px; border-radius: 8px; background: var(--ui-input, #101827); border: 1px solid var(--admin-border, #26324A); color: var(--admin-text); font-size: 12px; max-height: 180px; overflow: auto; white-space: pre-wrap; word-break: break-all; }
.error-text { color: #F87171; }
.cleanup-tip { margin-left: 10px; font-size: 12px; color: var(--text-muted-light); }
.cleanup-preview { padding: 10px 12px; border-radius: 8px; background: var(--ui-input, #101827); border: 1px solid var(--admin-border, #26324A); font-size: 13px; color: var(--admin-text); }
.cleanup-count { color: #F87171; }
</style>
