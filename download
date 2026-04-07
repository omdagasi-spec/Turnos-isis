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
  status: 'en_espera' | 'llamado' | 'atendiendo' | 'atendido' | 'omitido'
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

export default function AdminPage() {
  const [turnos, setTurnos] = useState<Turno[]>([])
  const [now, setNow] = useState(new Date())
  const [password, setPassword] = useState('')
  const [authorized, setAuthorized] = useState(false)

  const ADMIN_PASSWORD = 'IsisTemp2026!'

  const cargar = async () => {
    const { data, error } = await supabase
      .from('turnos')
      .select('*')
      .order('created_at', { ascending: true })

    if (!error) setTurnos((data as Turno[]) || [])
  }

  useEffect(() => {
    if (!authorized) return
    cargar()
    const interval = setInterval(cargar, 3000)
    const clock = setInterval(() => setNow(new Date()), 1000)
    return () => {
      clearInterval(interval)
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

  const handleLlamarSiguiente = async () => {
    const { error } = await supabase.rpc('llamar_siguiente_turno')
    if (error) alert(error.message)
    await cargar()
  }

  const handleIniciarAtencion = async () => {
    if (!turnoLlamado) return
    const { error } = await supabase.rpc('iniciar_atencion_turno', {
      p_turno_id: turnoLlamado.id,
    })
    if (error) alert(error.message)
    await cargar()
  }

  const handleFinalizarAtencion = async () => {
    if (!turnoAtendiendo) return
    const { error } = await supabase.rpc('finalizar_atencion_turno', {
      p_turno_id: turnoAtendiendo.id,
    })
    if (error) alert(error.message)
    await cargar()
  }

  const handlePasarTurno = async () => {
    if (!turnoLlamado) return
    const { error } = await supabase.rpc('pasar_turno', {
      p_turno_id: turnoLlamado.id,
    })
    if (error) alert(error.message)
    await cargar()
  }

  const handleBorrarTurnos = async () => {
    const confirmacion = prompt('Escribe ELIMINAR para confirmar')
    if (confirmacion !== 'ELIMINAR') return

    const { error } = await supabase.rpc('borrar_todos_los_turnos')
    if (error) alert(error.message)
    await cargar()
  }

  if (!authorized) {
    return (
      <main style={{ minHeight: '100vh', padding: 16, maxWidth: 420, margin: '0 auto' }}>
        <h1>Panel Admin</h1>
        <input
          type="password"
          placeholder="Contraseña"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          style={{ width: '100%', padding: 14, marginBottom: 12, borderRadius: 12, border: 'none' }}
        />
        <button
          onClick={() => {
            if (password === ADMIN_PASSWORD) setAuthorized(true)
            else alert('Contraseña incorrecta')
          }}
          style={{ width: '100%', padding: 16, borderRadius: 12, border: 'none', background: '#22c55e', color: 'white', fontWeight: 'bold' }}
        >
          Ingresar
        </button>
      </main>
    )
  }

  return (
    <main style={{ minHeight: '100vh', padding: 16, maxWidth: 420, margin: '0 auto' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 20 }}>
        <h1 style={{ margin: 0, fontSize: 28 }}>Panel Admin</h1>
        <div style={{ background: '#1e293b', padding: '10px 12px', borderRadius: 12, fontWeight: 'bold' }}>
          {formatClock(now)}
        </div>
      </div>

      <div style={{ background: '#111827', padding: 16, borderRadius: 16, marginBottom: 16 }}>
        <div style={{ opacity: 0.8, marginBottom: 8 }}>Estado actual</div>
        <div style={{ fontSize: 24, fontWeight: 'bold' }}>
          {turnoAtendiendo
            ? `Atendiendo: ${turnoAtendiendo.folio}`
            : turnoLlamado
            ? `Llamado: ${turnoLlamado.folio}`
            : 'No hay turno activo'}
        </div>
      </div>

      <div style={{ display: 'grid', gap: 10, marginBottom: 16 }}>
        <button
          onClick={handleLlamarSiguiente}
          style={{ width: '100%', padding: 16, borderRadius: 12, border: 'none', background: '#2563eb', color: 'white', fontWeight: 'bold' }}
        >
          Llamar siguiente
        </button>

        <button
          onClick={handleIniciarAtencion}
          style={{ width: '100%', padding: 16, borderRadius: 12, border: 'none', background: '#22c55e', color: 'white', fontWeight: 'bold' }}
        >
          Iniciar atención
        </button>

        <button
          onClick={handleFinalizarAtencion}
          style={{ width: '100%', padding: 16, borderRadius: 12, border: 'none', background: '#7c3aed', color: 'white', fontWeight: 'bold' }}
        >
          Finalizar atención
        </button>

        <button
          onClick={handlePasarTurno}
          style={{ width: '100%', padding: 16, borderRadius: 12, border: 'none', background: '#f59e0b', color: 'white', fontWeight: 'bold' }}
        >
          Pasar turno
        </button>
      </div>

      <div style={{ background: '#111827', padding: 16, borderRadius: 16, marginBottom: 16 }}>
        <h2 style={{ marginTop: 0 }}>Lista de espera</h2>
        {listaEspera.length === 0 && <div>No hay turnos en espera</div>}
        {listaEspera.map((t) => (
          <div key={t.id} style={{ background: '#1e293b', padding: 14, borderRadius: 12, marginBottom: 10 }}>
            <div style={{ fontWeight: 'bold' }}>{t.folio}</div>
            <div>{t.nombre}</div>
          </div>
        ))}
      </div>

      <div style={{ background: '#3f1d1d', padding: 16, borderRadius: 16 }}>
        <h2 style={{ marginTop: 0 }}>Acciones críticas</h2>
        <button
          onClick={handleBorrarTurnos}
          style={{ width: '100%', padding: 16, borderRadius: 12, border: 'none', background: '#dc2626', color: 'white', fontWeight: 'bold' }}
        >
          Borrar turnos
        </button>
      </div>
    </main>
  )
}
