"use client"

import { useEffect, useRef, useState } from "react"
import Image from "next/image"
import { ArrowRight, Camera, ImagePlus, Mic, PawPrint, SendHorizontal, Sparkles, X } from "lucide-react"

type Message =
  | { id: number; from: "bot" | "user"; kind: "text"; text: string }
  | { id: number; from: "user"; kind: "photo" }
  | { id: number; from: "bot"; kind: "analysis" }
  | { id: number; from: "bot"; kind: "typing" }

type Stage = "condition" | "photo" | "analyzing" | "done"

const conditionOptions = ["Sano", "Herido", "No estoy seguro"] as const

const analysisRows = [
  { label: "Especie", value: "Perro" },
  { label: "Tamaño", value: "Mediano" },
  { label: "Color", value: "Marrón/Blanco" },
  { label: "Collar", value: "Detectado" },
]

type Props = {
  onClose: () => void
  onContinue: (condition: string) => void
}

export function ReportChatScreen({ onClose, onContinue }: Props) {
  const [messages, setMessages] = useState<Message[]>([
    {
      id: 1,
      from: "bot",
      kind: "text",
      text: "¡Hola! Te ayudaré a reportar al animal que encontraste. ¿El animal está herido o sano?",
    },
  ])
  const [stage, setStage] = useState<Stage>("condition")
  const [condition, setCondition] = useState("Sano")
  const [draft, setDraft] = useState("")
  const nextId = useRef(2)
  const bottomRef = useRef<HTMLDivElement>(null)
  const timers = useRef<ReturnType<typeof setTimeout>[]>([])

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: "smooth", block: "end" })
  }, [messages])

  useEffect(() => {
    const pending = timers.current
    return () => pending.forEach(clearTimeout)
  }, [])

  function push(...items: Omit<Message, "id">[]) {
    setMessages((prev) => [...prev, ...items.map((m) => ({ ...m, id: nextId.current++ }) as Message)])
  }

  function botReply(item: Omit<Message, "id">, delay = 900) {
    push({ from: "bot", kind: "typing" })
    timers.current.push(
      setTimeout(() => {
        setMessages((prev) => [...prev.filter((m) => m.kind !== "typing"), { ...item, id: nextId.current++ } as Message])
      }, delay),
    )
  }

  function chooseCondition(option: string) {
    setCondition(option)
    setStage("photo")
    push({ from: "user", kind: "text", text: option === "Sano" ? "Sano, pero parece perdido." : option })
    botReply({
      from: "bot",
      kind: "text",
      text:
        option === "Herido"
          ? "Gracias por avisar, lo marcaremos como prioridad. ¿Puedes tomarle una foto para identificarlo?"
          : "¡Perfecto! Ahora sube una foto del animal para identificarlo con IA.",
    })
  }

  function uploadPhoto() {
    if (stage !== "photo") return
    setStage("analyzing")
    push({ from: "user", kind: "photo" })
    botReply({ from: "bot", kind: "text", text: "Analizando la foto con IA..." }, 700)
    timers.current.push(
      setTimeout(() => {
        botReply({ from: "bot", kind: "analysis" }, 1200)
        timers.current.push(setTimeout(() => setStage("done"), 1300))
      }, 900),
    )
  }

  function sendDraft() {
    const text = draft.trim()
    if (!text) return
    setDraft("")
    push({ from: "user", kind: "text", text })
    if (stage === "condition") {
      chooseConditionFromText(text)
    } else {
      botReply({ from: "bot", kind: "text", text: "Anotado. Lo incluiré en las notas del reporte." })
    }
  }

  function chooseConditionFromText(text: string) {
    const lower = text.toLowerCase()
    const detected = lower.includes("herid") ? "Herido" : lower.includes("sano") ? "Sano" : "No estoy seguro"
    setCondition(detected)
    setStage("photo")
    botReply({ from: "bot", kind: "text", text: "Entendido. Ahora sube una foto del animal para identificarlo con IA." })
  }

  return (
    <div className="flex h-full flex-col bg-cream">
      <header className="flex shrink-0 items-center gap-3 border-b border-sand bg-white px-4 py-3">
        <button
          type="button"
          onClick={onClose}
          aria-label="Cerrar"
          className="flex size-10 items-center justify-center rounded-full text-ink hover:bg-sand"
        >
          <X className="size-5" aria-hidden="true" />
        </button>
        <div className="flex flex-1 items-center justify-center gap-2">
          <span className="flex size-9 items-center justify-center rounded-full bg-primary text-white">
            <PawPrint className="size-4" aria-hidden="true" />
          </span>
          <div>
            <h1 className="text-base font-extrabold leading-tight text-primary-deep">Adopty Assistant</h1>
            <p className="flex items-center gap-1 text-[11px] text-calm">
              <span className="size-1.5 rounded-full bg-calm" aria-hidden="true" />
              En línea
            </p>
          </div>
        </div>
        <span className="size-10" aria-hidden="true" />
      </header>

      <div className="no-scrollbar min-h-0 flex-1 overflow-y-auto px-4 py-5" aria-live="polite">
        <ol className="flex flex-col gap-3">
          {messages.map((m) => (
            <li key={m.id} className={`flex animate-rise ${m.from === "user" ? "justify-end" : "justify-start"}`}>
              {m.kind === "text" && (
                <p
                  className={`max-w-[80%] rounded-3xl px-4 py-3 text-sm leading-relaxed shadow-sm ${
                    m.from === "user"
                      ? "rounded-br-md bg-primary-deep text-white"
                      : "rounded-bl-md bg-white text-ink ring-1 ring-sand"
                  }`}
                >
                  {m.text}
                </p>
              )}
              {m.kind === "typing" && (
                <span className="flex gap-1 rounded-3xl rounded-bl-md bg-white px-4 py-4 ring-1 ring-sand" aria-label="Escribiendo">
                  {[0, 150, 300].map((d) => (
                    <span key={d} className="size-2 animate-bounce rounded-full bg-earth/50" style={{ animationDelay: `${d}ms` }} />
                  ))}
                </span>
              )}
              {m.kind === "photo" && (
                <figure className="w-48 overflow-hidden rounded-3xl rounded-br-md bg-primary-deep p-1.5 shadow-sm">
                  <div className="relative aspect-[4/3] overflow-hidden rounded-2xl">
                    <Image src="/images/reporte.png" alt="Foto subida del perro encontrado" fill sizes="200px" className="object-cover" />
                  </div>
                  <figcaption className="px-2 py-1 text-xs text-white/90">Foto subida · Parque Kennedy</figcaption>
                </figure>
              )}
              {m.kind === "analysis" && <AnalysisCard />}
            </li>
          ))}
        </ol>

        {stage === "condition" && (
          <div className="mt-3 flex flex-wrap gap-2" role="group" aria-label="Respuestas rápidas">
            {conditionOptions.map((option) => (
              <button
                key={option}
                type="button"
                onClick={() => chooseCondition(option)}
                className="rounded-full border border-primary/40 bg-white px-4 py-2 text-sm font-semibold text-primary-deep transition-colors hover:bg-primary-soft"
              >
                {option}
              </button>
            ))}
          </div>
        )}

        {stage === "photo" && (
          <button
            type="button"
            onClick={uploadPhoto}
            className="mt-3 flex w-full items-center justify-center gap-2 rounded-2xl border-2 border-dashed border-primary/50 bg-white py-4 text-sm font-semibold text-primary-deep hover:bg-primary-soft"
          >
            <ImagePlus className="size-5" aria-hidden="true" />
            Subir foto del animal
          </button>
        )}
        <div ref={bottomRef} />
      </div>

      {stage === "done" ? (
        <div className="shrink-0 border-t border-sand bg-white px-4 pb-6 pt-3">
          <button
            type="button"
            onClick={() => onContinue(condition)}
            className="flex w-full items-center justify-center gap-2 rounded-2xl bg-gradient-to-r from-primary-deep to-primary py-4 text-base font-bold text-white shadow-lg shadow-primary/30"
          >
            Continuar a revisión
            <ArrowRight className="size-5" aria-hidden="true" />
          </button>
        </div>
      ) : (
        <form
          onSubmit={(e) => {
            e.preventDefault()
            sendDraft()
          }}
          className="shrink-0 border-t border-sand bg-white px-4 pb-6 pt-3"
        >
          <div className="flex items-center gap-2 rounded-full bg-cream px-2 py-1.5 ring-1 ring-primary/25 focus-within:ring-2 focus-within:ring-primary">
            <button
              type="button"
              onClick={uploadPhoto}
              disabled={stage !== "photo"}
              aria-label="Adjuntar foto"
              className="flex size-9 items-center justify-center rounded-full text-earth hover:bg-sand disabled:opacity-40"
            >
              <Camera className="size-5" aria-hidden="true" />
            </button>
            <label htmlFor="chat-input" className="sr-only">
              Escribe un mensaje
            </label>
            <input
              id="chat-input"
              value={draft}
              onChange={(e) => setDraft(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === "Enter" && (e.nativeEvent.isComposing || e.keyCode === 229)) e.preventDefault()
              }}
              placeholder="Escribe un mensaje..."
              className="min-w-0 flex-1 bg-transparent text-sm outline-none placeholder:text-earth/60"
            />
            <Mic className="size-5 text-earth/60" aria-hidden="true" />
            <button
              type="submit"
              aria-label="Enviar"
              className="flex size-9 items-center justify-center rounded-full bg-primary text-white"
            >
              <SendHorizontal className="size-4" aria-hidden="true" />
            </button>
          </div>
        </form>
      )}
    </div>
  )
}

function AnalysisCard() {
  return (
    <section className="w-[85%] rounded-3xl rounded-bl-md bg-white p-4 shadow-md ring-1 ring-primary/20" aria-label="Análisis IA">
      <h2 className="flex items-center gap-2 text-base font-extrabold">
        <Sparkles className="size-5 text-primary" aria-hidden="true" />
        Análisis IA
      </h2>
      <p className="mt-0.5 text-xs text-earth">Esto es lo que detecté en la foto:</p>
      <dl className="mt-3 flex flex-col gap-2">
        {analysisRows.map((row) => (
          <div key={row.label} className="flex items-center justify-between rounded-2xl bg-cream px-3 py-2 text-sm">
            <dt className="font-medium text-earth">{row.label}</dt>
            <dd className="flex items-center gap-1.5 font-bold">
              {row.value}
              <span className="rounded-full bg-primary-soft px-2 py-0.5 text-[10px] font-semibold text-primary-deep">detectado</span>
            </dd>
          </div>
        ))}
      </dl>
      <p className="mt-3 text-xs text-earth">Confianza del análisis: 94%</p>
    </section>
  )
}
