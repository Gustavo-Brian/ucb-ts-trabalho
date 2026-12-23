package br.ucb.teste.software.gerenciadorfuncionarios.funcionario.dto;

import br.ucb.teste.software.gerenciadorfuncionarios.funcionario.entity.Funcionario;

public record FuncionarioResponseDTO(long id, String nome, String cargo, String matricula, boolean ativo, long version) {
    public FuncionarioResponseDTO(Funcionario f) {
        this(f.getId(), f.getNome(), f.getCargo(), f.getMatricula(), f.isAtivo(), f.getVersion());
    }
}
