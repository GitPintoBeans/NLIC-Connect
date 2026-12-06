
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

/**
 * NLIC Connect frontend configuration.
 *
 * During local development, API requests are forwarded
 * to Spring Boot through the Vite development proxy.
 *
 * Production API requests will be forwarded by Nginx.
 */
export default defineConfig({
  plugins: [react()],

  server: {
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: false,
      },
    },
  },
})
