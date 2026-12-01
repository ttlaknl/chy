<template>
  <svg :width="size" :height="size" viewBox="0 0 21 21" style="background:#fff;padding:6px;border:1px solid var(--line);border-radius:10px" role="img" :aria-label="'二维码 ' + value">
    <rect width="21" height="21" fill="#ffffff" />
    <template v-for="(row, rIdx) in matrix" :key="rIdx">
      <template v-for="(cell, cIdx) in row" :key="cIdx">
        <rect v-if="cell" :x="cIdx" :y="rIdx" width="1" height="1" fill="#0F172A" />
      </template>
    </template>
  </svg>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(defineProps<{
  value: string
  size?: number
}>(), {
  size: 120,
})

const matrix = computed(() => {
  const n = 21
  const grid: boolean[][] = Array.from({ length: n }, () => Array(n).fill(false))
  const drawFinder = (r0: number, c0: number) => {
    for (let r = 0; r < 7; r++) {
      for (let c = 0; c < 7; c++) {
        const edge = r === 0 || r === 6 || c === 0 || c === 6
        const center = r >= 2 && r <= 4 && c >= 2 && c <= 4
        grid[r0 + r][c0 + c] = edge || center
      }
    }
  }
  drawFinder(0, 0)
  drawFinder(0, n - 7)
  drawFinder(n - 7, 0)

  let seed = 0
  for (let i = 0; i < props.value.length; i++) {
    seed = (seed * 31 + props.value.charCodeAt(i)) >>> 0
  }
  for (let r = 0; r < n; r++) {
    for (let c = 0; c < n; c++) {
      const inFinder = (r < 8 && c < 8) || (r < 8 && c >= n - 8) || (r >= n - 8 && c < 8)
      if (!inFinder) {
        seed = (seed * 1664525 + 1013904223) >>> 0
        grid[r][c] = ((seed >>> 24) & 1) === 1
      }
    }
  }
  return grid
})
</script>
