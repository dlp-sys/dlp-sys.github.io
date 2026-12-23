<template>
  <div class="page-container" v-loading="loading">
    <el-button link @click="router.back()" class="back-btn"><el-icon><ArrowLeft /></el-icon> 返回</el-button>

    <div v-if="movie" class="card-panel detail-panel">
      <div class="poster-col">
        <img v-if="!posterFailed" :src="movie.posterUrl" :alt="movie.name" class="detail-poster" @error="posterFailed = true" />
        <div v-else class="poster-placeholder">{{ movie.name }}</div>
      </div>
      <div class="info-col">
        <div class="title-row">
          <h1>{{ movie.name }}</h1>
          <el-tag v-if="movie.originalName" type="info" effect="plain">{{ movie.originalName }}</el-tag>
        </div>
        <div class="score-row">
          <span class="score-num">{{ movie.score ? movie.score.toFixed(1) : '暂无评分' }}</span>
          <el-rate v-if="movie.score" :model-value="Number((movie.score / 2).toFixed(1))" disabled allow-half />
          <el-tag type="danger" effect="dark" round>{{ statusText(movie.status) }}</el-tag>
        </div>
        <el-descriptions :column="2" border class="desc">
          <el-descriptions-item label="导演">{{ movie.director || '待定' }}</el-descriptions-item>
          <el-descriptions-item label="主演">{{ movie.actors || '待定' }}</el-descriptions-item>
          <el-descriptions-item label="时长">{{ movie.duration }} 分钟</el-descriptions-item>
          <el-descriptions-item label="语言">{{ movie.language || '普通话' }}</el-descriptions-item>
          <el-descriptions-item label="制片地区">{{ movie.region || '中国' }}</el-descriptions-item>
          <el-descriptions-item label="上映日期">{{ movie.releaseDate || '待定' }}</el-descriptions-item>
        </el-descriptions>
        <h3 class="section-title">剧情简介</h3>
        <p class="description">{{ movie.description || '暂无剧情简介' }}</p>
        <el-alert type="info" :closable="false" show-icon
          title="排片场次与在线选座功能将在核心业务阶段接入后端接口" />
      </div>
    </div>

    <el-empty v-if="!loading && !movie" description="电影不存在或已下架" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getMovieDetail } from '@/api/movie'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const movie = ref(null)
const posterFailed = ref(false)

function statusText(status) {
  return ['待上映', '热映中', '已下映'][status] || '未知'
}

async function loadDetail() {
  loading.value = true
  try {
    movie.value = await getMovieDetail(route.params.id)
  } catch (e) {
    movie.value = null
  } finally {
    loading.value = false
  }
}

onMounted(loadDetail)
</script>

<style scoped>
.back-btn { margin-bottom: 12px; }
.detail-panel { display: flex; gap: 32px; }
.poster-col { width: 260px; flex-shrink: 0; }
.detail-poster { width: 100%; border-radius: 8px; display: block; }
.poster-placeholder {
  width: 100%; height: 360px; border-radius: 8px;
  display: flex; align-items: center; justify-content: center;
  font-size: 22px; font-weight: 700; color: #9ca3af;
  background: linear-gradient(160deg, #e5e7eb, #d1d5db);
}
.info-col { flex: 1; }
.title-row { display: flex; align-items: center; gap: 12px; }
.title-row h1 { margin: 0; font-size: 28px; }
.score-row { display: flex; align-items: center; gap: 12px; margin: 14px 0 20px; }
.score-num { font-size: 28px; font-weight: 800; color: #f59e0b; }
.desc { margin-bottom: 20px; }
.section-title { font-size: 16px; margin: 0 0 8px; }
.description { color: #4b5563; line-height: 1.8; margin: 0 0 20px; }
@media (max-width: 768px) {
  .detail-panel { flex-direction: column; }
  .poster-col { width: 100%; max-width: 240px; margin: 0 auto; }
}
</style>
