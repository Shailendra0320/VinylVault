export function Spinner({ label = 'Loading…' }) {
  return (
    <div className="state-block" role="status">
      <div className="spinner" />
      <p>{label}</p>
    </div>
  )
}

export function EmptyState({ title, body, action }) {
  return (
    <div className="state-block empty">
      <h3>{title}</h3>
      <p>{body}</p>
      {action}
    </div>
  )
}

export function ErrorBanner({ message }) {
  if (!message) return null
  return <div className="error-banner">{message}</div>
}
