import react from '@vitejs/plugin-react';
import { loadEnv } from 'vite';
import { defineConfig } from 'vitest/config';

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, '.', 'API_');

  return {
    plugins: [react()],
    server: {
      proxy: {
        '/api': env.API_PROXY_TARGET ?? 'http://127.0.0.1:8080',
        '/login/oauth2': env.API_PROXY_TARGET ?? 'http://127.0.0.1:8080',
        '/oauth2': env.API_PROXY_TARGET ?? 'http://127.0.0.1:8080',
      },
    },
    test: {
      environment: 'jsdom',
      setupFiles: './src/test/setup.ts',
    },
  };
});
