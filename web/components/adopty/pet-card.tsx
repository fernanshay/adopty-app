"use client"

import { useState } from "react"
import Image from "next/image"
import { Heart, Home, MapPin, MessageCircle, Send, Siren } from "lucide-react"
import type { Pet } from "@/lib/pets"

export function PetCard({ pet, onOpen }: { pet: Pet; onOpen: () => void }) {
  const [liked, setLiked] = useState(false)
  const [shared, setShared] = useState(false)

  return (
    <article className="overflow-hidden rounded-3xl bg-white shadow-md shadow-earth/10">
      <div className="flex items-center gap-3 px-4 py-3">
        <span className="flex size-10 items-center justify-center rounded-full bg-primary-soft text-sm font-bold uppercase text-primary-deep">
          {pet.postedBy.slice(0, 2)}
        </span>
        <div className="min-w-0 flex-1">
          <p className="truncate text-sm font-bold">{pet.postedBy}</p>
          <p className="text-xs text-earth">{pet.postedAgo}</p>
        </div>
      </div>

      <button
        type="button"
        onClick={onOpen}
        className="relative block aspect-[4/3] w-full overflow-hidden"
        aria-label={`Ver perfil de ${pet.name}`}
      >
        <Image
          src={pet.image || "/placeholder.svg"}
          alt={`${pet.name}, ${pet.species.toLowerCase()} ${pet.size.toLowerCase()}`}
          fill
          sizes="400px"
          className="object-cover transition-transform duration-500 hover:scale-105"
        />
        <span
          className={`absolute left-3 top-3 flex items-center gap-1.5 rounded-full px-3 py-1 text-xs font-bold text-white shadow ${
            pet.status === "urgente" ? "bg-urgent" : "bg-calm"
          }`}
        >
          {pet.status === "urgente" ? (
            <Siren className="size-3.5" aria-hidden="true" />
          ) : (
            <Home className="size-3.5" aria-hidden="true" />
          )}
          {pet.status === "urgente" ? "Rescate Urgente" : "En Adopción"}
        </span>
        <span className="absolute bottom-3 left-3 flex items-center gap-1 rounded-full bg-white/90 px-3 py-1 text-xs font-semibold text-ink backdrop-blur">
          <MapPin className="size-3.5 text-primary" aria-hidden="true" />
          {pet.location}
        </span>
      </button>

      <div className="px-4 pb-4 pt-3">
        <div className="flex items-baseline justify-between gap-2">
          <button type="button" onClick={onOpen} className="text-left text-lg font-extrabold hover:text-primary-deep">
            {pet.name}
          </button>
          <span className="text-xs font-medium text-earth">
            {pet.species} · {pet.size} · {pet.age}
          </span>
        </div>

        <ul className="mt-2 flex flex-wrap gap-1.5" aria-label="Características">
          {pet.tags.map((tag) => (
            <li key={tag} className="rounded-full bg-primary-soft px-3 py-1 text-xs font-semibold text-primary-deep">
              {tag}
            </li>
          ))}
        </ul>

        <p className="mt-3 text-sm leading-relaxed text-ink/85">
          <span className="font-bold text-ink">{pet.postedBy}</span> {pet.caption}
        </p>

        <div className="mt-3 flex items-center gap-5 border-t border-sand pt-3 text-sm font-semibold">
          <button
            type="button"
            onClick={() => setLiked((v) => !v)}
            aria-pressed={liked}
            aria-label={liked ? "Quitar me gusta" : "Me gusta"}
            className="flex items-center gap-1.5"
          >
            <Heart
              className={`size-5 transition-transform ${liked ? "scale-110 fill-primary text-primary" : ""}`}
              aria-hidden="true"
            />
            {pet.likes + (liked ? 1 : 0)}
          </button>
          <button type="button" onClick={onOpen} aria-label="Comentar" className="flex items-center gap-1.5">
            <MessageCircle className="size-5" aria-hidden="true" />
            {pet.comments}
          </button>
          <button
            type="button"
            onClick={() => setShared(true)}
            aria-label="Compartir"
            className="ml-auto flex items-center gap-1.5 text-earth"
          >
            <Send className="size-5" aria-hidden="true" />
            <span aria-live="polite" className="text-xs">
              {shared ? "Enlace copiado" : "Compartir"}
            </span>
          </button>
        </div>
      </div>
    </article>
  )
}
