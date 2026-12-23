import { useEffect, useState } from "react";
import { Brand } from "./components/Brand";
import { Access } from "./pages/Access";
import GestaoFuncionarios from "./pages/funcionarios/GestaoFuncionarios";
import { api } from "./services/api";

export default function App() {
  const [user, setUser] = useState(undefined);
  const [register, setRegister] = useState(false);
  const [notice, setNotice] = useState("");
  const [error, setError] = useState("");

  function changeUser(next, message = "") {
    history.replaceState(null, "", next ? "/gestao-funcionarios" : "/login");
    setRegister(false);
    setError("");
    setNotice(message);
    setUser(next);
  }

  useEffect(() => {
    const request = new AbortController();
    function expired() { changeUser(null, "Sessão encerrada. Entre novamente."); }
    window.addEventListener("session-ended", expired);
    api("/auth/me", { signal: request.signal }).then(account => {
      if (!request.signal.aborted) changeUser(account);
    }).catch(failure => {
      if (request.signal.aborted) return;
      if (failure.status !== 401) setNotice(failure.message);
      if (location.pathname !== "/register") history.replaceState(null, "", "/login");
      setUser(null);
    });
    return () => {
      request.abort();
      window.removeEventListener("session-ended", expired);
    };
  }, []);

  async function logout() {
    try {
      await api("/auth/logout", { method: "POST" });
      changeUser(null);
    } catch (failure) {
      setError(failure.message);
    }
  }

  if (user === undefined) return <main className="loading" role="status">Carregando…</main>;
  if (!user || register) return <Access user={user} notice={notice} onLogin={changeUser}
    onClose={message => { setRegister(false); setNotice(message); }} />;

  return <>
    <header><div className="container nav">
      <Brand />
      <nav aria-label="Conta">
        <strong>{user.username}</strong>
        {user.role === "ROLE_ADMIN_ROOT" && <button onClick={() => { setNotice(""); setRegister(true); }}>Novo administrador</button>}
        <button onClick={logout}>Sair ↗</button>
      </nav>
    </div></header>
    <main className="container">
      {error && <p role="alert">{error}</p>}
      <GestaoFuncionarios notice={notice} />
    </main>
    <footer className="container">Universidade Católica de Brasília · Teste de Software</footer>
  </>;
}
