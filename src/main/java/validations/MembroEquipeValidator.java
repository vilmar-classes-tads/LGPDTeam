package validations;

import exceptions.ValidacaoException;
import models.entities.MembroEquipe;
import models.entities.Projeto;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Responsabilidade única (SRP): validação dos dados de um membro da equipe de um projeto.
 */
public class MembroEquipeValidator {

    private MembroEquipeValidator() {
    }

    /**
     * Valida os dados do membro e a unicidade do CPF dentro da equipe do projeto.
     * Retorna um mapa com erros (campo -> mensagem) ou vazio se estiver válido.
     */
    public static Map<String, String> validar(MembroEquipe membro, Projeto projeto) {
        Map<String, String> erros = new LinkedHashMap<>();

        if (membro == null) {
            erros.put("membro", "Membro não pode ser nulo.");
            return erros;
        }
        if (vazio(membro.getNome())) {
            erros.put("nome", "Nome do membro é obrigatório.");
        }
        if (!CpfValidator.isValid(membro.getCpf())) {
            erros.put("cpf", "CPF inválido. Deve conter 11 dígitos numéricos.");
        } else if (projeto.possuiMembro(membro.getCpf())) {
            erros.put("cpf", "CPF já vinculado à equipe deste projeto.");
        }
        if (vazio(membro.getFuncao())) {
            erros.put("funcao", "Função do membro é obrigatória.");
        }
        if (membro.getCargaHoraria() <= 0) {
            erros.put("cargaHoraria", "A carga horária deve ser maior que zero.");
        }
        if (vazio(membro.getPlanoTrabalho())) {
            erros.put("planoTrabalho", "O plano de trabalho é obrigatório.");
        }
        return erros;
    }

    /**
     * Lança ValidacaoException com todos os erros encontrados.
     */
    public static void validarOuLancar(MembroEquipe membro, Projeto projeto) {
        Map<String, String> erros = validar(membro, projeto);
        if (!erros.isEmpty()) {
            throw new ValidacaoException(erros);
        }
    }

    private static boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }
}
