import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// Dev: forward /api calls to the Spring Boot backend so there are no CORS problems.
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: { '/api': 'http://localhost:8080' },
  },
})
