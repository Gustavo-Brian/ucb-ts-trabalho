import { expect, test, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { TabelaFuncionarios } from "./TabelaFuncionarios.jsx";

test("an active API record exposes an enabled action for the correct employee", async () => {
  const inativar = vi.fn();
  const pessoa = { id: 7, nome: "Lia Sol", matricula: "007", cargo: "Analista", ativo: true };
  render(<TabelaFuncionarios funcionarios={[pessoa]} aoInativar={inativar} />);
  expect(screen.getByText("Ativo")).toBeInTheDocument();
  await userEvent.click(screen.getByRole("button", { name: /Inativar/ }));
  expect(inativar).toHaveBeenCalledWith(7);
});
