import { describe, expect, it, vi } from 'vitest'
import {
  backActionFor,
  bootNativeChrome,
  errorHaptic,
  isNativeApp,
  nextReminderTime,
  registerPushNotifications,
  scheduleStreakReminder,
  successHaptic,
  tapHaptic,
} from '@/services/native'

describe('native defaults on web', () => {
  it('reports the web platform in tests', () => {
    expect(isNativeApp()).toBe(false)
  })

  it('haptics and chrome boot resolve as no-ops off-device', async () => {
    await expect(successHaptic()).resolves.toBeUndefined()
    await expect(errorHaptic()).resolves.toBeUndefined()
    await expect(tapHaptic()).resolves.toBeUndefined()
    await expect(bootNativeChrome()).resolves.toBeUndefined()
  })

  it('push registration is skipped entirely on web', async () => {
    const onToken = vi.fn(async () => undefined)
    await expect(registerPushNotifications(onToken)).resolves.toBe(false)
    expect(onToken).not.toHaveBeenCalled()
  })

  it('streak reminders resolve quietly on web', async () => {
    await expect(scheduleStreakReminder(3)).resolves.toBeUndefined()
    await expect(scheduleStreakReminder(0)).resolves.toBeUndefined()
  })
})

describe('backActionFor', () => {
  it('minimizes from top-level screens instead of exiting the app', () => {
    expect(backActionFor('/', true)).toBe('minimize')
    expect(backActionFor('/dashboard', true)).toBe('minimize')
    expect(backActionFor('/login', true)).toBe('minimize')
    expect(backActionFor('/register', true)).toBe('minimize')
  })

  it('navigates back within the app when history exists', () => {
    expect(backActionFor('/missions', true)).toBe('back')
    expect(backActionFor('/bosses/encounter', true)).toBe('back')
  })

  it('minimizes when there is nowhere to go back to', () => {
    expect(backActionFor('/missions', false)).toBe('minimize')
  })
})

describe('nextReminderTime', () => {
  it('targets today at 19:00 when it is still ahead', () => {
    const at = nextReminderTime(new Date(2026, 11, 14, 18, 30))
    expect(at.getDate()).toBe(14)
    expect(at.getHours()).toBe(19)
    expect(at.getMinutes()).toBe(0)
  })

  it('rolls to tomorrow once 19:00 has passed', () => {
    const at = nextReminderTime(new Date(2026, 11, 14, 20, 0))
    expect(at.getDate()).toBe(15)
    expect(at.getHours()).toBe(19)
  })

  it('treats exactly 19:00 as already due', () => {
    const at = nextReminderTime(new Date(2026, 11, 14, 19, 0, 0))
    expect(at.getDate()).toBe(15)
  })
})
