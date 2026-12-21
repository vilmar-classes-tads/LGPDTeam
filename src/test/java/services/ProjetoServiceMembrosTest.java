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
}
