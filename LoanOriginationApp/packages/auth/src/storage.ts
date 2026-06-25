/**
 * Token storage utilities for Web and Mobile (Capacitor)
 */

export interface StorageAdapter {
  setToken(key: string, value: string): Promise<void>;
  getToken(key: string): Promise<string | null>;
  removeToken(key: string): Promise<void>;
  clear(): Promise<void>;
}

/**
 * Web Storage Adapter (uses localStorage)
 */
export const createWebStorageAdapter = (): StorageAdapter => {
  return {
    async setToken(key: string, value: string) {
      if (typeof localStorage !== "undefined") {
        localStorage.setItem(key, value);
      }
    },
    async getToken(key: string) {
      if (typeof localStorage !== "undefined") {
        return localStorage.getItem(key);
      }
      return null;
    },
    async removeToken(key: string) {
      if (typeof localStorage !== "undefined") {
        localStorage.removeItem(key);
      }
    },
    async clear() {
      if (typeof localStorage !== "undefined") {
        localStorage.clear();
      }
    },
  };
};

/**
 * Mobile Storage Adapter (uses Capacitor Preferences)
 */
export const createMobileStorageAdapter = async (): Promise<StorageAdapter> => {
  try {
    const { Preferences } = await import("@capacitor/preferences");

    return {
      async setToken(key: string, value: string) {
        await Preferences.set({ key, value });
      },
      async getToken(key: string) {
        const { value } = await Preferences.get({ key });
        return value;
      },
      async removeToken(key: string) {
        await Preferences.remove({ key });
      },
      async clear() {
        await Preferences.clear();
      },
    };
  } catch {
    // Fallback to web storage if Capacitor is not available
    return createWebStorageAdapter();
  }
};

/**
 * Detect and initialize appropriate storage adapter
 */
export const getStorageAdapter = async (): Promise<StorageAdapter> => {
  const isCapacitor = typeof (globalThis as any).capacitor !== "undefined";
  return isCapacitor
    ? createMobileStorageAdapter()
    : Promise.resolve(createWebStorageAdapter());
};
