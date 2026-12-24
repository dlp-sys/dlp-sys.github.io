<template>
  <div class="page-container movie-detail">
    <LoadingSkeleton v-if="loading" type="detail" :rows="6" />

    <template v-else-if="movie">
      <!-- 海报虚化背景 + 毛玻璃信息卡 -->
      <div class="detail-hero" :style="heroStyle">
        <div class="hero-shade" />
        <PageHeader :title="movie.name" :description="movie.originalName || '星幕观影 · 影片详情'" class="hero-header">
          <el-tag v-if="movie.hot === 1" type="danger" effect="dark" round>HOT</el-tag>
          <el-tag effect="dark" round :type="movie.status === 1 ? 'danger' : 'info'">{{ movieStatusText(movie.status) }}</el-tag>
        </PageHeader>

        <div class="hero-inner">
          <div class="hero-poster">
            <AppImage :src="movie.posterUrl" :alt="movie.name" ratio="3 / 4" radius="var(--radius-md)" />
          </div>

          <div class="hero-info ui-surface">
            <div class="score-block">
              <span class="score-num ui-tabular">{{ movie.score ? Number(movie.score).toFixed(1) : '暂无' }}</span>
              <div class="score-side">
                <RatingStars :score="movie.score" :size="18" />
                <span class="ui-text-dim">综合评分</span>
              </div>
              <span class="planned-tag">评分分布 / 好评率 · 规划中（M5）</span>
            </div>

            <div class="meta-grid">
              <div class="meta-item"><span>导演</span><b class="ui-ellipsis-1">{{ movie.director || '待定' }}</b></div>
              <div class="meta-item"><span>主演</span><b class="ui-ellipsis-1" :title="movie.actors">{{ movie.actors || '待定' }}</b></div>
              <div class="meta-item"><span>时长</span><b>{{ duration(movie.duration) }}</b></div>
              <div class="meta-item"><span>语言</span><b>{{ movie.language || '普通话' }}</b></div>
              <div class="meta-item"><span>地区</span><b>{{ movie.region || '中国' }}</b></div>
              <div class="meta-item"><span>上映</span><b>{{ date(movie.releaseDate) }}</b></div>
            </div>

            <div class="hero-actions">
              <el-button type="primary" class="ui-btn-lg btn-price" @click="goShowtimes">查看排片并购票</el-button>
              <el-button
                plain
                :type="favorited ? 'danger' : ''"
                :loading="favLoading"
                :title="favorited ? '点击取消收藏' : '收藏这部电影'"
                @click="toggleFavorite"
              >
                {{ favorited ? '♥ 已收藏' : '♡ 收藏' }}
              </el-button>
              <el-button
                plain
                :type="wished ? 'warning' : ''"
                :loading="wishLoading"
                :title="wished ? '点击取消想看' : '标记想看'"
                @click="toggleWish"
              >
                {{ wished ? '★ 已想看' : '☆ 想看' }}
              </el-button>
            </div>
          </div>
        </div>
      </div>

      <!-- 剧情简介：长文本展开 / 收起 -->
      <section class="ui-surface detail-section">
        <div class="ui-section-head">
          <h2 class="ui-section-title">剧情简介</h2>
          <button v-if="isLong" type="button" class="ui-link-more" @click="expanded = !expanded">
            {{ expanded ? '收起' : '展开全文' }}
          </button>
        </div>
        <p class="desc-text" :class="{ 'is-clamped': !expanded }">{{ movie.description || '暂无剧情简介' }}</p>
      </section>

      <!-- 场次快捷入口：复用现有 /api/schedules，不新增接口 -->
      <section class="ui-surface detail-section">
        <div class="ui-section-head">
          <h2 class="ui-section-title">近期场次</h2>
          <button type="button" class="ui-link-more" @click="goShowtimes">查看全部 →</button>
        </div>
        <LoadingSkeleton v-if="scheduleLoading" type="list" :rows="2" />
        <div v-else-if="schedules.length" class="quick-row">
          <button v-for="s in schedules" :key="s.id" type="button" class="quick-card ui-hover-lift" @click="goSeat(s.id)">
            <span class="qc-time ui-tabular">{{ timeOnly(s.startTime) }}</span>
            <span class="qc-seats">余 {{ s.availableSeats }}</span>
            <span class="qc-info ui-ellipsis-1">{{ s.cinemaName }} · {{ s.hallName }}</span>
            <span class="qc-price ui-tabular">{{ amount(s.price) }}</span>
          </button>
        </div>
        <EmptyState v-else type="empty" title="暂无可售场次" description="该影片近期暂无排片，可稍后再来看看" />
      </section>

      <!-- 规划中（M5）：评分分布、热门评论、分页评论、图片/点赞/回复/举报、发评奖励积分 -->
      <section class="ui-surface detail-section">
        <div class="ui-section-head">
          <h2 class="ui-section-title">观众评价</h2>
          <span class="ui-section-sub">movie_review / review_like 已就绪</span>
        </div>
        <EmptyState type="empty" title="评价功能规划中（M5）"
          description="后续批次将接入星级评分、图文评价、点赞回复、审核与热门评论分页展示" />
      </section>
    </template>

    <EmptyState v-else type="empty" title="电影不存在或已下架" description="请返回首页浏览其他影片" retry-text="返回首页" @retry="router.push('/')" />
  </div>
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getMovieDetail } from '@/api/movie'
import { getSchedules } from '@/api/order'
import { getFavoriteStatus, addFavorite, removeFavorite, addWish, removeWish } from '@/api/favorite'
import { useUserStore } from '@/store/user'
import AppImage from '@/components/AppImage.vue'
import RatingStars from '@/components/RatingStars.vue'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import LoadingSkeleton from '@/components/LoadingSkeleton.vue'
import { amount, date, duration, timeOnly, movieStatusText } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const movie = ref(null)
const expanded = ref(false)
const schedules = ref([])
const scheduleLoading = ref(false)

