import type { Metadata, Viewport } from "next"
import { Plus_Jakarta_Sans } from "next/font/google"
import "./globals.css"

const jakarta = Plus_Jakarta_Sans({
  subsets: ["latin"],
  variable: "--font-jakarta",
})

export const metadata: Metadata = {
  title: "Adopty — Rescate y adopción de mascotas",
  description:
    "Prototipo interactivo de Adopty: adopta, reporta animales perdidos con ayuda de IA y encuentra rescates cerca de ti en Lima, Perú.",
}

export const viewport: Viewport = {
  themeColor: "#f97316",
  width: "device-width",
  initialScale: 1,
}

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="es" className={jakarta.variable}>
      <body className="font-sans">{children}</body>
    </html>
  )
}
