'use client'

import { useEffect, useMemo, useState } from 'react'
import { createClient } from '@supabase/supabase-js'

const supabase = createClient(
  process.env.NEXT_PUBLIC_SUPABASE_URL!,
  process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY!
)

type Turno = {
  id: number
  folio: string
  nombre: string
  status: string
  created_at: string
  llamado_at: string | null
  atendiendo_at: string | null
}

function formatClock(date: Date) {
  return date.toLocaleTimeString('es-MX', {
    hour: '2-digit',
    minute: '2-digit',
  })
}

function formatDuration(minutes: number) {
  if (minutes <= 0) return 'Ahora'
  if (minutes < 60) return `${minutes} min`
  const h = Math.floor(minutes / 60)
  const m = minutes % 60
  return m === 0 ? `${h} h` : `${h} h ${m} min`
}

function formatEstimatedTime(now: Date, minutes: number) {
  const d = new Date(now.getTime() + minutes * 60000)
  return d.toLocaleTimeString('es-MX', {
    hour: '2-digit',
    minute: '2-digit',
  })
}

export default function HomePage() {
  const [nombre, setNombre] = useState('')
  const [ticket, setTicket] = useState<string | null>(null)
  const [turnos, setTurnos] = useState<Turno[]>([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [now, setNow] = useState(new Date())

  const cargar = async () => {
    const { data, error } = await supabase
      .from('turnos')
      .select('*')
      .order('created_at', { ascending: true })

    if (error) {
      setError(`No se pudieron cargar los turnos: ${error.message}`)
      return
    }

    setTurnos((data as Turno[]) || [])
  }

  useEffect(() => {
    cargar()

    const interval = setInterval(cargar, 3000)
    const clock = setInterval(() => setNow(new Date()), 1000)

    return () => {
      clearInterval(interval)
      clearInterval(clock)
    }
  }, [])

  const handleTomarTurno = async () => {
    setError('')
    setSuccess('')

    if (!nombre.trim()) {
      setError('El nombre es obligatorio.')
      return
    }

    setLoading(true)

    const { data, error } = await supabase.rpc('crear_turno', {
      p_nombre: nombre.trim(),
    })

    setLoading(false)

    if (error) {
      setError(`No se pudo crear el turno: ${error.message}`)
      return
    }

    const folioCreado =
      Array.isArray(data) ? data?.[0]?.folio : (data as { folio?: string })?.folio

    if (!folioCreado) {
      setError('El turno se creó, pero no se pudo leer el folio devuelto.')
      await cargar()
      return
    }

    setTicket(folioCreado)
    setSuccess('Turno generado correctamente.')
    setNombre('')
    await cargar()

    setTimeout(() => {
      setTicket(null)
    }, 10000)
  }

  const turnoLlamado = useMemo(
    () => turnos.find((t) => t.status === 'llamado') || null,
    [turnos]
  )

  const turnoAtendiendo = useMemo(
    () => turnos.find((t) => t.status === 'atendiendo') || null,
    [turnos]
  )

  const listaEspera = useMemo(
    () => turnos.filter((t) => t.status === 'en_espera'),
    [turnos]
  )

  const estimateMinutes = (index: number) => {
    const baseAttending = turnoAtendiendo ? 30 : 0
    const baseCalled = turnoLlamado ? 5 : 0
    return baseAttending + baseCalled + index * 30
  }

  return (
    <main className="app-shell">
      <div className="topbar">
        <div className="brand-block">
          <h1>Turnos Isis</h1>
          <p>Sistema de turnos</p>
        </div>

        <div className="clock">{formatClock(now)}</div>
      </div>

      {error && <div className="error-box">{error}</div>}
      {success && !error && <div className="success-box">{success}</div>}

      <section className="card">
        <h2>Toma tu turno</h2>

        <input
          className="input"
          placeholder="Nombre"
          value={nombre}
          onChange={(e) => setNombre(e.target.value)}
        />

        <div className="spacer-12" />

        <button className="btn btn-green" onClick={handleTomarTurno} disabled={loading}>
          {loading ? 'Generando...' : 'Tomar turno'}
        </button>
      </section>

      {ticket && (
        <section className="card ticket-box">
          <div className="section-label">Tu turno es</div>
          <div className="ticket">{ticket}</div>
        </section>
      )}

      <section className="card">
        <div className="section-label">Estado actual</div>
        <div className="hero-value">
          {turnoAtendiendo ? 'Lectura en curso' : 'No hay lectura en curso'}
        </div>
      </section>

      <section className="card">
        <div className="section-label">Turno llamado</div>
        <div className="hero-value small">
          {turnoLlamado ? `${turnoLlamado.folio} - ${turnoLlamado.nombre}` : 'Sin turno llamado'}
        </div>
      </section>

      <section className="card">
        <h2>Lista de espera</h2>

        {listaEspera.length === 0 && (
          <div className="muted-empty">No hay turnos en espera</div>
        )}

        <div className="grid-gap">
          {listaEspera.map((t, index) => {
            const mins = estimateMinutes(index)
            return (
              <div className="queue-item" key={t.id}>
                <div className="queue-top">
                  <div>
                    <div className="queue-folio">{t.folio}</div>
                    <div className="queue-name">{t.nombre}</div>
                  </div>

                  <div className="badge badge-green">En espera</div>
                </div>

                <div className="meta-row">
                  <div className="meta-box">
                    <div className="meta-title">Espera aproximada</div>
                    <div className="meta-value">{formatDuration(mins)}</div>
                  </div>

                  <div className="meta-box">
                    <div className="meta-title">Hora estimada</div>
                    <div className="meta-value">{formatEstimatedTime(now, mins)}</div>
                  </div>
                </div>
              </div>
            )
          })}
        </div>
      </section>

      <section className="card">
        <h2>Diagnóstico de lectura</h2>

        {turnos.length === 0 && (
          <div className="muted-empty">La app no está leyendo registros.</div>
        )}

        <div className="grid-gap">
          {turnos.map((t) => (
            <div className="queue-item" key={t.id}>
              <div className="queue-folio">{t.folio}</div>
              <div className="queue-name">{t.nombre}</div>
              <div className="meta-row">
                <div className="meta-box">
                  <div className="meta-title">Status real</div>
                  <div className="meta-value">{String(t.status)}</div>
                </div>
                <div className="meta-box">
                  <div className="meta-title">ID</div>
                  <div className="meta-value">{t.id}</div>
                </div>
              </div>
            </div>
          ))}
        </div>
      </section>
    </main>
  )
}
