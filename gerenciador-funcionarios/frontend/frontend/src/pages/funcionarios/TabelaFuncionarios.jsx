export function TabelaFuncionarios({ funcionarios, aoAlterar, aoInativar, ocupado }) {
  return <div className="panel">
    <table>
      <caption className="sr-only">Funcionários cadastrados</caption>
      <thead><tr>{["Nome", "Cargo", "Matrícula", "Status", "Ações"].map(title =>
        <th scope="col" key={title}>{title}</th>)}</tr></thead>
      <tbody>{funcionarios.map(f => <tr key={f.id}>
        <th scope="row"><div className="identity"><span className="avatar" aria-hidden="true">
          {f.nome.split(/\s+/).slice(0, 2).map(n => n[0]).join("").toUpperCase()}
        </span>{f.nome}</div></th>
        <td data-label="Cargo">{f.cargo}</td>
        <td data-label="Matrícula" className="number">{f.matricula}</td>
        <td data-label="Status"><span className={f.ativo ? "badge" : "badge inactive"}>
          {f.ativo ? "Ativo" : "Inativo"}</span></td>
        <td><div className="actions">
          <button aria-label={`Editar ${f.nome}`} disabled={ocupado} onClick={() => aoAlterar(f)}>Editar</button>
          <button className="danger" aria-label={`Inativar ${f.nome}`}
            onClick={() => aoInativar(f.id)} disabled={!f.ativo || ocupado}>Inativar</button>
        </div></td>
      </tr>)}</tbody>
    </table>
  </div>;
}
