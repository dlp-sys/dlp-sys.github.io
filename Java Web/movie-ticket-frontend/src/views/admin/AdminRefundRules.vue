<template>
  <div>
    <AdminPageHeader
      title="退票规则"
      description="按全局 / 影院 / 电影 / 场次范围与距开场小时区间匹配手续费；命中规则后自动接入用户退票申请与费用试算"
    />

    <div class="admin-stat-grid rule-stat-grid">
      <StatCard label="规则总数" :value="stats.total" color="#4F46E5" icon="Document" :loading="loading" foot="含启用与禁用规则" />
      <StatCard label="启用中" :value="stats.enabled" color="#22C55E" icon="CircleCheck" :loading="loading" foot="参与退票手续费计算" />
      <StatCard label="已禁用" :value="stats.disabled" color="#94A3B8" icon="Remove" :loading="loading" foot="不参与规则匹配" />
      <StatCard label="定向规则" :value="stats.targeted" color="#F59E0B" icon="Aim" :loading="loading" foot="影院 / 电影 / 场次专属" />
    </div>

    <div class="rule-tips">
      匹配优先级：<b>场次 &gt; 电影 &gt; 影院 &gt; 全局</b>，同范围按优先级数值从高到低；
      区间为「距开场小时数 (下限, 上限]」，命中后按固定金额或票价比例计算手续费（受最低 / 封顶约束）。
      未命中任何启用规则时沿用默认口径（不收手续费）。
    </div>

    <AdminTable
      v-model:pageNum="pageNum"
      v-model:pageSize="pageSize"
      :data="filteredList"
      :columns="columns"
      :loading="tableLoading"
      :total="filteredList.length"
      storage-key="admin_refund_rules"
      export-name="退票规则配置"
      :operation-width="210"
      @change="loadRules"
      @refresh="loadAll"
    >
      <template #toolbar>
        <el-input v-model="query.keyword" placeholder="搜索规则名称 / 范围" clearable style="width: 220px" />
        <el-select v-model="query.scopeType" placeholder="全部范围" clearable style="width: 130px" @change="loadRules">
          <el-option label="全局" :value="1" />
          <el-option label="影院" :value="2" />
          <el-option label="电影" :value="3" />
          <el-option label="场次" :value="4" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 120px" @change="loadRules">
          <el-option label="启用" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
        <el-button type="primary" @click="openCreate">新增规则</el-button>
        <el-button @click="openPreview">费用试算</el-button>
      </template>

      <template #col-scopeType="{ row }">
        <el-tag size="small" :type="scopeTag[row.scopeType]?.type || 'info'" effect="light">
          {{ scopeTag[row.scopeType]?.text || '未知' }}
        </el-tag>
        <span v-if="row.scopeType !== 1" class="cell-sub">{{ row.scopeName }}</span>
      </template>
      <template #col-refundable="{ row }">
        <el-tag size="small" :type="row.refundable ? 'success' : 'danger'" effect="dark">
          {{ row.refundable ? '允许退票' : '禁止退票' }}
        </el-tag>
      </template>
      <template #col-changeable="{ row }">
        {{ row.changeable ? '允许（开场前 ' + row.changeHoursBefore + ' 小时）' : '禁止改签' }}
      </template>
      <template #col-couponReturn="{ row }">
        {{ row.couponReturn ? '退回' : '作废' }}
      </template>
      <template #col-status="{ row }">
        <el-tag size="small" :type="row.status ? 'success' : 'info'" effect="plain">
          {{ row.status ? '启用' : '禁用' }}
        </el-tag>
      </template>
      <template #col-updateTime="{ row }">
        {{ fmt(row.updateTime) }}
      </template>
      <template #operation="{ row }">
        <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
        <el-button link :type="row.status ? 'warning' : 'success'" @click="handleToggle(row)">
          {{ row.status ? '禁用' : '启用' }}
        </el-button>
        <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
      </template>
    </AdminTable>

    <el-dialog v-model="formVisible" :title="editingId ? '编辑退票规则' : '新增退票规则'" width="780px" align-center destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="115px">
        <el-row :gutter="16">
          <el-col :span="24">
            <el-form-item label="规则名称" prop="ruleName">
              <el-input v-model="form.ruleName" placeholder="如：全局：开场2至24小时收5%" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="范围类型" prop="scopeType">
              <el-select v-model="form.scopeType" style="width: 100%" @change="handleScopeChange">
                <el-option label="全局" :value="1" />
                <el-option label="指定影院" :value="2" />
                <el-option label="指定电影" :value="3" />
                <el-option label="指定场次" :value="4" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="范围对象" prop="scopeId">
              <el-input v-if="form.scopeType === 1" model-value="全局（0）" disabled />
              <el-select v-else-if="form.scopeType === 2" v-model="form.scopeId" placeholder="选择影院" filterable style="width: 100%">
                <el-option v-for="c in cinemas" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
              <el-select v-else-if="form.scopeType === 3" v-model="form.scopeId" placeholder="选择电影" filterable style="width: 100%">
                <el-option v-for="m in movies" :key="m.id" :label="m.name" :value="m.id" />
              </el-select>
              <el-select v-else v-model="form.scopeId" placeholder="选择场次" filterable style="width: 100%">
                <el-option
                  v-for="s in schedules"
                  :key="s.id"
                  :label="`#${s.id} · ${s.movieName || ''} ${fmt(s.startTime)}`"
                  :value="s.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="距开场下限(小时)" prop="hoursBeforeStartMin">
              <el-input-number v-model="form.hoursBeforeStartMin" :min="0" :max="99999" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="距开场上限(小时)" prop="hoursBeforeStartMax">
              <el-input-number v-model="form.hoursBeforeStartMax" :min="1" :max="99999" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="手续费类型" prop="feeType">
              <el-radio-group v-model="form.feeType">
                <el-radio :value="1">固定金额</el-radio>
                <el-radio :value="2">按票价比例</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item v-if="form.feeType === 1" label="固定手续费(元)" prop="feeValue">
              <el-input-number v-model="form.feeValue" :min="0" :precision="2" :step="1" style="width: 100%" />
            </el-form-item>
            <el-form-item v-else label="手续费比例(%)" prop="feeRatePercent">
              <el-input-number v-model="form.feeRatePercent" :min="0" :max="100" :precision="2" :step="0.5" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="最低手续费(元)" prop="minFee">
              <el-input-number v-model="form.minFee" :min="0" :precision="2" :step="1" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="封顶手续费(元)" prop="maxFee">
              <el-input-number v-model="form.maxFee" :min="0" :precision="2" :step="1" style="width: 100%" />
              <div class="form-hint">填 0 表示不封顶</div>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="允许退票">
              <div class="switch-row">
                <el-switch v-model="form.refundableBool" />
                <span class="switch-hint">{{ form.refundableBool ? '允许' : '禁止' }}</span>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="允许改签">
              <div class="switch-row">
                <el-switch v-model="form.changeableBool" />
                <span class="switch-hint">{{ form.changeableBool ? '允许' : '禁止' }}</span>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="退回优惠券">
              <div class="switch-row">
                <el-switch v-model="form.couponReturnBool" />
                <span class="switch-hint">{{ form.couponReturnBool ? '退回' : '作废' }}</span>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="改签提前(小时)">
              <el-input-number v-model="form.changeHoursBefore" :min="0" :max="999" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="优先级">
              <el-input-number v-model="form.priority" :min="0" :max="1000" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="状态">
              <div class="switch-row">
                <el-switch v-model="form.statusBool" />
                <span class="switch-hint">{{ form.statusBool ? '启用' : '禁用' }}</span>
              </div>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存规则</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="previewVisible" title="退票费用试算" width="560px" align-center destroy-on-close>
      <el-radio-group v-model="previewMode" class="preview-mode">
        <el-radio-button value="order">按订单号试算</el-radio-button>
        <el-radio-button value="schedule">按场次与票价试算</el-radio-button>
      </el-radio-group>
      <div v-if="previewMode === 'order'" class="preview-form">
        <el-input v-model="previewForm.orderNo" placeholder="请输入订单号，如 MT202612241132549394" clearable />
      </div>
      <div v-else class="preview-form">
        <el-select v-model="previewForm.scheduleId" placeholder="选择场次" filterable style="width: 100%; margin-bottom: 10px">
          <el-option
            v-for="s in schedules"
            :key="s.id"
            :label="`#${s.id} · ${s.movieName || ''} ${fmt(s.startTime)}`"
            :value="s.id"
          />
        </el-select>
        <el-input-number v-model="previewForm.ticketPrice" :min="0" :precision="2" :step="1" placeholder="票价（元）" style="width: 100%" />
        <div class="form-hint">按当前服务器时间与所选场次开场时间计算；如需模拟其他时段，可修改场次时间或调整规则区间。</div>
      </div>
      <el-button type="primary" :loading="previewing" style="margin-top: 12px" @click="handlePreview">开始试算</el-button>

      <div v-if="previewResult" class="preview-result">
        <el-alert :type="previewResult.refundable === 0 ? 'error' : 'success'" :closable="false" :title="previewResult.reason || '试算完成'" show-icon />
        <div class="result-grid">
          <div><span>命中规则</span><b>{{ previewResult.ruleName || '无（默认口径）' }}</b></div>
          <div><span>规则范围</span><b>{{ previewResult.scopeName || '-' }}</b></div>
          <div><span>距开场小时</span><b>{{ previewResult.hoursBeforeStart ?? '-' }}</b></div>
          <div><span>可退基数</span><b>¥{{ money(previewResult.baseAmount) }}</b></div>
          <div><span>手续费</span><b class="fee">¥{{ money(previewResult.fee) }}</b></div>
          <div><span>实际退款</span><b class="refund">¥{{ money(previewResult.refundAmount) }}</b></div>
        </div>
      </div>
      <template #footer>
        <el-button @click="previewVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import AdminPageHeader from '@/components/admin/AdminPageHeader.vue'
