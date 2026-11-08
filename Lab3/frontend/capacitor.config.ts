import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'io.ionic.starter',
  appName: 'frontend',
  webDir: 'dist',
  android: {
    // the app is served from https://localhost but the backend is plain http:// and ws://
    allowMixedContent: true,
  },
};

export default config;