// 收藏 / 想看状态（M5）
const favorited = ref(false)
const wished = ref(false)
const favLoading = ref(false)
const wishLoading = ref(false)

const heroStyle = computed(() => ({
  backgroundImage: movie.value?.posterUrl ? `url(${movie.value.posterUrl})` : 'none'
}))

const isLong = computed(() => String(movie.value?.description || '').length > 120)

function goShowtimes() {
  router.push(`/showtimes?movieId=${movie.value.id}`)
}

function goSeat(id) {
  router.push(`/seat-select/${id}`)
}

async function loadDetail() {
  loading.value = true
  try {
    movie.value = await getMovieDetail(route.params.id)
    if (movie.value) {
      await loadSchedules()
      loadFavoriteStatus()
    }
  } catch (e) {
    movie.value = null
  } finally {
    loading.value = false
  }
}

// 登录态下回显收藏 / 想看状态；未登录保持默认未选中
async function loadFavoriteStatus() {
  if (!userStore.isLogin || !movie.value) {
    favorited.value = false
    wished.value = false
    return
  }
  try {
    const status = await getFavoriteStatus(movie.value.id)
    favorited.value = Boolean(status?.favorited)
    wished.value = Boolean(status?.wished)
  } catch (e) {
    // 状态回显失败不阻断详情浏览
  }
}

function ensureLogin() {
  if (userStore.isLogin) return true
  ElMessage.warning('请先登录后再操作')
  router.push({ path: '/login', query: { redirect: route.fullPath } })
  return false
}

async function toggleFavorite() {
  if (!ensureLogin() || favLoading.value) return
  favLoading.value = true
  try {
    if (favorited.value) {
      await removeFavorite(movie.value.id)
      favorited.value = false
      ElMessage.info('已取消收藏')
    } else {
      await addFavorite(movie.value.id)
      favorited.value = true
      ElMessage.success('已收藏，可在「我的收藏」查看')
    }
  } catch (e) {
    // 统一由响应拦截器提示
  } finally {
    favLoading.value = false
  }
}

async function toggleWish() {
  if (!ensureLogin() || wishLoading.value) return
  wishLoading.value = true
  try {
    if (wished.value) {
      await removeWish(movie.value.id)
      wished.value = false
      ElMessage.info('已取消想看')
    } else {
      await addWish(movie.value.id)
      wished.value = true
      ElMessage.success('已标记想看')
    }
  } catch (e) {
    // 统一由响应拦截器提示
  } finally {
    wishLoading.value = false
  }
}

