import { type ComponentProps, lazy, Suspense } from 'react'
import { Loading } from '../ui'

const CodeEditor = lazy(() => import('./CodeEditor'))

/** The editor is large, so the problem text is shown while the editor is still loading. */
export function LazyCodeEditor(props: ComponentProps<typeof CodeEditor>) {
  return <Suspense fallback={<Loading label="Loading the editor" />}><CodeEditor {...props} /></Suspense>
}
