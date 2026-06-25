/**
 * Products composable
 */

import type { ProductDTO } from "@loan-app/shared";
import { friendlyError } from "@loan-app/shared";

export const useProducts = () => {
  const api = useApi();
  const loading = ref(false);
  const error = ref<string | null>(null);

  const fetchProducts = async (): Promise<ProductDTO[]> => {
    loading.value = true;
    error.value = null;

    try {
      const products = await api<ProductDTO[]>("/products");
      return products || [];
    } catch (err: unknown) {
      error.value = friendlyError(err);
      return [];
    } finally {
      loading.value = false;
    }
  };

  const createProduct = async (product: Omit<ProductDTO, "id">) => {
    try {
      return await api<ProductDTO>("/products", {
        method: "POST",
        body: product,
      });
    } catch (err: unknown) {
      error.value = friendlyError(err);
      throw new Error(error.value);
    }
  };

  const deleteProduct = async (id: string | number) => {
    try {
      await api(`/products/${id}`, { method: "DELETE" });
    } catch (err: unknown) {
      error.value = friendlyError(err);
      throw new Error(error.value);
    }
  };

  return {
    loading,
    error,
    fetchProducts,
    createProduct,
    deleteProduct,
  };
};
