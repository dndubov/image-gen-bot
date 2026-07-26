import { useState, useEffect } from 'react'
import { getHistory } from '../api.js'

export default function HomeScreen({ user, onOpenCreate }) {
  const [recentImages, setRecentImages] = useState([])

  useEffect(() => {
    if (!user.id) return
    getHistory(user.id).then(data => setRecentImages(data.slice(0, 6))).catch(() => {})
  }, [user.id])

  return (
    <div className="px-4 pt-6 pb-4">
      {/* Header */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-ios-text tracking-tight">NeuralBrush</h1>
          <p className="text-sm text-ios-secondary mt-0.5">AI генерация изображений</p>
        </div>
        <div className="w-12 h-12 rounded-2xl bg-accent flex items-center justify-center shadow-md">
          <span className="text-2xl">🎨</span>
        </div>
      </div>

      {/* Balance */}
      <div className="bg-white rounded-2xl p-4 shadow-sm mb-4 flex items-center justify-between">
        <div>
          <p className="text-xs text-ios-secondary font-medium uppercase tracking-wide">Баланс</p>
          <p className="text-xl font-bold text-ios-text mt-1">⭐ Stars</p>
        </div>
        <button className="bg-accent-light text-accent text-sm font-semibold px-4 py-2 rounded-xl">
          Пополнить
        </button>
      </div>

      {/* Action buttons */}
      <div className="grid grid-cols-2 gap-3 mb-6">
        <button
          onClick={() => onOpenCreate('text')}
          className="bg-white rounded-2xl p-4 shadow-sm text-left active:scale-95 transition-transform"
        >
          <div className="w-10 h-10 rounded-xl bg-accent-light flex items-center justify-center mb-3">
            <span className="text-xl">✏️</span>
          </div>
          <p className="font-semibold text-ios-text text-sm leading-tight">Создать по тексту</p>
          <p className="text-xs text-ios-secondary mt-1">Опишите идею</p>
        </button>

        <button
          onClick={() => onOpenCreate('photo')}
          className="bg-white rounded-2xl p-4 shadow-sm text-left active:scale-95 transition-transform"
        >
          <div className="w-10 h-10 rounded-xl bg-purple-50 flex items-center justify-center mb-3">
            <span className="text-xl">🖼️</span>
          </div>
          <p className="font-semibold text-ios-text text-sm leading-tight">Загрузить фото</p>
          <p className="text-xs text-ios-secondary mt-1">Редактировать</p>
        </button>
      </div>

      {/* Recent works */}
      <div className="flex items-center justify-between mb-3">
        <h2 className="font-semibold text-ios-text">Последние работы</h2>
      </div>

      {recentImages.length > 0 ? (
        <div className="grid grid-cols-2 gap-2">
          {recentImages.map((img, i) => (
            <div key={i} className="aspect-square rounded-2xl overflow-hidden bg-ios-separator shadow-sm">
              <img
                src={img.imageUrl}
                alt={img.prompt}
                className="w-full h-full object-cover"
              />
            </div>
          ))}
        </div>
      ) : (
        <div className="bg-white rounded-2xl p-8 shadow-sm text-center">
          <p className="text-3xl mb-2">🎨</p>
          <p className="text-ios-secondary text-sm">Ещё нет генераций</p>
          <p className="text-ios-secondary text-xs mt-1">Создайте первое изображение</p>
        </div>
      )}
    </div>
  )
}
