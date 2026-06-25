<template>
  <div class="page-redirect">
    <p>Redirecting to login...</p>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from "vue";
import { navigateTo } from "#app";

onMounted(() => {
  navigateTo("/login");
});
</script>

<style scoped>
.page-redirect {
  min-height: 100vh;
  display: grid;
  place-items: center;
  font-family: system-ui, sans-serif;
  color: #333;
}
</style>
