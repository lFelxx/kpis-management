import { defineConfig } from 'vitest/config'
import react from '@vitejs/plugin-react'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: {
      '@': '/src',
    },
  },
  server: {
    port: 3000,
    proxy: {
      '/api': 'http://localhost:8080',
    }
  },
  test: {
    globals:     true,
    environment: 'jsdom',
    setupFiles:  ['./src/test/setup.ts'],
    include:     ['src/test/**/*.test.{ts,tsx}'],
    coverage: {
      provider:   'v8',
      reporter:   ['text', 'lcov'],
      include:    ['src/**/*.{ts,tsx}'],
      exclude:    ['src/main.tsx', 'src/vite-env.d.ts', 'src/**/*.d.ts', 'src/test/**'],
      // Umbral = cobertura medida (redondeada hacia abajo); subirlo al agregar tests
      thresholds: { lines: 28, statements: 27 },
    },
  },
  build: {
    // Subimos un poco el límite de aviso por tamaño de chunk
    chunkSizeWarningLimit: 1000,
    rollupOptions: {
      output: {
        manualChunks: {
          // Core de React
          react: ['react', 'react-dom'],
          // Estado y routing
          vendor: ['react-router-dom', 'zustand'],
          // Librerías de gráficos
          charts: ['chart.js', 'react-chartjs-2'],
        },
      },
    },
  },
})
