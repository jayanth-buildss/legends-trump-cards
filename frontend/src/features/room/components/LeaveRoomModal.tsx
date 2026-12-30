type LeaveRoomModalProps = {
  open: boolean
  busy: boolean
  onCancel: () => void
  onConfirm: () => void
}

export function LeaveRoomModal({ open, busy, onCancel, onConfirm }: LeaveRoomModalProps) {
  if (!open) return null
  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="leave-room-title"
      onClick={onCancel}
    >
      <div className="modal-card" onClick={e => e.stopPropagation()} style={{ maxWidth: 400 }}>
        <div className="modal-head">
          <div>
            <p className="eyebrow">Friend Room</p>
            <h2 id="leave-room-title" style={{ margin: 0, fontSize: 20, fontWeight: 900 }}>Leave room?</h2>
          </div>
          <button type="button" className="modal-close" aria-label="Close" onClick={onCancel}>×</button>
        </div>
        <p style={{ margin: 0, fontSize: 14, color: 'var(--text-muted)', lineHeight: 1.5 }}>
          Leave room? This will close the room for both players.
        </p>
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
          <button type="button" className="btn btn-outline" disabled={busy} onClick={onCancel}>
            Stay in Room
          </button>
          <button
            type="button"
            className="btn"
            style={{ background: '#dc2626', color: '#fff' }}
            disabled={busy}
            onClick={onConfirm}
          >
            {busy ? 'Leaving…' : 'Leave Room'}
          </button>
        </div>
      </div>
    </div>
  )
}
