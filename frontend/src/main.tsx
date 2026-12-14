import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import { AppRoutes } from '@/routes'
import { AuthProvider } from '@/context/AuthContext'
import { bootNativeChrome, installBackButtonHandler } from '@/services/native'
import '@/index.css'

// Native shell chrome (Phase 128): themed status bar, splash dismissal,
// and a back button that navigates instead of exiting. No-ops on web.
void bootNativeChrome()
void installBackButtonHandler()

const container = document.getElementById('root')
if (!container) throw new Error('Root element #root was not found in index.html')

createRoot(container).render(
  <StrictMode>
    <BrowserRouter>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </BrowserRouter>
  </StrictMode>,
)