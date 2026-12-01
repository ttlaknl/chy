<template>
  <svg :width="size" :height="size" viewBox="0 0 40 40" role="img" aria-label="长护云枢标识">
    <rect x="1" y="1" width="38" height="38" :rx="rx" :fill="bg" />
    <circle cx="13.9" cy="21.4" r="3.6" :fill="cloud" />
    <circle cx="19.7" cy="18.4" r="5" :fill="cloud" />
    <circle cx="25.7" cy="21" r="4" :fill="cloud" />
    <rect x="10.6" y="21.4" width="18.7" height="5.2" rx="2.6" :fill="cloud" />
    <circle cx="19.6" cy="20.2" r="2.5" :fill="dot" />
  </svg>
</template>

<script setup lang="ts">
withDefaults(defineProps<{
  size?: number
  bg?: string
  cloud?: string
  dot?: string
  rx?: number
}>(), {
  size: 34,
  bg: '#0D9488',
  cloud: '#FFFFFF',
  dot: '#FBBF24',
  rx: 11,
})
</script>
