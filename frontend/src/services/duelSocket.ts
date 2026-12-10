import { API_BASE_URL } from './apiClient'
import type { DuelSocketMessage } from '@/types'

export interface DuelSocketHandlers {
  onMessage: (message: DuelSocketMessage) => void
  onClose?: (event: CloseEvent) => void
}

/**
 * Live duel connection (Phase 13).
 *
 * <p>Authentication rides the {@code Sec-WebSocket-Protocol} header: browser
 * WebSockets cannot set {@code Authorization}, but they can set subprotocols,
 * and the server's handshake interceptor accepts the access token from
 * there. That keeps the token out of the URL (and therefore out of logs)
 * while still using the same short-lived JWT as REST. Messages sent before
 * the socket opens are queued and flushed on open, so callers can subscribe
 * and start immediately after connecting.
 */
export class DuelSocket {
  private readonly socket: WebSocket
  private readonly pending: string[] = []

  constructor(token: string, handlers: DuelSocketHandlers) {
    const url = `${API_BASE_URL.replace(/^http/, 'ws')}/api/v1/ws/duels`
    this.socket = new WebSocket(url, token)
    this.socket.onopen = () => {
      for (const frame of this.pending.splice(0)) {
        this.socket.send(frame)
      }
    }
    this.socket.onmessage = (event) => {
      try {
        handlers.onMessage(JSON.parse(String(event.data)) as DuelSocketMessage)
      } catch {
        // A malformed frame is ignored; the next state push resynchronises.
      }
    }
    this.socket.onclose = (event) => handlers.onClose?.(event)
  }

  send(message: Record<string, unknown>): void {
    const frame = JSON.stringify(message)
    if (this.socket.readyState === WebSocket.OPEN) {
      this.socket.send(frame)
    } else if (this.socket.readyState === WebSocket.CONNECTING) {
      this.pending.push(frame)
    }
  }

  get isOpen(): boolean {
    return this.socket.readyState === WebSocket.OPEN
  }

  close(): void {
    try {
      this.socket.close()
    } catch {
      // Already closed; nothing to clean up server-side beyond the close itself.
    }
  }
}
