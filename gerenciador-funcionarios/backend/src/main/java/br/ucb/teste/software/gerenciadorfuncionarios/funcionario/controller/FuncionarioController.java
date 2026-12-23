package br.ucb.teste.software.gerenciadorfuncionarios.funcionario.controller;

import br.ucb.teste.software.gerenciadorfuncionarios.funcionario.dto.FuncionarioRequestDTO;
import br.ucb.teste.software.gerenciadorfuncionarios.funcionario.dto.FuncionarioResponseDTO;
import br.ucb.teste.software.gerenciadorfuncionarios.funcionario.service.FuncionarioService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/funcionarios")
public class FuncionarioController {
    private final FuncionarioService service;

    public FuncionarioController(FuncionarioService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an employee with a unique string matricula and no version")
    public FuncionarioResponseDTO criar(@Valid @RequestBody FuncionarioRequestDTO dados) {
        return service.criar(dados);
    }

    @GetMapping
    public List<FuncionarioResponseDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public FuncionarioResponseDTO buscar(@PathVariable long id) {
        return service.buscar(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Edit or deactivate using the current version and unchanged matricula")
    public FuncionarioResponseDTO atualizar(@PathVariable long id, @Valid @RequestBody FuncionarioRequestDTO dados) {
        return service.atualizar(id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Permanently delete a record as root only")
    public void excluir(@PathVariable long id) {
        service.excluir(id);
    }
}
