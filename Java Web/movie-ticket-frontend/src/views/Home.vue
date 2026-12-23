<template>
  <div class="page-container">
    <section class="hero">
      <div class="hero-content">
        <h1>好电影，不错过每一场</h1>
        <p>在线选座 · 实时锁座 · 电子票扫码入场</p>
      </div>
      <div class="hero-tags">
        <el-tag v-for="tag in ['热映推荐', 'IMAX 沉浸厅', 'VIP 尊享座']" :key="tag" effect="dark" round>
          {{ tag }}
        </el-tag>
      </div>
    </section>

    <section class="card-panel filter-panel">
      <el-form :inline="true" :model="query" @submit.prevent="loadMovies">
        <el-form-item label="电影名称">
          <el-input v-model="query.name" placeholder="输入片名搜索" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="query.categoryId" placeholder="全部分类" clearable style="width: 140px">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="上映状态">
          <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
            <el-option label="待上映" :value="0" />
            <el-option label="热映中" :value="1" />
            <el-option label="已下映" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="最低评分">
          <el-select v-model="query.minScore" placeholder="不限" clearable style="width: 120px">
            <el-option label="8.0 分以上" :value="8" />
            <el-option label="8.5 分以上" :value="8.5" />
            <el-option label="9.0 分以上" :value="9" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </section>

    <div v-loading="loading" class="movie-grid">
      <el-card v-for="movie in movies" :key="movie.id" shadow="hover" class="movie-card">
        <div class="poster-wrap" @click="goDetail(movie.id)">
          <img
            v-if="!failedPosters.includes(movie.id)"
            :src="movie.posterUrl"
            :alt="movie.name"
            class="poster-img"
            @error="failedPosters.push(movie.id)"
          />
          <div v-else class="poster-placeholder">{{ movie.name }}</div>
          <span class="status-badge">{{ statusText(movie.status) }}</span>
        </div>
        <div class="movie-info">
          <div class="movie-title-row">
            <h3 class="movie-title" @click="goDetail(movie.id)">{{ movie.name }}</h3>
            <span class="score">{{ movie.score ? movie.score.toFixed(1) : '暂无' }}</span>
          </div>
          <p class="movie-meta">导演：{{ movie.director || '待定' }} · {{ movie.duration }} 分钟</p>
          <p class="movie-meta">上映：{{ formatDate(movie.releaseDate) }}</p>
          <el-button type="danger" plain size="small" class="detail-btn" @click="goDetail(movie.id)">
            查看详情与排片
          </el-button>
        </div>
      </el-card>
    </div>

    <el-empty v-if="!loading && movies.length === 0" description="没有符合条件的电影" />

    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[8, 12, 16]"
        layout="total, sizes, prev, pager, next"
        @size-change="loadMovies"
        @current-change="loadMovies"
      />
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getMovies } from '@/api/movie'

const router = useRouter()
const loading = ref(false)
const movies = ref([])
const total = ref(0)
const failedPosters = ref([])

const query = reactive({
  pageNum: 1,
  pageSize: 8,
  name: '',
  categoryId: null,
  status: null,
  minScore: null,
  sortBy: 'score',
  ascending: false
})

const categories = [
  { id: 1, name: '动作' },
  { id: 2, name: '喜剧' },
  { id: 3, name: '科幻' },
  { id: 4, name: '爱情' },
  { id: 5, name: '悬疑' },
  { id: 6, name: '动画' },
  { id: 7, name: '剧情' }
]

function statusText(status) {
  return ['待上映', '热映中', '已下映'][status] || '未知'
}

function formatDate(date) {
  return date ? String(date).slice(0, 10) : '待定'
}

async function loadMovies() {
  loading.value = true
  try {
    const data = await getMovies(query)
    movies.value = data.records || []
    total.value = data.total || 0
  } catch (e) {
    // 错误信息已由 Axios 响应拦截器统一提示
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  loadMovies()
}

function resetQuery() {
  Object.assign(query, {
    pageNum: 1,
    name: '',
    categoryId: null,
    status: null,
    minScore: null
  })
  loadMovies()
}

function goDetail(id) {
  router.push(`/movies/${id}`)
}

onMounted(loadMovies)
</script>

<style scoped>
.hero {
  background: linear-gradient(120deg, #1f2937, #111827 60%, #7f1d1d);
  color: #fff;
  border-radius: 12px;
  padding: 36px 40px;
  margin-bottom: 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.hero h1 { margin: 0 0 8px; font-size: 30px; }
.hero p { margin: 0; color: #d1d5db; }
.hero-tags { display: flex; gap: 10px; flex-wrap: wrap; }
.filter-panel { margin-bottom: 20px; }
.movie-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 18px;
}
.movie-card { overflow: hidden; border-radius: 10px; }
.poster-wrap {
  position: relative;
  height: 260px;
  cursor: pointer;
  background: #f3f4f6;
  overflow: hidden;
}
.poster-img { width: 100%; height: 100%; object-fit: cover; }
.poster-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  text-align: center;
  font-size: 20px;
  font-weight: 700;
  color: #9ca3af;
  background: linear-gradient(160deg, #e5e7eb, #d1d5db);
}
.status-badge {
  position: absolute;
  top: 10px;
  left: 10px;
  background: rgba(17, 24, 39, 0.75);
  color: #fff;
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 4px;
}
.movie-info { padding-top: 12px; }
.movie-title-row { display: flex; justify-content: space-between; align-items: center; }
.movie-title { margin: 0; font-size: 16px; cursor: pointer; }
.movie-title:hover { color: var(--brand); }
.score { color: #f59e0b; font-weight: 700; font-size: 16px; }
.movie-meta { margin: 6px 0; font-size: 12px; color: var(--text-muted); }
.detail-btn { width: 100%; margin-top: 6px; }
.pagination-wrap { display: flex; justify-content: center; margin-top: 24px; }
</style>
