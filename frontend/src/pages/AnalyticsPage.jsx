import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Line,
  LineChart,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import api from '../api/client'
import { EmptyState, ErrorBanner, Spinner } from '../components/States'

const COLORS = ['#c45c26', '#1f4b3a', '#2b6cb0', '#b08900', '#6b3fa0', '#0f766e', '#9a3412', '#334155']

export default function AnalyticsPage() {
  const [analytics, setAnalytics] = useState(null)
  const [insights, setInsights] = useState(null)
  const [loading, setLoading] = useState(true)
  const [insightLoading, setInsightLoading] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    let cancelled = false
    async function load() {
      setLoading(true)
      setError('')
      try {
        const { data } = await api.get('/api/analytics')
        if (!cancelled) setAnalytics(data)
      } catch (err) {
        if (!cancelled) setError(err.response?.data?.message || 'Failed to load analytics')
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    load()
    return () => {
      cancelled = true
    }
  }, [])

  async function loadInsights() {
    setInsightLoading(true)
    setError('')
    try {
      const { data } = await api.get('/api/insights')
      setInsights(data)
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to generate insights')
    } finally {
      setInsightLoading(false)
    }
  }

  useEffect(() => {
    if (analytics && analytics.totalAlbums > 0) {
      loadInsights()
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [analytics?.totalAlbums])

  if (loading) return <Spinner label="Crunching your library…" />

  if (!analytics || analytics.totalAlbums === 0) {
    return (
      <section className="section">
        <div className="section-head">
          <h1>Analytics</h1>
          <p>Charts and AI taste insights appear once your library has albums.</p>
        </div>
        <EmptyState
          title="Nothing to chart yet"
          body="Save a few albums, then come back for genre mix, eras, and recommendations."
          action={
            <Link to="/search" className="text-link">
              Search albums
            </Link>
          }
        />
      </section>
    )
  }

  const genreData = analytics.albumsByGenre || []
  const artistData = (analytics.albumsByArtist || []).map((d) => ({ name: d.name, count: d.count }))
  const yearData = (analytics.releasesByYear || []).map((d) => ({ year: String(d.year), count: d.count }))
  const histData = (analytics.trackCountHistogram || []).map((d) => ({ range: d.range, count: d.count }))
  const ratingData = (analytics.ratingDistribution || []).map((d) => ({
    rating: `${d.rating}★`,
    count: d.count,
  }))

  return (
    <section className="section">
      <div className="section-head">
        <h1>Analytics</h1>
        <p>
          {analytics.totalAlbums} albums
          {analytics.averageRating != null ? ` · avg rating ${analytics.averageRating.toFixed(1)}` : ''}
        </p>
      </div>

      <ErrorBanner message={error} />

      <div className="insight-panel">
        <div className="insight-head">
          <h2>AI taste summary</h2>
          <button type="button" className="ghost-btn" onClick={loadInsights} disabled={insightLoading}>
            {insightLoading ? 'Generating…' : 'Refresh'}
          </button>
        </div>
        {insightLoading && !insights && <Spinner label="Analyzing your vault…" />}
        {insights && (
          <>
            <p className="insight-summary">{insights.summary}</p>
            <ul className="insight-list">
              {insights.highlights?.map((h) => (
                <li key={h}>{h}</li>
              ))}
            </ul>
            {insights.recommendations?.length > 0 && (
              <>
                <h3>Recommended next listens</h3>
                <ul className="insight-list recs">
                  {insights.recommendations.map((r) => (
                    <li key={r}>{r}</li>
                  ))}
                </ul>
              </>
            )}
          </>
        )}
      </div>

      <div className="chart-grid">
        <div className="chart-card">
          <h3>Albums by genre</h3>
          <p className="chart-sub">Donut</p>
          <div className="chart-wrap">
            <ResponsiveContainer width="100%" height={260}>
              <PieChart>
                <Pie data={genreData} dataKey="count" nameKey="name" innerRadius={55} outerRadius={95} paddingAngle={2}>
                  {genreData.map((_, i) => (
                    <Cell key={i} fill={COLORS[i % COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip />
              </PieChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="chart-card">
          <h3>Top artists</h3>
          <p className="chart-sub">Horizontal bar</p>
          <div className="chart-wrap">
            <ResponsiveContainer width="100%" height={260}>
              <BarChart data={artistData} layout="vertical" margin={{ left: 24, right: 12 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#d6d0c4" />
                <XAxis type="number" allowDecimals={false} />
                <YAxis type="category" dataKey="name" width={90} tick={{ fontSize: 11 }} />
                <Tooltip />
                <Bar dataKey="count" fill="#1f4b3a" radius={[0, 4, 4, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="chart-card">
          <h3>Releases by year</h3>
          <p className="chart-sub">Line</p>
          <div className="chart-wrap">
            <ResponsiveContainer width="100%" height={260}>
              <LineChart data={yearData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#d6d0c4" />
                <XAxis dataKey="year" tick={{ fontSize: 11 }} />
                <YAxis allowDecimals={false} />
                <Tooltip />
                <Line type="monotone" dataKey="count" stroke="#c45c26" strokeWidth={2.5} dot={{ r: 3 }} />
              </LineChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="chart-card">
          <h3>Track count distribution</h3>
          <p className="chart-sub">Histogram</p>
          <div className="chart-wrap">
            <ResponsiveContainer width="100%" height={260}>
              <BarChart data={histData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#d6d0c4" />
                <XAxis dataKey="range" />
                <YAxis allowDecimals={false} />
                <Tooltip />
                <Bar dataKey="count" fill="#2b6cb0" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        {ratingData.length > 0 && (
          <div className="chart-card wide">
            <h3>Rating distribution</h3>
            <p className="chart-sub">Bar</p>
            <div className="chart-wrap">
              <ResponsiveContainer width="100%" height={260}>
                <BarChart data={ratingData}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#d6d0c4" />
                  <XAxis dataKey="rating" />
                  <YAxis allowDecimals={false} />
                  <Tooltip />
                  <Bar dataKey="count" fill="#b08900" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>
        )}
      </div>
    </section>
  )
}
