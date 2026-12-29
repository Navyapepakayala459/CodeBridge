import Editor, { type OnMount } from '@monaco-editor/react'
import { useEffect, useRef, useState } from 'react'
import type { Language } from '../../lib/types'
import { useTheme } from '../../lib/useTheme'
import { Loading } from '../ui'
import { monaco } from './monaco'

const languageIds: Record<Language | 'PSEUDOCODE', string> = { JAVA: 'java', PYTHON: 'python', C: 'c', CPP: 'cpp', PSEUDOCODE: 'pseudocode' }

interface Props {
  language: Language | 'PSEUDOCODE'
  value: string
  onChange?: (value: string) => void
  label: string
  readOnly?: boolean
  flaggedLines?: number[]
  /** Ctrl+Enter, Ctrl+Shift+Enter and Ctrl+S (Command on a Mac). */
  onPrimary?: () => void
  onSecondary?: () => void
  onSave?: () => void
}

export default function CodeEditor({ language, value, onChange, label, readOnly, flaggedLines = [], onPrimary, onSecondary, onSave }: Props) {
  const { theme } = useTheme()
  const [editor, setEditor] = useState<Parameters<OnMount>[0] | null>(null)
  // The editor registers its shortcuts once, so they read the newest handlers from here.
  const handlers = useRef({ onPrimary, onSecondary, onSave })
  handlers.current = { onPrimary, onSecondary, onSave }

  const mount: OnMount = (instance) => {
    const { CtrlCmd, Shift } = monaco.KeyMod
    instance.addAction({ id: 'cb-primary', label: 'CodeBridge: Check or run', keybindings: [CtrlCmd | monaco.KeyCode.Enter], run: () => handlers.current.onPrimary?.() })
    instance.addAction({ id: 'cb-secondary', label: 'CodeBridge: Submit', keybindings: [CtrlCmd | Shift | monaco.KeyCode.Enter], run: () => handlers.current.onSecondary?.() })
    instance.addAction({ id: 'cb-save', label: 'CodeBridge: Save now', keybindings: [CtrlCmd | monaco.KeyCode.KeyS], run: () => handlers.current.onSave?.() })
    setEditor(instance)
  }

  const flagged = flaggedLines.join(',')
  useEffect(() => {
    if (!editor || !flagged) return
    const decorations = editor.createDecorationsCollection(
      flagged.split(',').map((line) => ({
        range: new monaco.Range(Number(line), 1, Number(line), 1),
        options: { isWholeLine: true, className: 'line-flagged', linesDecorationsClassName: 'line-flagged-margin' },
      })),
    )
    return () => decorations.clear()
  }, [editor, flagged])

  return (
    <Editor
      language={languageIds[language]}
      path={language}
      value={value}
      theme={`codebridge-${theme}`}
      onChange={(next) => onChange?.(next ?? '')}
      onMount={mount}
      loading={<Loading label="Loading the editor" />}
      options={{
        ariaLabel: label,
        readOnly,
        automaticLayout: true,
        minimap: { enabled: false },
        fontFamily: "'JetBrains Mono Variable', monospace",
        fontLigatures: false,
        fontSize: 14,
        lineHeight: 22,
        scrollBeyondLastLine: false,
        wordWrap: language === 'PSEUDOCODE' ? 'on' : 'off',
        padding: { top: 12, bottom: 12 },
        tabSize: 4,
        // Suggestions would do part of the thinking, so only typing help stays on.
        quickSuggestions: false,
        suggestOnTriggerCharacters: false,
        wordBasedSuggestions: 'off',
        overviewRulerLanes: 0,
      }}
    />
  )
}
