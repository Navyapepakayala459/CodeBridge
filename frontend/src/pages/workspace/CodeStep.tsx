import { Play, RotateCcw } from 'lucide-react'
import { useState } from 'react'
import { LazyCodeEditor as CodeEditor } from '../../components/editor/LazyCodeEditor'
import { Button, IconButton } from '../../components/ui'
import { LANGUAGES } from '../../lib/labels'
import type { Language, Session } from '../../lib/types'
import { EditorToolbar } from './EditorToolbar'
import type { Drafts } from './useSession'

interface Props {
  session: Session
  drafts: Drafts
  running: boolean
  submitting: boolean
  onRun: () => void
  onSubmit: () => void
  fullScreen: boolean
  onToggleFullScreen: () => void
}

export function CodeEditorPanel({ session, drafts, running, submitting, onRun, onSubmit, fullScreen, onToggleFullScreen }: Props) {
  const [confirmReset, setConfirmReset] = useState(false)
  const ready = session.executionConfigured && !running && !submitting && drafts.source.trim() !== ''
  const run = () => { if (ready) onRun() }
  const submit = () => { if (ready) onSubmit() }

  return (
    <div className="flex h-full flex-col bg-surface">
      <EditorToolbar status={drafts.status} onRetrySave={drafts.flush} shortcuts={[['Ctrl Enter', 'Run the examples'], ['Ctrl Shift Enter', 'Submit']]} fullScreen={fullScreen} onToggleFullScreen={onToggleFullScreen}>
        <select aria-label="Language" value={drafts.language} onChange={(e) => drafts.setLanguage(e.target.value as Language)} className="rounded-md border border-line bg-surface px-2 py-1.5 text-sm font-medium">
          {Object.entries(LANGUAGES).map(([v, l]) => <option key={v} value={v}>{l}</option>)}
        </select>
        {confirmReset ? (
          <span className="flex items-center gap-1">
            <Button variant="danger" className="py-1.5" onClick={() => { drafts.setSource(drafts.starter); setConfirmReset(false) }}>Discard my code</Button>
            <Button variant="ghost" className="py-1.5" onClick={() => setConfirmReset(false)}>Keep it</Button>
          </span>
        ) : <IconButton label="Reset to the starter code" icon={RotateCcw} disabled={drafts.source === drafts.starter} onClick={() => setConfirmReset(true)} />}
      </EditorToolbar>
      <div className="min-h-0 flex-1">
        <CodeEditor language={drafts.language} label={`${LANGUAGES[drafts.language]} code editor`} value={drafts.source} onChange={drafts.setSource} onPrimary={run} onSecondary={submit} onSave={drafts.flush} />
      </div>
      <div className="flex shrink-0 items-center justify-end gap-2 border-t border-line px-3 py-2">
        {!session.executionConfigured && <p className="mr-auto text-sm text-warn">Code cannot run, because no code runner is set up on this server.</p>}
        <Button variant="secondary" icon={Play} busy={running} disabled={!ready} onClick={run}>Run</Button>
        <Button busy={submitting} disabled={!ready} onClick={submit}>Submit</Button>
      </div>
    </div>
  )
}
