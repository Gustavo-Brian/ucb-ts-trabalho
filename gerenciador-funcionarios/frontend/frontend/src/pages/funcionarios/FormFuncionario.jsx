export function FormFuncionario({ pessoa, salvar, cancelar, ocupado, erro }) {
  function submit(event) {
    event.preventDefault();
    const fields = event.currentTarget.elements;
    salvar({
      nome: fields.nome.value.trim(), cargo: fields.cargo.value.trim(),
      matricula: fields.matricula.value, ativo: fields.ativo.checked,
    });
  }

  return <form className="panel editor" onSubmit={submit}>
    <label>Nome completo<input name="nome" required maxLength="120" defaultValue={pessoa?.nome} /></label>
    <div className="pair">
      <label>Cargo<input name="cargo" required maxLength="80" defaultValue={pessoa?.cargo} /></label>
      <label>Matrícula<input name="matricula" inputMode="numeric" required pattern="[0-9]{1,20}" maxLength="20"
        title="Use de 1 a 20 dígitos." defaultValue={pessoa?.matricula} readOnly={Boolean(pessoa)} /></label>
    </div>
    <label className="check"><input type="checkbox" name="ativo" defaultChecked={pessoa?.ativo ?? true} /> Ativo</label>
    {erro && <p role="alert">{erro}</p>}
    <div className="actions"><button type="button" onClick={cancelar} disabled={ocupado}>Cancelar</button>
      <button className="primary" disabled={ocupado}>{pessoa ? "Salvar alterações" : "Cadastrar funcionário"}</button>
    </div>
  </form>;
}
