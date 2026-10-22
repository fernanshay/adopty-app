export type Urgency = "baja" | "media" | "urgente"

export type Pet = {
  id: string
  name: string
  species: "Perro" | "Gato"
  image: string
  age: string
  size: string
  health: string
  tags: string[]
  status: "adopcion" | "urgente"
  location: string
  postedBy: string
  postedAgo: string
  caption: string
  likes: number
  comments: number
  match: number
  matchReasons: string[]
  about: string
  rescuer: string
}

export const pets: Pet[] = [
  {
    id: "buddy",
    name: "Buddy",
    species: "Perro",
    image: "/images/buddy.png",
    age: "3 años",
    size: "Mediano",
    health: "Vacunado",
    tags: ["Amigable", "Activo"],
    status: "adopcion",
    location: "Miraflores, Lima",
    postedBy: "patitas_miraflores",
    postedAgo: "hace 2 horas",
    caption:
      "Buddy ama los paseos por el malecón y jugar con la pelota. Busca una familia con energía para acompañarlo.",
    likes: 248,
    comments: 34,
    match: 87,
    matchReasons: ["Le encantan las caminatas largas", "Se lleva bien con otros perros", "Ideal para casa con patio"],
    about:
      "Buddy fue rescatado de la Costa Verde hace tres meses. Es juguetón, aprende rápido y camina muy bien con correa. Necesita al menos dos paseos diarios.",
    rescuer: "Patitas Miraflores",
  },
  {
    id: "luna",
    name: "Luna",
    species: "Gato",
    image: "/images/luna.png",
    age: "2 años",
    size: "Pequeña",
    health: "Esterilizada",
    tags: ["Tranquila", "Departamento"],
    status: "adopcion",
    location: "Barranco, Lima",
    postedBy: "gatitos_barranco",
    postedAgo: "hace 5 horas",
    caption: "Luna es la reina de las siestas al sol. Perfecta para departamento y personas que trabajan desde casa.",
    likes: 312,
    comments: 21,
    match: 95,
    matchReasons: ["Ideal para vivir en departamento", "Independiente y cariñosa", "Su energía encaja con tu rutina"],
    about:
      "Luna llegó al refugio con sus hermanitos. Es serena, usa su arenero perfectamente y disfruta de las caricias por las tardes.",
    rescuer: "Gatitos Barranco",
  },
  {
    id: "canela",
    name: "Canela",
    species: "Perro",
    image: "/images/canela.png",
    age: "2 años",
    size: "Mediano",
    health: "Vacunada",
    tags: ["Cariñosa", "Niños", "Educada"],
    status: "adopcion",
    location: "San Isidro, Lima",
    postedBy: "albergue_san_isidro",
    postedAgo: "hace 1 día",
    caption: "Canela es pura dulzura. Se porta increíble con niños y ya sabe sentarse y dar la pata.",
    likes: 521,
    comments: 67,
    match: 92,
    matchReasons: ["Su energía se ajusta a tu perfil", "Se lleva muy bien con niños", "Perfecta para departamento"],
    about:
      "Canela es un alma tranquila que disfruta de una buena siesta en el sofá. Fue encontrada cerca del Parque El Olivar y rápidamente se ganó el cariño del equipo. Al principio es tímida, pero cuando te conoce es tu mejor amiga.",
    rescuer: "Albergue San Isidro",
  },
  {
    id: "rocky",
    name: "Rocky",
    species: "Perro",
    image: "/images/rocky.png",
    age: "4 meses",
    size: "Pequeño",
    health: "Patita herida",
    tags: ["Cachorro", "Necesita hogar temporal"],
    status: "urgente",
    location: "Surquillo, Lima",
    postedBy: "rescate_lima",
    postedAgo: "hace 30 min",
    caption: "Encontramos a Rocky solo en la calle con una patita lastimada. Necesita hogar temporal urgente.",
    likes: 189,
    comments: 48,
    match: 78,
    matchReasons: ["Necesita cuidados en casa", "Ideal si trabajas remoto", "Se adapta rápido"],
    about:
      "Rocky ya fue atendido por el veterinario y su patita se recupera bien. Necesita un hogar temporal tranquilo por dos semanas mientras encontramos a su familia definitiva.",
    rescuer: "Rescate Lima",
  },
]

export type MapReport = {
  id: string
  name: string
  image: string
  urgency: Urgency
  description: string
  distance: string
  time: string
  top: string
  left: string
}

export const mapReports: MapReport[] = [
  {
    id: "r1",
    name: "Perro marrón con collar",
    image: "/images/reporte.png",
    urgency: "media",
    description: "Visto en el Parque Kennedy. Sano pero parece perdido.",
    distance: "350 m",
    time: "hace 12 min",
    top: "38%",
    left: "58%",
  },
  {
    id: "r2",
    name: "Cachorro herido",
    image: "/images/rocky.png",
    urgency: "urgente",
    description: "Cojea de la pata delantera. Cerca a Av. Angamos.",
    distance: "1.2 km",
    time: "hace 30 min",
    top: "58%",
    left: "30%",
  },
  {
    id: "r3",
    name: "Gata gris tranquila",
    image: "/images/luna.png",
    urgency: "baja",
    description: "Se deja acariciar. Duerme en la entrada de un edificio.",
    distance: "2.4 km",
    time: "hace 2 horas",
    top: "24%",
    left: "36%",
  },
]

export const urgencyStyles: Record<Urgency, { label: string; className: string }> = {
  baja: { label: "Baja", className: "bg-green-100 text-calm" },
  media: { label: "Media", className: "bg-amber-100 text-amber-800" },
  urgente: { label: "Urgente", className: "bg-red-100 text-urgent" },
}
