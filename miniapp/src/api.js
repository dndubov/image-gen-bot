const BASE = ''

export async function generateText(chatId, prompt) {
  const res = await fetch(`${BASE}/api/generate`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ chatId, prompt, type: 'text' }),
  })
  if (!res.ok) throw new Error(`HTTP ${res.status}`)
  return res.json()
}

export async function generateImage(chatId, prompt, imageBase64) {
  const res = await fetch(`${BASE}/api/generate`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ chatId, prompt, type: 'image', imageBase64 }),
  })
  if (!res.ok) throw new Error(`HTTP ${res.status}`)
  return res.json()
}

export async function getHistory(chatId) {
  const res = await fetch(`${BASE}/api/history?chatId=${chatId}`)
  if (!res.ok) throw new Error(`HTTP ${res.status}`)
  return res.json()
}

export async function getProfile(chatId) {
  const res = await fetch(`${BASE}/api/profile?chatId=${chatId}`)
  if (!res.ok) throw new Error(`HTTP ${res.status}`)
  return res.json()
}
