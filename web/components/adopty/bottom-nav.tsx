import { Home, Map, MessageCircle, Plus, User } from "lucide-react"

export type Tab = "home" | "map" | "messages" | "profile"

const leftTabs = [
  { id: "home", label: "Inicio", icon: Home },
  { id: "map", label: "Mapa", icon: Map },
] as const

const rightTabs = [
  { id: "messages", label: "Mensajes", icon: MessageCircle },
  { id: "profile", label: "Perfil", icon: User },
] as const

type Props = {
  active: Tab
  onChange: (tab: Tab) => void
  onCreate: () => void
}

export function BottomNav({ active, onChange, onCreate }: Props) {
  function renderTab({ id, label, icon: Icon }: (typeof leftTabs)[number] | (typeof rightTabs)[number]) {
    const isActive = active === id
    return (
      <li key={id} className="flex-1">
        <button
          type="button"
          onClick={() => onChange(id)}
          aria-current={isActive ? "page" : undefined}
          className={`flex w-full flex-col items-center gap-1 py-2 text-[11px] font-semibold transition-colors ${
            isActive ? "text-primary" : "text-earth/70 hover:text-earth"
          }`}
        >
          <Icon className="size-6" strokeWidth={isActive ? 2.4 : 1.8} aria-hidden="true" />
          {label}
        </button>
      </li>
    )
  }

  return (
    <nav aria-label="Navegación principal" className="relative z-30 shrink-0 border-t border-sand bg-white px-2 pb-5 pt-1">
      <ul className="flex items-end">
        {leftTabs.map(renderTab)}
        <li className="flex flex-1 justify-center">
          <button
            type="button"
            onClick={onCreate}
            aria-label="Crear reporte con IA"
            className="-mt-7 flex size-16 items-center justify-center rounded-full bg-primary text-white shadow-lg shadow-primary/40 ring-4 ring-white transition-transform hover:scale-105 active:scale-95"
          >
            <Plus className="size-8" strokeWidth={2.5} aria-hidden="true" />
          </button>
        </li>
        {rightTabs.map(renderTab)}
      </ul>
    </nav>
  )
}
