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

function formatCountdown(totalSeconds: number) {
  const safe = Math.max(0, totalSeconds)
  const minutes = Math.floor(safe / 60)
  const seconds = safe % 60
  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
}

function getRemainingCalledSeconds(turno: Turno | null, now: Date) {
  if (!turno?.llamado_at) return 0
  const start = new Date(turno.llamado_at).getTime()
  const end = start + 5 * 60 * 1000
  return Math.max(0, Math.floor((end - now.getTime()) / 1000))
}

export default function AdminPage() {
  const [turnos, setTurnos] = useState<Turno[]>([])
  const [now, setNow] = useState(new Date())
  const [password, setPassword] = useState('')
  const [authorized, setAuthorized] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  const ADMIN_PASSWORD = 'IsisTemp2026!'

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
      .on(
        'postgres_changes',
        { event: '*', schema: 'public', table: 'turnos' },
        async () => {
          await cargar()
        }
      )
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

  const handleLlamarSiguiente = async () => {
    limpiarMensajes()

    if (hayTurnoActivo) {
      setError(
        'No se puede llamar al siguiente mientras exista un turno llamado o una lectura en curso.'
      )
      return
    }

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

  const confirmacion = prompt('Escribe ELIMINAR para confirmar')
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

  const idsResult = await supabase.from('turnos').select('id')

  if (idsResult.error) {
    setError(`No se pudieron leer los turnos para borrado: ${idsResult.error.message}`)
    return
  }

  const ids = (idsResult.data || []).map((row) => row.id)

  if (ids.length === 0) {
    setSuccess('No hay turnos para borrar.')
    await cargar()
    return
  }

  const deleteResult = await supabase.from('turnos').delete().in('id', ids)

  if (deleteResult.error) {
    setError(`No se pudieron borrar los turnos: ${deleteResult.error.message}`)
    return
  }

  setSuccess('Todos los turnos fueron eliminados.')
  await cargar()
}

    const idsResult = await supabase.from('turnos').select('id')

    if (idsResult.error) {
      setError(`No se pudieron leer los turnos para borrado: ${idsResult.error.message}`)
      return
    }

    const ids = (idsResult.data || []).map((row) => row.id)

    if (ids.length === 0) {
      setSuccess('No hay turnos para borrar.')
      await cargar()
      return
    }

    const deleteResult = await supabase.from('turnos').delete().in('id', ids)

    if (deleteResult.error) {
      setError(`No se pudieron borrar los turnos: ${deleteResult.error.message}`)
      return
    }

    setSuccess('Todos los turnos fueron eliminados.')
    await cargar()
  }

  if (!authorized) {
    return (
      <main className="admin-login">
        <div className="admin-login-card">
          <h1>Panel Admin</h1>
          <p>Ingresa la contraseña temporal para administrar la cola.</p>

          <input
            className="input"
            type="password"
            placeholder="Contraseña"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />

          <div className="spacer-12" />

          <button
            className="btn btn-green"
            onClick={() => {
              if (password === ADMIN_PASSWORD) {
                setAuthorized(true)
                setError('')
              } else {
                setError('Contraseña incorrecta.')
              }
            }}
          >
            Ingresar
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

        <div className="hero-value small">
          {turnoAtendiendo
            ? `Atendiendo: ${turnoAtendiendo.folio} - ${turnoAtendiendo.nombre}`
            : turnoLlamado
            ? `Llamado: ${turnoLlamado.folio} - ${turnoLlamado.nombre}`
            : 'No hay turno activo'}
        </div>

        {turnoLlamado && (
          <>
            <div className="spacer-12" />
            <div className="meta-box">
              <div className="meta-title">Referencia de llamado</div>
              <div className="meta-value">{formatCountdown(countdownSeconds)}</div>
            </div>
          </>
        )}
      </section>

      <section className="card">
        <h2>Acciones operativas</h2>

        <div className="admin-actions">
          <button
            className="btn btn-blue"
            onClick={handleLlamarSiguiente}
            disabled={hayTurnoActivo}
            title={
              hayTurnoActivo
                ? 'No disponible mientras exista un turno llamado o una lectura en curso.'
                : 'Llamar siguiente'
            }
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
              : 'Borrar turnos'
          }
        >
          Borrar turnos
        </button>
      </section>
    </main>
  )
}
