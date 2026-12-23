import { useEffect, useState } from "react";
import { api } from "../../services/api";
import { TabelaFuncionarios } from "./TabelaFuncionarios";
import { FormFuncionario } from "./FormFuncionario";

const url = "/api/funcionarios";

export default function GestaoFuncionarios({ notice }) {
  const [lista, setLista] = useState(null);
  const [edicao, setEdicao] = useState(undefined);
  const [aviso, setAviso] = useState(notice);
  const [erro, setErro] = useState("");
  const [ocupado, setOcupado] = useState(false);
  const [tentativa, setTentativa] = useState(0);

  useEffect(() => {
    const request = new AbortController();
    api(url, { signal: request.signal }).then(result => {
      if (!request.signal.aborted) setLista(result);
    }).catch(failure => {
      if (!request.signal.aborted) setErro(failure.message);
    });
    return () => request.abort();
  }, [tentativa]);

  function abrir(pessoa) {
    setAviso("");
    setErro("");
    setEdicao(pessoa);
  }

  async function salvar(dados, atual = edicao, mensagem = "Dados salvos.") {
    setOcupado(true);
    setErro("");
    setAviso("");
    try {
      const resposta = await api(atual ? `${url}/${atual.id}` : url, {
        method: atual ? "PUT" : "POST",
        data: atual ? { ...dados, version: atual.version } : dados,
      });
      setLista(anteriores => [...anteriores.filter(f => f.id !== resposta.id), resposta]
        .sort((a, b) => a.nome.localeCompare(b.nome, "pt-BR") || a.id - b.id));
      setAviso(mensagem);
      setEdicao(undefined);
    } catch (failure) {
      setErro(failure.message);
    } finally {
      setOcupado(false);
    }
  }

  function inativar(id) {
    const pessoa = lista.find(item => item.id === id);
    if (window.confirm(`Inativar ${pessoa.nome}? O registro continuará na lista.`)) {
      const { nome, cargo, matricula } = pessoa;
      salvar({ nome, cargo, matricula, ativo: false }, pessoa, "Funcionário inativado.");
    }
  }

  const formulario = edicao !== undefined;
  const ativos = lista?.filter(f => f.ativo).length;
  return <>
    <div className="heading">
      <div><p className="eyebrow">Gestão de pessoas</p>
        <h1>{formulario ? (edicao ? "Editar funcionário" : "Novo funcionário") : "Funcionários"}</h1>
      </div>
      {!formulario && lista && <button className="primary" onClick={() => abrir(null)} disabled={ocupado}>
        <span aria-hidden="true">＋ </span>Novo funcionário</button>}
    </div>
    {formulario ? <FormFuncionario pessoa={edicao} salvar={salvar} cancelar={() => abrir(undefined)}
        ocupado={ocupado} erro={erro} /> : <>
      {aviso && <p role="status">{aviso}</p>}
      {erro && <p role="alert">{erro}</p>}
      {(!lista && !erro) && <p role="status">Carregando funcionários…</p>}
      {(lista || erro) && <div className="summary">
        {lista && <span><b>{lista.length}</b> no total <i/> <b>{ativos}</b> {ativos === 1 ? "ativo" : "ativos"} <i/> <b>{lista.length - ativos}</b> {lista.length - ativos === 1 ? "inativo" : "inativos"}</span>}
        <button disabled={ocupado} onClick={() => {
          setLista(null); setAviso(""); setErro(""); setTentativa(tentativa + 1);
        }}>↻ Atualizar lista</button>
      </div>}
      {lista?.length === 0 && <div className="panel empty">
        <h2>Nenhum funcionário cadastrado</h2><p>Use “Novo funcionário” para começar.</p>
      </div>}
      {lista?.length > 0 && <TabelaFuncionarios funcionarios={lista} aoAlterar={abrir}
        aoInativar={inativar} ocupado={ocupado} />}
    </>}
  </>;
}
