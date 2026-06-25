<script setup lang="ts">
definePageMeta({
  layout: "default",
  middleware: "auth",
});

const route = useRoute();
</script>

<template>
  <div class="error-404">
    <h1>404</h1>
    <p>Page not found: {{ route.path }}</p>
  </div>
</template>

<style scoped>
.error-404 {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  text-align: center;
}
</style>
