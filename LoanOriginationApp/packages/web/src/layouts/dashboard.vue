<template>
  <div class="dashboard-layout">
    <aside class="sidebar">
      <div class="sidebar-header">
        <h1>Loan Origination</h1>
      </div>

      <nav class="sidebar-nav">
        <NuxtLink to="/dashboard" class="nav-link">Dashboard</NuxtLink>
        <NuxtLink to="/loans" class="nav-link">Loans</NuxtLink>
        <NuxtLink to="/applications" class="nav-link">Applications</NuxtLink>
        <NuxtLink to="/products" class="nav-link">Products</NuxtLink>
        <NuxtLink to="/profile" class="nav-link">Profile</NuxtLink>
      </nav>

      <div class="sidebar-footer">
        <button @click="handleLogout" class="btn-logout">Logout</button>
      </div>
    </aside>

    <main class="main-content">
      <slot />
    </main>
  </div>
</template>

<script setup lang="ts">
import { useAuthStore } from "@loan-app/auth";
import { useRouter } from "vue-router";

const authStore = useAuthStore();
const router = useRouter();

const handleLogout = async () => {
  await authStore.logout();
  await router.push("/login");
};
</script>

<style scoped>
.dashboard-layout {
  display: flex;
  min-height: 100vh;
  background: #f5f5f5;
}

.sidebar {
  width: 280px;
  background: white;
  border-right: 1px solid #e0e0e0;
  display: flex;
  flex-direction: column;
  padding: 1.5rem;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
}

.sidebar-header h1 {
  font-size: 1.5rem;
  margin-bottom: 2rem;
  color: #667eea;
}

.sidebar-nav {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.nav-link {
  padding: 0.75rem 1rem;
  color: #333;
  text-decoration: none;
  border-radius: 0.5rem;
  transition: background 0.3s;
}

.nav-link:hover,
.nav-link.router-link-active {
  background: #f0f0f0;
  color: #667eea;
}

.sidebar-footer {
  border-top: 1px solid #e0e0e0;
  padding-top: 1rem;
  margin-top: auto;
}

.btn-logout {
  width: 100%;
  padding: 0.75rem;
  background: #d32f2f;
  color: white;
  border: none;
  border-radius: 0.5rem;
  cursor: pointer;
  font-weight: 600;
  transition: background 0.3s;
}

.btn-logout:hover {
  background: #b71c1c;
}

.main-content {
  flex: 1;
  padding: 2rem;
  overflow-y: auto;
}

@media (max-width: 768px) {
  .dashboard-layout {
    flex-direction: column;
  }

  .sidebar {
    width: 100%;
    border-right: none;
    border-bottom: 1px solid #e0e0e0;
  }

  .sidebar-nav {
    flex-direction: row;
    gap: 1rem;
    overflow-x: auto;
  }
}
</style>
