import { useState, useEffect } from 'react'
import { getHistory } from '../api.js'

export default function HistoryScreen({ user }) {
  const [images, setImages] = useState([])
  const [loading, setLoading] = useState(true)
  const [selected, setSelected] = useState(null)

  useEffect(() => {
    if (!user.id) { setLoading(false); return }
    getHistory(user.id)
      .then(setImages)
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [user.id])

  return (
    <div className="px-4 pt-6 pb-4">
      <h1 className="text-2xl font-bold text-ios-text mb-4">История</h1>

      {loading && (
        <div className="flex justify-center py-12">
          <div className="w-8 h-8 border-3 border-accent border-t-transparent rounded-full animate-spin" />
        </div>
      )}

      {!loading && images.length === 0 && (
        <div className="bg-white rounded-2xl p-10 shadow-sm text-center">
          <p className="text-5xl mb-3">🎨</p>
          <p className="font-semibold text-ios-text">Пока пусто</p>
          <p className="text-sm text-ios-secondary mt-1">Создайте первое изображение</p>
        </div>
      )}

      {images.length > 0 && (
        <div className="grid grid-cols-2 gap-2">
          {images.map((img, i) => (
            <button
              key={i}
              onClick={() => setSelected(img)}
              className="aspect-square rounded-2xl overflow-hidden bg-ios-separator shadow-sm active:opacity-80 transition-opacity"
            >
              <img src={img.imageUrl} alt={img.prompt} className="w-full h-full object-cover" />
            </button>
          ))}
        </div>
      )}

      {/* Image detail modal */}
      {selected && (
        <div
          className="fixed inset-0 bg-black/60 flex items-end z-50 pb-safe"
          onClick={() => setSelected(null)}
        >
          <div
            className="bg-white w-full rounded-t-3xl overflow-hidden"
            onClick={e => e.stopPropagation()}
          >
            <div className="w-10 h-1 bg-ios-separator rounded-full mx-auto mt-3 mb-4" />
            <img src={selected.imageUrl} alt={selected.prompt} className="w-full max-h-72 object-cover" />
            <div className="px-5 py-4">
              <p className="text-sm text-ios-text font-medium">{selected.prompt}</p>
              <p className="text-xs text-ios-secondary mt-1">
                {new Date(selected.createdAt).toLocaleString('ru')}
              </p>
              <button
                onClick={() => window.open(selected.imageUrl, '_blank')}
                className="mt-3 w-full bg-accent text-white font-semibold py-3 rounded-2xl text-sm"
              >
                Открыть оригинал
              </button>
              <button
                onClick={() => setSelected(null)}
                className="mt-2 w-full text-ios-secondary py-2 text-sm"
              >
                Закрыть
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
