import React, { FormEvent, useEffect, useRef, useState } from 'react'
import { Bot, LoaderCircle, MessageCircle, Send, X } from 'lucide-react'
import { useAuth } from '@/hooks/useAuth'
import { sendAgentMessage } from '@/services/api.service'

type Message = { role: 'user' | 'assistant'; text: string; mode?: 'llm' | 'fallback'; requiresConfirmation?: boolean }

const suggestions = ['Find a cardiologist', 'Show my appointments', 'How do I register?']

export const HospitalAssistant: React.FC = () => {
  const { isAuthenticated } = useAuth()
  const [open, setOpen] = useState(false)
  const [draft, setDraft] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [messages, setMessages] = useState<Message[]>([
    { role: 'assistant', text: 'Hi! I can help find doctors, check availability, show your appointments, and explain registration and booking.' },
  ])
  const conversationId = useRef(crypto.randomUUID())
  const endRef = useRef<HTMLDivElement>(null)

  useEffect(() => endRef.current?.scrollIntoView({ behavior: 'smooth' }), [messages, busy])
  if (!isAuthenticated) return null

  const send = async (value = draft) => {
    const text = value.trim()
    if (!text || busy) return
    setDraft('')
    setError('')
    setMessages((current) => [...current, { role: 'user', text }])
    setBusy(true)
    try {
      const result = await sendAgentMessage(text, conversationId.current)
      setMessages((current) => [...current, { role: 'assistant', text: result.answer, mode: result.mode, requiresConfirmation: result.requires_confirmation }])
    } catch {
      setError('I couldn’t reach the hospital assistant. Please try again in a moment.')
    } finally {
      setBusy(false)
    }
  }

  const submit = (event: FormEvent) => {
    event.preventDefault()
    void send()
  }

  return (
    <div className="fixed bottom-5 right-5 z-50 font-sans">
      {open && (
        <section aria-label="MediCare assistant" className="mb-3 flex h-[min(620px,80vh)] w-[min(390px,calc(100vw-2rem))] flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl">
          <header className="flex items-center justify-between bg-teal-800 px-4 py-3 text-white">
            <div className="flex items-center gap-3">
              <span className="rounded-xl bg-white/15 p-2"><Bot size={20} /></span>
              <div><h2 className="font-semibold">MediCare Assistant</h2><p className="text-xs text-teal-100">Hospital information and appointments</p></div>
            </div>
            <button aria-label="Close assistant" onClick={() => setOpen(false)} className="rounded-lg p-2 hover:bg-white/15"><X size={18} /></button>
          </header>
          <div aria-live="polite" className="flex-1 space-y-3 overflow-y-auto bg-slate-50 p-4">
            {messages.map((message, index) => (
              <div key={`${index}-${message.role}`} className={`max-w-[90%] whitespace-pre-wrap rounded-2xl px-3.5 py-2.5 text-sm leading-6 ${message.role === 'user' ? 'ml-auto rounded-br-sm bg-teal-800 text-white' : 'rounded-bl-sm border border-slate-200 bg-white text-slate-800'}`}>
                {message.text}
                {message.mode === 'fallback' && <span className="mt-1 block text-xs text-slate-500">Local intent matching · not generative AI</span>}
                {message.requiresConfirmation && <span className="mt-2 flex gap-2">
                  <button onClick={() => void send('CONFIRMED_APPOINTMENT_GUIDANCE')} className="rounded-lg bg-teal-800 px-3 py-1.5 text-xs font-medium text-white hover:bg-teal-900">Continue</button>
                  <button onClick={() => setMessages((current) => [...current, { role: 'user', text: 'Not now' }, { role: 'assistant', text: 'Okay. No appointment changes were made.' }])} className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs text-slate-700 hover:bg-slate-50">Not now</button>
                </span>}
              </div>
            ))}
            {messages.length === 1 && !busy && <div className="flex flex-wrap gap-2">{suggestions.map((suggestion) => <button key={suggestion} onClick={() => void send(suggestion)} className="rounded-full border border-teal-200 bg-white px-3 py-1.5 text-xs text-teal-900 hover:bg-teal-50">{suggestion}</button>)}</div>}
            {busy && <div role="status" className="flex items-center gap-2 text-sm text-slate-500"><LoaderCircle size={16} className="animate-spin" />Checking hospital information…</div>}
            {error && <div role="alert" className="rounded-lg bg-red-50 p-3 text-sm text-red-700">{error}</div>}
            <div ref={endRef} />
          </div>
          <form onSubmit={submit} className="flex items-center gap-2 border-t border-slate-200 bg-white p-3">
            <label className="sr-only" htmlFor="assistant-message">Ask the hospital assistant</label>
            <input id="assistant-message" value={draft} onChange={(event) => setDraft(event.target.value)} maxLength={2000} disabled={busy} placeholder="Ask about doctors or appointments…" className="min-w-0 flex-1 rounded-xl border border-slate-300 px-3 py-2.5 text-sm outline-none focus:border-teal-700 focus:ring-2 focus:ring-teal-100" />
            <button aria-label="Send message" disabled={busy || !draft.trim()} className="rounded-xl bg-teal-800 p-2.5 text-white hover:bg-teal-900 disabled:cursor-not-allowed disabled:opacity-50"><Send size={17} /></button>
          </form>
        </section>
      )}
      <button onClick={() => setOpen((value) => !value)} aria-expanded={open} aria-label={open ? 'Close hospital assistant' : 'Open hospital assistant'} className="ml-auto flex h-14 w-14 items-center justify-center rounded-full bg-teal-800 text-white shadow-lg transition hover:scale-105 hover:bg-teal-900 focus:outline-none focus:ring-4 focus:ring-teal-200">
        {open ? <X size={22} /> : <MessageCircle size={22} />}
      </button>
    </div>
  )
}
