<template>
  <div class="page notifications-page">
    <div class="page-head pet-page-title">
      <div>
        <h1>通知中心</h1>
        <p>领养审核、申请状态与沟通消息都会沉淀在这里。</p>
      </div>
      <div class="head-actions">
        <el-select v-model="query.status" clearable size="small" placeholder="全部状态" @change="resetAndLoad">
          <el-option label="未读" :value="0" />
          <el-option label="已读" :value="1" />
        </el-select>
        <el-select v-model="query.noticeType" clearable size="small" placeholder="全部类型" @change="resetAndLoad">
          <el-option v-for="item in noticeTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button icon="el-icon-refresh" :loading="loading" @click="load">刷新</el-button>
        <el-button type="primary" icon="el-icon-check" :disabled="unreadCount === 0" @click="markAllRead">全部已读</el-button>
      </div>
    </div>

    <section class="notice-summary">
      <div>
        <span>未读通知</span>
        <strong>{{ unreadCount }}</strong>
      </div>
      <div>
        <span>当前列表</span>
        <strong>{{ total }}</strong>
      </div>
    </section>

    <section class="notice-list" v-loading="loading">
      <article
        v-for="item in notifications"
        :key="item.id"
        class="notice-item"
        :class="{ unread: item.status === 0 }"
        @click="openNotice(item)"
      >
        <div class="notice-icon">
          <i :class="noticeIcon(item.noticeType)"></i>
        </div>
        <div class="notice-main">
          <div class="notice-title">
            <h2>{{ item.title }}</h2>
            <el-tag size="mini" :type="item.status === 0 ? 'warning' : 'info'">{{ item.status === 0 ? '未读' : '已读' }}</el-tag>
          </div>
          <p>{{ item.content || '暂无详情' }}</p>
          <div class="notice-meta">
            <span>{{ noticeTypeLabel(item.noticeType) }}</span>
            <span v-if="item.actorName">来自 {{ item.actorName }}</span>
            <time>{{ item.createTime }}</time>
          </div>
        </div>
        <div class="notice-actions" @click.stop>
          <el-button v-if="item.status === 0" size="mini" type="text" @click="markRead(item)">标记已读</el-button>
          <el-button size="mini" type="text" class="danger-text" @click="removeNotice(item)">删除</el-button>
        </div>
      </article>
      <el-empty v-if="!loading && notifications.length === 0" description="暂无通知" />
    </section>

    <pagination v-show="total > 0" :total="total" :page.sync="query.pageNum" :limit.sync="query.pageSize" @pagination="load" />
  </div>
</template>

<script>
import {
  deleteNotifications,
  getUnreadNotificationCount,
  listNotifications,
  readAllNotifications,
  readNotification
} from '@/api/pet'