import AdminTable from '@/components/admin/AdminTable.vue'
import StatCard from '@/components/admin/StatCard.vue'
import {
  getRefundRules, createRefundRule, updateRefundRule,
  patchRefundRuleStatus, deleteRefundRule, previewRefundRule
} from '@/api/refundRule'
import { getAdminCinemas, getAdminMovies, getAdminSchedules } from '@/api/admin'

const scopeTag = {
  1: { text: '全局', type: 'info' },
  2: { text: '影院', type: 'primary' },
  3: { text: '电影', type: 'success' },
  4: { text: '场次', type: 'warning' }
}

const loading = ref(false)
const tableLoading = ref(false)
const saving = ref(false)
const previewing = ref(false)
const rules = ref([])
const cinemas = ref([])
const movies = ref([])
const schedules = ref([])
const pageNum = ref(1)
const pageSize = ref(10)
const query = reactive({ keyword: '', scopeType: null, status: null })

const formVisible = ref(false)
const formRef = ref(null)
const editingId = ref(null)
const form = reactive({
  ruleName: '', scopeType: 1, scopeId: 0,
  hoursBeforeStartMin: 2, hoursBeforeStartMax: 24,
  feeType: 2, feeValue: 0, feeRatePercent: 5,
  minFee: 0, maxFee: 0,
  refundableBool: true, changeableBool: true, changeHoursBefore: 2,
  couponReturnBool: true, priority: 0, statusBool: true
})
const formRules = {
  ruleName: [{ required: true, message: '请填写规则名称', trigger: 'blur' }],
  scopeType: [{ required: true, message: '请选择范围类型', trigger: 'change' }],
  hoursBeforeStartMin: [{ required: true, message: '请填写下限', trigger: 'blur' }],
  hoursBeforeStartMax: [{ required: true, message: '请填写上限', trigger: 'blur' }]
}

