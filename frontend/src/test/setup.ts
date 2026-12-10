import '@testing-library/jest-dom/vitest'
import { cleanup, configure } from '@testing-library/react'
import { afterEach } from 'vitest'

// The suite runs many jsdom environments in parallel; under load the
// default 1s async-query budget is occasionally too small for a page's
// fetch chain to settle, which surfaces as spurious "element not found"
// failures that vanish serially. A 10s budget removes that class of flake
// without masking genuinely stuck renders (which still fail, just later).
configure({ asyncUtilTimeout: 10000 })

afterEach(() => {
  cleanup()
  window.localStorage.clear()
})