export default {
  name: 'Notifications',
  data() {
    return {
      notifications: [],
      total: 0,
      unreadCount: 0,
      loading: false,
      query: { pageNum: 1, pageSize: 10, status: '', noticeType: '' },
      noticeTypeOptions: [
        { label: '领养审核', value: 'adoption_audit' },
        { label: '领养状态', value: 'adoption_status' },
        { label: '领养申请', value: 'adoption_application' },
        { label: '申请进度', value: 'adoption_application_status' },
        { label: '资料补充', value: 'adoption_application_update' },
        { label: '申请撤回', value: 'adoption_application_withdraw' },
        { label: '领养沟通', value: 'adoption_message' },
        { label: '移交确认', value: 'adoption_confirmed' }
      ]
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
        status: this.query.status === '' ? undefined : this.query.status,
        noticeType: this.query.noticeType || undefined
      }
      listNotifications(params).then(res => {
        this.notifications = res.rows || []
        this.total = res.total || 0
      }).finally(() => {
        this.loading = false
        this.loadUnreadCount()
      })
    },
    loadUnreadCount() {
      getUnreadNotificationCount({ noErrorMessage: true }).then(res => {
        this.unreadCount = Number((res && res.data) || 0)
        window.dispatchEvent(new Event('pet-notification-updated'))
      })
    },
    resetAndLoad() {
      this.query.pageNum = 1
      this.load()
    },
    markRead(item) {
      readNotification(item.id).then(() => {
        this.load()
      })
    },
    markAllRead() {
      readAllNotifications().then(() => {
        this.$message.success('已全部标记为已读')
        this.load()
      })
    },
    removeNotice(item) {
      this.$confirm('确认删除这条通知吗？', '系统提示', { type: 'warning' }).then(() => {
        return deleteNotifications(item.id)
      }).then(() => {
        this.$message.success('通知已删除')
        this.load()
      }).catch(() => {})
    },
    openNotice(item) {
      const go = () => {
        if (item.actionUrl) {
          this.$router.push(item.actionUrl).catch(() => {})
        }
      }
      if (item.status === 0) {
        readNotification(item.id).then(() => {
          this.loadUnreadCount()
          go()
        })
        return
      }
      go()
    },
    noticeTypeLabel(type) {
      return ({
        adoption_audit: '领养审核',
        adoption_status: '领养状态',
        adoption_application: '领养申请',
        adoption_application_status: '申请进度',
        adoption_application_update: '资料补充',
        adoption_application_withdraw: '申请撤回',
        adoption_message: '领养沟通',
        adoption_confirmed: '移交确认'
      })[type] || '系统通知'
    },
    noticeIcon(type) {
      return ({
        adoption_audit: 'el-icon-guide',
        adoption_status: 'el-icon-refresh',
        adoption_application: 'el-icon-document-add',
        adoption_application_status: 'el-icon-document-checked',
        adoption_application_update: 'el-icon-edit-outline',
        adoption_application_withdraw: 'el-icon-refresh-left',
        adoption_message: 'el-icon-chat-dot-round',
        adoption_confirmed: 'el-icon-success'
      })[type] || 'el-icon-bell'
    }
  }
}
</script>

<style scoped>
.notifications-page {
  max-width: 980px;
  margin: 0 auto;
  padding: 32px 20px 56px;
}
.head-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  flex-wrap: wrap;
}
.notice-summary {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 16px;
}
.notice-summary div {
  padding: 18px;
  border: 1px solid var(--pet-border);
  border-radius: 8px;
  background: #fff;
  box-shadow: var(--pet-shadow-soft);
}
.notice-summary span {
  display: block;
  color: var(--pet-text-muted);
  font-size: 13px;
}
.notice-summary strong {
  display: block;
  margin-top: 6px;
  color: var(--pet-text);
  font-size: 28px;
}
.notice-list {
  min-height: 220px;
  display: grid;
  gap: 12px;
}
.notice-item {
  display: grid;
  grid-template-columns: 42px minmax(0, 1fr) auto;
  gap: 14px;
  align-items: start;
  padding: 16px;
  border: 1px solid var(--pet-border);
  border-radius: 8px;
  background: #fff;
  box-shadow: var(--pet-shadow-soft);
  cursor: pointer;
  transition: border-color .18s ease, transform .18s ease, box-shadow .18s ease;
}
.notice-item:hover {
  transform: translateY(-1px);
  border-color: rgba(35, 130, 118, .34);
  box-shadow: var(--pet-shadow);
}
.notice-item.unread {
  background: linear-gradient(90deg, rgba(35, 130, 118, .08), #fff 34%);
}
.notice-icon {
  width: 42px;
  height: 42px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  color: var(--pet-primary);
  background: var(--pet-primary-soft);
  font-size: 20px;
}
.notice-title {
  display: flex;
  align-items: center;
  gap: 10px;
  justify-content: space-between;
}
.notice-title h2 {
  min-width: 0;
  margin: 0;
  color: var(--pet-text);
  font-size: 17px;
  line-height: 1.35;
}
.notice-main p {
  margin: 8px 0 10px;
  color: #4b5c57;
  line-height: 1.7;
  white-space: pre-wrap;
}
.notice-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  color: var(--pet-text-muted);
  font-size: 12px;
}
.notice-actions {
  display: flex;
  align-items: center;
  gap: 6px;
}
.danger-text {
  color: var(--pet-danger);
}
@media (max-width: 680px) {
  .notice-summary,
  .notice-item {
    grid-template-columns: 1fr;
  }
  .notice-actions {
    justify-content: flex-end;
  }
}
</style>
