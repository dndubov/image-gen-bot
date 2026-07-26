import { useState } from 'react'
import HomeScreen from './screens/HomeScreen.jsx'
import CreateScreen from './screens/CreateScreen.jsx'
import HistoryScreen from './screens/HistoryScreen.jsx'
import ProfileScreen from './screens/ProfileScreen.jsx'
import BottomNav from './components/BottomNav.jsx'

const tg = window.Telegram?.WebApp
const tgUser = tg?.initDataUnsafe?.user || {}

export default function App() {
  const [tab, setTab] = useState('home')
  const [createMode, setCreateMode] = useState('text')

  const user = {
    id: tgUser.id || 0,
    firstName: tgUser.first_name || 'Гость',
    username: tgUser.username || '',
    photoUrl: tgUser.photo_url || null,
  }

  function openCreate(mode) {
    setCreateMode(mode)
    setTab('create')
  }

  return (
    <div className="flex flex-col min-h-screen bg-ios-bg">
      <div className="flex-1 overflow-y-auto pb-20">
        {tab === 'home'    && <HomeScreen user={user} onOpenCreate={openCreate} />}
        {tab === 'create'  && <CreateScreen user={user} initialMode={createMode} />}
        {tab === 'history' && <HistoryScreen user={user} />}
        {tab === 'profile' && <ProfileScreen user={user} />}
      </div>
      <BottomNav tab={tab} onTab={setTab} />
    </div>
  )
}
