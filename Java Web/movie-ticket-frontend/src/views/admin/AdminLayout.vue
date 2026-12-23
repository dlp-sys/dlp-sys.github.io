<template>
  <div class="page-container admin-layout">
    <aside class="admin-sidebar">
      <div class="sidebar-title">管理后台</div>
      <el-menu :default-active="route.path" router class="admin-menu">
        <el-menu-item index="/admin/dashboard">
          <el-icon><DataAnalysis /></el-icon>
          <span>数据统计</span>
        </el-menu-item>
        <el-menu-item index="/admin/users">
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </el-menu-item>
      </el-menu>
    </aside>
    <section class="admin-content">
      <router-view />
    </section>
  </div>
</template>

<script setup>
import { useRoute } from 'vue-router'
const route = useRoute()
</script>

<style scoped>
.admin-layout { display: flex; gap: 20px; align-items: flex-start; }
.admin-sidebar { width: 200px; flex-shrink: 0; background: #fff; border-radius: 10px; overflow: hidden; }
.sidebar-title { padding: 18px 20px; font-weight: 700; border-bottom: 1px solid #eceff3; }
.admin-menu { border-right: none; }
.admin-content { flex: 1; min-width: 0; }
@media (max-width: 768px) { .admin-layout { flex-direction: column; } .admin-sidebar { width: 100%; } }
</style>
