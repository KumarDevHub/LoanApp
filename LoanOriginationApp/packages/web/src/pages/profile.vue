<script setup lang="ts">
definePageMeta({
  layout: "dashboard",
  middleware: "auth",
});

import { useAuthStore } from "@loan-app/auth";

const authStore = useAuthStore();
</script>

<template>
  <div class="profile-page">
    <h1>Profile</h1>
    <div class="profile-card">
      <div class="profile-field">
        <label>Name</label>
        <p>{{ authStore.user?.name || "N/A" }}</p>
      </div>
      <div class="profile-field">
        <label>Email</label>
        <p>{{ authStore.user?.email }}</p>
      </div>
      <div class="profile-field">
        <label>Role</label>
        <p>{{ authStore.user?.role }}</p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.profile-page {
  padding: 2rem;
}

.profile-card {
  background: white;
  padding: 2rem;
  border-radius: 0.75rem;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  max-width: 500px;
}

.profile-field {
  margin-bottom: 1.5rem;
}

.profile-field label {
  display: block;
  font-weight: 600;
  margin-bottom: 0.5rem;
  color: #667eea;
}

.profile-field p {
  margin: 0;
  color: #333;
}
</style>