const previewVisible = ref(false)
const previewMode = ref('order')
const previewForm = reactive({ orderNo: '', scheduleId: null, ticketPrice: 45 })
const previewResult = ref(null)

const columns = [
  { prop: 'ruleName', label: '规则名称', minWidth: 190 },
  { prop: 'scopeType', label: '适用范围', width: 165 },
  { prop: 'hoursText', label: '距开场时段', width: 135 },
  { prop: 'feeText', label: '手续费口径', width: 175 },
  { prop: 'refundable', label: '退票权限', width: 100 },
  { prop: 'status', label: '状态', width: 80 },
  { prop: 'priority', label: '优先级', width: 75 },
  { prop: 'changeable', label: '改签权限', width: 150 },
  { prop: 'couponReturn', label: '优惠券', width: 75 },
  { prop: 'updateTime', label: '更新时间', width: 140 }
]

const stats = computed(() => ({
  total: rules.value.length,
  enabled: rules.value.filter(r => r.status === 1).length,
  disabled: rules.value.filter(r => r.status === 0).length,
  targeted: rules.value.filter(r => r.scopeType !== 1).length
}))

const filteredList = computed(() => {
  const kw = query.keyword.trim().toLowerCase()
  return rules.value.filter(r => {
    if (query.scopeType != null && r.scopeType !== query.scopeType) return false
    if (query.status != null && r.status !== query.status) return false
    if (kw && !(`${r.ruleName || ''} ${r.scopeName || ''}`.toLowerCase().includes(kw))) return false
    return true
  })
})

