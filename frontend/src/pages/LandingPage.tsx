import { ArrowRight, Check, CircleAlert } from 'lucide-react'
import { Logo } from '../components/Logo'
import { ThemeToggle } from '../components/ThemeToggle'
import { Badge, ButtonLink } from '../components/ui'
import { useAuth } from '../lib/auth'
import { STAGES } from '../lib/labels'
import { useTitle } from '../lib/useTitle'

const pseudocode = [
  'read n and the list of numbers',
  'best = 0',
  'for each number x in the list',
  '    if x > best then best = x',
  'print best',
]

const stageText = [
  'Read the problem, its limits and its edge cases before you decide anything.',
  'Write your approach in your own words or in pseudocode. No code yet.',
  'Trace an input that breaks your idea, find the faulty step and correct it.',
  'Turn the approach into Java, Python, C or C++ and run it against hidden tests.',
  'See how your code matches your reasoning, then explain why it works.',
]

const features = [
  ['Counterexamples you can trust', 'An input that breaks your idea is run against the reference solution before it is called verified. If it was not checked, you are told so.'],
  ['Hints that hold back', 'Four levels, from a small nudge to a clear outline. The level depends on your skill, your attempts and the kind of mistake.'],
  ['A memory for mistakes', 'The errors you repeat are counted, with a tip and matching problems for practice.'],
  ['Algorithms, step by step', 'Play, pause and rewind five classic algorithms on numbers that you choose.'],
]

const team = [
  ['Parvataneni Nitya Santhoshi', '24B01A05C3', 'AI agent and reasoning evaluation'],
  ['Pepakayala Navya', '24B01A05C7', 'Frontend and user experience'],
  ['Narayana Kundana', '24B01A05B2', 'Backend, security and database'],
  ['Muppidi Madhuri', '24B01A05A2', 'Code execution, dataset and testing'],
]

export function LandingPage() {
  useTitle('Think. Reason. Code. Master.')
  const { user } = useAuth()

  return (
    <div>
      <header className="mx-auto flex max-w-6xl items-center gap-2 px-4 py-4 sm:px-8">
        <Logo />
        <div className="ml-auto flex items-center gap-2">
          <ThemeToggle />
          {user ? (
            <ButtonLink to="/dashboard">Open dashboard</ButtonLink>
          ) : (
            <>
              <ButtonLink to="/login" variant="ghost">Sign in</ButtonLink>
              <ButtonLink to="/register" className="hidden sm:inline-flex">Create account</ButtonLink>
            </>
          )}
        </div>
      </header>

      <main>
        <section className="mx-auto grid max-w-6xl items-center gap-10 px-4 py-12 sm:px-8 lg:grid-cols-2 lg:py-20">
          <div>
            <p className="font-medium text-accent">Think. Reason. Code. Master.</p>
            <h1 className="mt-3 text-3xl font-semibold leading-tight tracking-tight sm:text-4xl">Get the idea right before you write the code</h1>
            <p className="mt-4 max-w-xl text-lg text-muted">
              CodeBridge is a learning agent for algorithms. It checks your pseudocode, shows you an input that breaks it, and lets you fix the thinking yourself.
            </p>
            <div className="mt-7 flex flex-wrap gap-3">
              <ButtonLink to={user ? '/problems' : '/register'}>
                {user ? 'Choose a problem' : 'Start learning'} <ArrowRight size={16} aria-hidden />
              </ButtonLink>
              {!user && <ButtonLink to="/login" variant="secondary">I have an account</ButtonLink>}
            </div>
          </div>

          <figure className="min-w-0 overflow-hidden rounded-lg border border-line bg-surface">
            <figcaption className="flex items-center justify-between border-b border-line px-4 py-2.5 text-sm">
              <span className="font-medium">Find the largest number</span>
              <Badge>Example</Badge>
            </figcaption>
            <ol className="overflow-x-auto py-3 font-mono text-[13px] leading-7">
              {pseudocode.map((line, i) => (
                <li key={line} className={`flex gap-4 whitespace-pre px-4 ${i === 1 ? 'line-flagged shadow-[inset_3px_0_var(--warn)]' : ''}`}>
                  <span className="w-3 select-none text-right text-muted">{i + 1}</span>{line}
                </li>
              ))}
            </ol>
            <div className="border-t border-line p-4 text-sm">
              <p className="flex items-center gap-2 font-medium text-warn"><CircleAlert size={16} aria-hidden /> This input breaks line 2</p>
              <dl className="mt-3 grid grid-cols-3 gap-3 font-mono text-[13px]">
                <div><dt className="font-sans text-xs text-muted">Input</dt><dd>-8 -3 -10</dd></div>
                <div><dt className="font-sans text-xs text-muted">Expected</dt><dd className="text-good">-3</dd></div>
                <div><dt className="font-sans text-xs text-muted">Your steps give</dt><dd className="text-bad">0</dd></div>
              </dl>
              <p className="mt-3 text-muted">Is 0 a safe starting value when every number is negative?</p>
            </div>
          </figure>
        </section>

        <section className="border-y border-line bg-surface">
          <div className="mx-auto max-w-6xl px-4 py-14 sm:px-8">
            <h2 className="text-xl font-semibold">How a problem goes</h2>
            <ol className="mt-8 grid gap-6 sm:grid-cols-2 lg:grid-cols-5">
              {STAGES.map((stage, i) => (
                <li key={stage} className="border-t-2 border-accent pt-3">
                  <p className="font-medium"><span className="mr-2 font-mono text-sm text-muted">{i + 1}</span>{stage}</p>
                  <p className="mt-1.5 text-sm text-muted">{stageText[i]}</p>
                </li>
              ))}
            </ol>
          </div>
        </section>

        <section className="mx-auto max-w-6xl px-4 py-14 sm:px-8">
          <h2 className="text-xl font-semibold">What helps you along the way</h2>
          <dl className="mt-8 grid gap-x-12 gap-y-8 sm:grid-cols-2">
            {features.map(([name, text]) => (
              <div key={name} className="flex gap-3">
                <Check className="mt-1 shrink-0 text-good" size={18} aria-hidden />
                <div><dt className="font-medium">{name}</dt><dd className="mt-1 text-muted">{text}</dd></div>
              </div>
            ))}
          </dl>
        </section>
      </main>

      <footer className="border-t border-line bg-surface">
        <div className="mx-auto max-w-6xl px-4 py-10 sm:px-8">
          <h2 className="font-semibold">Project team</h2>
          <ul className="mt-4 grid gap-5 text-sm sm:grid-cols-2 lg:grid-cols-4">
            {team.map(([name, id, part]) => (
              <li key={id}><p className="font-medium">{name}</p><p className="font-mono text-xs text-muted">{id}</p><p className="mt-1 text-muted">{part}</p></li>
            ))}
          </ul>
          <p className="mt-6 text-sm text-muted">Third-year B.Tech CSE mini project, guided by Mr. P. Ramesh, Assistant Professor.</p>
        </div>
      </footer>
    </div>
  )
}
