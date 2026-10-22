"use client"

import { useState } from "react"
import Image from "next/image"
import { ArrowLeft, Calendar, CheckCircle2, ChevronRight, Heart, MapPin, MessageCircle, Ruler, ShieldCheck } from "lucide-react"
import { pets } from "@/lib/pets"

export function PetProfileScreen({ petId, onBack }: { petId: string; onBack: () => void }) {
  const pet = pets.find((p) => p.id === petId) ?? pets[0]
  const [favorite, setFavorite] = useState(false)
  const [requested, setRequested] = useState(false)
  const [contacted, setContacted] = useState(false)

  const stats = [
    { label: "Edad", value: pet.age, icon: Calendar },
    { label: "Tamaño", value: pet.size, icon: Ruler },
    { label: "Salud", value: pet.health, icon: ShieldCheck },
  ]

  return (
    <div className="flex h-full flex-col">
      <div className="no-scrollbar min-h-0 flex-1 overflow-y-auto">
        <div className="relative aspect-[4/4.2] w-full overflow-hidden rounded-b-[2.5rem]">
          <Image src={pet.image || "/placeholder.svg"} alt={`Foto de ${pet.name}`} fill sizes="400px" priority className="object-cover" />
          <div className="absolute inset-x-0 top-0 flex items-center justify-between p-4">
            <button
              type="button"
              onClick={onBack}
              aria-label="Volver"
              className="flex size-11 items-center justify-center rounded-full bg-white/90 text-ink shadow backdrop-blur"
            >
              <ArrowLeft className="size-5" aria-hidden="true" />
            </button>
            <button
              type="button"
              onClick={() => setFavorite((v) => !v)}
              aria-pressed={favorite}
              aria-label={favorite ? "Quitar de favoritos" : "Agregar a favoritos"}
              className="flex size-11 items-center justify-center rounded-full bg-white/90 text-primary shadow backdrop-blur"
            >
              <Heart className={`size-5 ${favorite ? "fill-primary" : ""}`} aria-hidden="true" />
            </button>
          </div>
        </div>

        <section className="relative z-10 mx-4 -mt-14 animate-rise rounded-3xl bg-gradient-to-br from-primary-soft to-white p-5 shadow-lg shadow-primary/15 ring-1 ring-primary/15">
          <div className="flex items-center gap-4">
            <div className="flex size-16 shrink-0 items-center justify-center rounded-full bg-primary text-xl font-extrabold text-white shadow-md shadow-primary/40">
              {pet.match}%
            </div>
            <div>
              <h2 className="text-lg font-extrabold text-primary-deep">
                {pet.match}% de Match contigo
              </h2>
              <p className="text-xs text-earth">Según tu perfil de estilo de vida</p>
            </div>
          </div>
          <ul className="mt-4 flex flex-col gap-2">
            {pet.matchReasons.map((reason) => (
              <li key={reason} className="flex items-center gap-2 text-sm">
                <CheckCircle2 className="size-4 shrink-0 text-primary" aria-hidden="true" />
                {reason}
              </li>
            ))}
          </ul>
        </section>

        <div className="px-5 pb-8 pt-6">
          <h1 className="text-3xl font-extrabold tracking-tight">{pet.name}</h1>
          <p className="mt-1 flex items-center gap-1 text-sm font-medium text-primary-deep">
            <MapPin className="size-4" aria-hidden="true" />
            {pet.location}
          </p>

          <dl className="mt-5 grid grid-cols-3 gap-3">
            {stats.map(({ label, value, icon: Icon }) => (
              <div key={label} className="rounded-2xl bg-white p-3 text-center shadow-sm ring-1 ring-sand">
                <Icon className="mx-auto size-5 text-primary" aria-hidden="true" />
                <dt className="mt-1.5 text-[11px] font-medium uppercase tracking-wide text-earth">{label}</dt>
                <dd className="text-sm font-bold">{value}</dd>
              </div>
            ))}
          </dl>

          <ul className="mt-4 flex flex-wrap gap-2" aria-label="Características">
            {pet.tags.map((tag) => (
              <li key={tag} className="rounded-full bg-sand px-3 py-1 text-xs font-semibold text-earth">
                {tag}
              </li>
            ))}
          </ul>

          <h2 className="mt-6 text-lg font-bold">Conoce a {pet.name}</h2>
          <p className="mt-2 text-sm leading-relaxed text-ink/85">{pet.about}</p>

          <button
            type="button"
            className="mt-5 flex w-full items-center gap-3 rounded-2xl bg-white p-4 text-left shadow-sm ring-1 ring-sand"
          >
            <span className="flex size-11 items-center justify-center rounded-full bg-primary-soft text-sm font-bold text-primary-deep">
              {pet.rescuer.slice(0, 2).toUpperCase()}
            </span>
            <span className="flex-1">
              <span className="block text-sm font-bold">{pet.rescuer}</span>
              <span className="block text-xs text-earth">Ver perfil del rescatista</span>
            </span>
            <ChevronRight className="size-5 text-earth" aria-hidden="true" />
          </button>
        </div>
      </div>

      <div className="flex shrink-0 gap-3 border-t border-sand bg-white px-4 pb-6 pt-3">
        <button
          type="button"
          onClick={() => setContacted(true)}
          className="flex flex-1 items-center justify-center gap-2 rounded-2xl border-2 border-primary px-3 py-3.5 text-sm font-bold text-primary-deep transition-colors hover:bg-primary-soft"
        >
          <MessageCircle className="size-4" aria-hidden="true" />
          {contacted ? "Mensaje enviado" : "Contactar Rescatista"}
        </button>
        <button
          type="button"
          onClick={() => setRequested(true)}
          disabled={requested}
          className="flex flex-1 items-center justify-center gap-2 rounded-2xl bg-primary px-3 py-3.5 text-sm font-bold text-white shadow-lg shadow-primary/30 transition-colors hover:bg-primary-deep disabled:bg-calm disabled:shadow-none"
        >
          <Heart className="size-4" aria-hidden="true" />
          {requested ? "Solicitud enviada" : "Solicitar Adopción"}
        </button>
      </div>
    </div>
  )
}
