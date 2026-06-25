<script setup lang="ts">
import { ref, computed, onMounted } from "vue";
import type { LoanApplicationDTO, NewLoanApplicationRequest, ApplicantInfo } from "@loan-app/shared";

definePageMeta({
  layout: "dashboard",
  middleware: "auth",
});

const { loading, submitting, error, applications, fetchApplications, submitApplication } =
  useApplications();

// ─── Status filter ──────────────────────────────────────────────────────────
const activeFilter = ref<string>("ALL");
const filters = ["ALL", "PENDING", "APPROVED", "REJECTED"];

const filteredApplications = computed(() => {
  if (activeFilter.value === "ALL") return applications.value;
  return applications.value.filter((a) => a.status === activeFilter.value);
});

// ─── New-application modal ───────────────────────────────────────────────────
const showModal = ref(false);
const formStep = ref<1 | 2>(1); // Step 1: personal info, Step 2: loan details
const formError = ref<string | null>(null);

const emptyForm = (): NewLoanApplicationRequest => ({
  requestedAmount: 0,
  tierType: "BASIC",
  metadata: {
    fullName: "",
    email: "",
    phone: "",
    dateOfBirth: "",
    address: "",
    city: "",
    state: "",
    zipCode: "",
    employmentStatus: "EMPLOYED",
    annualIncome: 0,
    purpose: "",
  } as ApplicantInfo,
});

const form = ref<NewLoanApplicationRequest>(emptyForm());

const resetForm = () => {
  form.value = emptyForm();
  formError.value = null;
  formStep.value = 1;
};

const openModal = () => {
  resetForm();
  showModal.value = true;
};

const closeModal = () => {
  showModal.value = false;
  resetForm();
};

const meta = computed(() => form.value.metadata as ApplicantInfo);

const goToStep2 = () => {
  formError.value = null;
  const m = meta.value;
  if (!m.fullName?.trim()) { formError.value = "Full name is required."; return; }
  if (!m.email?.trim())    { formError.value = "Email address is required."; return; }
  if (!m.phone?.trim())    { formError.value = "Phone number is required."; return; }
  if (!m.dateOfBirth)      { formError.value = "Date of birth is required."; return; }
  if (!m.address?.trim())  { formError.value = "Street address is required."; return; }
  if (!m.city?.trim())     { formError.value = "City is required."; return; }
  if (!m.state?.trim())    { formError.value = "State is required."; return; }
  if (!m.zipCode?.trim())  { formError.value = "ZIP code is required."; return; }
  if (!m.annualIncome || m.annualIncome <= 0) {
    formError.value = "Annual income must be greater than 0."; return;
  }
  formStep.value = 2;
};

const handleSubmit = async () => {
  formError.value = null;
  if (!form.value.requestedAmount || form.value.requestedAmount < 1000) {
    formError.value = "Loan amount must be at least $1,000.";
    return;
  }
  try {
    await submitApplication(form.value);
    closeModal();
    await fetchApplications();
  } catch (err: unknown) {
    formError.value = err instanceof Error ? err.message : "Submission failed. Please try again.";
  }
};

// ─── Helpers ─────────────────────────────────────────────────────────────────
const formatCurrency = (amount: number) =>
  new Intl.NumberFormat("en-US", { style: "currency", currency: "USD" }).format(amount);