function fmt(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '-' }
function money(v) { return Number(v || 0).toFixed(2) }

async function loadRules() {
  tableLoading.value = true
  try {
    rules.value = (await getRefundRules()) || []
  } finally { tableLoading.value = false }
}
async function loadOptions() {
  const [c, m, s] = await Promise.all([
    getAdminCinemas({ pageNum: 1, pageSize: 100 }),
    getAdminMovies({ pageNum: 1, pageSize: 100 }),
    getAdminSchedules({ pageNum: 1, pageSize: 100 })
  ])
  cinemas.value = c.records || c.list || []
  movies.value = m.records || m.list || []
  schedules.value = s.records || s.list || []
}
async function loadAll() {
  loading.value = true
  try { await Promise.all([loadRules(), loadOptions()]) } finally { loading.value = false }
}
function resetForm() {
  editingId.value = null
  Object.assign(form, {
    ruleName: '', scopeType: 1, scopeId: 0,
    hoursBeforeStartMin: 2, hoursBeforeStartMax: 24,
    feeType: 2, feeValue: 0, feeRatePercent: 5,
    minFee: 0, maxFee: 0,
    refundableBool: true, changeableBool: true, changeHoursBefore: 2,
    couponReturnBool: true, priority: 0, statusBool: true
  })
}
function openCreate() { resetForm(); formVisible.value = true }
function openEdit(row) {
  resetForm()
  editingId.value = row.id
  Object.assign(form, {
    ruleName: row.ruleName, scopeType: row.scopeType, scopeId: row.scopeId,
    hoursBeforeStartMin: row.hoursBeforeStartMin, hoursBeforeStartMax: row.hoursBeforeStartMax,
    feeType: row.feeType, feeValue: Number(row.feeValue || 0),
    feeRatePercent: Number((row.feeRate || 0) * 100),
    minFee: Number(row.minFee || 0), maxFee: Number(row.maxFee || 0),
    refundableBool: row.refundable === 1, changeableBool: row.changeable === 1,
    changeHoursBefore: row.changeHoursBefore ?? 2,
    couponReturnBool: row.couponReturn === 1,
    priority: row.priority ?? 0, statusBool: row.status === 1
  })
  formVisible.value = true
}
function handleScopeChange() { form.scopeId = form.scopeType === 1 ? 0 : null }

