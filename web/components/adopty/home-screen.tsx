"use client"

import { useState } from "react"
import { Bell, MapPin, PawPrint, Search } from "lucide-react"
import { pets } from "@/lib/pets"
import { PetCard } from "./pet-card"

const filters = ["Todos", "Perros", "Gatos", "Urgente"] as const
type Filter = (typeof filters)[number]

export function HomeScreen({ onOpenPet }: { onOpenPet: (id: string) => void }) {
  const [filter, setFilter] = useState<Filter>("Todos")
  const [query, setQuery] = useState("")

  const visible = pets.filter((pet) => {
    const matchesFilter =
      filter === "Todos" ||
      (filter === "Perros" && pet.species === "Perro") ||
      (filter === "Gatos" && pet.species === "Gato") ||
      (filter === "Urgente" && pet.status === "urgente")
    const q = query.trim().toLowerCase()
    const matchesQuery =
      !q || [pet.name, pet.location, ...pet.tags].some((value) => value.toLowerCase().includes(q))
    return matchesFilter && matchesQuery
  })

  return (
    <div className="no-scrollbar h-full overflow-y-auto">
      <header className="sticky top-0 z-20 bg-cream/95 px-5 pb-3 pt-2 backdrop-blur">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2.5">
            <span className="flex size-10 items-center justify-center rounded-full bg-primary text-white shadow-md shadow-primary/30">
              <PawPrint className="size-5" aria-hidden="true" />
            </span>
            <div>
              <p className="text-xl font-extrabold leading-none tracking-tight">Adopty</p>
              <p className="mt-1 flex items-center gap-1 text-xs font-medium text-earth">
                <MapPin className="size-3.5 text-primary" aria-hidden="true" />
                Lima, Perú
              </p>
            </div>
          </div>
          <button
            type="button"
            aria-label="Notificaciones (3 nuevas)"
            className="relative flex size-11 items-center justify-center rounded-2xl bg-primary-soft text-primary"
          >
            <Bell className="size-5" aria-hidden="true" />
            <span className="absolute right-2.5 top-2.5 size-2 rounded-full bg-urgent ring-2 ring-primary-soft" />
          </button>
        </div>

        <label className="mt-4 flex items-center gap-2 rounded-2xl bg-white px-4 py-3 shadow-sm ring-1 ring-sand focus-within:ring-2 focus-within:ring-primary">
          <Search className="size-5 text-earth/70" aria-hidden="true" />
          <span className="sr-only">Buscar mascotas</span>
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Busca por nombre, distrito o rasgo"
            className="w-full bg-transparent text-sm outline-none placeholder:text-earth/60"
          />
        </label>

        <div className="no-scrollbar -mx-5 mt-3 flex gap-2 overflow-x-auto px-5" role="group" aria-label="Filtros">
          {filters.map((f) => (
            <button
              key={f}
              type="button"
              onClick={() => setFilter(f)}
              aria-pressed={filter === f}
              className={`shrink-0 rounded-full px-4 py-1.5 text-sm font-semibold transition-colors ${
                filter === f ? "bg-primary text-white shadow-sm" : "bg-white text-earth ring-1 ring-sand"
              }`}
            >
              {f}
            </button>
          ))}
        </div>
      </header>

      <section aria-label="Mascotas cerca de ti" className="flex flex-col gap-5 px-4 pb-6 pt-2">
        {visible.map((pet) => (
          <PetCard key={pet.id} pet={pet} onOpen={() => onOpenPet(pet.id)} />
        ))}
        {visible.length === 0 && (
          <p className="rounded-3xl bg-white p-8 text-center text-sm text-earth shadow-sm">
            No encontramos mascotas con ese criterio. Prueba otro filtro.
          </p>
        )}
      </section>
    </div>
  )
}