async function loadSchedules() {
  scheduleLoading.value = true
  try {
    const list = await getSchedules({ movieId: movie.value.id, status: 1 })
    schedules.value = (list || []).slice(0, 4)
  } catch (e) {
    schedules.value = []
  } finally {
    scheduleLoading.value = false
  }
}

onMounted(loadDetail)
</script>

<style scoped>
.movie-detail { padding-bottom: var(--space-5); }
.detail-hero {
  position: relative;
  border-radius: var(--radius-lg);
  padding: var(--space-5);
  margin-bottom: var(--space-5);
  background-size: cover;
  background-position: center 20%;
  overflow: hidden;
}
.hero-shade {
  position: absolute;
  inset: 0;
  background:
    linear-gradient(180deg, rgba(15, 23, 42, 0.82), rgba(15, 23, 42, 0.92)),
    radial-gradient(circle at 85% 10%, rgba(124, 58, 237, 0.18), transparent 55%);
  backdrop-filter: blur(18px);
}
.hero-header, .hero-inner { position: relative; z-index: 1; }
.hero-header :deep(.ph-title) { color: #FFFFFF; text-shadow: 0 2px 12px rgba(0, 0, 0, 0.5); }
.hero-header :deep(.ph-desc) { color: var(--text-secondary); }
.hero-header :deep(.ph-back) { background: rgba(255, 255, 255, 0.1); color: #FFFFFF; border-color: rgba(255, 255, 255, 0.25); }

.hero-inner { display: flex; gap: var(--space-5); align-items: stretch; }
.hero-poster { width: 240px; flex: 0 0 240px; box-shadow: var(--shadow-card); border-radius: var(--radius-md); overflow: hidden; }
.hero-info { flex: 1; min-width: 0; padding: var(--space-5); background: rgba(30, 41, 59, 0.72); backdrop-filter: blur(8px); }
.score-block { display: flex; align-items: center; gap: var(--space-3); flex-wrap: wrap; margin-bottom: var(--space-4); }
.score-num { font-size: 42px; font-weight: 800; line-height: 1; color: var(--ui-accent); }
.score-side { display: flex; flex-direction: column; gap: 4px; font-size: var(--font-xs); }
.planned-tag { margin-left: auto; font-size: var(--font-xs); color: var(--ui-dim); }
.meta-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px 24px; margin-bottom: var(--space-5); }
.meta-item { display: flex; gap: 10px; min-width: 0; font-size: var(--font-sm); }
.meta-item span { color: var(--ui-dim); flex: 0 0 34px; }
.meta-item b { color: var(--ui-text); font-weight: 600; min-width: 0; }
.hero-actions { display: flex; gap: var(--space-3); flex-wrap: wrap; }

.detail-section { padding: var(--space-5); margin-bottom: var(--space-4); }
.desc-text { margin: 0; line-height: 1.9; color: var(--ui-muted); font-size: var(--font-base); }
.desc-text.is-clamped { display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
.quick-row { display: grid; grid-template-columns: repeat(auto-fill, minmax(230px, 1fr)); gap: var(--space-3); }
.quick-card {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 4px 10px;
  align-items: center;
  text-align: left;
  padding: 14px 16px;
  border: 1px solid var(--ui-border);
  border-radius: var(--radius-sm);
  background: var(--ui-surface);
  color: var(--ui-text);
  cursor: pointer;
}
.qc-time { font-size: var(--font-md); font-weight: 800; color: var(--ui-text); }
.qc-seats { font-size: 11px; color: var(--ui-dim); text-align: right; }
.qc-info { grid-column: 1; font-size: var(--font-xs); color: var(--ui-muted); }
.qc-price { grid-column: 2; font-size: var(--font-sm); font-weight: 700; color: var(--ui-accent); text-align: right; }

@media (max-width: 768px) {
  .detail-hero { padding: var(--space-4); }
  .hero-inner { flex-direction: column; align-items: center; }
  .hero-poster { width: 180px; flex-basis: auto; }
  .hero-info { width: 100%; padding: var(--space-4); }
  .meta-grid { grid-template-columns: 1fr; }
  .planned-tag { margin-left: 0; }
  .detail-section { padding: var(--space-4); }
}
</style>
