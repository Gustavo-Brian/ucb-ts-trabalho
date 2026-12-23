import { afterEach, expect, test, vi } from "vitest";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import App from "./App";
import GestaoFuncionarios from "./pages/funcionarios/GestaoFuncionarios";
import { api } from "./services/api";

vi.mock("./services/api", () => ({ api: vi.fn() }));

const pessoa = { id: 7, nome: "Lia Sol", matricula: "007", cargo: "Analista", ativo: true, version: 2 };
const failure = status => Object.assign(new Error("Falha de teste"), { status });

afterEach(() => {
  api.mockReset();
  vi.restoreAllMocks();
  history.replaceState(null, "", "/");
});

test("failed login permits retry and an ordinary admin cannot see registration", async () => {
  api.mockRejectedValueOnce(failure(401)).mockRejectedValueOnce(failure(401))
    .mockResolvedValueOnce({ username: "admin", role: "ROLE_ADMIN" }).mockResolvedValueOnce([]);
  render(<App />);
  const user = userEvent.setup();
  await user.type(await screen.findByLabelText("Usuário"), "admin");
  await user.type(screen.getByLabelText("Senha"), "synthetic-lab-input");
  const button = screen.getByRole("button", { name: "Entrar" });
  await user.click(button);
  expect(await screen.findByRole("alert")).toHaveTextContent("Falha de teste");
  expect(button).toBeEnabled();
  await user.click(button);
  expect(await screen.findByText("Nenhum funcionário cadastrado")).toBeVisible();
  expect(screen.queryByText("Novo administrador")).toBeNull();
  expect(api.mock.calls.filter(([path]) => path === "/auth/login")).toHaveLength(2);
});

test("list failure is recoverable", async () => {
  api.mockRejectedValueOnce(failure(503)).mockResolvedValueOnce([pessoa]);
  render(<GestaoFuncionarios />);
  expect(screen.getByText("Carregando funcionários…")).toBeVisible();
  await userEvent.click(await screen.findByText(/Atualizar lista/));
  expect(await screen.findByText("Ativo")).toBeVisible();
  expect(screen.queryByRole("alert")).toBeNull();
});

test("deactivation sends the current version and shows the saved state", async () => {
  vi.spyOn(window, "confirm").mockReturnValue(true);
  api.mockResolvedValueOnce([pessoa]).mockResolvedValueOnce({ ...pessoa, ativo: false, version: 3 });
  render(<GestaoFuncionarios />);
  await userEvent.click(await screen.findByRole("button", { name: "Inativar Lia Sol" }));
  expect(api).toHaveBeenLastCalledWith("/api/funcionarios/7", {
    method: "PUT", data: { nome: "Lia Sol", matricula: "007", cargo: "Analista", ativo: false, version: 2 },
  });
  expect(await screen.findByText("Inativo")).toBeVisible();
  expect(screen.getByRole("button", { name: "Inativar Lia Sol" })).toBeDisabled();
});

test("canceling deactivation makes no write", async () => {
  vi.spyOn(window, "confirm").mockReturnValue(false);
  api.mockResolvedValueOnce([pessoa]);
  render(<GestaoFuncionarios />);
  await userEvent.click(await screen.findByRole("button", { name: "Inativar Lia Sol" }));
  expect(api).toHaveBeenCalledTimes(1);
});

test("stale edit keeps the original number and entered values", async () => {
  api.mockResolvedValueOnce([pessoa]).mockRejectedValueOnce(failure(409));
  render(<GestaoFuncionarios />);
  const user = userEvent.setup();
  await user.click(await screen.findByRole("button", { name: "Editar Lia Sol" }));
  const input = screen.getByLabelText("Cargo");
  await user.type(input, " sênior");
  await user.click(screen.getByText("Salvar alterações"));
  await waitFor(() => expect(screen.getByRole("alert")).toBeVisible());
  expect(input).toHaveValue("Analista sênior");
  expect(screen.getByLabelText("Matrícula")).toHaveAttribute("readonly");
  expect(screen.getByLabelText("Matrícula")).toHaveValue("007");
});
