<template>
  <div class="app-shell">
    <el-header v-if="!route.meta.hideHeader" class="app-header">
      <div class="header-inner">
        <router-link to="/" class="brand">
          <span class="brand-mark">星幕</span>
          <span class="brand-text">在线购票</span>
        </router-link>
        <el-menu :default-active="route.path" mode="horizontal" :ellipsis="false" router class="nav-menu">
          <el-menu-item index="/">首页</el-menu-item>
          <el-menu-item v-if="userStore.isLogin" index="/profile">个人中心</el-menu-item>
          <el-menu-item v-if="userStore.isAdmin" index="/admin/dashboard">管理后台</el-menu-item>
        </el-menu>
        <div class="header-actions">
          <template v-if="userStore.isLogin">
            <el-dropdown @command="handleCommand">
              <span class="user-trigger">
                <el-avatar :size="32">{{ avatarText }}</el-avatar>
                <span class="nickname">{{ userStore.userInfo?.nickname || userStore.userInfo?.username || '用户' }}</span>
                <el-icon><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                  <el-dropdown-item v-if="userStore.isAdmin" command="admin">管理后台</el-dropdown-item>
                  <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button link type="primary" @click="router.push('/login')">登录</el-button>
            <el-button type="primary" size="small" @click="router.push('/register')">注册</el-button>
          </template>
        </div>
      </div>
    </el-header>

    <el-main class="app-main">
      <router-view />
    </el-main>

    <el-footer v-if="!route.meta.hideHeader" class="app-footer">
      电影票在线购票系统 · Java 17 + Spring Boot 3.2 + Vue 3 前后端分离毕业设计
    </el-footer>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const avatarText = computed(() => {
  const name = userStore.userInfo?.nickname || userStore.userInfo?.username || 'U'
  return name.charAt(0).toUpperCase()
})

onMounted(async () => {
  if (userStore.isLogin && !userStore.userInfo) {
    try {
      await userStore.fetchProfile()
    } catch (e) {
      // 401 已由 Axios 响应拦截器统一处理
    }
  }
})

async function handleCommand(command) {
  if (command === 'profile') {
    router.push('/profile')
  } else if (command === 'admin') {
    router.push('/admin/dashboard')
  } else if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确认退出当前账号吗？', '提示', { type: 'warning' })
      await userStore.logout()
      router.push('/')
    } catch (e) {
      // 取消退出
    }
  }
}
</script>
