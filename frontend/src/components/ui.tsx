import { AlertTriangle, Inbox, LoaderCircle, type LucideIcon } from 'lucide-react'
import type { ComponentProps, ReactNode } from 'react'
import { Link, type LinkProps } from 'react-router'
import { messageOf } from '../lib/api'
import { DIFFICULTIES } from '../lib/labels'
import type { Difficulty } from '../lib/types'

type Variant = 'primary' | 'secondary' | 'ghost' | 'danger'

const buttonBase =
  'inline-flex shrink-0 items-center justify-center gap-2 whitespace-nowrap rounded-md px-3.5 py-2 text-sm font-medium transition-colors disabled:opacity-55'
const buttonVariants: Record<Variant, string> = {
  primary: 'bg-button text-white enabled:hover:bg-button-hover [a&]:hover:bg-button-hover',
  secondary: 'border border-line bg-surface text-text enabled:hover:bg-surface-2 [a&]:hover:bg-surface-2',
  ghost: 'text-muted enabled:hover:bg-surface-2 enabled:hover:text-text [a&]:hover:bg-surface-2 [a&]:hover:text-text',
  danger: 'border border-bad/50 text-bad enabled:hover:bg-bad/10',
}

type ButtonProps = ComponentProps<'button'> & { variant?: Variant; busy?: boolean; icon?: LucideIcon }

export function Button({ variant = 'primary', busy, icon: Icon, children, className = '', disabled, ...rest }: ButtonProps) {
  return (
    <button
      type="button"
      className={`${buttonBase} ${buttonVariants[variant]} ${className}`}
      disabled={disabled || busy}
      aria-busy={busy}
      {...rest}
    >
      {busy ? <LoaderCircle size={16} className="animate-spin" aria-hidden /> : Icon && <Icon size={16} aria-hidden />}
      {children}
    </button>
  )
}

export function ButtonLink({ variant = 'primary', className = '', ...rest }: LinkProps & { variant?: Variant }) {
  return <Link className={`${buttonBase} ${buttonVariants[variant]} ${className}`} {...rest} />
}

export function IconButton({ label, icon: Icon, className = '', ...rest }: ComponentProps<'button'> & { label: string; icon: LucideIcon }) {
  return (
    <button
      type="button"
      aria-label={label}
      title={label}
      className={`inline-flex size-9 shrink-0 items-center justify-center rounded-md text-muted transition-colors enabled:hover:bg-surface-2 enabled:hover:text-text disabled:opacity-45 ${className}`}
      {...rest}
    >
      <Icon size={18} aria-hidden />
    </button>
  )
}

export function Card({ title, action, children, className = '' }: { title?: ReactNode; action?: ReactNode; children: ReactNode; className?: string }) {
  return (
    <section className={`min-w-0 rounded-lg border border-line bg-surface p-5 ${className}`}>
      {title && (
        <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
          <h2 className="font-semibold">{title}</h2>
          {action}
        </div>
      )}
      {children}
    </section>
  )
}

export function PageHeader({ title, description, children }: { title: string; description?: ReactNode; children?: ReactNode }) {
  return (
    <header className="mb-6 flex flex-wrap items-start justify-between gap-4">
      <div className="min-w-0">
        <h1 className="text-2xl font-semibold tracking-tight">{title}</h1>
        {description && <p className="mt-1 max-w-2xl text-muted">{description}</p>}
      </div>
      {children && <div className="flex flex-wrap gap-2">{children}</div>}
    </header>
  )
}

const fieldBase =
  'w-full rounded-md border border-line bg-bg px-3 py-2 text-text placeholder:text-muted/70 focus:border-accent focus:outline-none focus:ring-1 focus:ring-accent aria-invalid:border-bad'

interface FieldProps {
  label: string
  hint?: string
  error?: string
}

function FieldFrame({ label, hint, error, children }: FieldProps & { children: ReactNode }) {
  return (
    <label className="block">
      <span className="mb-1.5 block text-sm font-medium">{label}</span>
      {children}
      {hint && !error && <span className="mt-1 block text-sm text-muted">{hint}</span>}
      {error && <span role="alert" className="mt-1 block text-sm text-bad">{error}</span>}
    </label>
  )
}

export function TextField({ label, hint, error, className = '', ...rest }: FieldProps & ComponentProps<'input'>) {
  return (
    <FieldFrame label={label} hint={hint} error={error}>
      <input className={`${fieldBase} ${className}`} aria-invalid={Boolean(error)} {...rest} />
    </FieldFrame>
  )
}

export function TextArea({ label, hint, error, className = '', ...rest }: FieldProps & ComponentProps<'textarea'>) {
  return (
    <FieldFrame label={label} hint={hint} error={error}>
      <textarea className={`${fieldBase} ${className}`} aria-invalid={Boolean(error)} {...rest} />
    </FieldFrame>
  )
}