async function handleSave() {
  if (!formRef.value) return
  try { await formRef.value.validate() } catch (e) { return }
  if (form.scopeType !== 1 && !form.scopeId) {
    ElMessage.warning('请选择范围对象')
    return
  }
  if (form.hoursBeforeStartMax <= form.hoursBeforeStartMin) {
    ElMessage.warning('距开场小时上限必须大于下限')
    return
  }
  const payload = {
    ruleName: form.ruleName, scopeType: form.scopeType, scopeId: form.scopeType === 1 ? 0 : form.scopeId,
    hoursBeforeStartMin: form.hoursBeforeStartMin, hoursBeforeStartMax: form.hoursBeforeStartMax,
    feeType: form.feeType,
    feeValue: form.feeType === 1 ? Number(form.feeValue || 0) : 0,
    feeRate: form.feeType === 2 ? Number((form.feeRatePercent || 0) / 100) : 0,
    minFee: Number(form.minFee || 0), maxFee: Number(form.maxFee || 0),
    refundable: form.refundableBool ? 1 : 0,
    changeable: form.changeableBool ? 1 : 0,
    changeHoursBefore: Number(form.changeHoursBefore || 0),
    couponReturn: form.couponReturnBool ? 1 : 0,
    priority: Number(form.priority || 0),
    status: form.statusBool ? 1 : 0
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateRefundRule(editingId.value, payload)
      ElMessage.success('退票规则已更新')
    } else {
      await createRefundRule(payload)
      ElMessage.success('退票规则已创建')
    }
    formVisible.value = false
    await loadRules()
  } catch (e) { /* 统一由响应拦截器提示 */ } finally { saving.value = false }
}

async function handleToggle(row) {
  const next = row.status ? 0 : 1
  try {
    await patchRefundRuleStatus(row.id, next)
    ElMessage.success(next ? '规则已启用' : '规则已禁用')
    await loadRules()
  } catch (e) { /* 统一由响应拦截器提示 */ }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确认删除退票规则「${row.ruleName}」吗？删除后不再参与退票费用计算。`, '删除退票规则', {
      type: 'warning', confirmButtonText: '确认删除'
    })
  } catch (e) { return }
  try {
    await deleteRefundRule(row.id)
    ElMessage.success('规则已删除')
    await loadRules()
  } catch (e) { /* 统一由响应拦截器提示 */ }
}

function openPreview() {
  previewResult.value = null
  previewVisible.value = true
}
async function handlePreview() {
  const payload = previewMode.value === 'order'
    ? { orderNo: previewForm.orderNo?.trim() }
    : { scheduleId: previewForm.scheduleId, ticketPrice: Number(previewForm.ticketPrice || 0) }
  if (previewMode.value === 'order' && !payload.orderNo) {
    ElMessage.warning('请输入订单号')
    return
  }
  if (previewMode.value === 'schedule' && !payload.scheduleId) {
    ElMessage.warning('请选择场次')
    return
  }
  previewing.value = true
  try {
    previewResult.value = await previewRefundRule(payload)
  } catch (e) { previewResult.value = null } finally { previewing.value = false }
}

onMounted(loadAll)
</script>

<style scoped>
.rule-stat-grid { margin-bottom: 14px; }
.rule-tips { font-size: 12px; color: var(--text-muted); background: rgba(79, 70, 229, 0.07); border: 1px solid rgba(79, 70, 229, 0.16); padding: 8px 14px; border-radius: 6px; margin-bottom: 14px; line-height: 1.7; }
.rule-tips b { color: var(--text-primary-light); }
.cell-sub { display: block; color: var(--text-muted-light); font-size: 12px; margin-top: 2px; }
.form-hint { font-size: 11px; color: var(--text-muted-light); margin-top: 4px; line-height: 1.5; }
.switch-row { display: flex; align-items: center; gap: 8px; }
.switch-hint { font-size: 12px; color: var(--text-muted); white-space: nowrap; }
.preview-mode { margin-bottom: 14px; }
.preview-form { padding: 4px 0; }
.preview-result { margin-top: 16px; }
.result-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px 16px; font-size: 13px; margin-top: 12px; }
.result-grid > div { display: flex; flex-direction: column; gap: 2px; }
.result-grid span { color: var(--text-muted-light); font-size: 12px; }
.result-grid b { color: var(--text-primary-light); font-weight: 600; word-break: break-all; }
.result-grid b.fee { color: #F59E0B; }
.result-grid b.refund { color: #22C55E; }
</style>
