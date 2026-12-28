<template>
  <div>
    <AdminPageHeader
      title="电影管理"
      description="维护影片资料、分类、海报与上映状态；已过期电影支持一键解绑与一键删除，关联引用会显示锁定原因"
    />

    <div class="admin-stat-grid movie-stat-grid">
      <StatCard label="电影总数" :value="summary.total" color="#4F46E5" icon="Film" :loading="summaryLoading" foot="按当前筛选统计总量" />
      <StatCard label="热映中" :value="summary.showing" color="#22C55E" icon="VideoCamera" :loading="summaryLoading" foot="status = 热映中" />
      <StatCard label="待上映" :value="summary.upcoming" color="#F59E0B" icon="Clock" :loading="summaryLoading" foot="status = 待上映" />
      <StatCard label="已过期电影" :value="summary.expired" color="#F97316" icon="Timer" :loading="summaryLoading" foot="已下映或无未来场次" />
      <StatCard label="平均评分" :value="summary.avgScore" color="#7C3AED" icon="Star" :loading="summaryLoading" foot="已评分影片均值" />
    </div>

    <AdminTable
      v-model:pageNum="pageNum"
      v-model:pageSize="pageSize"
      :data="list"
      :columns="columns"
      :loading="loading"
      :total="total"
      storage-key="admin_movies"
      export-name="电影资料"
      :operation-width="330"
      @change="loadList"
      @refresh="refreshAll"
    >
      <template #header>
        <div class="movie-header">
          <div class="movie-tabs">
            <el-radio-group v-model="activeTab" @change="handleTabChange">
              <el-radio-button value="all">全部电影</el-radio-button>
              <el-radio-button value="showing">热映中</el-radio-button>
              <el-radio-button value="upcoming">待上映</el-radio-button>
              <el-radio-button value="down">已下映</el-radio-button>
              <el-radio-button value="expired">已过期电影</el-radio-button>
            </el-radio-group>
            <span v-if="activeTab === 'expired'" class="movie-tab-hint">
              判定口径：已下映或无未结束排片场次；一键删除仅清理无关联引用的影片
            </span>
          </div>
          <div v-if="activeTab === 'expired'" class="expired-actions">
            <el-tooltip :content="expiredBatchTooltip" placement="top">
              <span class="tooltip-trigger">
                <el-button type="warning" plain :disabled="!summary.expired" :loading="unbinding" @click="handleUnbindExpired">
                  <el-icon><Unlock /></el-icon>一键解绑关联
                </el-button>
              </span>
            </el-tooltip>
            <el-tooltip :content="expiredDeleteTooltip" placement="top">
              <span class="tooltip-trigger">
                <el-button type="danger" plain :disabled="!summary.expired" :loading="deletingExpired" @click="handleDeleteExpired">
                  <el-icon><Delete /></el-icon>一键删除已过期
                </el-button>
              </span>
            </el-tooltip>
          </div>
        </div>
      </template>

      <template #toolbar>
        <el-input v-model="query.name" placeholder="搜索电影名称" clearable style="width: 190px" @keyup.enter="handleSearch" />
        <el-select v-model="query.categoryId" placeholder="分类" clearable style="width: 130px">
          <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="上映状态" clearable style="width: 120px">
          <el-option v-for="s in STATUS_OPTIONS" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
        <el-select v-model="query.sortBy" placeholder="排序" style="width: 130px">
          <el-option label="热门与评分" value="hot" />
          <el-option label="评分" value="score" />
          <el-option label="上映日期" value="releaseDate" />
          <el-option label="创建时间" value="createTime" />
          <el-option label="名称" value="name" />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </template>

      <template #actions>
        <el-button @click="openCategoryManager">
          <el-icon><CollectionTag /></el-icon>分类管理
        </el-button>
        <el-button type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>新增电影
        </el-button>
      </template>

      <template #col-name="{ row }">
        <div class="movie-cell">
          <AppImage :src="row.posterUrl" :alt="row.name" class="movie-thumb" />
          <div class="movie-cell-text">
            <div class="movie-name">{{ row.name }}</div>
            <div v-if="row.originalName" class="movie-sub ui-ellipsis-1">{{ row.originalName }}</div>
            <div v-if="!row.deletable" class="movie-lock-reason" :title="row.deleteLockReason">
              <el-icon><Lock /></el-icon>{{ row.deleteLockReason }}
            </div>
          </div>
        </div>
      </template>

      <template #col-score="{ row }">
        <span class="movie-score ui-tabular">{{ Number(row.score || 0).toFixed(1) }}</span>
      </template>

      <template #col-status="{ row }">
        <el-tag size="small" :type="STATUS_TAG[row.status] || 'info'">{{ STATUS_LABEL[row.status] || '未知' }}</el-tag>
        <el-tooltip v-if="row.expired" :content="row.expireReason || '已过期电影'" placement="top">
          <el-tag size="small" type="warning" effect="plain" class="ml-1">已过期</el-tag>
        </el-tooltip>
      </template>

      <template #col-hot="{ row }">
        <el-tag v-if="row.hot === 1" size="small" type="danger" effect="dark">HOT</el-tag>
        <span v-else class="movie-sub">-</span>
      </template>

      <template #col-scheduleCount="{ row }">
        <span class="ui-tabular">{{ row.scheduleCount || 0 }}</span>
        <div v-if="row.futureScheduleCount" class="movie-sub">未来 {{ row.futureScheduleCount }}</div>
      </template>

      <template #operation="{ row }">
        <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
        <el-button link :type="row.status === 1 ? 'warning' : 'success'" @click="changeStatus(row, row.status === 1 ? 2 : 1)">
          {{ row.status === 1 ? '下映' : '上架' }}
        </el-button>
        <el-button link :type="row.hot === 1 ? 'info' : 'warning'" @click="changeHot(row, row.hot === 1 ? 0 : 1)">
          {{ row.hot === 1 ? '取消热门' : '设为热门' }}
        </el-button>
        <el-tooltip :content="row.deletable ? '当前无关联引用，无需解绑' : `一键解绑：${row.deleteLockReason}`" placement="top">
          <span class="tooltip-trigger">
            <el-button link type="warning" :disabled="!!row.deletable" :title="row.deleteLockReason || '当前无锁定'" @click="handleUnbind(row)">
              一键解绑
            </el-button>
          </span>
        </el-tooltip>
        <el-tooltip :content="row.deleteLockReason || '删除该电影'" placement="top">
          <span class="tooltip-trigger">
            <el-button link type="danger" :disabled="!row.deletable" :title="row.deleteLockReason || '删除电影'" @click="handleDelete(row)">
              删除
            </el-button>
          </span>
        </el-tooltip>
      </template>
    </AdminTable>

    <!-- 新增 / 编辑电影 -->
    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? `编辑电影 #${editingId}` : '新增电影'"
      width="min(760px, 92vw)"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px" class="movie-form">
        <el-divider content-position="left">基础信息</el-divider>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="电影名称" prop="name">
              <el-input v-model="form.name" placeholder="如：星际回响" maxlength="100" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="原名/外文名" prop="originalName">
              <el-input v-model="form.originalName" placeholder="可选" maxlength="100" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="电影分类" prop="categoryId">
              <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%">
                <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" :disabled="c.status !== 1 && c.id !== form.categoryId" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="导演" prop="director">
              <el-input v-model="form.director" placeholder="导演姓名" maxlength="100" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="主演" prop="actors">
          <el-input v-model="form.actors" placeholder="多个主演以逗号分隔" maxlength="500" />
        </el-form-item>

        <el-divider content-position="left">放映与展示信息</el-divider>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="时长(分钟)" prop="duration">
              <el-input-number v-model="form.duration" :min="1" :max="600" :step="5" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合评分" prop="score">
              <el-input-number v-model="form.score" :min="0" :max="10" :step="0.1" :precision="1" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="对白语言" prop="language">
              <el-input v-model="form.language" placeholder="普通话" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="制片地区" prop="region">
              <el-input v-model="form.region" placeholder="如：中国" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="上映日期" prop="releaseDate">
              <el-date-picker v-model="form.releaseDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="上映状态" prop="status">
              <el-select v-model="form.status" style="width: 100%">
                <el-option v-for="s in STATUS_OPTIONS" :key="s.value" :label="s.label" :value="s.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="热门影片">
              <el-switch v-model="form.hot" :active-value="1" :inactive-value="0" active-text="是" inactive-text="否" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">海报与简介</el-divider>
        <el-form-item label="海报地址" prop="posterUrl">
          <div class="poster-row">
            <el-input v-model="form.posterUrl" placeholder="可填写图片 URL 或点击右侧上传" />
            <el-upload
              :show-file-list="false"
              accept=".jpg,.jpeg,.png,.webp"
              :before-upload="beforePosterUpload"
              :http-request="handlePosterUpload"
            >
              <el-button :loading="uploading">上传海报</el-button>
            </el-upload>
          </div>
          <div class="field-tip">支持 jpg / jpeg / png / webp，单张不超过 5MB</div>
        </el-form-item>
        <el-form-item label="剧情简介" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="5000" show-word-limit placeholder="填写影片简介" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">{{ editingId ? '保存修改' : '确认新增' }}</el-button>
      </template>
    </el-dialog>

    <!-- 分类管理 -->
    <el-dialog v-model="categoryDialog" title="电影分类管理" width="min(620px, 92vw)" :close-on-click-modal="false">
      <div class="cat-add-row">
        <el-input v-model="catForm.name" placeholder="新分类名称" maxlength="50" style="width: 200px" />
        <el-input-number v-model="catForm.sort" :min="0" :max="9999" placeholder="排序" style="width: 110px" />
        <el-button type="primary" :loading="catSubmitting" @click="submitCategory">{{ catEditingId ? '保存分类' : '新增分类' }}</el-button>
        <el-button v-if="catEditingId" @click="resetCategoryForm">取消编辑</el-button>
      </div>
      <el-table :data="categories" border stripe size="small" v-loading="catLoading">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="分类名称" min-width="140" />
        <el-table-column prop="sort" label="排序" width="90" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="movieCount" label="关联电影" width="100" align="right" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openCategoryEdit(row)">编辑</el-button>
            <el-button link type="warning" @click="toggleCategoryStatus(row)">{{ row.status === 1 ? '禁用' : '启用' }}</el-button>
            <el-button v-if="!row.movieCount" link type="danger" @click="handleDeleteCategory(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import AdminPageHeader from '@/components/admin/AdminPageHeader.vue'
