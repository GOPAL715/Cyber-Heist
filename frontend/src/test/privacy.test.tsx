import { describe, expect, it } from 'vitest'
import { screen } from '@testing-library/react'
import { PrivacyPage } from '@/pages/PrivacyPage'
import { DeleteAccountPage } from '@/pages/DeleteAccountPage'
import { renderWithProviders } from './helpers'

describe('PrivacyPage', () => {
  it('discloses collection, use, and deletion routes in plain language', async () => {
    renderWithProviders(<PrivacyPage />)

    expect(await screen.findByRole('heading', { name: 'Privacy Policy' })).toBeInTheDocument()
    expect(screen.getByText(/what we collect/i)).toBeInTheDocument()
    expect(screen.getByText(/permanently delete your account/i)).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /account deletion page/i })).toHaveAttribute(
      'href',
      '/delete-account',
    )
  })
})

describe('DeleteAccountPage', () => {
  it('gives the in-app steps and the email fallback', async () => {
    renderWithProviders(<DeleteAccountPage />)

    expect(
      await screen.findByRole('heading', { name: 'Delete your Cyber Heist account' }),
    ).toBeInTheDocument()
    expect(screen.getByText(/Profile → Delete account|Delete account/)).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /privacy@cyberheist\.app/i })).toHaveAttribute(
      'href',
      'mailto:privacy@cyberheist.app',
    )
  })
})
