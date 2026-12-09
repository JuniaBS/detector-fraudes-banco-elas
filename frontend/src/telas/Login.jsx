import { useState } from 'react'
import { post, salvarSessao } from '../api'
import { Aviso, BotaoTema, Logo } from '../componentes/Basicos'

// Usuárias criadas pelos dados iniciais do backend (README): atalho para a apresentação.
const USUARIAS_DEMO = [
  { rotulo: 'Maria · cliente', email: 'maria@bancoelas.com', senha: 'cliente123' },
  { rotulo: 'Bia · analista', email: 'analista@bancoelas.com', senha: 'analista123' },
  { rotulo: 'Admin', email: 'admin@bancoelas.com', senha: 'admin123' },
]

export default function Login({ aoEntrar }) {
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState('')
  const [campos, setCampos] = useState({})
  const [enviando, setEnviando] = useState(false)

  async function entrar(e) {
    e.preventDefault()
    setErro('')
    setCampos({})
    setEnviando(true)
    try {
      const { dados } = await post('/api/auth/login', { email: email.trim(), senha })
      salvarSessao(dados)
      aoEntrar(dados)
    } catch (falha) {
      setErro(falha.message)
      setCampos(falha.campos ?? {})
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="login">
      <div className="faixa-cores faixa-cores-fixa" aria-hidden="true" />
      <BotaoTema className="botao-tema-login" />
      <section className="login-marca">
        <Logo />
        <div>
          <h1>Seu dinheiro protegido antes de sair da conta.</h1>
          <p>
            Cada Pix passa por um modelo que reconhece golpes. Se algo parecer estranho, a gente segura a transação e
            explica o motivo.
          </p>
        </div>
        <ul className="login-destaques">
          <li>Madrugada Protegida</li>
          <li>Por que fui barrada?</li>
          <li>Botão de emergência</li>
          <li>Elô, sua assistente</li>
        </ul>
      </section>

      <section className="login-formulario">
        <form onSubmit={entrar} noValidate>
          <h2>Entrar</h2>
          <p className="texto-suave">Use seu e-mail e senha do Banco Elas.</p>

          <label className="campo">
            <span>E-mail</span>
            <input
              type="email"
              autoComplete="username"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              aria-invalid={Boolean(campos.email)}
              required
            />
            {campos.email && <small className="campo-erro">{campos.email}</small>}
          </label>

          <label className="campo">
            <span>Senha</span>
            <input
              type="password"
              autoComplete="current-password"
              value={senha}
              onChange={(e) => setSenha(e.target.value)}
              aria-invalid={Boolean(campos.senha)}
              required
            />
            {campos.senha && <small className="campo-erro">{campos.senha}</small>}
          </label>

          <Aviso>{erro}</Aviso>

          <button type="submit" className="botao botao-primario botao-largo" disabled={enviando}>
            {enviando ? 'Entrando…' : 'Entrar'}
          </button>
        </form>

        <div className="login-demo">
          <p>Acesso rápido para a demonstração</p>
          <div className="login-demo-botoes">
            {USUARIAS_DEMO.map((u) => (
              <button
                key={u.email}
                type="button"
                className="botao botao-contorno botao-pequeno"
                onClick={() => {
                  setEmail(u.email)
                  setSenha(u.senha)
                }}
              >
                {u.rotulo}
              </button>
            ))}
          </div>
        </div>
      </section>
    </div>
  )
}
