import { lazy, Suspense } from 'react'
import { createBrowserRouter, Navigate, RouterProvider, useRouteError } from 'react-router'
import { AppShell } from './components/AppShell'
import { ButtonLink, Empty, LoadError, Loading } from './components/ui'
import { DashboardPage } from './pages/DashboardPage'
import { LandingPage } from './pages/LandingPage'
import { LoginPage } from './pages/LoginPage'
import { ProblemsPage } from './pages/ProblemsPage'
import { RegisterPage } from './pages/RegisterPage'

// Pages with an editor or charts are loaded when they are opened, so the first visit stays fast.
const WorkspacePage = lazy(() => import('./pages/workspace/WorkspacePage'))
const AnalyticsPage = lazy(() => import('./pages/AnalyticsPage'))
const MistakesPage = lazy(() => import('./pages/MistakesPage'))
const VisualizerPage = lazy(() => import('./pages/visualizer/VisualizerPage'))
const UsagePage = lazy(() => import('./pages/UsagePage'))
const ProfilePage = lazy(() => import('./pages/ProfilePage'))
const CustomProblemPage = lazy(() => import('./pages/CustomProblemPage'))
const AdminProblemsPage = lazy(() => import('./pages/admin/AdminProblemsPage'))
const AdminProblemPage = lazy(() => import('./pages/admin/AdminProblemPage'))

function NotFound() {
  return <Empty title="This page does not exist" action={<ButtonLink to="/">Go to the start page</ButtonLink>} />
}

function Crash() {
  return <LoadError error={useRouteError()} retry={() => window.location.reload()} />
}

const router = createBrowserRouter([
  {
    errorElement: <Crash />,
    children: [
      { path: '/', element: <LandingPage /> },
      { path: '/login', element: <LoginPage /> },
      { path: '/register', element: <RegisterPage /> },
      {
        element: <AppShell />,
        children: [
          { path: '/dashboard', element: <DashboardPage /> },
          { path: '/problems', element: <ProblemsPage /> },
          { path: '/problems/new', element: <CustomProblemPage /> },
          { path: '/learn/:id/:step?', element: <WorkspacePage /> },
          { path: '/learn', element: <Navigate to="/problems" replace /> },
          { path: '/analytics', element: <AnalyticsPage /> },
          { path: '/mistakes', element: <MistakesPage /> },
          { path: '/visualizer', element: <VisualizerPage /> },
          { path: '/usage', element: <UsagePage /> },
          { path: '/profile', element: <ProfilePage /> },
          { path: '/admin/problems', element: <AdminProblemsPage /> },
          { path: '/admin/problems/:id', element: <AdminProblemPage /> },
        ],
      },
      { path: '*', element: <NotFound /> },
    ],
  },
])

export function App() {
  return (
    <Suspense fallback={<Loading />}>
      <RouterProvider router={router} />
    </Suspense>
  )
}
