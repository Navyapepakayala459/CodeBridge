import { LazyCodeEditor as CodeEditor } from '../../components/editor/LazyCodeEditor'
import { Button } from '../../components/ui'
import { linesOfSteps } from '../../lib/pseudocodeLines'
import type { Session } from '../../lib/types'
import { EditorToolbar } from './EditorToolbar'
import type { Drafts } from './useSession'

interface Props {
  session: Session
  drafts: Drafts
  checking: boolean
  onCheck: () => void
  fullScreen: boolean
  onToggleFullScreen: () => void
}

export function ReasoningEditor({ session, drafts, checking, onCheck, fullScreen, onToggleFullScreen }: Props) {
  const evaluation = session.attempts.at(-1)?.evaluation
  const steps = [...(evaluation?.errors ?? []), ...(evaluation?.counterexamples ?? [])].map((e) => e.pseudocodeStep)
  const solved = session.state === 'COMPLETED'
  const canCheck = session.state !== 'PROBLEM_ANALYSIS' && !solved && drafts.pseudocode.trim().length >= 10
  const check = () => { if (canCheck && !checking) onCheck() }

  return (
    <div className="flex h-full flex-col bg-surface">
      <EditorToolbar status={drafts.status} onRetrySave={drafts.flush} shortcuts={[['Ctrl Enter', 'Check my approach']]} fullScreen={fullScreen} onToggleFullScreen={onToggleFullScreen}>
        <h2 className="truncate text-sm font-medium">Your approach</h2>
      </EditorToolbar>
      <div className="relative min-h-0 flex-1">
        {drafts.pseudocode === '' && (
          <p className="pointer-events-none absolute left-16 right-4 top-3 z-10 text-sm leading-[22px] text-muted">
            Write your plan in plain words, numbered steps or pseudocode. Say what you store, what you repeat, when you stop and what you print.
          </p>
        )}
        <CodeEditor language="PSEUDOCODE" label="Pseudocode editor" value={drafts.pseudocode} onChange={drafts.setPseudocode} flaggedLines={linesOfSteps(drafts.pseudocode, steps)} onPrimary={check} onSave={drafts.flush} />
      </div>
      <div className="flex shrink-0 flex-wrap items-center justify-end gap-3 border-t border-line px-3 py-2">
        {checking && <p role="status" className="mr-auto text-sm text-muted">Reading your steps and testing them. This can take up to a minute.</p>}
        {solved && <p className="mr-auto text-sm text-muted">You solved this. Choose Practise again on the evaluation page to check a new approach.</p>}
        <Button busy={checking} disabled={!canCheck} onClick={check}>{session.attempts.length ? 'Check my revision' : 'Check my approach'}</Button>
      </div>
    </div>
  )
}
