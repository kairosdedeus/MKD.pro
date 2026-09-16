import React from 'react'
import ReactDOM from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import { Navigate, Route, Routes } from 'react-router-dom'
import { ProvedorAplicacao } from '@/app/provedores/ProvedorAplicacao'
import './index.css'

const nomeBaseRotas = ['/', './'].includes(import.meta.env.BASE_URL)
  ? undefined
  : import.meta.env.BASE_URL

function AmbienteAusente() {
  return (
    <main className="flex min-h-screen items-center justify-center bg-slate-950 px-6 text-slate-100">
      <section className="w-full max-w-xl rounded-lg border border-slate-700 bg-slate-900 p-6 shadow-xl">
        <p className="text-sm font-medium uppercase tracking-wide text-amber-300">
          Configuracao pendente
        </p>
        <h1 className="mt-3 text-2xl font-semibold">Supabase nao configurado</h1>
        <p className="mt-3 text-sm leading-6 text-slate-300">
          Configure VITE_SUPABASE_URL e VITE_SUPABASE_PUBLISHABLE_KEY (ou a variável legada VITE_SUPABASE_ANON_KEY) e rode o deploy novamente.
        </p>
      </section>
    </main>
  )
}

function renderizar(elemento: React.ReactNode) {
  ReactDOM.createRoot(document.getElementById('root')!).render(
    <React.StrictMode>{elemento}</React.StrictMode>,
  )
}

async function inicializarAplicacao() {
  const possuiChavePublica = Boolean(
    import.meta.env.VITE_SUPABASE_PUBLISHABLE_KEY ||
      import.meta.env.VITE_SUPABASE_ANON_KEY,
  )

  if (!import.meta.env.VITE_SUPABASE_URL || !possuiChavePublica) {
    const { HomePage } = await import('./pages/HomePage')

    renderizar(
      <BrowserRouter basename={nomeBaseRotas}>
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/login" element={<AmbienteAusente />} />
          <Route path="/app" element={<AmbienteAusente />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>,
    )
    return
  }

  const { default: Aplicacao } = await import('./app/Aplicacao')

  renderizar(
    <ProvedorAplicacao>
      <BrowserRouter basename={nomeBaseRotas}>
        <Aplicacao />
      </BrowserRouter>
    </ProvedorAplicacao>,
  )
}

void inicializarAplicacao()
