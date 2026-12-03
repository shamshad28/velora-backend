import { useEffect, useState } from 'react'

type Health = { status: string; service: string }

function App() {
  const [health, setHealth] = useState<Health | null>(null)
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    fetch('/api/health')
      .then((r) => r.json())
      .then(setHealth)
      .catch(() => setFailed(true))
  }, [])

  return (
    <main>
      <h1>Velora</h1>
      <p>Client portal for agencies and freelancers.</p>
      <div className={`status ${health ? 'ok' : failed ? 'down' : ''}`}>
        {health && `Backend connected: ${health.service} is ${health.status}`}
        {failed && 'Backend not reachable. Start it with: cd backend && mvn spring-boot:run'}
        {!health && !failed && 'Checking backend...'}
      </div>
    </main>
  )
}

export default App
