<template>
  <div>
    <AdminPageHeader
      title="电影分类管理"
      description="维护影片分类名称、排序与启用状态；已被电影引用的分类受删除保护，并可查看具体锁定原因"
    />

    <div class="admin-stat-grid cat-stat-grid">
      <StatCard label="分类总数" :value="summary.total" color="#4F46E5" icon="CollectionTag" :loading="loading" foot="全部分类" />
      <StatCard label="启用中" :value="summary.enabled" color="#22C55E" icon="CircleCheck" :loading="loading" foot="可用于新增电影" />
      <StatCard label="已禁用" :value="summary.disabled" color="#94A3B8" icon="CircleClose" :loading="loading" foot="新增电影时不可选" />
      <StatCard label="关联电影" :value="summary.movies" color="#F59E0B" icon="Film" :loading="loading" foot="各分类有效电影合计" />
    </div>

    <AdminTable
      v-model:pageNum="pageNum"
      v-model:pageSize="pageSize"
      :data="pagedRows"
      :columns="columns"
      :loading="loading"
      :total="filteredRows.length"
      storage-key="admin_movie_categories"
      export-name="电影分类"
      :show-pagination="false"
      :operation-width="220"
      @refresh="loadCategories"
    >
      <template #toolbar>
        <el-input v-model="keyword" placeholder="搜索分类名称" clearable style="width: 200px" @keyup.enter="pageNum = 1" />
        <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 130px" @change="pageNum = 1">
          <el-option label="启用" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
        <el-button @click="keyword = ''; statusFilter = null; pageNum = 1">重置</el-button>
      </template>

      <template #actions>
        <el-button type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>新增分类
        </el-button>
      </template>

      <template #col-status="{ row }">
        <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag>
      </template>

      <template #col-movieCount="{ row }">
        <span class="ui-tabular">{{ row.movieCount || 0 }}</span>
      </template>

      <template #col-deleteLockReason="{ row }">
        <span v-if="row.deleteLockReason" class="cat-lock">{{ row.deleteLockReason }}</span>
        <span v-else class="cat-ok">可删除</span>
      </template>

      <template #operation="{ row }">
        <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
        <el-button link type="warning" @click="toggleStatus(row)">{{ row.status === 1 ? '禁用' : '启用' }}</el-button>
        <el-tooltip :content="row.deleteLockReason || '删除该分类'" placement="top">
          <span>
            <el-button link type="danger" :disabled="!!row.deleteLockReason" @click="handleDelete(row)">删除</el-button>
          </span>
        </el-tooltip>
      </template>
    </AdminTable>

    <div class="cat-pagination">
      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="filteredRows.length"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        background
      />
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑电影分类' : '新增电影分类'"
      width="min(480px, 92vw)"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="form.name" placeholder="如：科幻、喜剧、动画" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="排序值" prop="sort">
          <el-input-number v-model="form.sort" :min="0" :max="9999" style="width: 100%" />
          <div class="field-tip">数值越小越靠前；前台分类导航与筛选均按此排序</div>
        </el-form-item>
        <el-form-item label="启用状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio-button :value="1">启用</el-radio-button>
            <el-radio-button :value="0">禁用</el-radio-button>
          </el-radio-group>
          <div class="field-tip">禁用分类仍展示在已有电影中，但新增电影时不可选择</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">{{ editingId ? '保存修改' : '确认新增' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import AdminPageHeader from '@/components/admin/AdminPageHeader.vue'
import AdminTable from '@/components/admin/AdminTable.vue'
import StatCard from '@/components/admin/StatCard.vue'
import {
  getAdminMovieCategories, createAdminMovieCategory,
  updateAdminMovieCategory, deleteAdminMovieCategory
} from '@/api/admin'
import { date } from '@/utils/format'

