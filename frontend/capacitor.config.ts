import type { CapacitorConfig } from '@capacitor/cli'

/**
 * Cyber Heist mobile shell (Phase 125).
 *
 * The same React app runs on the web and inside the native Android
 * and iOS shells generated from this config. `appId` becomes the
 * immutable Play Store package name / Apple bundle id, so it must
 * be chosen once, correctly, before the first upload: never change
 * it afterwards. The API origin is injected at build time through
 * VITE_API_BASE_URL (see docs/STORE.md); the production https URL
 * must be set for store builds. Keep the server block on the
 * default https scheme - the Play edited-hat and Apple ATS rules
 * both expect secure origins for the app content.
 */
const config: CapacitorConfig = {
  appId: 'com.cyberheist.app',
  appName: 'Cyber Heist',
  webDir: 'dist',
  server: {
    androidScheme: 'https',
  },
  android: {
    // Needed only for local/emulator API URLs over plain HTTP; production
    // store builds must point VITE_API_BASE_URL at the HTTPS API (see
    // docs/STORE.md), in which case this flag is inert. Found on-device
    // during the Phase 126 mobile pass: the WebView blocked the register
    // call as mixed content before CORS even applied.
    allowMixedContent: true,
  },
  ios: {
    contentInset: 'always',
  },
  plugins: {
    SplashScreen: {
      launchShowDuration: 800,
      backgroundColor: '#0a0f1e',
      androidScaleType: 'CENTER_CROP',
      iosUIUserInterfaceStyle: 'Dark',
    },
    StatusBar: {
      style: 'Dark',
      backgroundColor: '#0a0f1e',
    },
    Keyboard: {
      resize: 'none',
    },
    PushNotifications: {
      presentationOptions: ['badge', 'sound', 'alert'],
    },
  },
}

export default config
