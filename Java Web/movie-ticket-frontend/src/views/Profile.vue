<template>
  <div class="page-container">
    <div class="profile-grid">
      <section class="card-panel">
        <h3>个人信息</h3>
        <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" label-width="80px">
          <el-form-item label="用户名">
            <el-input :model-value="userStore.userInfo?.username" disabled />
          </el-form-item>
          <el-form-item label="昵称" prop="nickname">
            <el-input v-model="profileForm.nickname" placeholder="请输入昵称" />
          </el-form-item>
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="profileForm.phone" placeholder="请输入手机号" maxlength="11" />
          </el-form-item>
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="profileForm.email" placeholder="请输入邮箱" />
          </el-form-item>
          <el-form-item label="性别" prop="gender">
            <el-radio-group v-model="profileForm.gender">
              <el-radio :value="0">未知</el-radio>
              <el-radio :value="1">男</el-radio>
              <el-radio :value="2">女</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="savingProfile" @click="saveProfile">保存修改</el-button>
          </el-form-item>
        </el-form>
      </section>

      <div class="right-col">
        <section class="card-panel">
          <h3>修改密码</h3>
          <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="80px">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="pwdForm.oldPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="pwdForm.newPassword" type="password" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="danger" :loading="savingPwd" @click="savePassword">修改密码</el-button>
            </el-form-item>
          </el-form>
        </section>

        <section class="card-panel">
          <h3>电子票二维码组件示例</h3>
          <p class="hint">支付成功后由后端返回电子票验票令牌，前端使用 QrCode 组件渲染：</p>
          <div class="qr-wrap">
            <QrCode :value="`MOVIETICKET|DEMO|${userStore.userInfo?.username || 'USER'}`" :size="150" />
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { updateProfileApi, changePasswordApi } from '@/api/auth'
import QrCode from '@/components/QrCode.vue'

const userStore = useUserStore()
const profileFormRef = ref()
const pwdFormRef = ref()
const savingProfile = ref(false)
const savingPwd = ref(false)

const profileForm = reactive({ nickname: '', phone: '', email: '', gender: 0 })
const pwdForm = reactive({ oldPassword: '', newPassword: '' })

const profileRules = {
  phone: [{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }]
}
const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 64, message: '新密码长度须为 6-64 个字符', trigger: 'blur' }
  ]
}

function syncProfile() {
  const u = userStore.userInfo
  if (!u) return
  profileForm.nickname = u.nickname || ''
  profileForm.phone = u.phone || ''
  profileForm.email = u.email || ''
  profileForm.gender = u.gender ?? 0
}

async function saveProfile() {
  await profileFormRef.value.validate()
  savingProfile.value = true
  try {
    const updated = await updateProfileApi(profileForm)
    userStore.userInfo = updated
    ElMessage.success('个人信息已更新')
  } catch (e) {
    // 统一由响应拦截器提示
  } finally {
    savingProfile.value = false
  }
}

async function savePassword() {
  await pwdFormRef.value.validate()
  savingPwd.value = true
  try {
    await changePasswordApi(pwdForm)
    ElMessage.success('密码修改成功，请使用新密码重新登录')
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
  } catch (e) {
    // 统一由响应拦截器提示
  } finally {
    savingPwd.value = false
  }
}

watch(() => userStore.userInfo, syncProfile, { immediate: true })
onMounted(async () => {
  if (!userStore.userInfo) {
    try {
      await userStore.fetchProfile()
    } catch (e) {
      // 统一由响应拦截器提示
    }
  }
})
</script>

<style scoped>
.profile-grid { display: grid; grid-template-columns: 1.2fr 1fr; gap: 20px; }
.right-col { display: flex; flex-direction: column; gap: 20px; }
h3 { margin: 0 0 18px; font-size: 17px; }
.hint { font-size: 12px; color: var(--text-muted); margin: 0 0 12px; }
.qr-wrap { display: flex; justify-content: center; }
@media (max-width: 768px) { .profile-grid { grid-template-columns: 1fr; } }
</style>
