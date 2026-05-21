const BASE = '/api'

export async function fetchSessions() {
  const res = await fetch(`${BASE}/sessions`)
  return res.json()
}

export async function fetchSession(id: string) {
  const res = await fetch(`${BASE}/sessions/${id}`)
  return res.json()
}

export async function fetchSessionSource(id: string) {
  const res = await fetch(`${BASE}/sessions/${id}/source`)
  return res.json()
}

export async function fetchDoc(id: string) {
  const res = await fetch(`${BASE}/docs/${id}`)
  return res.json()
}
