import './globals.css'
import type { Metadata } from 'next'

export const metadata: Metadata = {
  title: 'Turnos Tarot',
  description: 'Sistema de turnos Tarot / Tarot',
}

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode
}>) {
  return (
    <html lang="es">
      <body>{children}</body>
    </html>
  )
}
