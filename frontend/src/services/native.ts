import { Capacitor } from '@capacitor/core'
import { App } from '@capacitor/app'
import { Haptics, ImpactStyle, NotificationType } from '@capacitor/haptics'
import { LocalNotifications } from '@capacitor/local-notifications'
import { PushNotifications } from '@capacitor/push-notifications'
import { Share } from '@capacitor/share'
import { SplashScreen } from '@capacitor/splash-screen'
import { StatusBar, Style } from '@capacitor/status-bar'

/**
 * Native shell integration (Phase 128).
 *
 * Every helper is a no-op on the web build: the same React app runs
 * in browsers unchanged, while the Capacitor shells gain the native
 * behaviours stores expect - haptic answers, a themed status bar,
 * a handled Android back button (instead of the default exit),
 * local streak reminders, push registration, and the OS share sheet.
 * Failures inside native calls are swallowed by design: a missing
 * Google-services stub on an emulator must never break gameplay.
 */

export function isNativeApp(): boolean {
  return Capacitor.isNativePlatform()
}

export async function successHaptic(): Promise<void> {
  if (!isNativeApp()) return
  try {
    await Haptics.notification({ type: NotificationType.Success })
  } catch {
    // Haptics are garnish, never gameplay.
  }
}

export async function errorHaptic(): Promise<void> {
  if (!isNativeApp()) return
  try {
    await Haptics.notification({ type: NotificationType.Error })
  } catch {
    // As above.
  }
}

export async function tapHaptic(): Promise<void> {
  if (!isNativeApp()) return
  try {
    await Haptics.impact({ style: ImpactStyle.Light })
  } catch {
    // As above.
  }
}

/** Themes the status bar and dismisses the launch splash (called once at boot). */
export async function bootNativeChrome(): Promise<void> {
  if (!isNativeApp()) return
  try {
    await StatusBar.setStyle({ style: Style.Dark })
    await StatusBar.setBackgroundColor({ color: '#0a0f1e' })
    await SplashScreen.hide()
  } catch {
    // Non-fatal on any platform quirk.
  }
}

export type BackAction = 'back' | 'minimize'

/**
 * Decides what Android's back button should do: leave the app only
 * from the top-level screens (home, login, register); everywhere
 * else it navigates within the app. Without this handler the
 * WebView default - exit the app from anywhere - was observed
 * on-device during the Phase 126 pass.
 */
export function backActionFor(pathname: string, canGoBack: boolean): BackAction {
  if (pathname === '/' || pathname === '/dashboard' || pathname === '/login' || pathname === '/register') {
    return 'minimize'
  }
  return canGoBack ? 'back' : 'minimize'
}

/** Wires the hardware back button for the app's lifetime. Native only. */
export async function installBackButtonHandler(): Promise<void> {
  if (!isNativeApp()) return
  try {
    await App.addListener('backButton', ({ canGoBack }) => {
      if (backActionFor(window.location.pathname, canGoBack) === 'back') {
        window.history.back()
      } else {
        void App.minimizeApp()
      }
    })
  } catch {
    // Default behaviour remains.
  }
}

/**
 * Asks for notification permission and registers for push, forwarding
 * the token to the backend via the callback. Returns whether
 * registration was attempted on a native shell.
 */
export async function registerPushNotifications(
  onToken: (token: string, platform: string) => Promise<void>,
): Promise<boolean> {
  if (!isNativeApp()) return false
  try {
    const permission = await PushNotifications.requestPermissions()
    if (permission.receive !== 'granted') return false
    await PushNotifications.addListener('registration', (token) => {
      void onToken(token.value, Capacitor.getPlatform().toUpperCase())
    })
    await PushNotifications.addListener('registrationError', () => undefined)
    await PushNotifications.register()
    return true
  } catch {
    return false
  }
}

/** The next 19:00 local - today if it is still ahead, else tomorrow. */
export function nextReminderTime(now: Date): Date {
  const at = new Date(now)
  at.setHours(19, 0, 0, 0)
  if (at.getTime() <= now.getTime()) {
    at.setDate(at.getDate() + 1)
  }
  return at
}

const STREAK_REMINDER_ID = 1001

/** Schedules (replacing any previous) the daily streak reminder. Native only. */
export async function scheduleStreakReminder(streakDays: number): Promise<void> {
  if (!isNativeApp() || streakDays <= 0) return
  try {
    await LocalNotifications.cancel({ notifications: [{ id: STREAK_REMINDER_ID }] })
    await LocalNotifications.schedule({
      notifications: [
        {
          id: STREAK_REMINDER_ID,
          title: 'Cyber Heist',
          body: `Your ${streakDays}-day streak is waiting - one mission keeps it alive.`,
          schedule: { at: nextReminderTime(new Date()), allowWhileIdle: true },
          extra: { url: '/daily' },
        },
      ],
    })
  } catch {
    // Reminders are garnish too.
  }
}

/** Shares via the OS sheet natively, the Web Share API on web, clipboard last. */
export async function shareText(title: string, text: string): Promise<void> {
  if (isNativeApp()) {
    try {
      await Share.share({ title, text })
      return
    } catch {
      // Fall through to the web paths.
    }
  }
  if (navigator.share) {
    try {
      await navigator.share({ title, text })
      return
    } catch {
      // User dismissed or unsupported - clipboard below is the floor.
    }
  }
  try {
    await navigator.clipboard.writeText(text)
  } catch {
    // Nothing else sensible to do.
  }
}
