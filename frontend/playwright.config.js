import { defineConfig } from '@playwright/test';

// Needs the whole site running. On a computer: `npm run test:browser` uses the Chrome that is installed.
export default defineConfig({
  testDir: './e2e',
  timeout: 60_000,
  retries: 0,
  reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : 'list',
  use: {
    baseURL: process.env.SITE_URL || 'http://localhost:3000',
    channel: process.env.CI ? undefined : 'chrome',
    trace: 'retain-on-failure',
  },
});
