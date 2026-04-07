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

export default function HomePage() {
  const [nombre, setNombre] = useState('')
  const [folio, setFolio] = useState<string | null>(null)
  const [turnos, setTurnos] = useState<Turno[]>([])
  const [loading, setLoading] = useState(false)
  const [now, setNow] = useState(new Date())

  const cargar = async () => {
    const { data, error } = await supabase
      .from('turnos')
      .select('*')
      .order('created_at', { ascending: true })

    if (!error) setTurnos((data as Turno[]) || [])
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
    if (!nombre.trim()) {
      alert('El nombre es obligatorio')
      return
    }

    setLoading(true)

    const { data, error } = await supabase.rpc('crear_turno', {
      p_nombre: nombre.trim(),
    })

    setLoading(false)

    if (error) {
      alert(error.message)
      return
    }

    setFolio(data.folio)
    setNombre('')
    await cargar()

    setTimeout(() => {
      setFolio(null)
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

  return (
    <main
      style={{
        minHeight: '100vh',
        padding: 16,
        maxWidth: 420,
        margin: '0 auto',
      }}
    >
      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          marginBottom: 20,
        }}
      >
        <h1 style={{ margin: 0, fontSize: 28 }}>Turnos Isis</h1>
        <div
          style={{
            background: '#1e293b',
            padding: '10px 12px',
            borderRadius: 12,
            fontWeight: 'bold',
          }}
        >
          {formatClock(now)}
        </div>
      </div>

      <div
        style={{
          background: '#111827',
          padding: 16,
          borderRadius: 16,
          marginBottom: 16,
        }}
      >
        <h2 style={{ marginTop: 0 }}>Toma tu turno</h2>

        <input
          placeholder="Nombre"
          value={nombre}
          onChange={(e) => setNombre(e.target.value)}
          style={{
            width: '100%',
            padding: 14,
            marginBottom: 12,
            borderRadius: 12,
            border: 'none',
          }}
        />

        <button
          onClick={handleTomarTurno}
          disabled={loading}
          style={{
            width: '100%',
            padding: 16,
            borderRadius: 12,
            border: 'none',
            background: '#22c55e',
            color: 'white',
            fontWeight: 'bold',
          }}
        >
          {loading ? 'Generando...' : 'Tomar turno'}
        </button>
      </div>

      {folio && (
        <div
          style={{
            background: '#1e293b',
            padding: 18,
            borderRadius: 16,
            marginBottom: 16,
            textAlign: 'center',
          }}
        >
          <div>Tu turno es</div>
          <div style={{ fontSize: 42, fontWeight: 'bold', color: '#22c55e' }}>
            {folio}
          </div>
        </div>
      )}

      <div
        style={{
          background: '#111827',
          padding: 16,
          borderRadius: 16,
          marginBottom: 16,
        }}
      >
        <div style={{ marginBottom: 8, opacity: 0.8 }}>Estado actual</div>
        <div style={{ fontSize: 24, fontWeight: 'bold', color: '#22c55e' }}>
          {turnoAtendiendo ? 'Lectura en curso' : 'No hay lectura en curso'}
        </div>
      </div>

      <div
        style={{
          background: '#111827',
          padding: 16,
          borderRadius: 16,
          marginBottom: 16,
        }}
      >
        <div style={{ marginBottom: 8, opacity: 0.8 }}>Turno llamado</div>
        <div style={{ fontSize: 28, fontWeight: 'bold' }}>
          {turnoLlamado ? turnoLlamado.folio : 'Sin turno llamado'}
        </div>
      </div>

      <div
        style={{
          background: '#111827',
          padding: 16,
          borderRadius: 16,
        }}
      >
        <h2 style={{ marginTop: 0 }}>Lista de espera</h2>

        {listaEspera.length === 0 && <div>No hay turnos en espera</div>}

        {listaEspera.map((t) => (
          <div
            key={t.id}
            style={{
              background: '#1e293b',
              padding: 14,
              borderRadius: 12,
              marginBottom: 10,
            }}
          >
            <div style={{ fontWeight: 'bold' }}>{t.folio}</div>
            <div>{t.nombre}</div>
            <div style={{ fontSize: 13, opacity: 0.8, marginTop: 4 }}>
              En espera
            </div>
          </div>
        ))}
      </div>
    </main>
  )
}
