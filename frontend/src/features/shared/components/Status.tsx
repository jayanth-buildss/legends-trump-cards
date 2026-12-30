export function Loading({ label = 'Loading…' }: { label?: string }) {
  return <div className="status-box" role="status"><span className="spinner" aria-hidden="true" />{label}</div>
}

export function ErrorState({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div className="status-box error-state" role="alert">
      <strong>Something went wrong</strong>
      <span>{message}</span>
      {onRetry && <button type="button" className="text-button" onClick={onRetry}>Try again</button>}
    </div>
  )
}

export function EmptyState({ message }: { message: string }) {
  return <div className="status-box" role="status">{message}</div>
}
