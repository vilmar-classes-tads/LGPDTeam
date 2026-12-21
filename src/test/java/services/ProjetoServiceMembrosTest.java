package services;

import exceptions.LimitePlanosExcedidoException;
import exceptions.ValidacaoException;
import models.entities.MembroEquipe;
import models.entities.Projeto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import repository.ProjetoRepository;
import validations.ProjetoValidator;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Issue 3 (#4) - Adicionar/Remover membros e limite de 4 planos de trabalho.
 * Casos de teste documentados na Wiki: "Casos de Teste - Issue 3".
 */
@ExtendWith(MockitoExtension.class)
class ProjetoServiceMembrosTest {

    @Mock
    private ProjetoRepository repository;

    private ProjetoService service;
    private Projeto projeto;

    @BeforeEach
    void setUp() {
        service = new ProjetoService(repository, new ProjetoValidator());
        projeto = new Projeto("Inclusão Digital", "Resumo", "tecnologia", "Comunidade",
                "Educação", "Recife", "ODS 4", true);
    }

    private void adicionarMembrosIniciais(int quantidade) {
        for (int i = 1; i <= quantidade; i++) {
            String cpf = String.format("%011d", i);
            service.adicionarMembro(projeto,
                    new MembroEquipe("Membro " + i, cpf, "Bolsista", 20, "plano" + i + ".pdf"));
        }
    }

    @Test
    @DisplayName("CT-01: Adicionar 3º membro/plano de trabalho dentro do limite permitido")
    void deveAdicionarTerceiroPlano() {
        // Arrange
        adicionarMembrosIniciais(2);
        MembroEquipe novoBolsista = new MembroEquipe("João Silva", "291.933.817-00",
                "Bolsista", 20, "plano_bolsista3.pdf");

        // Act
        service.adicionarMembro(projeto, novoBolsista);

        // Assert
        assertEquals(3, projeto.getQuantidadePlanos());
    }

    @Test
    @DisplayName("CT-02: Adicionar o 4º plano de trabalho atingindo o limite máximo permitido")
    void deveAdicionarQuartoPlanoNoLimite() {
        // Arrange
        adicionarMembrosIniciais(3);
        MembroEquipe novoVoluntario = new MembroEquipe("Maria Oliveira", "933.010.285-94",
                "Voluntário", 10, "plano_voluntario4.pdf");

        // Act
        service.adicionarMembro(projeto, novoVoluntario);

        // Assert
        assertEquals(4, projeto.getQuantidadePlanos());
        verify(repository, org.mockito.Mockito.atLeastOnce()).update(any(Projeto.class));
    }

    @Test
    @DisplayName("CT-03: Bloquear a adição de 5º plano de trabalho ao projeto")
    void deveBloquearQuintoPlano() {
        // Arrange
        adicionarMembrosIniciais(4);
        org.mockito.Mockito.clearInvocations(repository);
        MembroEquipe quintoMembro = new MembroEquipe("Pedro Santos", "179.201.200-47",
                "Bolsista", 20, "plano_bolsista5.pdf");

        // Act
        ValidacaoException erro = assertThrows(LimitePlanosExcedidoException.class,
                () -> service.adicionarMembro(projeto, quintoMembro));

        // Assert
        assertTrue(erro.getCampos().containsKey("planos"));
        assertEquals(4, projeto.getQuantidadePlanos());
        verify(repository, never()).update(any(Projeto.class));
    }

    @Test
    @DisplayName("CT-04: Validar limite inferior de carga horária (CH 0h e -2h)")
    void deveRejeitarCargaHorariaZeroOuNegativa() {
        // Arrange
        MembroEquipe chZero = new MembroEquipe("Ana Lima", "111.222.333-44", "Bolsista", 0, "plano.pdf");
        MembroEquipe chNegativa = new MembroEquipe("Ana Lima", "111.222.333-44", "Bolsista", -2, "plano.pdf");

        // Act
        ValidacaoException erroZero = assertThrows(ValidacaoException.class,
                () -> service.adicionarMembro(projeto, chZero));
        ValidacaoException erroNegativa = assertThrows(ValidacaoException.class,
                () -> service.adicionarMembro(projeto, chNegativa));

        // Assert
        assertTrue(erroZero.getCampos().containsKey("cargaHoraria"));
        assertTrue(erroNegativa.getCampos().containsKey("cargaHoraria"));
        assertEquals(0, projeto.getQuantidadePlanos());
    }

    @Test
    @DisplayName("CT-05: Rejeitar adição de membro sem Nome, Função ou Plano de Trabalho")
    void deveRejeitarMembroSemCamposObrigatorios() {
        // Arrange
        MembroEquipe incompleto = new MembroEquipe("", "111.222.333-44", " ", 10, null);

        // Act
        ValidacaoException erro = assertThrows(ValidacaoException.class,
                () -> service.adicionarMembro(projeto, incompleto));

        // Assert
        assertTrue(erro.getCampos().containsKey("nome"));
        assertTrue(erro.getCampos().containsKey("funcao"));
        assertTrue(erro.getCampos().containsKey("planoTrabalho"));
        assertEquals(0, projeto.getQuantidadePlanos());
    }

    @Test
    @DisplayName("CT-06: Rejeitar membro com CPF inválido ou já vinculado ao mesmo projeto")
    void deveRejeitarCpfInvalidoOuDuplicado() {
        // Arrange
        service.adicionarMembro(projeto,
                new MembroEquipe("João Silva", "291.933.817-00", "Bolsista", 20, "plano1.pdf"));
        MembroEquipe cpfInvalido = new MembroEquipe("Caso A", "12345", "Bolsista", 20, "plano2.pdf");
        MembroEquipe cpfDuplicado = new MembroEquipe("Caso B", "29193381700", "Voluntário", 10, "plano3.pdf");

        // Act
        ValidacaoException erroInvalido = assertThrows(ValidacaoException.class,
                () -> service.adicionarMembro(projeto, cpfInvalido));
        ValidacaoException erroDuplicado = assertThrows(ValidacaoException.class,
                () -> service.adicionarMembro(projeto, cpfDuplicado));

        // Assert
        assertTrue(erroInvalido.getCampos().get("cpf").contains("inválido"));
        assertTrue(erroDuplicado.getCampos().get("cpf").contains("já"));
        assertEquals(1, projeto.getQuantidadePlanos());
    }

    @Test
    @DisplayName("CT-07: Remover membro reduzindo de 4 para 3 planos e permitir nova adição")
    void deveRemoverMembroEPermitirNovaAdicao() {
        // Arrange
        adicionarMembrosIniciais(3);
        service.adicionarMembro(projeto,
                new MembroEquipe("Maria Oliveira", "933.010.285-94", "Voluntário", 10, "plano4.pdf"));

        // Act
        service.removerMembro(projeto, "933.010.285-94");

        // Assert
        assertEquals(3, projeto.getQuantidadePlanos());
        service.adicionarMembro(projeto,
                new MembroEquipe("Novo Membro", "529.982.247-25", "Bolsista", 20, "plano_novo.pdf"));
        assertEquals(4, projeto.getQuantidadePlanos());
    }

    @Test
    @DisplayName("CT-08: Rejeitar remoção de membro que não pertence à equipe do projeto")
    void deveRejeitarRemocaoDeMembroInexistente() {
        // Arrange
        adicionarMembrosIniciais(2);

        // Act
        ValidacaoException erro = assertThrows(ValidacaoException.class,
                () -> service.removerMembro(projeto, "999.999.999-99"));

        // Assert
        assertTrue(erro.getCampos().get("cpf").contains("não encontrado"));
        assertEquals(2, projeto.getQuantidadePlanos());
    }

    @Test
    @DisplayName("CT-09: Impedir alteração de equipe quando projeto está em status Submetido")
    void deveBloquearAlteracaoDeEquipeEmProjetoSubmetido() {
        // Arrange
        adicionarMembrosIniciais(2);
        projeto.setStatus(Projeto.STATUS_SUBMETIDO);
        org.mockito.Mockito.clearInvocations(repository);
        MembroEquipe terceiro = new MembroEquipe("João Silva", "291.933.817-00", "Bolsista", 20, "plano3.pdf");

        // Act + Assert
        assertThrows(ValidacaoException.class, () -> service.adicionarMembro(projeto, terceiro));
        assertThrows(ValidacaoException.class, () -> service.removerMembro(projeto, "00000000001"));
        assertEquals(2, projeto.getQuantidadePlanos());
        verify(repository, never()).update(any(Projeto.class));
    }
}
