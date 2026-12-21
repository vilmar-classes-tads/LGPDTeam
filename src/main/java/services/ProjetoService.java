package services;

import exceptions.LimitePlanosExcedidoException;
import exceptions.ValidacaoException;
import models.entities.MembroEquipe;
import models.entities.Projeto;
import org.springframework.stereotype.Service;
import repository.ProjetoRepository;
import validations.CpfValidator;
import validations.ProjetoValidator;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Responsabilidade única (SRP): orquestração do fluxo de casos de uso de Projeto.
 * Respeita DIP (inversão de dependência) recebendo validador e repositório por injeção de dependência.
 */
@Service
public class ProjetoService {

    public static final int LIMITE_PLANOS = 4;

    private final ProjetoRepository repository;
    private final ProjetoValidator validator;

    public ProjetoService(ProjetoRepository repository, ProjetoValidator validator) {
        this.repository = repository;
        this.validator = validator;
    }

    /**
     * Regra de negócio central: Valida se o projeto pode ser editado.
     * Lança ValidacaoException caso o status seja diferente de "Rascunho" ou "Em Correção"
     * (bloqueando a edição de projetos já submetidos ou em outros estados).
     */
    public void editarProjeto(Projeto projeto) {
        if (validator == null) {
            throw new IllegalStateException("Validador não configurado no serviço.");
        }
        validator.validarPermissaoEdicao(projeto);
    }

    /**
     * Executa a edição dos dados do projeto após validar as regras de permissão.
     */
    public void editarProjeto(Projeto projeto, Projeto dadosAtualizados) {
        if (projeto == null) {
            throw new ValidacaoException("projeto", "Projeto não pode ser nulo.");
        }
        editarProjeto(projeto);

        if (dadosAtualizados != null) {
            if (dadosAtualizados.getTitulo() != null) {
                projeto.setTitulo(dadosAtualizados.getTitulo());
            }
            if (dadosAtualizados.getResumo() != null) {
                projeto.setResumo(dadosAtualizados.getResumo());
            }
            if (dadosAtualizados.getPalavrasChave() != null) {
                projeto.setPalavrasChave(dadosAtualizados.getPalavrasChave());
            }
            if (dadosAtualizados.getPublicoAlvo() != null) {
                projeto.setPublicoAlvo(dadosAtualizados.getPublicoAlvo());
            }
            if (dadosAtualizados.getAreaTematica() != null) {
                projeto.setAreaTematica(dadosAtualizados.getAreaTematica());
            }
            if (dadosAtualizados.getCampus() != null) {
                projeto.setCampus(dadosAtualizados.getCampus());
            }
            if (dadosAtualizados.getOds() != null) {
                projeto.setOds(dadosAtualizados.getOds());
            }
            projeto.setAceiteTermoCompromisso(dadosAtualizados.isAceiteTermoCompromisso());
        }

        if (repository != null) {
            repository.update(projeto);
        }
    }

    /**
     * Sobrecarga conveniente para edição direta de atributos.
     */
    public void editarProjeto(
            Projeto projeto,
            String titulo,
            String resumo,
            String palavrasChave,
            String publicoAlvo,
            String areaTematica,
            String campus,
            String ods,
            boolean aceiteTermoCompromisso
    ) {
        Projeto dadosAtualizados = new Projeto(
                titulo,
                resumo,
                palavrasChave,
                publicoAlvo,
                areaTematica,
                campus,
                ods,
                aceiteTermoCompromisso,
                projeto != null ? projeto.getStatus() : null
        );
        editarProjeto(projeto, dadosAtualizados);
    }

    /**
     * Issue 3: adiciona um membro (e seu plano de trabalho) à equipe do projeto.
     */
    public void adicionarMembro(Projeto projeto, MembroEquipe membro) {
        editarProjeto(projeto);

        Map<String, String> erros = new LinkedHashMap<>();
        if (membro.getNome() == null || membro.getNome().isBlank()) {
            erros.put("nome", "Nome do membro é obrigatório.");
        }
        if (membro.getCpf() == null || !CpfValidator.isValid(membro.getCpf())) {
            erros.put("cpf", "CPF inválido. Deve conter 11 dígitos numéricos.");
        } else {
            for (MembroEquipe m : projeto.getMembros()) {
                if (CpfValidator.normalizar(m.getCpf()).equals(CpfValidator.normalizar(membro.getCpf()))) {
                    erros.put("cpf", "CPF já vinculado à equipe deste projeto.");
                }
            }
        }
        if (membro.getFuncao() == null || membro.getFuncao().isBlank()) {
            erros.put("funcao", "Função do membro é obrigatória.");
        }
        if (membro.getCargaHoraria() <= 0) {
            erros.put("cargaHoraria", "A carga horária deve ser maior que zero.");
        }
        if (membro.getPlanoTrabalho() == null || membro.getPlanoTrabalho().isBlank()) {
            erros.put("planoTrabalho", "O plano de trabalho é obrigatório.");
        }
        if (!erros.isEmpty()) {
            throw new ValidacaoException(erros);
        }

        if (projeto.getQuantidadePlanos() >= LIMITE_PLANOS) {
            throw new LimitePlanosExcedidoException(LIMITE_PLANOS);
        }
        projeto.adicionarMembro(membro);
        if (repository != null) {
            repository.update(projeto);
        }
    }

    /**
     * Issue 3: remove um membro (e seu plano de trabalho) da equipe do projeto pelo CPF.
     */
    public void removerMembro(Projeto projeto, String cpf) {
        editarProjeto(projeto);
        if (!projeto.removerMembro(cpf)) {
            throw new ValidacaoException("cpf", "Membro não encontrado no projeto.");
        }
        if (repository != null) {
            repository.update(projeto);
        }
    }
}
