"use client"

import { useState } from "react"
import { BottomNav, type Tab } from "./bottom-nav"
import { HomeScreen } from "./home-screen"
import { MapScreen } from "./map-screen"
import { MessagesScreen } from "./messages-screen"
import { PetProfileScreen } from "./pet-profile-screen"
import { ProfileScreen } from "./profile-screen"
import { ReportChatScreen } from "./report-chat-screen"
import { ReportReviewScreen, type AiAnalysis } from "./report-review-screen"

type Screen = Tab | "pet" | "report-chat" | "report-review"

const defaultAnalysis: AiAnalysis = {
  especie: "Perro",
  tamano: "Mediano",
  color: "Marrón/Blanco",
  condicion: "Sano",
  collar: "Sí, collar marrón",
}

export function AdoptyApp() {
  const [screen, setScreen] = useState<Screen>("home")
  const [lastTab, setLastTab] = useState<Tab>("home")
  const [petId, setPetId] = useState<string>("canela")
  const [analysis, setAnalysis] = useState<AiAnalysis>(defaultAnalysis)

  function goToTab(tab: Tab) {
    setLastTab(tab)
    setScreen(tab)
  }

  function openPet(id: string) {
    setPetId(id)
    setScreen("pet")
  }

  const showNav = screen === "home" || screen === "map" || screen === "messages" || screen === "profile"

  return (
    <div className="flex h-full flex-col">
      <div className="relative min-h-0 flex-1">
        {screen === "home" && <HomeScreen onOpenPet={openPet} />}
        {screen === "map" && <MapScreen />}
        {screen === "messages" && <MessagesScreen />}
        {screen === "profile" && <ProfileScreen />}
        {screen === "pet" && <PetProfileScreen petId={petId} onBack={() => setScreen(lastTab)} />}
        {screen === "report-chat" && (
          <ReportChatScreen
            onClose={() => setScreen(lastTab)}
            onContinue={(condition) => {
              setAnalysis({ ...defaultAnalysis, condicion: condition })
              setScreen("report-review")
            }}
          />
        )}
        {screen === "report-review" && (
          <ReportReviewScreen
            initialAnalysis={analysis}
            onBack={() => setScreen("report-chat")}
            onViewMap={() => goToTab("map")}
          />
        )}
      </div>
      {showNav && <BottomNav active={screen as Tab} onChange={goToTab} onCreate={() => setScreen("report-chat")} />}
    </div>
  )
}
