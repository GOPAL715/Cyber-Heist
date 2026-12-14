import { Navigate, Route, Routes } from 'react-router-dom'
import { AuthLayout } from '@/layouts/AuthLayout'
import { DashboardLayout } from '@/layouts/DashboardLayout'
import { BossBoardPage } from '@/pages/BossBoardPage'
import { BossEncounterPage } from '@/pages/BossEncounterPage'
import { DashboardPage } from '@/pages/DashboardPage'
import { DailyPage } from '@/pages/DailyPage'
import { AchievementsPage } from '@/pages/AchievementsPage'
import { InventoryPage } from '@/pages/InventoryPage'
import { LeaderboardPage } from '@/pages/LeaderboardPage'
import { TournamentsPage } from '@/pages/TournamentsPage'
import { FriendsPage } from '@/pages/FriendsPage'
import { DuelsPage } from '@/pages/DuelsPage'
import { LiveRoomsPage } from '@/pages/LiveRoomsPage'
import { LoginPage } from '@/pages/LoginPage'
import { MissionsPage } from '@/pages/MissionsPage'
import { NotFoundPage } from '@/pages/NotFoundPage'
import { RegisterPage } from '@/pages/RegisterPage'
import { ProfilePage } from '@/pages/ProfilePage'
import { PrivacyPage } from '@/pages/PrivacyPage'
import { DeleteAccountPage } from '@/pages/DeleteAccountPage'
import { ShopPage } from '@/pages/ShopPage'
import { SkillsPage } from '@/pages/SkillsPage'
import { ProtectedRoute, PublicOnlyRoute } from './guards'

/**
 * Route table.
 *
 * Guest screens live under PublicOnlyRoute and the application under
 * ProtectedRoute, so redirect rules are declared once here instead of
 * being repeated in each page.
 */
export function AppRoutes() {
  return (
    <Routes>
      {/* Redirect the home page to the dashboard */}
      <Route
        path="/"
        element={<Navigate to="/dashboard" replace />}
      />

      {/* Public authentication routes */}
      <Route element={<PublicOnlyRoute />}>
        <Route element={<AuthLayout />}>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
        </Route>
      </Route>

      {/* Public trust pages (Phase 129): reachable signed-in or out, and
          the URLs the store listings point at. */}
      <Route path="/privacy" element={<PrivacyPage />} />
      <Route path="/delete-account" element={<DeleteAccountPage />} />

      {/* Protected application routes */}
      <Route element={<ProtectedRoute />}>
        <Route element={<DashboardLayout />}>
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/missions" element={<MissionsPage />} />
          <Route path="/shop" element={<ShopPage />} />
          <Route path="/skills" element={<SkillsPage />} />
          <Route path="/bosses" element={<BossBoardPage />} />
          <Route
            path="/bosses/encounter"
            element={<BossEncounterPage />}
          />
          <Route path="/inventory" element={<InventoryPage />} />
          <Route path="/leaderboards" element={<LeaderboardPage />} />
          <Route path="/tournaments" element={<TournamentsPage />} />
          <Route path="/friends" element={<FriendsPage />} />
          <Route path="/duels" element={<DuelsPage />} />
          <Route path="/live-rooms" element={<LiveRoomsPage />} />
          <Route path="/achievements" element={<AchievementsPage />} />
          <Route path="/daily" element={<DailyPage />} />
          <Route path="/profile" element={<ProfilePage />} />
        </Route>
      </Route>

      {/* Show 404 only for unknown routes */}
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  )
}
