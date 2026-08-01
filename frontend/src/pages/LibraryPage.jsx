import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import api from '../api/client'
import { EmptyState, ErrorBanner, Spinner } from '../components/States'

export default function LibraryPage() {
  const [page, setPage] = useState(0)
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [editing, setEditing] = useState(null)
  const [rating, setRating] = useState(5)
  const [notes, setNotes] = useState('')
  const [saving, setSaving] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const res = await api.get('/api/library', { params: { page, size: 12 } })
      setData(res.data)
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load library')
    } finally {
      setLoading(false)
    }
  }, [page])

  useEffect(() => {
    load()
  }, [load])

  function openEdit(item) {
    setEditing(item)
    setRating(item.userRating || 5)
    setNotes(item.userNotes || '')
  }

  async function saveEdit(e) {
    e.preventDefault()
    setSaving(true)
    setError('')
    try {
      await api.put(`/api/library/${editing.id}`, {
        userRating: Number(rating),
        userNotes: notes,
      })
      setEditing(null)
      await load()
    } catch (err) {
      setError(err.response?.data?.message || 'Update failed')
    } finally {
      setSaving(false)
    }
  }

  async function removeItem(id) {
    if (!window.confirm('Remove this album from your library?')) return
    setError('')
    try {
      await api.delete(`/api/library/${id}`)
      if (data?.content?.length === 1 && page > 0) {
        setPage((p) => p - 1)
      } else {
        await load()
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Delete failed')
    }
  }

  return (
    <section className="section">
      <div className="section-head">
        <h1>Your library</h1>
        <p>Albums you saved from the public catalog — rate them and leave notes.</p>
      </div>

      <ErrorBanner message={error} />

      {loading && <Spinner label="Loading library…" />}

      {!loading && data?.totalElements === 0 && (
        <EmptyState
          title="Library is empty"
          body="Search the catalog and save albums to start building analytics."
          action={
            <Link to="/search" className="text-link">
              Go to search
            </Link>
          }
        />
      )}

      {!loading && data?.content?.length > 0 && (
        <>
          <p className="muted count-line">{data.totalElements} album{data.totalElements === 1 ? '' : 's'}</p>
          <div className="album-grid library">
            {data.content.map((item) => (
              <article key={item.id} className="album-tile">
                <div className="art">
                  {item.artworkUrl ? <img src={item.artworkUrl} alt="" /> : <div className="art-fallback" />}
                </div>
                <div className="meta">
                  <h3>{item.title}</h3>
                  <p>{item.artistName}</p>
                  <p className="muted">
                    {[item.genre, item.releaseDate?.slice(0, 4), item.userRating ? `★ ${item.userRating}` : 'Unrated']
                      .filter(Boolean)
                      .join(' · ')}
                  </p>
                  {item.userNotes && <p className="notes">{item.userNotes}</p>}
                  <div className="row-actions">
                    <button type="button" className="ghost-btn" onClick={() => openEdit(item)}>
                      Edit
                    </button>
                    <button type="button" className="danger-btn" onClick={() => removeItem(item.id)}>
                      Remove
                    </button>
                  </div>
                </div>
              </article>
            ))}
          </div>

          {data.totalPages > 1 && (
            <div className="pager">
              <button type="button" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                Previous
              </button>
              <span>
                Page {page + 1} of {data.totalPages}
              </span>
              <button
                type="button"
                disabled={page + 1 >= data.totalPages}
                onClick={() => setPage((p) => p + 1)}
              >
                Next
              </button>
            </div>
          )}
        </>
      )}

      {editing && (
        <div className="modal-backdrop" onClick={() => setEditing(null)}>
          <form className="modal" onClick={(e) => e.stopPropagation()} onSubmit={saveEdit}>
            <h2>Edit {editing.title}</h2>
            <label>
              Rating (1–5)
              <input
                type="number"
                min={1}
                max={5}
                value={rating}
                onChange={(e) => setRating(e.target.value)}
                required
              />
            </label>
            <label>
              Notes
              <textarea rows={4} value={notes} onChange={(e) => setNotes(e.target.value)} maxLength={2000} />
            </label>
            <div className="row-actions">
              <button type="button" className="ghost-btn" onClick={() => setEditing(null)}>
                Cancel
              </button>
              <button type="submit" disabled={saving}>
                {saving ? 'Saving…' : 'Save'}
              </button>
            </div>
          </form>
        </div>
      )}
    </section>
  )
}
