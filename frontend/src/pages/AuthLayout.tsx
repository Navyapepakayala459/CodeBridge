import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { Logo } from '../components/Logo'
import { ThemeToggle } from '../components/ThemeToggle'

export function AuthLayout({ title, children, footer }: { title: string; children: ReactNode; footer: ReactNode }) {
  return (
    <div className="flex min-h-dvh flex-col">
      <header className="flex items-center justify-between px-4 py-4 sm:px-8">
        <Link to="/" className="flex" aria-label="CodeBridge start page"><Logo /></Link>
        <ThemeToggle />
      </header>
      <main className="mx-auto w-full max-w-sm px-4 py-10 sm:py-16">
        <h1 className="mb-6 text-2xl font-semibold tracking-tight">{title}</h1>
        {children}
        <p className="mt-6 text-sm text-muted">{footer}</p>
      </main>
    </div>
  )
}
