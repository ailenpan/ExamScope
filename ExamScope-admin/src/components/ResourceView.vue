<template>
  <section class="view fade-in">
    <ResourceTable :resource="resource" />
  </section>
</template>

<script setup>
import ResourceTable from './ResourceTable.vue'

defineProps({ resource: { type: String, required: true } })
</script>
