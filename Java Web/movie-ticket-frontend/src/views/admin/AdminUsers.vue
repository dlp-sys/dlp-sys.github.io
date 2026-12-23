<template>
  <div class="card-panel">
    <h3>用户管理</h3>
    <div class="toolbar">
      <el-input v-model="keyword" placeholder="搜索用户名 / 手机号 / 昵称" clearable style="width: 260px"
        @keyup.enter="loadUsers" />
      <el-select v-model="status" placeholder="账号状态" clearable style="width: 130px">
        <el-option label="正常" :value="1" />
        <el-option label="禁用" :value="0" />
      </el-select>
      <el-button type="primary" @click="loadUsers">查询</el-button>
    </div>

    <el-table v-loading="loading" :data="users" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="username" label="用户名" width="130" />
      <el-table-column prop="nickname" label="昵称" width="120" />
      <el-table-column prop="phone" label="手机号" width="140" />
      <el-table-column prop="email" label="邮箱" min-width="180" show-overflow-tooltip />
      <el-table-column label="角色" width="120">
        <template #default="{ row }">
          <el-tag v-for="role in row.roles" :key="role" size="small" :type="role === 'ADMIN' ? 'danger' : 'info'">
            {{ role === 'ADMIN' ? '管理员' : '普通用户' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-switch
            :model-value="row.status === 1"
            :disabled="row.id === currentUserId"
            @change="(val) => toggleStatus(row, val)"
          />
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="注册时间" width="170" />
    </el-table>

    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @size-change="loadUsers"
        @current-change="loadUsers"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getAdminUsers, updateUserStatus } from '@/api/admin'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const currentUserId = computed(() => userStore.userInfo?.id)
const loading = ref(false)
const users = ref([])
const total = ref(0)
const keyword = ref('')
const status = ref(null)
const pageNum = ref(1)
const pageSize = ref(10)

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
    await updateUserStatus(row.id, nextStatus)
    row.status = nextStatus
    ElMessage.success(nextStatus === 1 ? '已启用账号' : '已禁用账号')
  } catch (e) {
    // 统一由响应拦截器提示
  }
}

onMounted(loadUsers)
</script>

<style scoped>
h3 { margin: 0 0 16px; font-size: 17px; }
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.pagination-wrap { display: flex; justify-content: center; margin-top: 20px; }
</style>
