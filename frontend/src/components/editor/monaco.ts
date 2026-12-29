import { loader } from '@monaco-editor/react'
import * as monaco from 'monaco-editor/editor/editor.api.js'
import EditorWorker from 'monaco-editor/editor/editor.worker.js?worker'
import 'monaco-editor/features/register.all.js'
import 'monaco-editor/languages/definitions/cpp/register.js'
import 'monaco-editor/languages/definitions/java/register.js'
import 'monaco-editor/languages/definitions/python/register.js'

// Monaco is bundled with the app instead of being loaded from another website.
self.MonacoEnvironment = { getWorker: () => new EditorWorker() }

monaco.languages.register({ id: 'pseudocode' })
monaco.languages.setMonarchTokensProvider('pseudocode', {
  ignoreCase: true,
  keywords: [
    'if', 'then', 'else', 'otherwise', 'for', 'each', 'while', 'repeat', 'until', 'do', 'end', 'from', 'to', 'in', 'and', 'or', 'not',
    'return', 'print', 'output', 'read', 'input', 'set', 'function', 'procedure', 'call', 'stop', 'start', 'break', 'continue', 'step',
  ],
  tokenizer: {
    root: [
      [/(\/\/|#).*$/, 'comment'],
      [/"[^"]*"|'[^']*'/, 'string'],
      [/[a-z_]\w*/, { cases: { '@keywords': 'keyword', '@default': 'identifier' } }],
      [/\d+(\.\d+)?/, 'number'],
      [/[+\-*/%=<>!≤≥≠←]+/, 'operator'],
    ],
  },
})
monaco.languages.setLanguageConfiguration('pseudocode', {
  comments: { lineComment: '//' },
  brackets: [['(', ')'], ['[', ']'], ['{', '}']],
  indentationRules: { increaseIndentPattern: /^\s*(if|else|otherwise|for|while|repeat|function|procedure)\b.*$/i, decreaseIndentPattern: /^\s*(else|otherwise|end|until)\b.*$/i },
})

const themes = {
  dark: { base: 'vs-dark', background: '#111a2e', active: '#18233b', gutter: '#7f92b3', keyword: '8ab8ff', comment: '8b9cb8', string: '7fd6a8', number: 'f0b67a' },
  light: { base: 'vs', background: '#ffffff', active: '#f1f5fb', gutter: '#62728f', keyword: '1f5fe0', comment: '5d6d88', string: '0c7a4b', number: '9a4a00' },
} as const

for (const [name, t] of Object.entries(themes)) {
  monaco.editor.defineTheme(`codebridge-${name}`, {
    base: t.base,
    inherit: true,
    rules: [
      { token: 'keyword', foreground: t.keyword },
      { token: 'comment', foreground: t.comment },
      { token: 'string', foreground: t.string },
      { token: 'number', foreground: t.number },
    ],
    colors: { 'editor.background': t.background, 'editor.lineHighlightBackground': t.active, 'editorLineNumber.foreground': t.gutter },
  })
}

loader.config({ monaco })

export { monaco }
