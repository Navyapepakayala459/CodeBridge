import { BarChart3, BookOpen, Brain, Gauge, LayoutDashboard, LogOut, Menu, PlayCircle, Settings, ShieldCheck, X } from 'lucide-react'
import { Suspense, useEffect, useState } from 'react'
import { Link, NavLink, Navigate, Outlet, useLocation, useNavigate } from 'react-router'
import { useAuth } from '../lib/auth'
import { Logo } from './Logo'
import { ThemeToggle } from './ThemeToggle'
import { IconButton, LoadError, Loading } from './ui'

const links = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/problems', label: 'Problems', icon: BookOpen },
  { to: '/visualizer', label: 'Visualizer', icon: PlayCircle },
  { to: '/analytics', label: 'Analytics', icon: BarChart3 },
  { to: '/mistakes', label: 'Mistake memory', icon: Brain },
  { to: '/usage', label: 'AI usage', icon: Gauge },
  { to: '/profile', label: 'Profile', icon: Settings },
]

/** The frame of every signed-in page. It also sends visitors without a session to the login page. */
export function AppShell() {
  const { user, loading, error, retry, signOut } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const [menuOpen, setMenuOpen] = useState(false)
  const inWorkspace = location.pathname.startsWith('/learn/')

  useEffect(() => setMenuOpen(false), [location.pathname])

  if (loading) return <Loading />
  if (error) return <LoadError error={error} retry={retry} />
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />

  const items = user.role === 'ADMIN' ? [...links, { to: '/admin/problems', label: 'Manage problems', icon: ShieldCheck }] : links

  return (
    <div className="flex h-dvh flex-col">
      <a href="#main" className="sr-only focus:not-sr-only focus:absolute focus:z-50 focus:bg-surface focus:p-3">Skip to content</a>
      <header className="relative z-30 flex h-14 shrink-0 items-center gap-2 border-b border-line bg-surface px-3 sm:px-4">
        <IconButton label={menuOpen ? 'Close menu' : 'Open menu'} icon={menuOpen ? X : Menu} aria-expanded={menuOpen} onClick={() => setMenuOpen(!menuOpen)} className={inWorkspace ? '' : 'lg:hidden'} />
        <Link to="/dashboard" className="flex" aria-label="CodeBridge dashboard"><Logo /></Link>
        <div className="ml-auto flex items-center gap-1">
          <span className="mr-2 hidden max-w-48 truncate text-sm text-muted sm:block">{user.displayName}</span>
          <ThemeToggle />
          <IconButton label="Sign out" icon={LogOut} onClick={() => signOut().then(() => navigate('/'))} />
        </div>
      </header>
      <div className="relative flex min-h-0 flex-1">
        {menuOpen && <div className="fixed inset-0 top-14 z-10 bg-black/50" onClick={() => setMenuOpen(false)} />}
        <nav
          aria-label="Main"
          className={`${menuOpen ? 'absolute inset-y-0 left-0 z-20 flex' : inWorkspace ? 'hidden' : 'hidden lg:flex'} w-56 shrink-0 flex-col gap-0.5 overflow-y-auto border-r border-line bg-surface p-3`}
        >
          {items.map(({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              className="flex items-center gap-3 rounded-md px-3 py-2 text-sm font-medium text-muted transition-colors hover:bg-surface-2 hover:text-text aria-[current=page]:bg-accent/12 aria-[current=page]:text-accent"
            >
              <Icon size={18} aria-hidden /> {label}
            </NavLink>
          ))}
        </nav>
        <main id="main" className={inWorkspace ? 'min-w-0 flex-1 overflow-y-auto' : 'min-w-0 flex-1 overflow-y-auto px-4 py-6 sm:px-8 sm:py-8'}>
          <Suspense fallback={<Loading />}>
            {inWorkspace ? <Outlet /> : <div className="mx-auto max-w-6xl"><Outlet /></div>}
          </Suspense>
        </main>
      </div>
    </div>
  )
}
