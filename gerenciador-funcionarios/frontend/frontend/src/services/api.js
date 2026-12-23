const messages = {
  400: "Verifique os campos e tente novamente.",
  401: "Usuário ou senha inválidos.",
  403: "Ação não autorizada. Confira seu acesso.",
  404: "O registro não existe mais. Atualize a lista.",
  409: "Registro duplicado ou alterado. Confira os dados e atualize a lista.",
};

export async function api(path, { method = "GET", data, setup, signal } = {}) {
  const headers = { Accept: "application/json" };
  if (method !== "GET") {
    const csrf = await api("/auth/csrf");
    headers["X-XSRF-TOKEN"] = csrf.token;
    if (setup) headers["X-Setup-Key"] = setup;
    if (data) headers["Content-Type"] = "application/json";
  }
  let response;
  try {
    response = await fetch(path, {
      method, headers, body: JSON.stringify(data), signal: AbortSignal.any([...(signal ? [signal] : []), AbortSignal.timeout(15000)]),
    });
  } catch (error) {
    if (error.name === "AbortError") throw error;
    throw new Error("Sem conexão com o servidor. Tente novamente.", { cause: error });
  }
  if (!response.ok) {
    const error = new Error(messages[response.status] ?? "Servidor indisponível. Tente novamente.");
    error.status = response.status;
    if (response.status === 401 && path !== "/auth/login" && path !== "/auth/me") {
      window.dispatchEvent(new Event("session-ended"));
    }
    throw error;
  }
  if (response.status === 204) return null;
  return response.json();
}