import AdminTable from '@/components/admin/AdminTable.vue'
import StatCard from '@/components/admin/StatCard.vue'
import AppImage from '@/components/AppImage.vue'
import {
  getAdminMovies, getAdminMovieOptions, getAdminMovieDetail,
  createAdminMovie, updateAdminMovie, patchAdminMovieStatus, patchAdminMovieHot,
  deleteAdminMovie, deleteExpiredMovies, unbindAdminMovie, unbindExpiredMovies,
  uploadMoviePoster, getAdminMovieCategories,
  createAdminMovieCategory, updateAdminMovieCategory, deleteAdminMovieCategory
} from '@/api/admin'
import { date } from '@/utils/format'

const STATUS_OPTIONS = [
  { value: 0, label: '待上映' },
  { value: 1, label: '热映中' },
  { value: 2, label: '已下映' }
]
const STATUS_LABEL = Object.fromEntries(STATUS_OPTIONS.map(s => [s.value, s.label]))
const STATUS_TAG = { 0: 'info', 1: 'success', 2: 'warning' }

const columns = [
  { prop: 'name', label: '电影', minWidth: 210, required: true },
  { prop: 'categoryName', label: '分类', width: 100 },
  { prop: 'duration', label: '时长', width: 80, formatter: v => (v ? `${v} 分钟` : '-') },
  { prop: 'score', label: '评分', width: 80, align: 'right' },
  { prop: 'releaseDate', label: '上映日期', width: 120, formatter: v => date(v) },
  { prop: 'status', label: '上映状态', width: 100 },
  { prop: 'hot', label: '热门', width: 80 },
  { prop: 'scheduleCount', label: '关联场次', width: 95, align: 'right' }
]

