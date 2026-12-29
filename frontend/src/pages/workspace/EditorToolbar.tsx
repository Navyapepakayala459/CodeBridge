import { Keyboard, Maximize2, Minimize2 } from 'lucide-react'
import type { ReactNode } from 'react'
import { IconButton } from '../../components/ui'
import type { SaveStatus } from './useSession'

const statusText: Record<SaveStatus, string> = { saved: 'Saved', unsaved: 'Unsaved', saving: 'Saving', failed: 'Not saved' }

interface Props {
  children?: ReactNode
  status: SaveStatus
  onRetrySave: () => void
  shortcuts: [string, string][]
  fullScreen: boolean
  onToggleFullScreen: () => void
}

export function EditorToolbar({ children, status, onRetrySave, shortcuts, fullScreen, onToggleFullScreen }: Props) {
  return (
    <div className="flex min-h-12 shrink-0 items-center gap-2 border-b border-line bg-surface px-3">
      {children}
      <span className="ml-auto text-sm text-muted" aria-live="polite">
        {status === 'failed' ? <button type="button" onClick={onRetrySave} className="text-bad underline">Not saved. Try again</button> : statusText[status]}
      </span>
      <details className="relative">
        <summary aria-label="Keyboard shortcuts" title="Keyboard shortcuts" className="flex size-9 list-none items-center justify-center rounded-md text-muted hover:bg-surface-2 hover:text-text"><Keyboard size={18} aria-hidden /></summary>
        <dl className="absolute right-0 z-20 mt-1 w-72 space-y-2 rounded-md border border-line bg-surface p-3 text-sm shadow-lg">
          {[...shortcuts, ['Ctrl S', 'Save now'], ['Ctrl M', 'Let Tab leave the editor'], ['F1', 'All editor commands']].map(([keys, text]) => (
            <div key={keys} className="flex justify-between gap-3"><dt className="text-muted">{text}</dt><dd className="font-mono text-xs">{keys}</dd></div>
          ))}
        </dl>
      </details>
      <IconButton label={fullScreen ? 'Leave full screen' : 'Full screen'} icon={fullScreen ? Minimize2 : Maximize2} onClick={onToggleFullScreen} />
    </div>
  )
}
