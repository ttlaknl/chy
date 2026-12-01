<template>
  <SvgIcons />
  <router-view v-if="isPublic" />
  <AppShell v-else v-slot="{ searchQuery }">
    <router-view :search-query="searchQuery" />
  </AppShell>

  <div class="toast-root" aria-live="polite">
    <div v-for="t in toastState.items" :key="t.id" class="toast" :style="t.tone === 'err' ? 'background:#991B1B' : ''">
      <svg class="icon"><use :href="t.tone === 'err' ? '#i-alert' : '#i-check'" /></svg>
      <span>{{ t.message }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import SvgIcons from './components/SvgIcons.vue'
import AppShell from './components/AppShell.vue'
import { toastState } from './stores/toast'

const route = useRoute()
const isPublic = computed(() => Boolean(route.meta.public))
</script>
