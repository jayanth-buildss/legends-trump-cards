export function CardSkeleton({ label = 'Loading card' }: { label?: string }) {
  return (
    <div className="trump-card-skeleton" role="status" aria-label={label}>
      <div className="skeleton-line short" />
      <div className="skeleton-circle" />
      <div className="skeleton-line medium" />
      <div className="skeleton-bars">
        <span />
        <span />
        <span />
        <span />
      </div>
    </div>
  )
}
