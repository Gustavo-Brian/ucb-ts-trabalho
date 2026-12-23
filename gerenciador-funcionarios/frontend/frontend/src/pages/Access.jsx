import { useState } from "react";
import { api } from "../services/api";
import { Brand, Artwork } from "../components/Brand";

export function Access({ user, onLogin, onClose, notice }) {
  const [register, setRegister] = useState(Boolean(user) || location.pathname === "/register");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState(notice);
  const [error, setError] = useState("");

  async function submit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const { username, password, setup } = Object.fromEntries(new FormData(form));
    setError("");
    setMessage("");
    if (new TextEncoder().encode(password).length > 72) {
      setError("A senha deve ter no máximo 72 bytes em UTF-8.");
      return;
    }
    setBusy(true);
    try {
      const account = await api(register ? "/auth/register" : "/auth/login", {
        method: "POST", data: { username, password }, setup,
      });
      if (!register) onLogin(account);
      else if (user) onClose("Administrador cadastrado.");
      else {
        form.reset();
        setRegister(false);
        setMessage("Conta criada. Entre com o novo usuário.");
        history.replaceState(null, "", "/login");
      }
    } catch (failure) {
      setError(failure.message);
    } finally {
      setBusy(false);
    }
  }

  return <main className="access">
    <aside className="illustration">
      <Brand />
      <Artwork />
      <div><p className="eyebrow">Teste de Software · UCB</p>
        <h2>Gestão de<br/>funcionários</h2>
      </div>
    </aside>
    <section className="access-form">
      <form onSubmit={submit}>
        <p className="eyebrow">Acesso administrativo</p>
        <h1>{register ? (user ? "Novo administrador" : "Primeiro acesso") : "Entrar"}</h1>
        {message && <p role="status">{message}</p>}
        <label>Usuário
          <input name="username" required autoComplete="username" pattern="[A-Za-z0-9._\-]{3,40}"
            title="Use de 3 a 40 letras sem acento, números, ponto, hífen ou sublinhado." maxLength="40" />
        </label>
        <label>Senha
          <input name="password" type="password" required minLength="12" maxLength="72"
            autoComplete={register ? "new-password" : "current-password"} />
        </label>
        {register && <small>Use pelo menos 12 caracteres e no máximo 72 bytes.</small>}
        {register && !user && <label>Chave de configuração
          <input name="setup" type="password" required autoComplete="off" minLength="32" />
        </label>}
        {error && <p role="alert">{error}</p>}
        <button className="primary wide" disabled={busy}>{busy ? "Aguarde…" : register ? "Cadastrar conta" : "Entrar"}</button>
        {user ? <button type="button" onClick={() => onClose("")} disabled={busy}>Cancelar</button>
          : <a href={register ? "/login" : "/register"}>{register ? "Voltar ao login" : "Configurar primeiro acesso"}</a>}
      </form>
    </section>
  </main>;
}
