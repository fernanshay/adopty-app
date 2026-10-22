import { BatteryFull, Signal, Wifi } from "lucide-react"

export function PhoneFrame({ children }: { children: React.ReactNode }) {
  return (
    <div className="relative h-dvh w-full max-w-[400px] overflow-hidden bg-cream sm:h-[844px] sm:max-h-[calc(100dvh-3rem)] sm:rounded-[3rem] sm:border-[10px] sm:border-ink sm:shadow-2xl">
      <div
        aria-hidden="true"
        className="absolute left-1/2 top-0 z-50 hidden h-7 w-32 -translate-x-1/2 rounded-b-2xl bg-ink sm:block"
      />
      <div className="flex h-full flex-col">
        <div
          aria-hidden="true"
          className="flex h-11 shrink-0 items-center justify-between bg-cream px-7 text-sm font-semibold text-ink"
        >
          <span>9:41</span>
          <span className="flex items-center gap-1.5">
            <Signal className="size-4" />
            <Wifi className="size-4" />
            <BatteryFull className="size-5" />
          </span>
        </div>
        <div className="relative min-h-0 flex-1">{children}</div>
      </div>
    </div>
  )
}
