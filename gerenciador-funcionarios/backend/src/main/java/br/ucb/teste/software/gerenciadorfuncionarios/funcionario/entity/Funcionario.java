package br.ucb.teste.software.gerenciadorfuncionarios.funcionario.entity;

import jakarta.persistence.*;

@Entity
public class Funcionario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nome;
    private String cargo;
    @Column(updatable = false)
    private String matricula;
    private boolean ativo;
    @Version
    private long version;

    protected Funcionario() {}

    public Funcionario(String nome, String cargo, String matricula, boolean ativo) {
        this.matricula = matricula;
        atualizar(nome, cargo, ativo);
    }

    public void atualizar(String nome, String cargo, boolean ativo) {
        this.nome = nome.strip();
        this.cargo = cargo.strip();
        this.ativo = ativo;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getCargo() { return cargo; }
    public String getMatricula() { return matricula; }
    public boolean isAtivo() { return ativo; }
    public long getVersion() { return version; }
}
