import { useEffect, useState } from 'react'
import api from '../api/client'
import { useDebounce } from '../hooks/useDebounce'
import { EmptyState, ErrorBanner, Spinner } from '../components/States'

function parseReleaseDate(iso) {
  if (!iso) return null
  return iso.slice(0, 10)
}

export default function SearchPage() {
  const [query, setQuery] = useState('')
  const debouncedQuery = useDebounce(query, 450)
  const [results, setResults] = useState([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [savingId, setSavingId] = useState(null)
  const [savedIds, setSavedIds] = useState(() => new Set())
  const [toast, setToast] = useState('')

  useEffect(() => {
    if (!debouncedQuery.trim()) {
      setResults([])
      setError('')
      setLoading(false)
      return
    }

    let cancelled = false
    async function run() {
      setLoading(true)
      setError('')
      try {
        const { data } = await api.get('/api/search', {
          params: { query: debouncedQuery.trim(), type: 'album', limit: 24 },
        })
        if (!cancelled) setResults(data.results || [])
      } catch (err) {
        if (!cancelled) setError(err.response?.data?.message || 'Search failed')
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    run()
    return () => {
      cancelled = true
    }
  }, [debouncedQuery])

  async function saveAlbum(album) {
    setSavingId(album.appleCatalogId)
    setError('')
    try {
      await api.post('/api/library', {
        appleCatalogId: album.appleCatalogId,
        title: album.title,
        artistName: album.artistName,
        genre: album.genre,
        releaseDate: parseReleaseDate(album.releaseDate),
        trackCount: album.trackCount,
        artworkUrl: album.artworkUrl,
      })
      setSavedIds((prev) => new Set(prev).add(album.appleCatalogId))
      setToast(`Saved “${album.title}”`)
      setTimeout(() => setToast(''), 2200)
    } catch (err) {
      setError(err.response?.data?.message || 'Could not save album')
    } finally {
      setSavingId(null)
    }
  }

  return (
    <section className="section">
      <div className="section-head">
        <h1>Search albums</h1>
        <p>Query the public iTunes catalog. Debounced requests hit our Spring Boot proxy with caching.</p>
      </div>

      <div className="search-bar">
        <input
          type="search"
          placeholder="Try Coldplay, Parachutes, Abbey Road…"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          autoFocus
        />
      </div>

      <ErrorBanner message={error} />
      {toast && <div className="toast">{toast}</div>}

      {!debouncedQuery.trim() && (
        <EmptyState
          title="Start typing"
          body="Album results appear as you type. Save anything that belongs in your vault."
        />
      )}

      {debouncedQuery.trim() && loading && <Spinner label="Searching iTunes…" />}

      {debouncedQuery.trim() && !loading && results.length === 0 && !error && (
        <EmptyState title="No albums found" body="Try another artist, title, or spelling." />
      )}

      <div className="album-grid">
        {results.map((album) => {
          const saved = savedIds.has(album.appleCatalogId)
          return (
            <article key={album.appleCatalogId} className="album-tile">
              <div className="art">
                {album.artworkUrl ? (
                  <img src={album.artworkUrl} alt="" loading="lazy" />
                ) : (
                  <div className="art-fallback" />
                )}
              </div>
              <div className="meta">
                <h3>{album.title}</h3>
                <p>{album.artistName}</p>
                <p className="muted">
                  {[album.genre, album.releaseDate?.slice(0, 4), album.trackCount ? `${album.trackCount} tracks` : null]
                    .filter(Boolean)
                    .join(' · ')}
                </p>
                <button
                  type="button"
                  disabled={saved || savingId === album.appleCatalogId}
                  onClick={() => saveAlbum(album)}
                >
                  {saved ? 'In library' : savingId === album.appleCatalogId ? 'Saving…' : 'Save to library'}
                </button>
              </div>
            </article>
          )
        })}
      </div>
    </section>
  )
}
