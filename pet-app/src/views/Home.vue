<template>
  <div class="page home-page">
    <section class="hero" aria-label="宠物领养首页">
      <div class="hero-copy">
        <div class="eyebrow">Pet Adopt</div>
        <h1>领养，让每次善意都更明确</h1>
        <p>在这里可以浏览待领养宠物、发起申请并同步处理申请进度，形成完整闭环。</p>
        <div class="hero-actions">
          <el-button type="primary" icon="el-icon-guide" @click="$router.push('/adoptions')">进入领养大厅</el-button>
          <el-button icon="el-icon-s-management" @click="$router.push('/adoption-manage')">我的领养</el-button>
          <el-button icon="el-icon-user" @click="$router.push('/me')">我的主页</el-button>
        </div>
      </div>
      <div class="hero-board">
        <div class="board-row">
          <span>待领养数量</span>
          <strong>{{ total }}</strong>
        </div>
        <div class="board-row">
          <span>当前检索</span>
          <strong>{{ query.keyword || '全部' }}</strong>
        </div>
      </div>
    </section>

    <section class="toolbar">
      <el-input v-model="query.keyword" placeholder="搜索名称、品种、领养要求" clearable @keyup.enter.native="search" />
      <el-button type="primary" icon="el-icon-search" :loading="loading" @click="search">搜索</el-button>
      <el-button icon="el-icon-refresh" @click="reset">重置</el-button>
    </section>

    <section class="adoption-grid" v-loading="loading">
      <article v-for="item in adoptions" :key="item.id" class="adoption-card" @click="$router.push('/adoptions/' + item.id)">
        <div v-if="item.coverUrl" class="cover" :style="{ backgroundImage: backgroundImage(item.coverUrl) }"></div>
        <div v-else class="cover empty-cover">待上传</div>
        <div class="card-body">
          <div class="card-title">
            <h3>{{ item.name || '未命名宠物' }}</h3>
            <el-tag size="mini" :type="statusTag(item.status)">{{ statusText(item.status) }}</el-tag>
          </div>
          <p>{{ [item.species, item.breed, ageText(item.ageMonths)].filter(Boolean).join(' · ') || '基础信息待完善' }}</p>
          <div class="meta">
            <span><i class="el-icon-location-outline"></i>{{ item.city || '地区未填写' }}</span>
            <span><i class="el-icon-user"></i>{{ item.gender || '性别待填写' }}</span>
          </div>
        </div>
      </article>
      <el-empty v-if="!loading && adoptions.length === 0" description="暂无可领养宠物，先去发布一只吧" />
    </section>

    <pagination v-show="total > 0" :total="total" :page.sync="query.pageNum" :limit.sync="query.pageSize" @pagination="load" />
  </div>
</template>

<script>
import { listAdoptions } from '@/api/pet'
import { resolveCanvasBackgroundImage } from '@/utils/canvasAssetUrl'

export default {
  name: 'Home',
  data() {
    return {
      query: {
        keyword: '',
        status: 2,
        pageNum: 1,
        pageSize: 24
      },
      adoptions: [],
      total: 0,
      loading: false
    }
  },
  created() {
    this.load()
  },
  methods: {
    load() {
      this.loading = true
      const params = {
        ...this.query,
        status: this.query.status || undefined,
        keyword: this.query.keyword || undefined
      }
      listAdoptions(params).then(res => {
        this.adoptions = res.rows || []
        this.total = res.total || 0
      }).finally(() => {
        this.loading = false
      })
    },
    reset() {
      this.query.keyword = ''
      this.query.pageNum = 1
      this.load()
    },
    search() {
      this.query.pageNum = 1
      this.load()
    },
    backgroundImage(url) {
      return resolveCanvasBackgroundImage(url)
    },
    ageText(months) {
      if (!months) return ''
      if (months < 12) return months + '个月'
      const year = Math.floor(months / 12)
      const month = months % 12
      return month ? `${year}岁${month}个月` : `${year}岁`
    },
    statusText(status) {
      return ({ 2: '可申请', 3: '已预约', 4: '已领养' })[status] || '待处理'
    },
    statusTag(status) {
      return ({ 2: 'success', 3: 'warning', 4: 'info' })[status] || ''
    }
  }
}
</script>

<style scoped>
.page {
  max-width: 1120px;
  margin: 0 auto;
  padding: 30px 20px 52px;
}
.hero {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 280px;
  gap: 24px;
  align-items: stretch;
  min-height: 278px;
  padding: 34px;
  border-radius: 8px;
  background:
    linear-gradient(135deg, rgba(23, 33, 31, .78), rgba(23, 33, 31, .36)),
    url("../assets/img/login-background.jpg") center / cover;
  box-shadow: var(--pet-shadow);
  overflow: hidden;
}
.hero-copy {
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.eyebrow {
  margin-bottom: 12px;
  color: #f5c26f;
  font-size: 13px;
  font-weight: 800;
}
.hero h1 {
  max-width: 690px;
  margin: 0 0 14px;
  font-size: 40px;
  line-height: 1.25;
  color: #fff;
}
.hero p {
  margin: 0 0 24px;
  color: rgba(255, 255, 255, .86);
  font-size: 16px;
  line-height: 1.8;
}
.hero-actions {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}
.hero-board {
  display: grid;
  align-content: space-between;
  gap: 14px;
  padding: 18px;
  border-radius: 8px;
  background: rgba(255, 255, 255, .9);
  border: 1px solid rgba(255, 255, 255, .72);
  backdrop-filter: blur(12px);
}
.board-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px;
  border-radius: 8px;
  background: #f8fbfa;
}
.board-row span {
  color: var(--pet-text-muted);
  font-size: 13px;
}
.board-row strong {
  color: var(--pet-primary-dark);
  font-size: 28px;
}
.toolbar {
  display: flex;
  gap: 10px;
  margin: 22px 0 14px;
  padding: 14px;
  border: 1px solid var(--pet-border);
  border-radius: 8px;
  background: #fff;
  box-shadow: var(--pet-shadow-soft);
}
.toolbar .el-input {
  width: 420px;
  max-width: 100%;
}
.adoption-grid {
  min-height: 240px;
  margin-top: 18px;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 16px;
}
.adoption-card {
  overflow: hidden;
  border: 1px solid var(--pet-border);
  border-radius: 8px;
  background: #fff;
  box-shadow: var(--pet-shadow);
  cursor: pointer;
  transition: transform .18s ease, box-shadow .18s ease;
}
.adoption-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 14px 34px rgba(23, 33, 31, .12);
}
.cover {
  height: 176px;
  background-size: cover;
  background-position: center;
}
.empty-cover {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  background: linear-gradient(135deg, var(--pet-primary), var(--pet-info));
  font-weight: 700;
}
.card-body {
  padding: 16px;
}
.card-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}
.card-title h3 {
  margin: 0;
  color: var(--pet-text);
  font-size: 18px;
}
.card-body p,
.meta {
  color: var(--pet-text-muted);
  line-height: 1.6;
}
.card-body p {
  margin: 8px 0;
}
.meta {
  display: grid;
  gap: 6px;
  margin-top: 10px;
  color: #5d6b68;
  font-size: 13px;
}
@media (max-width: 640px) {
  .hero {
    grid-template-columns: 1fr;
  }
  .toolbar {
    flex-wrap: wrap;
  }
}
</style>
