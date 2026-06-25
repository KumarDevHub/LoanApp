<script setup lang="ts">
definePageMeta({
  layout: "dashboard",
  middleware: "auth",
});

import { useAuthStore } from "@loan-app/auth";

const authStore = useAuthStore();
</script>

<template>
  <div class="dashboard">
    <h1>Dashboard</h1>
    <p>Welcome, {{ authStore.user?.name }}!</p>

    <div class="dashboard-grid">
      <!-- Add dashboard components here -->
      <div class="card">
        <h2>Active Loans</h2>
        <p class="placeholder">Loan data will appear here</p>
      </div>

      <div class="card">
        <h2>Pending Applications</h2>
        <p class="placeholder">Application data will appear here</p>
      </div>

      <div class="card">
        <h2>Recent Activity</h2>
        <p class="placeholder">Activity log will appear here</p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.dashboard {
  padding: 2rem;
}

h1 {
  margin-bottom: 1rem;
}

.dashboard-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 1.5rem;
  margin-top: 2rem;
}

.card {
  background: white;
  border: 1px solid #eee;
  border-radius: 0.75rem;
  padding: 1.5rem;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.card h2 {
  margin: 0 0 1rem;
  font-size: 1.25rem;
}

.placeholder {
  color: #999;
  text-align: center;
  padding: 2rem 0;
}
</style>
