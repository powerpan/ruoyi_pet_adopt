<template>
  <AuditTable
    title="用户主页管理"
    description="查看用户主页资料、宠物领养平台身份和内容数据，不承载认证审核操作"
    :list-fn="api.listProfiles"
    search-field="nickname"
    :columns="columns"
  />
</template>

<script>
import AuditTable from '../components/AuditTable.vue'
import { petApi as api } from '@/api/pet'

export default {
  name: 'PetProfile',
  components: { AuditTable },
  data() {
    return {
      api,
      columns: [
        { prop: 'id', label: 'ID', width: 80 },
        { prop: 'nickname', label: '昵称' },
        { prop: 'bio', label: '简介', width: 240 },
        { prop: 'avatar', label: '头像', width: 120 },
        { prop: 'homepageCover', label: '主页封面', width: 180 }
      ]
    }
  }
}
</script>
