import { AdoptyApp } from "@/components/adopty/adopty-app"
import { PhoneFrame } from "@/components/adopty/phone-frame"

export default function Page() {
  return (
    <main className="flex min-h-dvh items-center justify-center sm:p-6">
      <h1 className="sr-only">Adopty — prototipo de app móvil</h1>
      <PhoneFrame>
        <AdoptyApp />
      </PhoneFrame>
    </main>
  )
}
