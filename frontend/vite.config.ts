import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  const backend = loadEnv(mode, process.cwd(), '').BACKEND_URL ?? 'http://localhost:8080'
    const proxy = { target: backend, changeOrigin: true }

  return {
    plugins: [react()],
    server: {
      proxy: {
        '/api': proxy,
        '/oauth2/authorization': proxy,
        '/login/oauth2': proxy,
      },
    },
  }
})
