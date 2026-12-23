package br.ucb.teste.software.gerenciadorfuncionarios.funcionario.service;

import br.ucb.teste.software.gerenciadorfuncionarios.funcionario.dto.FuncionarioRequestDTO;
import br.ucb.teste.software.gerenciadorfuncionarios.funcionario.dto.FuncionarioResponseDTO;
import br.ucb.teste.software.gerenciadorfuncionarios.funcionario.entity.Funcionario;
import br.ucb.teste.software.gerenciadorfuncionarios.funcionario.repository.FuncionarioRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class FuncionarioService {
    private final FuncionarioRepository repository;

    public FuncionarioService(FuncionarioRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public FuncionarioResponseDTO criar(FuncionarioRequestDTO dados) {
        if (dados.version() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Não envie versão na criação.");
        }
        var novo = new Funcionario(dados.nome(), dados.cargo(), dados.matricula(), dados.ativo());
        return new FuncionarioResponseDTO(repository.saveAndFlush(novo));
    }

    public List<FuncionarioResponseDTO> listar() {
        return repository.findAll(Sort.by("nome", "id")).stream().map(FuncionarioResponseDTO::new).toList();
    }

    public FuncionarioResponseDTO buscar(long id) {
        return new FuncionarioResponseDTO(obter(id));
    }

    @Transactional
    public FuncionarioResponseDTO atualizar(long id, FuncionarioRequestDTO dados) {
        var funcionario = obter(id);
        if (!funcionario.getMatricula().equals(dados.matricula()) || dados.version() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe a matrícula original e a versão.");
        }
        if (funcionario.getVersion() != dados.version()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Recarregue o registro antes de editar.");
        }
        funcionario.atualizar(dados.nome(), dados.cargo(), dados.ativo());
        repository.flush();
        return new FuncionarioResponseDTO(funcionario);
    }

    @Transactional
    public void excluir(long id) {
        repository.delete(obter(id));
    }

    private Funcionario obter(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Funcionário não encontrado."));
    }
}
