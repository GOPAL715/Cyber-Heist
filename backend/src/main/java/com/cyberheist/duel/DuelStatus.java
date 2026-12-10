package com.cyberheist.duel;

/**
 * Lifecycle of an async puzzle duel (Phase 12).
 *
 * <pre>
 *   PENDING ──accept──▶ ACTIVE ──decided──▶ COMPLETED (winner set, or null for a draw)
 *      │                   │
 *      └──decline──▶ DECLINED └──24h unresolved──▶ EXPIRED (forfeit win or draw)
 * </pre>
 */
public enum DuelStatus {
    PENDING,
    ACTIVE,
    COMPLETED,
    DECLINED,
    EXPIRED
}