const columns = [
  { prop: 'id', label: 'ID', width: 80 },
  { prop: 'name', label: '分类名称', minWidth: 160, required: true },
  { prop: 'sort', label: '排序', width: 90, align: 'right' },
  { prop: 'status', label: '状态', width: 90 },
  { prop: 'movieCount', label: '关联电影', width: 100, align: 'right' },
  { prop: 'deleteLockReason', label: '删除保护', minWidth: 210 },
  { prop: 'createTime', label: '创建时间', width: 170, formatter: v => date(v) }
]

const loading = ref(false)
const submitting = ref(false)
const rows = ref([])
const keyword = ref('')
const statusFilter = ref(null)
const pageNum = ref(1)
const pageSize = ref(10)
const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref(null)
const form = reactive({ name: '', sort: 0, status: 1 })
const rules = {
  name: [{ required: true, message: '请填写分类名称', trigger: 'blur' }]
}

const summary = computed(() => ({
  total: rows.value.length,
  enabled: rows.value.filter(r => r.status === 1).length,
  disabled: rows.value.filter(r => r.status !== 1).length,
  movies: rows.value.reduce((sum, r) => sum + (r.movieCount || 0), 0)
}))

const filteredRows = computed(() => rows.value.filter(r => {
  if (keyword.value && !r.name.includes(keyword.value.trim())) return false
  if (statusFilter.value !== null && r.status !== statusFilter.value) return false
  return true
}))

const pagedRows = computed(() => {
  const start = (pageNum.value - 1) * pageSize.value
  return filteredRows.value.slice(start, start + pageSize.value)
})

watch([filteredRows, pageSize], () => {
  const maxPage = Math.max(1, Math.ceil(filteredRows.value.length / pageSize.value))
  if (pageNum.value > maxPage) pageNum.value = maxPage
})

async function loadCategories() {
  loading.value = true
  try {
    rows.value = await getAdminMovieCategories() || []
  } catch (e) { /* 统一由响应拦截器提示 */ } finally {
    loading.value = false
  }
}

function resetForm() {
  editingId.value = null
  Object.assign(form, { name: '', sort: 0, status: 1 })
}

function openCreate() {
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, { name: row.name, sort: row.sort || 0, status: row.status })
  dialogVisible.value = true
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
    const payload = { name: form.name.trim(), sort: form.sort, status: form.status }
    if (editingId.value) {
      await updateAdminMovieCategory(editingId.value, payload)
      ElMessage.success('分类已更新')
    } else {
      await createAdminMovieCategory(payload)
      ElMessage.success('分类已新增')
    }
    dialogVisible.value = false
    await loadCategories()
  } catch (e) { /* 统一由响应拦截器提示 */ } finally {
    submitting.value = false
  }
}

async function toggleStatus(row) {
  try {
    await updateAdminMovieCategory(row.id, {
      name: row.name, sort: row.sort || 0, status: row.status === 1 ? 0 : 1
    })
    ElMessage.success(row.status === 1 ? '分类已禁用' : '分类已启用')
    await loadCategories()
  } catch (e) { /* 统一由响应拦截器提示 */ }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确认删除分类「${row.name}」吗？${row.deleteLockReason ? `\n${row.deleteLockReason}` : ''}`,
      '危险操作二次确认', {
        type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消', confirmButtonClass: 'el-button--danger'
      }
    )
  } catch (e) {
    return
  }
  try {
    await deleteAdminMovieCategory(row.id)
    ElMessage.success('分类已删除')
    await loadCategories()
  } catch (e) { /* 统一由响应拦截器提示 */ }
}

onMounted(loadCategories)
</script>

<style scoped>
.cat-stat-grid { margin-bottom: 16px; }
.cat-lock { color: var(--color-error-text); font-size: 12px; }
.cat-ok { color: var(--text-muted-light); font-size: 12px; }
.cat-pagination { display: flex; justify-content: center; margin-top: 18px; }
.field-tip { width: 100%; font-size: 12px; color: var(--text-muted-light); line-height: 1.5; margin-top: 2px; }
</style>
