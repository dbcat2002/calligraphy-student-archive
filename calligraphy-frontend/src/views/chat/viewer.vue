<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import ChatViewer from '@/components/ChatViewer.vue'

const route = useRoute()
const router = useRouter()
const studentId = Number(route.params.studentId)
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">💬 ChatViewer</div>
      <div class="page-subtitle">学员聊天记录 · 类微信组件</div>
    </div>
    <button class="btn btn-default" @click="router.back()">← 返回学员详情</button>
  </div>

  <ChatViewer :studentId="studentId" />
</template>
