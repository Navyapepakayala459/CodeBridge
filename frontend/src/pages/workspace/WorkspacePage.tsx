import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Group, Panel, Separator } from 'react-resizable-panels'
import { Navigate, useNavigate, useParams } from 'react-router'
import { Badge, DifficultyBadge, LoadError, Loading, Tabs } from '../../components/ui'
import { api, messageOf } from '../../lib/api'
import type { Session, Submission } from '../../lib/types'
import { useMediaQuery } from '../../lib/useMediaQuery'
import { useTitle } from '../../lib/useTitle'
import { CodeEditorPanel } from './CodeStep'
import { GuidePanel } from './GuidePanel'
import { ProblemPanel } from './ProblemPanel'
import { ReasoningResults } from './ReasoningResults'
import { ReasoningEditor } from './ReasoningStep'
import { ReviewStep } from './ReviewStep'
import { currentStep, isCodeOpen, isReviewOpen, StageBar, type Step } from './StageBar'
import { type ResultsTab, TestResults } from './TestResults'
import { UnderstandStep } from './UnderstandStep'
import { useDrafts, useSession, useStep } from './useSession'

export default function WorkspacePage() {
  const { id, step } = useParams()
  const problemId = Number(id)
  const { data: session, error, refetch } = useSession(problemId)
  useTitle(session?.problem.title ?? 'Workspace')

  if (error && !session) return <LoadError error={error} retry={refetch} />
  if (!session) return <Loading />

  const reachable = step === 'understand' || step === 'reasoning' || (step === 'code' && isCodeOpen(session)) || (step === 'review' && isReviewOpen(session))
  if (!reachable) return <Navigate to={`/learn/${problemId}/${currentStep(session)}`} replace />
  return <Workspace key={session.id} session={session} step={step as Step} />
}

type MobileTab = 'problem' | 'work' | 'results' | 'guide'

function Workspace({ session, step }: { session: Session; step: Step }) {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const wide = useMediaQuery('(min-width: 1024px)')
  const drafts = useDrafts(session)
  const [fullScreen, setFullScreen] = useState(false)
  const [mobileTab, setMobileTab] = useState<MobileTab>('work')
  const [resultsTab, setResultsTab] = useState<ResultsTab>('results')
  const [customInput, setCustomInput] = useState('')
  const [lastResult, setLastResult] = useState<Submission | null>(session.lastSubmission)

  const check = useStep<{ content: string }>(session, 'pseudocode')
  const submit = useStep<object>(session, 'code/submit')
  const run = useMutation({
    mutationFn: (body: object) => api<Submission>(`/sessions/${session.id}/code/run`, 'POST', body),
    onSuccess: setLastResult,
    onError: () => queryClient.invalidateQueries({ queryKey: ['session', session.problem.id] }),
  })

  const code = { language: drafts.language, source: drafts.source }
  const showResults = () => {
    setResultsTab('results')
    setMobileTab('results')
    run.reset()
    submit.reset()
  }
  const checkApproach = async () => {
    await drafts.flush()
    check.mutate({ content: drafts.pseudocode }, { onSuccess: () => setMobileTab('guide') })
  }
  const runCode = async (input?: string) => {
    showResults()
    await drafts.flush()
    run.mutate(input === undefined ? code : { ...code, customInput: input })
  }
  const submitCode = async () => {
    showResults()
    await drafts.flush()
    submit.mutate(code, { onSuccess: (next) => setLastResult(next.lastSubmission) })
  }

  const screen = { fullScreen, onToggleFullScreen: () => setFullScreen(!fullScreen) }
  const checking = check.isPending || session.state === 'REASONING_EVALUATION'
  const submitting = submit.isPending || session.state === 'CODE_EXECUTION' || session.state === 'FINAL_EVALUATION'
  const runError = run.error ?? submit.error

  const problemPanel = <ProblemPanel session={session} step={step} pseudocode={drafts.pseudocode} />
  const guidePanel = <GuidePanel session={session} step={step} onExplore={() => navigate(`/learn/${session.problem.id}/code`)} />
  const work = step === 'understand' ? <UnderstandStep session={session} />
    : step === 'reasoning' ? <ReasoningEditor session={session} drafts={drafts} checking={checking} onCheck={checkApproach} {...screen} />
    : <CodeEditorPanel session={session} drafts={drafts} running={run.isPending} submitting={submitting} onRun={() => runCode()} onSubmit={submitCode} {...screen} />
  const results = step === 'reasoning' ? <ReasoningResults key={session.attempts.length} session={session} onRestore={drafts.setPseudocode} />
    : step === 'code' ? (
      <TestResults
        tab={resultsTab} onTab={setResultsTab} result={lastResult} busy={run.isPending || submitting} error={runError ? messageOf(runError) : null}
        customInput={customInput} onCustomInput={setCustomInput} onRunCustom={() => runCode(customInput)} canRun={session.executionConfigured}
      />
    ) : null

  const handle = 'bg-line transition-colors hover:bg-accent focus-visible:bg-accent data-[separator=active]:bg-accent'

  return (
    <div className="flex h-full flex-col">
      <div className="flex shrink-0 flex-wrap items-center gap-x-4 gap-y-1 border-b border-line bg-surface px-4 py-2">
        <h1 className="min-w-0 truncate font-semibold">{session.problem.title}</h1>
        <DifficultyBadge value={session.problem.difficulty} />
        {session.exploratory && <Badge tone="warn">Exploratory</Badge>}
        <div className="min-w-0 max-w-full lg:ml-auto"><StageBar session={session} step={step} /></div>
      </div>
      {check.isError && step === 'reasoning' && <p role="alert" className="shrink-0 border-b border-bad/40 bg-bad/10 px-4 py-2 text-sm">{messageOf(check.error)}</p>}

      {step === 'review' ? <div className="min-h-0 flex-1 overflow-y-auto"><ReviewStep session={session} /></div> : wide ? (
        <Group className="min-h-0 flex-1" id="workspace">
          <Panel id="problem" defaultSize="26" minSize={220}>{problemPanel}</Panel>
          <Separator className={`w-px ${handle}`} />
          <Panel id="work" defaultSize="48" minSize={360}>
            <div className={fullScreen ? 'fixed inset-0 z-40 bg-surface' : 'h-full'}>
              {results ? (
                <Group orientation="vertical" id="work-area">
                  <Panel id="editor" defaultSize="62" minSize={180}>{work}</Panel>
                  <Separator className={`h-px ${handle}`} />
                  <Panel id="results" defaultSize="38" minSize={90}>{results}</Panel>
                </Group>
              ) : work}
            </div>
          </Panel>
          <Separator className={`w-px ${handle}`} />
          <Panel id="guide" defaultSize="26" minSize={260}>{guidePanel}</Panel>
        </Group>
      ) : (
        <>
          <Tabs
            label="Workspace panels"
            active={mobileTab === 'results' && !results ? 'work' : mobileTab}
            onChange={setMobileTab}
            tabs={[
              { id: 'problem', label: 'Problem' },
              { id: 'work', label: step === 'code' ? 'Code' : step === 'reasoning' ? 'Approach' : 'Key points' },
              ...(results ? [{ id: 'results' as const, label: 'Results' }] : []),
              { id: 'guide', label: 'Guide' },
            ]}
          />
          <div className={fullScreen && mobileTab === 'work' ? 'fixed inset-0 z-40 bg-surface' : 'min-h-0 flex-1'}>
            {mobileTab === 'problem' ? problemPanel : mobileTab === 'guide' ? guidePanel : mobileTab === 'results' && results ? results : work}
          </div>
        </>
      )}
    </div>
  )
}