const list = ref([])
const total = ref(0)
const loading = ref(false)
const summaryLoading = ref(false)
const deletingExpired = ref(false)
const unbinding = ref(false)
const unbindingRow = ref(null)
const summary = reactive({ total: 0, showing: 0, upcoming: 0, expired: 0, avgScore: '0.0' })
const activeTab = ref('all')
const pageNum = ref(1)
const pageSize = ref(20)
const query = reactive({ name: '', categoryId: null, status: null, expiredOnly: false, sortBy: 'hot' })

const expiredDeletableCount = computed(() => list.value.filter(r => r.expired && r.deletable).length)
const expiredLockedCount = computed(() => list.value.filter(r => r.expired && !r.deletable).length)
const expiredBatchTooltip = computed(() =>
  '一键清除收藏、想看、评价及无订单排片；不会删除订单、支付、电子票与退款记录')
const expiredDeleteTooltip = computed(() =>
  `当前页 ${expiredDeletableCount.value} 部可直接删除、${expiredLockedCount.value} 部被关联锁定；建议先一键解绑`)
const categories = ref([])
const optionsLoading = ref(false)

const dialogVisible = ref(false)
const submitting = ref(false)
const uploading = ref(false)
const editingId = ref(null)
const formRef = ref(null)
const form = reactive({
  name: '', originalName: '', categoryId: null, director: '', actors: '',
  duration: 120, score: 0, language: '普通话', region: '', releaseDate: null,
  posterUrl: '', description: '', status: 1, hot: 0
})
const rules = {
  name: [{ required: true, message: '请填写电影名称', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择电影分类', trigger: 'change' }],
  duration: [{ required: true, message: '请填写影片时长', trigger: 'blur' }],
  status: [{ required: true, message: '请选择上映状态', trigger: 'change' }]
}

const categoryDialog = ref(false)
const catLoading = ref(false)
const catSubmitting = ref(false)
const catEditingId = ref(null)
const catForm = reactive({ name: '', sort: 0, status: 1 })

async function loadOptions() {
  optionsLoading.value = true
  try {
    const data = await getAdminMovieOptions()
    categories.value = data.categories || []
  } catch (e) { /* 统一由响应拦截器提示 */ } finally {
    optionsLoading.value = false
  }
}

async function loadCategories() {
  catLoading.value = true
  try {
    categories.value = await getAdminMovieCategories()
  } catch (e) { /* 统一由响应拦截器提示 */ } finally {
    catLoading.value = false
  }
}

async function loadList() {
  loading.value = true
  try {
    const data = await getAdminMovies({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      name: query.name || undefined,
      categoryId: query.categoryId || undefined,
      status: query.status ?? undefined,
      expiredOnly: query.expiredOnly ? true : undefined,
      sortBy: query.sortBy
    })
    list.value = data.records || []
    total.value = Number(data.total || 0)
  } catch (e) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function loadSummary() {
  summaryLoading.value = true
  try {
    const data = await getAdminMovies({ pageNum: 1, pageSize: 100 })
    const rows = data.records || []
    summary.total = Number(data.total || 0)
    summary.showing = rows.filter(r => r.status === 1).length
    summary.upcoming = rows.filter(r => r.status === 0).length
    const expiredRes = await getAdminMovies({ expiredOnly: true, pageNum: 1, pageSize: 1 })
    summary.expired = Number(expiredRes.total || 0)
    const scored = rows.filter(r => Number(r.score) > 0)
    summary.avgScore = scored.length
      ? (scored.reduce((s, r) => s + Number(r.score), 0) / scored.length).toFixed(1)
      : '0.0'
  } catch (e) { /* 统一由响应拦截器提示 */ } finally {
    summaryLoading.value = false
  }
}

function refreshAll() {
  loadList()
  loadSummary()
  loadOptions()
}

function handleSearch() {
  pageNum.value = 1
  loadList()
}

function handleReset() {
  query.name = ''
  query.categoryId = null
  query.status = null
  query.expiredOnly = false
  query.sortBy = 'hot'
  activeTab.value = 'all'
  handleSearch()
}

function handleTabChange(tab) {
  query.status = tab === 'showing' ? 1 : tab === 'upcoming' ? 0 : tab === 'down' ? 2 : null
  query.expiredOnly = tab === 'expired'
  handleSearch()
}

function resetForm() {
  Object.assign(form, {
    name: '', originalName: '', categoryId: null, director: '', actors: '',
    duration: 120, score: 0, language: '普通话', region: '', releaseDate: null,
    posterUrl: '', description: '', status: 1, hot: 0
  })
  editingId.value = null
}

async function openCreate() {
  resetForm()
  await loadOptions()
  dialogVisible.value = true
}

async function openEdit(row) {
  resetForm()
  editingId.value = row.id
  try {
    const detail = await getAdminMovieDetail(row.id)
    Object.assign(form, {
      name: detail.name,
      originalName: detail.originalName || '',
      categoryId: detail.categoryId,
      director: detail.director || '',
      actors: detail.actors || '',
      duration: detail.duration,
      score: Number(detail.score || 0),
      language: detail.language || '普通话',
      region: detail.region || '',
      releaseDate: detail.releaseDate || null,
      posterUrl: detail.posterUrl || '',
      description: detail.description || '',
      status: detail.status,
      hot: detail.hot || 0
    })
    await loadOptions()
    dialogVisible.value = true
  } catch (e) { /* 统一由响应拦截器提示 */ }
}

function beforePosterUpload(file) {
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('海报图片不能超过 5MB')
    return false
  }
  return true
}

async function handlePosterUpload({ file, onSuccess, onError }) {
  uploading.value = true
  try {
    const data = await uploadMoviePoster(file)
    form.posterUrl = data.url
    ElMessage.success('海报上传成功')
    onSuccess?.()
  } catch (e) {
    onError?.(e)
  } finally {
    uploading.value = false
  }
}

async function handleSubmit() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    const payload = { ...form }
    if (editingId.value) {
      await updateAdminMovie(editingId.value, payload)
      ElMessage.success('电影资料已更新')
    } else {
      await createAdminMovie(payload)
      ElMessage.success('电影已新增')
    }
    dialogVisible.value = false
    refreshAll()
  } catch (e) { /* 统一由响应拦截器提示 */ } finally {
    submitting.value = false
  }
}

