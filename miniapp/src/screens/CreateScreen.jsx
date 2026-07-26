import { useState } from 'react'
import { generateText, generateImage } from '../api.js'

export default function CreateScreen({ user, initialMode }) {
  const [mode, setMode] = useState(initialMode || 'text')
  const [prompt, setPrompt] = useState('')
  const [photos, setPhotos] = useState([])
  const [loading, setLoading] = useState(false)
  const [result, setResult] = useState(null)
  const [error, setError] = useState(null)

  const suggestions = [
    'Закат над горами',
    'Киберпанк город ночью',
    'Портрет в стиле аниме',
    'Абстрактное искусство',
  ]

  function handlePhotoChange(e) {
    const files = Array.from(e.target.files).slice(0, 2)
    Promise.all(files.map(f => toBase64(f))).then(setPhotos)
  }

  function toBase64(file) {
    return new Promise(resolve => {
      const reader = new FileReader()
      reader.onload = e => resolve(e.target.result)
      reader.readAsDataURL(file)
    })
  }

  async function handleGenerate() {
    if (!prompt.trim()) return
    if (!user.id) { setError('Откройте приложение через Telegram бот'); return }
    setLoading(true)
    setError(null)
    setResult(null)
    try {
      let data
      if (mode === 'text') {
        data = await generateText(user.id, prompt)
      } else {
        if (photos.length === 0) { setError('Загрузите хотя бы одно фото'); setLoading(false); return }
        data = await generateImage(user.id, prompt, photos[0])
      }
      if (data.imageUrl) setResult(data.imageUrl)
      else setError(data.error || 'Ошибка генерации')
    } catch (e) {
      setError('Ошибка сети. Попробуйте ещё раз.')
    } finally {
      setLoading(false)
    }
  }

  function reset() {
    setResult(null)
    setPrompt('')
    setPhotos([])
    setError(null)
  }

  return (
    <div className="px-4 pt-6 pb-4">
      <h1 className="text-2xl font-bold text-ios-text mb-4">Создать</h1>

      {/* Mode switcher */}
      <div className="bg-ios-separator rounded-2xl p-1 flex mb-5">
        <button
          onClick={() => { setMode('text'); reset() }}
          className={`flex-1 py-2 rounded-xl text-sm font-semibold transition-all ${
            mode === 'text' ? 'bg-white text-ios-text shadow-sm' : 'text-ios-secondary'
          }`}
        >
          ✏️ По тексту
        </button>
        <button
          onClick={() => { setMode('photo'); reset() }}
          className={`flex-1 py-2 rounded-xl text-sm font-semibold transition-all ${
            mode === 'photo' ? 'bg-white text-ios-text shadow-sm' : 'text-ios-secondary'
          }`}
        >
          🖼️ По фото
        </button>
      </div>

      {/* Result */}
      {result && (
        <div className="mb-5">
          <div className="rounded-2xl overflow-hidden shadow-sm mb-3">
            <img src={result} alt="Generated" className="w-full object-cover" />
          </div>
          <div className="flex gap-3">
            <button
              onClick={() => window.open(result, '_blank')}
              className="flex-1 bg-white border border-ios-separator text-ios-text font-semibold py-3 rounded-2xl text-sm"
            >
              Открыть
            </button>
            <button
              onClick={reset}
              className="flex-1 bg-accent text-white font-semibold py-3 rounded-2xl text-sm"
            >
              Ещё раз
            </button>
          </div>
        </div>
      )}

      {!result && (
        <>
          {/* Photo upload */}
          {mode === 'photo' && (
            <div className="mb-4">
              <label className="block">
                <div className={`border-2 border-dashed rounded-2xl p-6 text-center cursor-pointer transition-colors ${
                  photos.length > 0 ? 'border-accent bg-accent-light' : 'border-ios-separator bg-white'
                }`}>
                  {photos.length > 0 ? (
                    <div className="flex gap-2 justify-center">
                      {photos.map((p, i) => (
                        <img key={i} src={p} className="w-20 h-20 object-cover rounded-xl" />
                      ))}
                    </div>
                  ) : (
                    <>
                      <p className="text-3xl mb-2">📸</p>
                      <p className="text-sm font-semibold text-ios-text">Загрузить фото</p>
                      <p className="text-xs text-ios-secondary mt-1">1 или 2 изображения</p>
                    </>
                  )}
                </div>
                <input type="file" accept="image/*" multiple className="hidden" onChange={handlePhotoChange} />
              </label>
            </div>
          )}

          {/* Prompt input */}
          <div className="bg-white rounded-2xl shadow-sm mb-4">
            <textarea
              value={prompt}
              onChange={e => setPrompt(e.target.value)}
              placeholder={mode === 'text' ? 'Опишите что хотите создать...' : 'Опишите как изменить фото...'}
              rows={4}
              className="w-full p-4 rounded-2xl text-ios-text text-sm resize-none outline-none bg-transparent placeholder-ios-secondary"
            />
          </div>

          {/* Suggestions */}
          {mode === 'text' && !prompt && (
            <div className="mb-4">
              <p className="text-xs text-ios-secondary mb-2 font-medium">Примеры</p>
              <div className="flex flex-wrap gap-2">
                {suggestions.map(s => (
                  <button
                    key={s}
                    onClick={() => setPrompt(s)}
                    className="bg-white rounded-xl px-3 py-1.5 text-xs font-medium text-ios-text shadow-sm border border-ios-separator"
                  >
                    {s}
                  </button>
                ))}
              </div>
            </div>
          )}

          {/* Error */}
          {error && (
            <div className="bg-red-50 text-red-600 rounded-2xl px-4 py-3 text-sm mb-4">
              {error}
            </div>
          )}

          {/* Generate button */}
          <button
            onClick={handleGenerate}
            disabled={loading || !prompt.trim()}
            className={`w-full py-4 rounded-2xl font-semibold text-base transition-all ${
              loading || !prompt.trim()
                ? 'bg-ios-separator text-ios-secondary'
                : 'bg-accent text-white active:scale-95 shadow-md'
            }`}
          >
            {loading ? 'Генерирую...' : '✨ Создать'}
          </button>
        </>
      )}

      {/* Loading overlay */}
      {loading && (
        <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50">
          <div className="bg-white rounded-3xl px-8 py-8 flex flex-col items-center shadow-xl mx-6">
            <div className="w-12 h-12 border-4 border-accent border-t-transparent rounded-full animate-spin mb-4" />
            <p className="font-semibold text-ios-text">Генерирую...</p>
            <p className="text-xs text-ios-secondary mt-1">Обычно 10–30 секунд</p>
          </div>
        </div>
      )}
    </div>
  )
}
