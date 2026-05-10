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
  mesa: string
  status: string
  created_at: string
  llamado_at: string | null
  atendiendo_at: string | null
}

function formatClock(date: Date) {
  return date.toLocaleTimeString('es-MX', { hour: '2-digit', minute: '2-digit' })
}

function formatCountdown(totalSeconds: number) {
  const safe = Math.max(0, totalSeconds)
  const minutes = Math.floor(safe / 60)
  const seconds = safe % 60
  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
}

function getRemainingCalledSeconds(turno: Turno | null, now: Date) {
  if (!turno?.llamado_at) return 0
  const end = new Date(turno.llamado_at).getTime() + 5 * 60 * 1000
  return Math.max(0, Math.floor((end - now.getTime()) / 1000))
}

function exportarCSV(turnos: Turno[]) {
  const estadoLabel: Record<string, string> = {
    atendido: 'Atendido',
    omitido: 'Omitido',
    en_espera: 'En espera',
    llamado: 'Llamado',
    atendiendo: 'Atendiendo',
  }

  const headers = ['Turno', 'Nombre', 'Mesa', 'Estado']
  const rows = turnos.map((t) => [
    t.folio,
    t.nombre,
    t.mesa || 'Sin mesa asignada',
    estadoLabel[t.status] || t.status,
  ])

  const csv = [headers, ...rows]
    .map((row) => row.map((cell) => `"${String(cell).replace(/"/g, '""')}"`).join(','))
    .join('\n')

  const today = new Date()
  const yyyy = today.getFullYear()
  const mm = String(today.getMonth() + 1).padStart(2, '0')
  const dd = String(today.getDate()).padStart(2, '0')
  const filename = `turnos-Isis-${yyyy}-${mm}-${dd}.csv`

  const blob = new Blob(['﻿' + csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  URL.revokeObjectURL(url)
}

export default function AdminPage() {
  const [turnos, setTurnos] = useState<Turno[]>([])
  const [now, setNow] = useState(new Date())
  const [password, setPassword] = useState('')
  const [authorized, setAuthorized] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [authLoading, setAuthLoading] = useState(false)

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
    if (!authorized) return

    cargar()

    const channel = supabase
      .channel('turnos-realtime-admin')
      .on('postgres_changes', { event: '*', schema: 'public', table: 'turnos' }, cargar)
      .subscribe()

    const backupInterval = setInterval(cargar, 8000)
    const clock = setInterval(() => setNow(new Date()), 1000)

    return () => {
      supabase.removeChannel(channel)
      clearInterval(backupInterval)
      clearInterval(clock)
    }
  }, [authorized])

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

  const countdownSeconds = useMemo(
    () => getRemainingCalledSeconds(turnoLlamado, now),
    [turnoLlamado, now]
  )

  const hayTurnoActivo = Boolean(turnoLlamado || turnoAtendiendo)

  const limpiarMensajes = () => {
    setError('')
    setSuccess('')
  }

  const handleAuth = async () => {
    limpiarMensajes()
    setAuthLoading(true)

    try {
      const res = await fetch('/api/auth', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ password }),
      })

      if (res.ok) {
        setAuthorized(true)
      } else {
        const body = await res.json()
        setError(body.error || 'Contraseña incorrecta.')
      }
    } catch {
      setError('Error de conexión al validar la contraseña.')
    } finally {
      setAuthLoading(false)
    }
  }

  const handleLlamarSiguiente = async () => {
    limpiarMensajes()

    const { error } = await supabase.rpc('llamar_siguiente_turno')

    if (error) {
      setError(`No se pudo llamar el siguiente turno: ${error.message}`)
      return
    }

    setSuccess('Se llamó el siguiente turno.')
    await cargar()
  }

  const handleIniciarAtencion = async () => {
    limpiarMensajes()

    if (!turnoLlamado) {
      setError('No hay turno llamado para iniciar atención.')
      return
    }

    const { error } = await supabase.rpc('iniciar_atencion_turno', {
      p_turno_id: turnoLlamado.id,
    })

    if (error) {
      setError(`No se pudo iniciar la atención: ${error.message}`)
      return
    }

    setSuccess('Atención iniciada correctamente.')
    await cargar()
  }

  const handleFinalizarAtencion = async () => {
    limpiarMensajes()

    if (!turnoAtendiendo) {
      setError('No hay turno en atención para finalizar.')
      return
    }

    const { error } = await supabase.rpc('finalizar_atencion_turno', {
      p_turno_id: turnoAtendiendo.id,
    })

    if (error) {
      setError(`No se pudo finalizar la atención: ${error.message}`)
      return
    }

    setSuccess('Atención finalizada correctamente.')
    await cargar()
  }

  const handlePasarTurno = async () => {
    limpiarMensajes()

    if (!turnoLlamado) {
      setError('No hay turno llamado para pasar.')
      return
    }

    const { error } = await supabase.rpc('pasar_turno', {
      p_turno_id: turnoLlamado.id,
    })

    if (error) {
      setError(`No se pudo pasar el turno: ${error.message}`)
      return
    }

    setSuccess('Turno pasado correctamente.')
    await cargar()
  }

  const handleBorrarTurnos = async () => {
    limpiarMensajes()

    const confirmacion = prompt('Escribe ELIMINAR para confirmar el borrado y exportar CSV')
    if (confirmacion !== 'ELIMINAR') {
      setError('Confirmación cancelada.')
      return
    }

    if (hayTurnoActivo) {
      setError(
        'No se pueden borrar turnos mientras exista un turno llamado o una lectura en curso.'
      )
      return
    }

    exportarCSV(turnos)

    await new Promise((resolve) => setTimeout(resolve, 600))

    const { error } = await supabase.rpc('borrar_todos_los_turnos')

    if (error) {
      setError(`No se pudieron borrar los turnos: ${error.message}`)
      return
    }

    setSuccess('CSV exportado y turnos eliminados correctamente.')
    await cargar()
  }

  if (!authorized) {
    return (
      <main className="admin-login">
        <div className="admin-login-card">
          <h1>Panel Admin</h1>
          <p>Ingresa la contraseña para administrar la cola.</p>

          <input
            className="input"
            type="password"
            placeholder="Contraseña"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && handleAuth()}
          />

          <div className="spacer-12" />

          <button className="btn btn-green" onClick={handleAuth} disabled={authLoading}>
            {authLoading ? 'Verificando...' : 'Ingresar'}
          </button>

          {error && (
            <>
              <div className="spacer-12" />
              <div className="error-box">{error}</div>
            </>
          )}
        </div>
      </main>
    )
  }

  return (
    <main className="app-shell">
      <div className="topbar">
        <div className="brand-block">
          <h1>Panel Admin</h1>
          <p>Control operativo de turnos</p>
        </div>
        <div className="clock">{formatClock(now)}</div>
      </div>

      {error && <div className="error-box">{error}</div>}
      {success && !error && <div className="success-box">{success}</div>}

      <section className="card">
        <div className="section-label">Estado actual</div>

        {turnoAtendiendo ? (
          <>
            <div className="hero-value small">Atendiendo: {turnoAtendiendo.folio}</div>
            <div className="spacer-8" />
            <div className="meta-row">
              <div className="meta-box">
                <div className="meta-title">Cliente</div>
                <div className="meta-value">{turnoAtendiendo.nombre}</div>
              </div>
              <div className="meta-box">
                <div className="meta-title">Mesa</div>
                <div className="meta-value">{turnoAtendiendo.mesa}</div>
              </div>
            </div>
          </>
        ) : (
          <div className="hero-value small">Sin atención activa</div>
        )}

        {turnoLlamado && (
          <>
            <div className="spacer-12" />
            <div className="hero-value small">Llamado: {turnoLlamado.folio}</div>
            <div className="spacer-8" />
            <div className="meta-row">
              <div className="meta-box">
                <div className="meta-title">Cliente</div>
                <div className="meta-value">{turnoLlamado.nombre}</div>
              </div>
              <div className="meta-box">
                <div className="meta-title">Mesa</div>
                <div className="meta-value">{turnoLlamado.mesa}</div>
              </div>
            </div>
            <div className="spacer-8" />
            <div className="meta-box">
              <div className="meta-title">Referencia de llamado</div>
              <div className="meta-value">{formatCountdown(countdownSeconds)}</div>
            </div>
          </>
        )}

        {!turnoAtendiendo && !turnoLlamado && (
          <div className="spacer-8" />
        )}
      </section>

      <section className="card">
        <h2>Acciones operativas</h2>

        <div className="admin-actions">
          <button
            className="btn btn-blue"
            onClick={handleLlamarSiguiente}
            disabled={!turnoLlamado && listaEspera.length === 0}
          >
            Llamar siguiente
          </button>

          <button
            className="btn btn-green"
            onClick={handleIniciarAtencion}
            disabled={!turnoLlamado}
          >
            Iniciar atención
          </button>

          <button
            className="btn btn-purple"
            onClick={handleFinalizarAtencion}
            disabled={!turnoAtendiendo}
          >
            Finalizar atención
          </button>

          <button
            className="btn btn-orange"
            onClick={handlePasarTurno}
            disabled={!turnoLlamado}
          >
            Pasar turno
          </button>
        </div>
      </section>

      <section className="card">
        <h2>Lista de espera</h2>

        {listaEspera.length === 0 && (
          <div className="muted-empty">No hay turnos en espera</div>
        )}

        <div className="grid-gap">
          {listaEspera.map((t) => (
            <div className="queue-item" key={t.id}>
              <div className="queue-top">
                <div>
                  <div className="queue-folio">{t.folio}</div>
                  <div className="queue-name">{t.nombre}</div>
                </div>
                <div className="badge badge-green">En espera</div>
              </div>
              <div className="spacer-8" />
              <div className="meta-box">
                <div className="meta-title">Mesa</div>
                <div className="meta-value">{t.mesa}</div>
              </div>
            </div>
          ))}
        </div>
      </section>

      <section className="card">
        <h2>Acciones críticas</h2>

        <button
          className="btn btn-red"
          onClick={handleBorrarTurnos}
          disabled={hayTurnoActivo}
          title={
            hayTurnoActivo
              ? 'No disponible mientras exista un turno llamado o una lectura en curso.'
              : 'Exporta CSV y elimina todos los turnos históricos'
          }
        >
          Exportar CSV y eliminar turnos
        </button>
      </section>
    </main>
  )
}
