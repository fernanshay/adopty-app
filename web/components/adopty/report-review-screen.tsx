"use client"

import { useState } from "react"
import Image from "next/image"
import { ArrowLeft, Check, CheckCircle2, LocateFixed, MapPin, Pencil, Send, Sparkles } from "lucide-react"

export type AiAnalysis = {
  especie: string
  tamano: string
  color: string
  condicion: string
  collar: string
}

const fieldLabels: Record<keyof AiAnalysis, string> = {
  especie: "Especie",
  tamano: "Tamaño",
  color: "Color",
  condicion: "Condición",
  collar: "Collar",
}

const urgencyOptions = [
  { id: "baja", label: "Baja", hint: "A salvo" },
  { id: "media", label: "Media", hint: "Monitorear" },
  { id: "urgente", label: "Urgente", hint: "En peligro" },
] as const

type Props = {
  initialAnalysis: AiAnalysis
  onBack: () => void
  onViewMap: () => void
}

export function ReportReviewScreen({ initialAnalysis, onBack, onViewMap }: Props) {
  const [fields, setFields] = useState(initialAnalysis)
  const [editing, setEditing] = useState<keyof AiAnalysis | null>(null)
  const [urgency, setUrgency] = useState<(typeof urgencyOptions)[number]["id"]>(
    initialAnalysis.condicion === "Herido" ? "urgente" : "media",
  )
  const [notes, setNotes] = useState("")
  const [published, setPublished] = useState(false)

  if (published) {
    return (
      <div className="flex h-full flex-col items-center justify-center px-8 text-center">
        <span className="flex size-20 animate-rise items-center justify-center rounded-full bg-primary text-white shadow-lg shadow-primary/40">
          <CheckCircle2 className="size-10" aria-hidden="true" />
        </span>
        <h1 className="mt-6 text-2xl font-extrabold">¡Reporte publicado!</h1>
        <p className="mt-2 text-sm leading-relaxed text-earth">
          Avisamos a 12 rescatistas cerca del Parque Kennedy. Te notificaremos cuando alguien responda.
        </p>
        <button
          type="button"
          onClick={onViewMap}
          className="mt-8 w-full rounded-2xl bg-primary py-4 font-bold text-white shadow-lg shadow-primary/30"
        >
          Ver en el mapa
        </button>
      </div>
    )
  }

  return (
    <div className="flex h-full flex-col">
      <header className="flex shrink-0 items-center gap-3 border-b border-sand bg-white px-4 py-3">
        <button
          type="button"
          onClick={onBack}
          aria-label="Volver al asistente"
          className="flex size-10 items-center justify-center rounded-full hover:bg-sand"
        >
          <ArrowLeft className="size-5" aria-hidden="true" />
        </button>
        <h1 className="flex-1 text-center text-lg font-extrabold text-primary-deep">Revisión de Reporte</h1>
        <span className="size-10" aria-hidden="true" />
      </header>

      <div className="no-scrollbar min-h-0 flex-1 overflow-y-auto px-4 pb-6 pt-4">
        <div className="relative aspect-[16/10] overflow-hidden rounded-3xl shadow-md">
          <Image src="/images/reporte.png" alt="Foto del perro reportado" fill sizes="400px" className="object-cover" />
        </div>

        <section className="mt-5 rounded-3xl bg-white p-5 shadow-md shadow-earth/10" aria-labelledby="ai-title">
          <div className="flex items-center justify-between">
            <h2 id="ai-title" className="flex items-center gap-2 text-lg font-extrabold">
              <Sparkles className="size-5 text-primary" aria-hidden="true" />
              Datos detectados por IA
            </h2>
          </div>
          <p className="mt-1 text-xs text-earth">Toca el lápiz para corregir cualquier dato.</p>

          <ul className="mt-4 flex flex-col gap-2.5">
            {(Object.keys(fieldLabels) as (keyof AiAnalysis)[]).map((key) => (
              <li key={key} className="flex items-center gap-3 rounded-2xl bg-cream px-4 py-2.5 ring-1 ring-sand">
                <span className="w-20 shrink-0 text-xs font-semibold uppercase tracking-wide text-earth">
                  {fieldLabels[key]}
                </span>
                {editing === key ? (
                  <input
                    autoFocus
                    aria-label={fieldLabels[key]}
                    value={fields[key]}
                    onChange={(e) => setFields((f) => ({ ...f, [key]: e.target.value }))}
                    onKeyDown={(e) => {
                      if (e.key === "Enter" && !e.nativeEvent.isComposing && e.keyCode !== 229) setEditing(null)
                    }}
                    className="min-w-0 flex-1 rounded-lg bg-white px-2 py-1 text-sm font-bold outline-none ring-2 ring-primary"
                  />
                ) : (
                  <span className="flex-1 text-sm font-bold">{fields[key]}</span>
                )}
                <button
                  type="button"
                  onClick={() => setEditing(editing === key ? null : key)}
                  aria-label={editing === key ? `Guardar ${fieldLabels[key]}` : `Editar ${fieldLabels[key]}`}
                  className="flex size-8 items-center justify-center rounded-full text-primary-deep hover:bg-primary-soft"
                >
                  {editing === key ? <Check className="size-4" aria-hidden="true" /> : <Pencil className="size-4" aria-hidden="true" />}
                </button>
              </li>
            ))}
          </ul>
        </section>

        <h2 className="mb-2 mt-6 px-1 text-sm font-bold">Ubicación detectada</h2>
        <div className="relative h-36 overflow-hidden rounded-3xl shadow-md ring-1 ring-sand">
          <Image src="/images/mapa-lima.png" alt="" fill sizes="400px" className="object-cover object-center" />
          <span className="absolute left-1/2 top-[38%] flex size-9 -translate-x-1/2 -translate-y-1/2 items-center justify-center rounded-full bg-primary text-white shadow-lg ring-4 ring-white">
            <MapPin className="size-4" aria-hidden="true" />
          </span>
          <div className="absolute inset-x-3 bottom-3 flex items-center gap-3 rounded-2xl bg-white/95 px-3 py-2 shadow backdrop-blur">
            <MapPin className="size-5 shrink-0 text-primary" aria-hidden="true" />
            <div className="min-w-0 flex-1">
              <p className="truncate text-sm font-bold">Parque Kennedy, Miraflores</p>
              <p className="text-xs text-earth">Aprox. hace 5 min</p>
            </div>
            <Pencil className="size-4 text-primary-deep" aria-hidden="true" />
          </div>
        </div>
        <button
          type="button"
          className="mt-3 flex w-full items-center justify-center gap-2 rounded-2xl border border-earth/30 bg-white py-3 text-sm font-semibold"
        >
          <LocateFixed className="size-4" aria-hidden="true" />
          Usar ubicación actual
        </button>

        <label htmlFor="notes" className="mb-2 mt-6 block px-1 text-sm font-bold">
          Notas adicionales
        </label>
        <textarea
          id="notes"
          value={notes}
          onChange={(e) => setNotes(e.target.value)}
          rows={3}
          placeholder="Ej. Cojea un poco, se deja acercar, corría hacia la avenida..."
          className="w-full resize-none rounded-3xl bg-white p-4 text-sm shadow-sm outline-none ring-1 ring-sand placeholder:text-earth/60 focus:ring-2 focus:ring-primary"
        />

        <fieldset className="mt-6">
          <legend className="mb-2 px-1 text-sm font-bold">Nivel de urgencia</legend>
          <div className="grid grid-cols-3 gap-2">
            {urgencyOptions.map((opt) => (
              <button
                key={opt.id}
                type="button"
                onClick={() => setUrgency(opt.id)}
                aria-pressed={urgency === opt.id}
                className={`rounded-2xl border-2 px-2 py-3 text-center transition-colors ${
                  urgency === opt.id ? "border-primary bg-primary-soft" : "border-sand bg-white"
                }`}
              >
                <span className="block text-sm font-bold">{opt.label}</span>
                <span className="block text-xs text-earth">{opt.hint}</span>
              </button>
            ))}
          </div>
        </fieldset>
      </div>

      <div className="shrink-0 border-t border-sand bg-white px-4 pb-6 pt-3">
        <button
          type="button"
          onClick={() => setPublished(true)}
          className="flex w-full items-center justify-center gap-2 rounded-2xl bg-gradient-to-r from-primary-deep to-primary py-4 text-lg font-bold text-white shadow-lg shadow-primary/30 transition-transform active:scale-[0.98]"
        >
          Publicar Reporte
          <Send className="size-5" aria-hidden="true" />
        </button>
      </div>
    </div>
  )
}
