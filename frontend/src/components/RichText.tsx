import { Fragment, type ReactNode } from 'react'

function inline(text: string): ReactNode[] {
  return text.split(/(`[^`\n]+`|\*\*[^*\n]+\*\*)/g).map((part, i) => {
    if (part.startsWith('`') && part.length > 2) {
      return <code key={i} className="rounded bg-surface-2 px-1 py-0.5 font-mono text-[0.88em]">{part.slice(1, -1)}</code>
    }
    if (part.startsWith('**') && part.length > 4) return <strong key={i}>{part.slice(2, -2)}</strong>
    return <Fragment key={i}>{part}</Fragment>
  })
}

/**
 * Shows text from problems and from the AI. It supports code blocks, inline code and bold only,
 * and it builds React elements instead of HTML, so the text can never inject markup.
 */
export function RichText({ text }: { text: string }) {
  const blocks = text.split(/```[a-zA-Z+]*\n?([\s\S]*?)```/g)
  return (
    <div className="space-y-3 break-words">
      {blocks.map((block, i) =>
        i % 2 === 1 ? (
          <CodeBlock key={i}>{block.replace(/\n$/, '')}</CodeBlock>
        ) : (
          block.split(/\n{2,}/).filter((p) => p.trim()).map((p, j) => (
            <p key={`${i}-${j}`} className="whitespace-pre-line">{inline(p.trim())}</p>
          ))
        ),
      )}
    </div>
  )
}

export function CodeBlock({ children, label }: { children: string; label?: string }) {
  return (
    <div>
      {label && <p className="mb-1 text-xs font-medium text-muted">{label}</p>}
      <pre className="max-h-72 overflow-auto rounded-md border border-line bg-bg px-3 py-2 font-mono text-[13px] leading-relaxed">
        {children === '' ? <span className="text-muted">(empty)</span> : children}
      </pre>
    </div>
  )
}
