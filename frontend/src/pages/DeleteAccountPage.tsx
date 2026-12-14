import { Link } from 'react-router-dom'

/**
 * Public account-deletion instructions (Phase 129). Both app stores
 * require a web page explaining how to delete an account and its
 * data; the in-app path (Profile → Delete account) is the primary
 * route and this page is the no-sign-in-required reference.
 */
export function DeleteAccountPage() {
  return (
    <div className="mx-auto max-w-3xl space-y-6 px-4 py-10">
      <h1 className="text-2xl font-bold text-slate-100">Delete your Cyber Heist account</h1>

      <section className="space-y-2">
        <h2 className="text-sm font-bold uppercase tracking-widest text-slate-300">In the app (fastest)</h2>
        <ol className="list-decimal space-y-1 pl-5 text-sm text-slate-400">
          <li>Sign in and open your <span className="text-slate-200">Profile</span>.</li>
          <li>Scroll to <span className="text-slate-200">Delete account</span> at the bottom.</li>
          <li>Enter your password and confirm. Deletion is immediate and permanent.</li>
        </ol>
        <p className="text-sm text-slate-400">
          This removes your account, profile, puzzle history, inventory, achievements, streaks,
          duel and tournament records, live-room seats and device tokens. Your username may still
          appear inside other players' historical activity entries (for example, that a duel was
          played against your alias) — those are their records, not your account data.
        </p>
      </section>

      <section className="space-y-2">
        <h2 className="text-sm font-bold uppercase tracking-widest text-slate-300">Without the app</h2>
        <p className="text-sm text-slate-400">
          Email{' '}
          <a href="mailto:privacy@cyberheist.app" className="font-semibold text-neon hover:underline">
            privacy@cyberheist.app
          </a>{' '}
          from your account email address asking for deletion. We verify ownership from that
          address and complete the same permanent deletion, normally within 7 days.
        </p>
      </section>

      <p className="text-sm text-slate-400">
        See also the <Link to="/privacy" className="font-semibold text-neon hover:underline">Privacy Policy</Link>.
      </p>
    </div>
  )
}
