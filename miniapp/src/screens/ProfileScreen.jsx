import { useState, useEffect } from 'react'
import { getProfile } from '../api.js'

export default function ProfileScreen({ user }) {
  const [profile, setProfile] = useState(null)

  useEffect(() => {
    if (!user.id) return
    getProfile(user.id).then(setProfile).catch(() => {})
  }, [user.id])

  const displayName = profile?.firstName || user.firstName || 'Гость'
  const username = profile?.username || user.username || ''
  const genCount = profile?.generationsCount ?? '—'

  return (
    <div className="px-4 pt-6 pb-4">
      <h1 className="text-2xl font-bold text-ios-text mb-5">Профиль</h1>

      {/* Avatar + name */}
      <div className="bg-white rounded-2xl p-5 shadow-sm flex items-center gap-4 mb-4">
        <div className="w-16 h-16 rounded-full bg-accent flex items-center justify-center shadow">
          {user.photoUrl
            ? <img src={user.photoUrl} className="w-16 h-16 rounded-full object-cover" alt="" />
            : <span className="text-2xl font-bold text-white">{displayName[0]?.toUpperCase()}</span>
          }
        </div>
        <div>
          <p className="font-bold text-ios-text text-lg">{displayName}</p>
          {username && <p className="text-ios-secondary text-sm">@{username}</p>}
        </div>
      </div>

      {/* Stats */}
      <div className="grid grid-cols-2 gap-3 mb-4">
        <div className="bg-white rounded-2xl p-4 shadow-sm text-center">
          <p className="text-2xl font-bold text-accent">{genCount}</p>
          <p className="text-xs text-ios-secondary mt-1">Генераций</p>
        </div>
        <div className="bg-white rounded-2xl p-4 shadow-sm text-center">
          <p className="text-2xl font-bold text-ios-text">⭐</p>
          <p className="text-xs text-ios-secondary mt-1">Stars</p>
        </div>
      </div>

      {/* Top-up */}
      <div className="bg-white rounded-2xl p-4 shadow-sm mb-4">
        <p className="font-semibold text-ios-text mb-1">Пополнить баланс</p>
        <p className="text-sm text-ios-secondary mb-3">Покупайте Stars для генерации изображений</p>
        <button className="w-full bg-accent text-white font-semibold py-3 rounded-xl text-sm">
          Купить Stars ⭐
        </button>
      </div>

      {/* About */}
      <div className="bg-white rounded-2xl p-4 shadow-sm">
        <p className="font-semibold text-ios-text mb-3">О приложении</p>
        <div className="space-y-3">
          <div className="flex justify-between items-center">
            <span className="text-sm text-ios-secondary">Версия</span>
            <span className="text-sm text-ios-text font-medium">1.0.0</span>
          </div>
          <div className="h-px bg-ios-separator" />
          <div className="flex justify-between items-center">
            <span className="text-sm text-ios-secondary">Модель</span>
            <span className="text-sm text-ios-text font-medium">FLUX Schnell</span>
          </div>
        </div>
      </div>
    </div>
  )
}
