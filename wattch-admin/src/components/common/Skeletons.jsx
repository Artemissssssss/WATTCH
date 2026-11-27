export function Skeleton({ className = "", style }) {
  return (
    <span
      className={`skeleton ${className}`}
      style={style}
      aria-hidden="true"
    />
  );
}

const CHART_PLACEHOLDER_HEIGHTS = [38, 62, 48, 78, 56, 88];

export function TableSkeleton({ rows = 4, columns = 4 }) {
  return (
    <div className="skeleton-table" role="status" aria-live="polite">
      <span className="sr-only">Loading records</span>

      {Array.from({ length: rows }).map((_, rowIndex) => (
        <div className="skeleton-row" key={rowIndex}>
          {Array.from({ length: columns }).map((__, columnIndex) => (
            <Skeleton
              key={columnIndex}
              className={columnIndex === 0 ? "sk-w-md" : "sk-w-sm"}
            />
          ))}
        </div>
      ))}
    </div>
  );
}

export function DashboardSkeleton() {
  return (
    <div className="dashboard-skeleton" role="status" aria-live="polite">
      <div className="load-pill">
        <span className="load-pill-dot" aria-hidden="true" />
        Loading household records
      </div>

      <div className="stats-grid is-skeleton">
        {Array.from({ length: 4 }).map((_, index) => (
          <div className="stat-card" key={index}>
            <div className="stat-card-top">
              <Skeleton className="sk-w-md sk-h-sm" />
              <Skeleton className="sk-icon" />
            </div>
            <Skeleton className="sk-w-lg sk-h-lg" />
            <Skeleton className="sk-w-xl sk-h-sm" />
          </div>
        ))}
      </div>

      <div className="dashboard-content-grid is-skeleton">
        <section className="dashboard-panel">
          <Skeleton className="sk-w-sm sk-h-sm" />
          <Skeleton className="sk-w-lg sk-h-md" />

          <div className="skeleton-chart" aria-hidden="true">
            {CHART_PLACEHOLDER_HEIGHTS.map((height, index) => (
              <Skeleton
                key={index}
                className="sk-bar"
                style={{ height: `${height}%` }}
              />
            ))}
          </div>
        </section>

        <section className="dashboard-panel">
          <Skeleton className="sk-w-sm sk-h-sm" />
          <Skeleton className="sk-w-md sk-h-md" />
          <Skeleton className="sk-w-lg sk-h-xl" />
          <Skeleton className="sk-w-md sk-h-sm" />
        </section>
      </div>

      <section className="dashboard-panel is-skeleton">
        <Skeleton className="sk-w-sm sk-h-sm" />
        <Skeleton className="sk-w-lg sk-h-md" />
        <TableSkeleton rows={4} />
      </section>
    </div>
  );
}
