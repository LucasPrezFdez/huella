import { defineConfig } from '@playwright/test';

// Contra la aplicación entera, levantada con Docker Compose.
export default defineConfig({
  testDir: 'e2e',
  fullyParallel: false,
  workers: 1,
  forbidOnly: true,
  retries: 0,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: process.env['HUELLA_URL'] ?? 'http://localhost:8080',
    locale: 'es-ES',
    timezoneId: 'Europe/Madrid',
    viewport: { width: 1360, height: 900 },
    trace: 'retain-on-failure',
  },
});