export function SelectField({ label, hint, error, options, placeholder, ...rest }: FieldProps & ComponentProps<'select'> & { options: Record<string, string>; placeholder?: string }) {
  return (
    <FieldFrame label={label} hint={hint} error={error}>
      <select className={fieldBase} {...rest}>
        {placeholder && <option value="">{placeholder}</option>}
        {Object.entries(options).map(([value, text]) => (
          <option key={value} value={value}>{text}</option>
        ))}
      </select>
    </FieldFrame>
  )
}

type Tone = 'neutral' | 'accent' | 'good' | 'warn' | 'bad'
const tones: Record<Tone, string> = {
  neutral: 'bg-surface-2 text-muted',
  accent: 'bg-accent/12 text-accent',
  good: 'bg-good/12 text-good',
  warn: 'bg-warn/12 text-warn',
  bad: 'bg-bad/12 text-bad',
}

export function Badge({ tone = 'neutral', children }: { tone?: Tone; children: ReactNode }) {
  return <span className={`inline-flex items-center gap-1 whitespace-nowrap rounded px-2 py-0.5 text-xs font-medium ${tones[tone]}`}>{children}</span>
}

export function DifficultyBadge({ value }: { value: Difficulty }) {
  return <Badge tone={value === 'EASY' ? 'good' : value === 'MEDIUM' ? 'warn' : 'bad'}>{DIFFICULTIES[value]}</Badge>
}

export function Notice({ tone = 'neutral', title, children, action }: { tone?: Tone; title?: string; children?: ReactNode; action?: ReactNode }) {
  const border = { neutral: 'border-line', accent: 'border-accent/40', good: 'border-good/40', warn: 'border-warn/40', bad: 'border-bad/40' }[tone]
  return (
    <div role={tone === 'bad' ? 'alert' : 'status'} className={`rounded-md border ${border} bg-surface-2/50 px-4 py-3 text-sm`}>
      {title && <p className="font-medium">{title}</p>}
      {children && <div className={title ? 'mt-1 text-muted' : ''}>{children}</div>}
      {action && <div className="mt-3">{action}</div>}
    </div>
  )
}

export function Loading({ label = 'Loading' }: { label?: string }) {
  return (
    <div role="status" className="flex items-center justify-center gap-2 py-16 text-muted">
      <LoaderCircle size={18} className="animate-spin" aria-hidden /> {label}
    </div>
  )
}

export function LoadError({ error, retry }: { error: unknown; retry?: () => void }) {
  return (
    <div role="alert" className="flex flex-col items-center gap-3 py-14 text-center">
      <AlertTriangle className="text-warn" aria-hidden />
      <p className="max-w-md">{messageOf(error)}</p>
      {retry && <Button variant="secondary" onClick={retry}>Try again</Button>}
    </div>
  )
}

export function Empty({ title, children, action }: { title: string; children?: ReactNode; action?: ReactNode }) {
  return (
    <div className="flex flex-col items-center gap-2 px-4 py-10 text-center">
      <Inbox className="text-muted" aria-hidden />
      <p className="font-medium">{title}</p>
      {children && <p className="max-w-md text-sm text-muted">{children}</p>}
      {action && <div className="mt-2">{action}</div>}
    </div>
  )
}

export function Meter({ value, label }: { value: number; label: string }) {
  return (
    <div role="meter" aria-label={label} aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.round(value)} className="h-1.5 overflow-hidden rounded-full bg-surface-2">
      <div className="h-full rounded-full bg-[var(--chart-1)] transition-[width] duration-500" style={{ width: `${Math.max(0, Math.min(100, value))}%` }} />
    </div>
  )
}

export function Tabs<T extends string>({ tabs, active, onChange, label }: { tabs: { id: T; label: ReactNode }[]; active: T; onChange: (id: T) => void; label: string }) {
  return (
    <div role="tablist" aria-label={label} className="flex gap-1 overflow-x-auto border-b border-line px-2">
      {tabs.map((t) => (
        <button
          key={t.id}
          type="button"
          role="tab"
          aria-selected={active === t.id}
          onClick={() => onChange(t.id)}
          className="whitespace-nowrap border-b-2 border-transparent px-3 py-2.5 text-sm font-medium text-muted transition-colors hover:text-text aria-selected:border-accent aria-selected:text-text"
        >
          {t.label}
        </button>
      ))}
    </div>
  )
}

export function BulletList({ items }: { items: string[] }) {
  return (
    <ul className="list-disc space-y-1 pl-5 marker:text-muted">
      {items.map((item, i) => <li key={i} className="break-words">{item}</li>)}
    </ul>
  )
}
