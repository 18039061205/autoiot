<script setup lang="ts">
defineProps<{
  eyebrow: string
  title: string
  description: string
}>()
</script>

<template>
  <header class="page-hero">
    <div class="page-hero-copy">
      <div class="page-eyebrow">{{ eyebrow }}</div>
      <h1 class="page-hero-title">{{ title }}</h1>
      <p class="page-hero-description">{{ description }}</p>
    </div>
    <div v-if="$slots.default" class="page-hero-actions">
      <slot />
    </div>
  </header>
</template>