async function changeStatus(row, status) {
  const label = status === 2 ? '下映' : '上架'
  try {
    await patchAdminMovieStatus(row.id, status)
    ElMessage.success(`已${label}`)
    refreshAll()
  } catch (e) { /* 统一由响应拦截器提示 */ }
}

async function changeHot(row, hot) {
  try {
    await patchAdminMovieHot(row.id, hot)
    ElMessage.success(hot === 1 ? '已设为热门' : '已取消热门')
    refreshAll()
  } catch (e) { /* 统一由响应拦截器提示 */ }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确认删除电影「${row.name}」吗？若存在关联引用，可先点击「一键解绑」清除无订单关联。`, '危险操作二次确认', {
      type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消', confirmButtonClass: 'el-button--danger'
    })
  } catch (e) {
    return
  }
  try {
    await deleteAdminMovie(row.id)
    ElMessage.success('电影已删除')
    refreshAll()
  } catch (e) { /* 统一由响应拦截器提示 */ }
}

async function handleUnbind(row) {
  try {
    await ElMessageBox.confirm(
      `确认一键解绑电影「${row.name}」的关联吗？将清除收藏、想看、评价及无订单排片；订单、支付、电子票与退款记录保留。`,
      '一键解绑二次确认',
      { type: 'warning', confirmButtonText: '确认解绑', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  unbindingRow.value = row.id
  try {
    const res = await unbindAdminMovie(row.id)
    const parts = [
      `收藏 ${res.unboundFavorites || 0}`, `想看 ${res.unboundWishes || 0}`,
      `评价 ${res.unboundReviews || 0}`, `排片 ${res.unboundSchedules || 0}`
    ]
    ElMessage.success(res.deletable
      ? `已解绑（${parts.join('、')}），现在可以删除该电影`
      : `已解绑（${parts.join('、')}），仍有锁定：${res.deleteLockReason || '存在关联引用'}`)
    refreshAll()
  } catch (e) { /* 统一由响应拦截器提示 */ } finally {
    unbindingRow.value = null
  }
}

async function handleUnbindExpired() {
  try {
    await ElMessageBox.confirm(
      '确认一键解绑全部已过期电影的关联吗？将清除收藏、想看、评价及无订单排片；订单、支付、电子票与退款记录保留。',
      '一键解绑二次确认',
      { type: 'warning', confirmButtonText: '确认解绑', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  unbinding.value = true
  try {
    const res = await unbindExpiredMovies()
    ElMessage.success(`已解绑 ${res.movieCount} 部已过期电影（收藏 ${res.unboundFavorites}、想看 ${res.unboundWishes}、评价 ${res.unboundReviews}、排片 ${res.unboundSchedules}），其中 ${res.deletableCount} 部可删除${res.lockedCount ? `，${res.lockedCount} 部仍受订单/占用座位保护` : ''}`)
    refreshAll()
  } catch (e) { /* 统一由响应拦截器提示 */ } finally {
    unbinding.value = false
  }
}

async function handleDeleteExpired() {
  try {
    await ElMessageBox.confirm(
      '确认一键删除所有无关联引用的已过期电影吗？存在排片订单或占用座位的影片会自动跳过；财务记录始终保留。',
      '危险操作二次确认',
      { type: 'warning', confirmButtonText: '确认一键删除', cancelButtonText: '取消', confirmButtonClass: 'el-button--danger' }
    )
  } catch (e) {
    return
  }
  deletingExpired.value = true
  try {
    const res = await deleteExpiredMovies()
    ElMessage.success(`已删除 ${res.deletedCount} 部已过期电影${res.skippedCount ? `，跳过 ${res.skippedCount} 部（存在关联引用）` : ''}`)
    refreshAll()
  } catch (e) { /* 统一由响应拦截器提示 */ } finally {
    deletingExpired.value = false
  }
}

async function openCategoryManager() {
  await loadCategories()
  resetCategoryForm()
  categoryDialog.value = true
}

function resetCategoryForm() {
  catEditingId.value = null
  Object.assign(catForm, { name: '', sort: 0, status: 1 })
}

async function submitCategory() {
  if (!catForm.name?.trim()) {
    ElMessage.warning('请填写分类名称')
    return
  }
  catSubmitting.value = true
  try {
    if (catEditingId.value) {
      await updateAdminMovieCategory(catEditingId.value, catForm)
      ElMessage.success('分类已更新')
    } else {
      await createAdminMovieCategory(catForm)
      ElMessage.success('分类已新增')
    }
    resetCategoryForm()
    await loadCategories()
    loadOptions()
  } catch (e) { /* 统一由响应拦截器提示 */ } finally {
    catSubmitting.value = false
  }
}

function openCategoryEdit(row) {
  catEditingId.value = row.id
  Object.assign(catForm, { name: row.name, sort: row.sort || 0, status: row.status })
}

async function toggleCategoryStatus(row) {
  try {
    await updateAdminMovieCategory(row.id, { name: row.name, sort: row.sort || 0, status: row.status === 1 ? 0 : 1 })
    ElMessage.success('分类状态已更新')
    await loadCategories()
    loadOptions()
  } catch (e) { /* 统一由响应拦截器提示 */ }
}

async function handleDeleteCategory(row) {
  try {
    await ElMessageBox.confirm(`确认删除分类「${row.name}」吗？`, '危险操作二次确认', {
      type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消', confirmButtonClass: 'el-button--danger'
    })
  } catch (e) {
    return
  }
  try {
    await deleteAdminMovieCategory(row.id)
    ElMessage.success('分类已删除')
    await loadCategories()
    loadOptions()
  } catch (e) { /* 统一由响应拦截器提示 */ }
}

onMounted(() => {
  loadOptions()
  loadList()
  loadSummary()
})
</script>

<style scoped>
.movie-stat-grid { grid-template-columns: repeat(5, minmax(0, 1fr)); margin-bottom: 16px; }
@media (max-width: 1200px) { .movie-stat-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); } }
@media (max-width: 900px) { .movie-stat-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
.movie-header { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 12px; }
.movie-tabs { display: flex; align-items: center; flex-wrap: wrap; gap: 10px; }
.movie-tab-hint { font-size: 12px; color: var(--text-muted-light); }
.expired-actions { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.tooltip-trigger { display: inline-flex; }
.movie-cell { display: flex; align-items: center; gap: 10px; }
.movie-thumb { width: 42px; height: 58px; flex: 0 0 42px; border-radius: 6px; }
.movie-cell-text { min-width: 0; }
.movie-name { font-weight: 600; color: var(--admin-text); }
.movie-sub { color: var(--text-muted-light); font-size: 11px; }
.movie-lock-reason { display: flex; align-items: center; gap: 4px; max-width: 260px; margin-top: 3px; font-size: 11px; color: #B45309; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.movie-score { font-weight: 700; color: var(--color-price-hover); }
.ml-1 { margin-left: 4px; }
.poster-row { display: flex; gap: 8px; width: 100%; }
.field-tip { width: 100%; font-size: 12px; color: var(--text-muted-light); line-height: 1.5; margin-top: 2px; }
.movie-form :deep(.el-input-number) { width: 100%; }
.cat-add-row { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
</style>
