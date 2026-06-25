<script setup lang="ts">
definePageMeta({
  layout: "dashboard",
  middleware: "auth",
});

import type { ProductDTO } from "@loan-app/shared";
import { useProducts } from "~/composables/useProducts";

const { loading, error, fetchProducts, createProduct, deleteProduct } =
  useProducts();
const products = ref<ProductDTO[]>([]);

const newProduct = ref({
  name: "",
  price: 0,
  description: "",
  quantity: 0,
});

const showForm = ref(false);

onMounted(async () => {
  products.value = await fetchProducts();
});

const handleCreate = async () => {
  try {
    await createProduct({
      ...newProduct.value,
      price: Number(newProduct.value.price),
      quantity: Number(newProduct.value.quantity),
    });
    newProduct.value = { name: "", price: 0, description: "", quantity: 0 };
    showForm.value = false;
    products.value = await fetchProducts();
  } catch (err) {
    console.error(err);
  }
};

const handleDelete = async (id: string | number) => {
  if (confirm("Delete this product?")) {
    try {
      await deleteProduct(id);
      products.value = await fetchProducts();
    } catch (err) {
      console.error(err);
    }
  }
};
</script>

<template>
  <div class="products-page">
    <div class="page-header">
      <h1>Products</h1>
      <button @click="showForm = !showForm" class="btn-primary">
        {{ showForm ? "Cancel" : "Add Product" }}
      </button>
    </div>

    <div v-if="showForm" class="form-card">
      <h2>Create New Product</h2>
      <div class="form-group">
        <label>Name</label>
        <input
          v-model="newProduct.name"
          type="text"
          placeholder="Product name"
        />
      </div>
      <div class="form-row">
        <div class="form-group">
          <label>Price</label>
          <input
            v-model="newProduct.price"
            type="number"
            step="0.01"
            placeholder="0.00"
          />
        </div>
        <div class="form-group">
          <label>Quantity</label>
          <input
            v-model="newProduct.quantity"
            type="number"
            min="0"
            placeholder="0"
          />
        </div>
      </div>
      <div class="form-group">
        <label>Description</label>
        <textarea
          v-model="newProduct.description"
          rows="3"
          placeholder="Description"
        />
      </div>
      <button @click="handleCreate" class="btn-primary">Create</button>
    </div>

    <div v-if="loading" class="loading">Loading products...</div>
    <div v-else-if="error" class="error">{{ error }}</div>
    <div v-else-if="products.length === 0" class="empty">No products found</div>

    <div v-else class="products-grid">
      <div v-for="product in products" :key="product.id" class="product-card">
        <h3>{{ product.name }}</h3>
        <p class="price">${{ product.price.toFixed(2) }}</p>
        <p v-if="product.description" class="description">
          {{ product.description }}
        </p>
        <p class="quantity">Stock: {{ product.quantity }}</p>
        <button @click="handleDelete(product.id)" class="btn-delete">
          Delete
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.products-page {
  padding: 2rem;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 2rem;
}

.form-card {
  background: white;
  padding: 1.5rem;
  border-radius: 0.75rem;
  margin-bottom: 2rem;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.form-group {
  margin-bottom: 1rem;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1rem;
}

label {
  display: block;
  margin-bottom: 0.5rem;
  font-weight: 600;
}

input,
textarea {
  width: 100%;
  padding: 0.75rem;
  border: 1px solid #ddd;
  border-radius: 0.5rem;
  font-family: inherit;
}

.btn-primary {
  background: #667eea;
  color: white;
  padding: 0.75rem 1.5rem;
  border: none;
  border-radius: 0.5rem;
  cursor: pointer;
  font-weight: 600;
}

.btn-delete {
  background: #d32f2f;
  color: white;
  padding: 0.5rem 1rem;
  border: none;
  border-radius: 0.5rem;
  cursor: pointer;
  width: 100%;
  margin-top: 1rem;
}

.products-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
  gap: 1.5rem;
}

.product-card {
  background: white;
  padding: 1.5rem;
  border-radius: 0.75rem;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.product-card h3 {
  margin-bottom: 0.5rem;
}

.price {
  font-size: 1.5rem;
  font-weight: 700;
  color: #667eea;
  margin-bottom: 0.5rem;
}

.description {
  color: #666;
  font-size: 0.9rem;
  margin-bottom: 0.5rem;
}

.quantity {
  color: #999;
  font-size: 0.9rem;
}

.loading,
.error,
.empty {
  text-align: center;
  padding: 2rem;
  color: #666;
}

.error {
  color: #d32f2f;
}
</style>
