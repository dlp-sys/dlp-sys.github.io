<template>
  <div>
    <AdminPageHeader title="用户管理" description="查询账号、启用/禁用状态与管理员影院范围；影院管理员仅可核销本影院电子票，绑定后旧登录态即时生效" />

    <AdminTable
      v-model:pageNum="pageNum"
      v-model:pageSize="pageSize"
      :data="users"
      :columns="columns"
      :loading="loading"
      :total="total"
      storage-key="admin_users"
      export-name="用户管理"
      :operation-width="240"
      @change="loadUsers"
      @refresh="loadUsers"
    >
      <template #toolbar>
        <el-input v-model="keyword" placeholder="搜索用户名 / 手机号 / 昵称" clearable style="width: 240px"
          @keyup.enter="handleSearch" />
        <el-select v-model="status" placeholder="账号状态" clearable style="width: 130px">
          <el-option label="正常" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询</el-button>
      </template>

      <template #col-roles="{ row }">
        <el-tag v-for="role in row.roles || []" :key="role" size="small" :type="role === 'ADMIN' ? 'danger' : 'info'"
          style="margin-right: 4px">
          {{ role === 'ADMIN' ? '管理员' : role === 'OPERATOR' ? '运营' : role === 'FINANCE' ? '财务' : '普通用户' }}
        </el-tag>
      </template>

      <template #col-cinemaId="{ row }">
        <el-tag v-if="row.cinemaId" size="small" type="primary">{{ cinemaName(row.cinemaId) }}</el-tag>
        <el-tag v-else size="small" type="info">全域</el-tag>
      </template>

      <template #col-status="{ row }">
        <el-switch
          :model-value="row.status === 1"
          :disabled="row.id === currentUserId"
          @change="(val) => toggleStatus(row, val)"
        />
      </template>

      <template #operation="{ row }">
        <el-button link type="primary" @click="showDetail(row)">查看</el-button>
        <el-button v-if="isGlobalAdmin && (row.roles || []).some(r => r !== 'USER')" link type="warning"
          @click="openBindCinema(row)">绑定影院</el-button>
        <el-button link type="danger" :disabled="row.id === currentUserId || (row.roles || []).includes('ADMIN')"
          @click="handleDelete(row)">删除</el-button>
      </template>
    </AdminTable>

    <el-dialog v-model="detailVisible" title="用户详情" width="480px">
      <el-descriptions v-if="current" :column="1" border>
        <el-descriptions-item label="ID">{{ current.id }}</el-descriptions-item>
        <el-descriptions-item label="用户名">{{ current.username }}</el-descriptions-item>
        <el-descriptions-item label="昵称">{{ current.nickname || '-' }}</el-descriptions-item>
        <el-descriptions-item label="手机号">{{ maskPhone(current.phone) }}</el-descriptions-item>
        <el-descriptions-item label="邮箱">{{ current.email || '-' }}</el-descriptions-item>
        <el-descriptions-item label="角色">{{ (current.roles || []).join('、') || '-' }}</el-descriptions-item>
        <el-descriptions-item label="影院范围">{{ current.cinemaId ? cinemaName(current.cinemaId) : '全域管理员' }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ current.status === 1 ? '正常' : '禁用' }}</el-descriptions-item>
        <el-descriptions-item label="注册时间">{{ dateTime(current.createTime) }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <el-dialog v-model="bindVisible" :title="`绑定影院 · ${bindTarget?.username || ''}`" width="min(460px, 92vw)">
      <el-form label-width="88px">
        <el-form-item label="所属影院">
          <el-select v-model="bindCinemaId" clearable placeholder="留空表示全域管理员" style="width: 100%">
            <el-option v-for="c in cinemaOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
          <div class="field-tip">绑定后该管理员仅可查看与核销本影院电子票；留空则恢复全域权限。变更即时生效，无需重新登录。</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="bindVisible = false">取消</el-button>
        <el-button type="primary" :loading="bindSubmitting" @click="submitBindCinema">确认绑定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import AdminPageHeader from '@/components/admin/AdminPageHeader.vue'
import AdminTable from '@/components/admin/AdminTable.vue'
import { getAdminUsers, updateUserStatus, deleteAdminUser, updateUserCinemaScope, getAdminCinemas } from '@/api/admin'
import { useUserStore } from '@/store/user'
import { maskPhone, dateTime } from '@/utils/format'

const userStore = useUserStore()
const currentUserId = computed(() => userStore.userInfo?.id)
const isGlobalAdmin = computed(() => userStore.userInfo?.cinemaId == null)
const loading = ref(false)
const users = ref([])
const total = ref(0)
const keyword = ref('')
const status = ref(null)
const pageNum = ref(1)
const pageSize = ref(10)
const detailVisible = ref(false)
const current = ref(null)
const bindVisible = ref(false)
const bindSubmitting = ref(false)
const bindTarget = ref(null)
const bindCinemaId = ref(null)
const cinemaOptions = ref([])

const columns = [
  { prop: 'id', label: 'ID', width: 70, sortable: true, required: true },
  { prop: 'username', label: '用户名', width: 130 },
  { prop: 'nickname', label: '昵称', width: 120 },
  { prop: 'phone', label: '手机号', width: 140, formatter: (v) => maskPhone(v) },
  { prop: 'email', label: '邮箱', minWidth: 180 },
  { prop: 'roles', label: '角色', width: 150 },
  { prop: 'cinemaId', label: '影院范围', width: 130 },
  { prop: 'status', label: '状态', width: 100 },
  { prop: 'createTime', label: '注册时间', width: 170, formatter: (v) => dateTime(v), sortable: true }
]

function cinemaName(id) {
  return cinemaOptions.value.find(c => c.id === id)?.name || `影院 #${id}`
}

async function loadCinemas() {
  try {
    const data = await getAdminCinemas({ pageNum: 1, pageSize: 100 })
    cinemaOptions.value = data.records || []
  } catch (e) { /* 影院管理员无权查询全量影院时忽略 */ }
}

function openBindCinema(row) {
  bindTarget.value = row
  bindCinemaId.value = row.cinemaId ?? null
  bindVisible.value = true
}

async function submitBindCinema() {
  bindSubmitting.value = true
  try {
    await updateUserCinemaScope(bindTarget.value.id, bindCinemaId.value ?? undefined)
    ElMessage.success(bindCinemaId.value ? '影院绑定成功，旧登录态即时受限' : '已解除影院绑定，恢复全域权限')
    bindVisible.value = false
    await loadUsers()
  } catch (e) { /* 统一由响应拦截器提示 */ } finally {
    bindSubmitting.value = false
  }
}

function handleSearch() {
  pageNum.value = 1
  loadUsers()
}

async function loadUsers() {
  loading.value = true
  try {
    const data = await getAdminUsers({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined,
      status: status.value
    })
    users.value = data.records || []
    total.value = data.total || 0
  } catch (e) {
    // 统一由响应拦截器提示（含 403 无权限）
  } finally {
    loading.value = false
  }
}

async function toggleStatus(row, enabled) {
  const nextStatus = enabled ? 1 : 0
  try {
    await ElMessageBox.confirm(
      `确认${nextStatus === 1 ? '启用' : '禁用'}账号「${row.username}」吗？`,
      '危险操作二次确认',
      { type: 'warning', confirmButtonText: '确认', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  try {
    await updateUserStatus(row.id, nextStatus)
    row.status = nextStatus
    ElMessage.success(nextStatus === 1 ? '已启用账号' : '已禁用账号')
  } catch (e) {
    // 统一由响应拦截器提示
  }
}

function showDetail(row) {
  current.value = row
  detailVisible.value = true
}

async function handleDelete(row) {
  await ElMessageBox.confirm(
    `确定删除账号「${row.username}」？仅允许删除无订单、支付、改签或锁座记录的非管理员账号，删除后不可恢复。`,
    '删除确认', { type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消' }
  )
  await deleteAdminUser(row.id)
  ElMessage.success('用户已删除')
  await loadUsers()
}

onMounted(() => {
  loadCinemas()
  loadUsers()
})
</script>