const formatDate = (iso?: string) => {
  if (!iso) return "—";
  return new Date(iso).toLocaleDateString("en-US", {
    year: "numeric",
    month: "short",
    day: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
};

const shortId = (id?: string) => (id ? id.substring(0, 8) + "…" : "—");

// ─── Lifecycle ───────────────────────────────────────────────────────────────
onMounted(fetchApplications);
</script>

<template>
  <div class="applications-page">
    <!-- Header -->
    <div class="page-header">
      <div>
        <h1 class="page-title">Loan Applications</h1>
        <p class="page-subtitle">Manage and track your loan applications</p>
      </div>
      <button class="btn-primary" @click="openModal">+ New Application</button>
    </div>

    <!-- Status filter tabs -->
    <div class="filter-tabs">
      <button
        v-for="f in filters"
        :key="f"
        :class="['filter-tab', { active: activeFilter === f }]"
        @click="activeFilter = f"
      >
        {{ f === "ALL" ? "All" : f.charAt(0) + f.slice(1).toLowerCase() }}
        <span class="tab-count">
          {{
            f === "ALL"
              ? applications.length
              : applications.filter((a) => a.status === f).length
          }}
        </span>
      </button>
    </div>

    <!-- Error banner -->
    <div v-if="error" class="error-banner">
      <span>⚠ {{ error }}</span>
      <button class="retry-btn" @click="fetchApplications">Retry</button>
    </div>

    <!-- Loading skeleton -->
    <div v-if="loading" class="skeleton-wrapper">
      <div v-for="n in 5" :key="n" class="skeleton-row" />
    </div>

    <!-- Data grid -->
    <div v-else-if="filteredApplications.length > 0" class="table-wrapper">
      <table class="data-grid">
        <thead>
          <tr>
            <th>Application ID</th>
            <th>Requested Amount</th>
            <th>Tier</th>
            <th>Status</th>
            <th>Submitted</th>
            <th>Last Updated</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="app in filteredApplications"
            :key="app.applicationId ?? String(app.requestedAmount)"
          >
            <td class="app-id" :title="app.applicationId">
              {{ shortId(app.applicationId) }}
            </td>
            <td class="amount">{{ formatCurrency(app.requestedAmount) }}</td>
            <td>
              <span class="tier-badge">{{ app.tierType }}</span>
            </td>
            <td>
              <span :class="['status-badge', `status-${(app.status ?? 'unknown').toLowerCase()}`]">
                {{ app.status ?? "UNKNOWN" }}
              </span>
            </td>
            <td class="date-cell">{{ formatDate(app.createdAt) }}</td>
            <td class="date-cell">{{ formatDate(app.updatedAt) }}</td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- Empty state -->
    <div v-else class="empty-state">
      <div class="empty-icon">📋</div>
      <h3>No applications found</h3>
      <p v-if="activeFilter !== 'ALL'">
        No {{ activeFilter.toLowerCase() }} applications yet.
        <button class="link-btn" @click="activeFilter = 'ALL'">View all</button>
      </p>
      <p v-else>Get started by submitting your first loan application.</p>
      <button class="btn-primary" @click="openModal">+ New Application</button>
    </div>

    <!-- New Application Modal -->
    <Teleport to="body">
      <div v-if="showModal" class="modal-overlay" @click.self="closeModal">
        <div class="modal" role="dialog" aria-modal="true" aria-labelledby="modal-title">
          <div class="modal-header">
            <h2 id="modal-title">New Loan Application</h2>
            <button class="modal-close" aria-label="Close" @click="closeModal">✕</button>
          </div>

          <!-- Step indicator -->
          <div class="step-indicator">
            <div :class="['step', { active: formStep === 1, done: formStep === 2 }]">
              <span class="step-num">{{ formStep === 2 ? "✓" : "1" }}</span>
              <span class="step-label">Personal Info</span>
            </div>
            <div class="step-line" />
            <div :class="['step', { active: formStep === 2 }]">
              <span class="step-num">2</span>
              <span class="step-label">Loan Details</span>
            </div>
          </div>

          <!-- Step 1: Personal & Contact Info -->
          <form v-if="formStep === 1" class="modal-body" @submit.prevent="goToStep2">
            <div class="form-row">
              <div class="form-group">
                <label for="fullName">Full Name <span class="required">*</span></label>
                <input id="fullName" v-model="meta.fullName" type="text" placeholder="Jane Smith" required />
              </div>
              <div class="form-group">
                <label for="dob">Date of Birth <span class="required">*</span></label>
                <input id="dob" v-model="meta.dateOfBirth" type="date" required />
              </div>
            </div>

            <div class="form-row">
              <div class="form-group">
                <label for="email">Email <span class="required">*</span></label>
                <input id="email" v-model="meta.email" type="email" placeholder="jane@example.com" required />
              </div>
              <div class="form-group">
                <label for="phone">Phone <span class="required">*</span></label>
                <input id="phone" v-model="meta.phone" type="tel" placeholder="(555) 123-4567" required />
              </div>
            </div>

            <div class="form-group">
              <label for="address">Street Address <span class="required">*</span></label>
              <input id="address" v-model="meta.address" type="text" placeholder="123 Main St, Apt 4B" required />
            </div>

            <div class="form-row form-row-3">
              <div class="form-group">
                <label for="city">City <span class="required">*</span></label>
                <input id="city" v-model="meta.city" type="text" placeholder="New York" required />
              </div>
              <div class="form-group">
                <label for="state">State <span class="required">*</span></label>
                <input id="state" v-model="meta.state" type="text" placeholder="NY" maxlength="2" required />
              </div>
              <div class="form-group">
                <label for="zip">ZIP Code <span class="required">*</span></label>
                <input id="zip" v-model="meta.zipCode" type="text" placeholder="10001" maxlength="10" required />
              </div>
            </div>

            <div class="form-row">
              <div class="form-group">
                <label for="employment">Employment Status <span class="required">*</span></label>
                <select id="employment" v-model="meta.employmentStatus" required>
                  <option value="EMPLOYED">Employed</option>
                  <option value="SELF_EMPLOYED">Self-Employed</option>
                  <option value="UNEMPLOYED">Unemployed</option>
                  <option value="RETIRED">Retired</option>
                </select>
              </div>
              <div class="form-group">
                <label for="income">Annual Income (USD) <span class="required">*</span></label>
                <div class="input-prefix-wrapper">
                  <span class="input-prefix">$</span>
                  <input
                    id="income"
                    v-model.number="meta.annualIncome"
                    type="number"
                    min="0"
                    step="1000"
                    placeholder="60000"
                    required
                  />
                </div>
              </div>
            </div>

            <div v-if="formError" class="form-error">{{ formError }}</div>

            <div class="modal-actions">
              <button type="button" class="btn-secondary" @click="closeModal">Cancel</button>
              <button type="submit" class="btn-primary">Next: Loan Details →</button>
            </div>
          </form>

          <!-- Step 2: Loan Details -->
          <form v-else class="modal-body" @submit.prevent="handleSubmit">
            <div class="form-group">
              <label for="amount">Loan Amount (USD) <span class="required">*</span></label>
              <div class="input-prefix-wrapper">
                <span class="input-prefix">$</span>
                <input
                  id="amount"
                  v-model.number="form.requestedAmount"
                  type="number"
                  min="1000"
                  max="1000000"
                  step="500"
                  placeholder="e.g. 25000"
                  required
                />
              </div>
              <span class="field-hint">Minimum $1,000 · Maximum $1,000,000</span>
            </div>

            <div class="form-group">
              <label for="tier">Loan Tier <span class="required">*</span></label>
              <select id="tier" v-model="form.tierType" required>
                <option value="BASIC">Basic — up to $25,000 · standard rate</option>
                <option value="STANDARD">Standard — up to $100,000 · competitive rate</option>
                <option value="PREMIUM">Premium — up to $1,000,000 · best rate</option>
              </select>
            </div>

            <div class="form-group">
              <label for="purpose">Purpose <span class="optional">(optional)</span></label>
              <textarea
                id="purpose"
                v-model="meta.purpose"
                rows="3"
                placeholder="e.g. Home renovation, Business expansion, Vehicle purchase…"
              />
            </div>

            <div v-if="formError" class="form-error">{{ formError }}</div>

            <div class="modal-actions">
              <button type="button" class="btn-secondary" @click="formStep = 1">← Back</button>
              <button type="submit" class="btn-primary" :disabled="submitting">
                {{ submitting ? "Submitting…" : "Submit Application" }}
              </button>
            </div>
          </form>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<style scoped>
/* ── Layout ─────────────────────────────────────────────────────────────── */
.applications-page {
  padding: 0;
}

.page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 1.5rem;
}

.page-title {
  font-size: 1.75rem;
  font-weight: 700;
  color: #1a1a2e;
  margin: 0 0 0.25rem;
}

.page-subtitle {
  color: #666;
  margin: 0;
  font-size: 0.9rem;
}

/* ── Filter tabs ────────────────────────────────────────────────────────── */
.filter-tabs {
  display: flex;
  gap: 0.5rem;
  margin-bottom: 1.25rem;
  border-bottom: 2px solid #e8e8e8;
}

.filter-tab {
  padding: 0.6rem 1rem;
  border: none;
  background: none;
  cursor: pointer;
  font-size: 0.875rem;
  font-weight: 500;
  color: #666;
  border-bottom: 2px solid transparent;
  margin-bottom: -2px;
  transition: all 0.2s;
  display: flex;
  align-items: center;
  gap: 0.4rem;
}

.filter-tab:hover { color: #667eea; }

.filter-tab.active {
  color: #667eea;
  border-bottom-color: #667eea;
  font-weight: 600;
}

.tab-count {
  background: #f0f0f0;
  color: #555;
  font-size: 0.75rem;
  padding: 0.1rem 0.45rem;
  border-radius: 10px;
  font-weight: 600;
}

.filter-tab.active .tab-count {
  background: #eef0ff;
  color: #667eea;
}

/* ── Buttons ────────────────────────────────────────────────────────────── */
.btn-primary {
  padding: 0.65rem 1.25rem;
  background: #667eea;
  color: white;
  border: none;
  border-radius: 0.5rem;
  font-size: 0.9rem;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s;
  white-space: nowrap;
}

.btn-primary:hover:not(:disabled) { background: #5568d3; }
.btn-primary:disabled { opacity: 0.65; cursor: not-allowed; }

.btn-secondary {
  padding: 0.65rem 1.25rem;
  background: white;
  color: #333;
  border: 1px solid #ddd;
  border-radius: 0.5rem;
  font-size: 0.9rem;
  font-weight: 500;
  cursor: pointer;
  transition: background 0.2s;
}

.btn-secondary:hover { background: #f5f5f5; }

.link-btn {
  background: none;
  border: none;
  color: #667eea;
  cursor: pointer;
  text-decoration: underline;
  font-size: inherit;
  padding: 0;
}

/* ── Error banner ───────────────────────────────────────────────────────── */
.error-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0.85rem 1.25rem;
  background: #fff3f3;
  border: 1px solid #fca5a5;
  border-radius: 0.5rem;
  color: #b91c1c;
  margin-bottom: 1.25rem;
  font-size: 0.9rem;
}

.retry-btn {
  background: none;
  border: 1px solid #b91c1c;
  color: #b91c1c;
  border-radius: 0.35rem;
  padding: 0.3rem 0.75rem;
  cursor: pointer;
  font-size: 0.85rem;
}

/* ── Skeleton loader ────────────────────────────────────────────────────── */
.skeleton-wrapper { display: flex; flex-direction: column; gap: 0.75rem; }

.skeleton-row {
  height: 52px;
  background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
  background-size: 200% 100%;
  animation: shimmer 1.4s infinite;
  border-radius: 0.5rem;
}

@keyframes shimmer {
  0%   { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

/* ── Data grid ──────────────────────────────────────────────────────────── */
.table-wrapper {
  background: white;
  border-radius: 0.75rem;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  overflow: hidden;
}

.data-grid {
  width: 100%;
  border-collapse: collapse;
  font-size: 0.875rem;
}

.data-grid thead {
  background: #f8f9fc;
  border-bottom: 2px solid #e8e8e8;
}

.data-grid th {
  padding: 0.875rem 1rem;
  text-align: left;
  font-weight: 600;
  color: #444;
  white-space: nowrap;
  font-size: 0.78rem;
  text-transform: uppercase;
  letter-spacing: 0.04em;
}

.data-grid tbody tr {
  border-bottom: 1px solid #f0f0f0;
  transition: background 0.15s;
}

.data-grid tbody tr:last-child { border-bottom: none; }
.data-grid tbody tr:hover { background: #fafbff; }

.data-grid td {
  padding: 0.875rem 1rem;
  color: #333;
  vertical-align: middle;
}

.app-id {
  font-family: monospace;
  font-size: 0.8rem;
  color: #667eea;
  cursor: default;
}

.amount { font-weight: 600; color: #1a1a2e; }
.date-cell { color: #888; font-size: 0.8rem; }

/* ── Status badges ──────────────────────────────────────────────────────── */
.status-badge {
  display: inline-flex;
  align-items: center;
  padding: 0.28rem 0.65rem;
  border-radius: 20px;
  font-size: 0.75rem;
  font-weight: 600;
  letter-spacing: 0.02em;
}

.status-pending   { background: #fff7ed; color: #c2410c; border: 1px solid #fed7aa; }
.status-submitted { background: #eff6ff; color: #1d4ed8; border: 1px solid #bfdbfe; }
.status-approved  { background: #f0fdf4; color: #15803d; border: 1px solid #bbf7d0; }
.status-rejected  { background: #fef2f2; color: #b91c1c; border: 1px solid #fecaca; }
.status-unknown   { background: #f3f4f6; color: #6b7280; border: 1px solid #e5e7eb; }

/* ── Tier badge ─────────────────────────────────────────────────────────── */
.tier-badge {
  display: inline-flex;
  padding: 0.25rem 0.6rem;
  background: #f3f4f6;
  color: #374151;
  border-radius: 4px;
  font-size: 0.75rem;
  font-weight: 600;
}

/* ── Empty state ────────────────────────────────────────────────────────── */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 4rem 2rem;
  background: white;
  border-radius: 0.75rem;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  text-align: center;
  gap: 0.75rem;
}

.empty-icon { font-size: 3rem; line-height: 1; }
.empty-state h3 { margin: 0; font-size: 1.25rem; color: #1a1a2e; }
.empty-state p  { color: #666; margin: 0; font-size: 0.9rem; }

/* ── Modal ──────────────────────────────────────────────────────────────── */
.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  padding: 1rem;
}

.modal {
  background: white;
  border-radius: 0.75rem;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.25);
  width: 100%;
  max-width: 520px;
  max-height: 90vh;
  overflow-y: auto;
}

.modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 1.25rem 1.5rem;
  border-bottom: 1px solid #e8e8e8;
}

.modal-header h2 { margin: 0; font-size: 1.2rem; color: #1a1a2e; }

.modal-close {
  background: none;
  border: none;
  font-size: 1.1rem;
  color: #888;
  cursor: pointer;
  padding: 0.25rem 0.5rem;
  border-radius: 4px;
  line-height: 1;
}

.modal-close:hover { background: #f5f5f5; color: #333; }

.modal-body {
  padding: 1.5rem;
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}

/* ── Form fields ────────────────────────────────────────────────────────── */
.form-group {
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
}

.form-group label { font-weight: 600; font-size: 0.875rem; color: #333; }

.required { color: #d32f2f; }
.optional  { color: #aaa; font-weight: 400; font-size: 0.8rem; }

.input-prefix-wrapper {
  display: flex;
  align-items: center;
  border: 1px solid #ddd;
  border-radius: 0.5rem;
  overflow: hidden;
  transition: border-color 0.2s;
}

.input-prefix-wrapper:focus-within {
  border-color: #667eea;
  box-shadow: 0 0 0 3px rgba(102, 126, 234, 0.15);
}

.input-prefix {
  padding: 0.7rem 0.75rem;
  background: #f8f9fc;
  color: #555;
  font-weight: 600;
  border-right: 1px solid #ddd;
  user-select: none;
}

.input-prefix-wrapper input {
  flex: 1;
  border: none;
  padding: 0.7rem 0.75rem;
  font-size: 1rem;
  outline: none;
}

.form-group select,
.form-group textarea {
  padding: 0.7rem 0.75rem;
  border: 1px solid #ddd;
  border-radius: 0.5rem;
  font-size: 0.9rem;
  outline: none;
  transition: border-color 0.2s;
  font-family: inherit;
  background: white;
}

.form-group select:focus,
.form-group textarea:focus {
  border-color: #667eea;
  box-shadow: 0 0 0 3px rgba(102, 126, 234, 0.15);
}

.form-group textarea { resize: vertical; }

.field-hint { font-size: 0.775rem; color: #999; }

.form-error {
  padding: 0.75rem 1rem;
  background: #fff3f3;
  border: 1px solid #fca5a5;
  border-radius: 0.5rem;
  color: #b91c1c;
  font-size: 0.875rem;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 0.75rem;
  padding-top: 0.25rem;
}

/* ── Step indicator ─────────────────────────────────────────────────────── */
.step-indicator {
  display: flex;
  align-items: center;
  padding: 1rem 1.5rem 0;
  gap: 0.5rem;
}

.step {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  flex: 1;
}

.step-num {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.8rem;
  font-weight: 700;
  flex-shrink: 0;
  background: #e8e8e8;
  color: #888;
  transition: all 0.2s;
}

.step.active .step-num {
  background: #667eea;
  color: white;
}

.step.done .step-num {
  background: #16a34a;
  color: white;
}

.step-label {
  font-size: 0.8rem;
  font-weight: 500;
  color: #aaa;
}

.step.active .step-label,
.step.done .step-label {
  color: #333;
}

.step-line {
  flex: 1;
  height: 2px;
  background: #e8e8e8;
  margin: 0 0.25rem;
}

/* ── Form grid rows ─────────────────────────────────────────────────────── */
.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1rem;
}

.form-row-3 {
  grid-template-columns: 2fr 1fr 1fr;
}

/* ── Input base (for standalone inputs not wrapped in prefix) ────────────── */
.form-group input[type="text"],
.form-group input[type="email"],
.form-group input[type="tel"],
.form-group input[type="date"],
.form-group input[type="number"]:not(.input-prefix-wrapper input) {
  padding: 0.7rem 0.75rem;
  border: 1px solid #ddd;
  border-radius: 0.5rem;
  font-size: 0.9rem;
  outline: none;
  width: 100%;
  box-sizing: border-box;
  transition: border-color 0.2s;
  font-family: inherit;
}

.form-group input[type="text"]:focus,
.form-group input[type="email"]:focus,
.form-group input[type="tel"]:focus,
.form-group input[type="date"]:focus,
.form-group input[type="number"]:focus {
  border-color: #667eea;
  box-shadow: 0 0 0 3px rgba(102, 126, 234, 0.15);
}

@media (max-width: 480px) {
  .form-row,
  .form-row-3 { grid-template-columns: 1fr; }
}
</style>
