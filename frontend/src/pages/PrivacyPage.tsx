import { Link } from 'react-router-dom'

/**
 * Public privacy policy (Phase 129). Plain-language summary of what
 * the service collects and why; the same page satisfies the store
 * listings' privacy-policy URL requirement for web, Android and iOS.
 */
export function PrivacyPage() {
  return (
    <div className="mx-auto max-w-3xl space-y-6 px-4 py-10">
      <h1 className="text-2xl font-bold text-slate-100">Privacy Policy</h1>
      <p className="text-sm text-slate-400">
        Cyber Heist is a free puzzle game. This policy explains what data the service stores,
        why, and how to remove it. Last updated: December 2026.
      </p>

      <section className="space-y-2">
        <h2 className="text-sm font-bold uppercase tracking-widest text-slate-300">What we collect</h2>
        <ul className="list-disc space-y-1 pl-5 text-sm text-slate-400">
          <li><span className="text-slate-200">Account details:</span> your username and email address, and a securely hashed password (never stored in plain text).</li>
          <li><span className="text-slate-200">Game progress:</span> puzzle attempts, scores, XP, coins, inventory, achievements, streaks, duel and tournament results.</li>
          <li><span className="text-slate-200">Device push token:</span> on mobile, the token that lets your device receive streak reminders — an identifier for delivery, not an advertising ID.</li>
          <li><span className="text-slate-200">Security basics:</span> standard request metadata (such as IP address) used for rate limiting and abuse prevention.</li>
        </ul>
      </section>

      <section className="space-y-2">
        <h2 className="text-sm font-bold uppercase tracking-widest text-slate-300">How we use it</h2>
        <p className="text-sm text-slate-400">
          To run your account and game state, score puzzles authoritatively on the server, operate
          leaderboards, duels and tournaments, send the notifications you subscribed to, and
          protect the service from abuse. We do not sell your data, show ads, or track you across
          other apps or websites.
        </p>
      </section>

      <section className="space-y-2">
        <h2 className="text-sm font-bold uppercase tracking-widest text-slate-300">Sharing</h2>
        <p className="text-sm text-slate-400">
          Data is processed by our hosting providers (for example the application and database
          hosts) solely to operate the game. Your username and chosen title/avatar appear to other
          players in leaderboards, duels and activity feeds. Nothing is sold or shared for
          advertising.
        </p>
      </section>

      <section className="space-y-2">
        <h2 className="text-sm font-bold uppercase tracking-widest text-slate-300">Retention and deletion</h2>
        <p className="text-sm text-slate-400">
          Your data is kept while your account exists. You can permanently delete your account and
          all associated game data at any time from Profile → Delete account in the app, or by
          following the steps on the{' '}
          <Link to="/delete-account" className="font-semibold text-neon hover:underline">
            account deletion page
          </Link>
          . Deletion is immediate and cannot be undone.
        </p>
      </section>

      <section className="space-y-2">
        <h2 className="text-sm font-bold uppercase tracking-widest text-slate-300">Age guidance and contact</h2>
        <p className="text-sm text-slate-400">
          Cyber Heist is a general-audience game and is not directed at children under 13. For any
          privacy question or deletion help, contact privacy@cyberheist.app.
        </p>
      </section>
    </div>
  )
}
