import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.jsx'
import { aplicarTema, temaSalvo } from './tema.js'

// Aplica o tema antes de desenhar a tela, para não piscar.
aplicarTema(temaSalvo())

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
