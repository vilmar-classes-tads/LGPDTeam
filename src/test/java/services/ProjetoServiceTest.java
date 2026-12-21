package services;

import exceptions.ValidacaoException;
import models.entities.Projeto;
import models.entities.Proposta;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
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
 * Issue 2 (#3) - Submissão de novos projetos e edição de rascunhos.
 * Casos de teste documentados na Wiki: "Casos de Teste - Issue 2".
 */
@ExtendWith(MockitoExtension.class)
class ProjetoServiceTest {

    @Mock
    private ProjetoRepository repository;

    private ProjetoService service;

    @BeforeEach
    void setUp() {
        service = new ProjetoService(repository, new ProjetoValidator());
    }

    private static Projeto projetoComStatus(String status) {
        return new Proposta("Inclusão Digital", "Capacitação comunitária em informática",
                "tecnologia, extensão", "Comunidade externa", "Educação", "Recife",
                "ODS 4 - Educação de Qualidade", true, status);
    }

    @Test
    @DisplayName("CT-01: Cadastrar novo projeto com todos os dados válidos e termo aceito")
    void deveCadastrarProjetoValido() {
        // Arrange
        ProjetoRepository repositorioReal = new ProjetoRepository();
        Projeto projeto = projetoComStatus(Projeto.STATUS_RASCUNHO);

        // Act
        repositorioReal.inserir(projeto);

        // Assert
        Projeto salvo = repositorioReal.read("Inclusão Digital");
        assertNotNull(salvo);
        assertEquals("ODS 4 - Educação de Qualidade", salvo.getOds());
        assertTrue(salvo.isAceiteTermoCompromisso());
        assertEquals(Projeto.STATUS_RASCUNHO, salvo.getStatus());
    }

    @Test
    @Disabled("Pendente: a submissão definitiva (mudança de status para \"Submetido\") ainda não foi implementada.")
    @DisplayName("CT-02: Bloquear submissão definitiva sem Termo de Compromisso aceito ou sem ODS")
    void deveBloquearSubmissaoSemTermoOuOds() {
    }

    @Test
    @DisplayName("CT-03: Editar dados de projeto com status \"Rascunho\"")
    void deveEditarProjetoEmRascunho() {
        // Arrange
        Projeto projeto = projetoComStatus(Projeto.STATUS_RASCUNHO);
        Projeto dados = new Projeto();
        dados.setTitulo("Inclusão Digital v2");
        dados.setResumo("Resumo atualizado");
        dados.setAceiteTermoCompromisso(true);

        // Act
        service.editarProjeto(projeto, dados);

        // Assert
        assertEquals("Inclusão Digital v2", projeto.getTitulo());
        assertEquals("Resumo atualizado", projeto.getResumo());
        verify(repository).update(projeto);
    }

    @Test
    @DisplayName("CT-04: Editar dados de projeto com status \"Em Correção\"")
    void deveEditarProjetoEmCorrecao() {
        // Arrange
        Projeto projeto = projetoComStatus(Projeto.STATUS_EM_CORRECAO);
        Projeto dados = new Projeto();
        dados.setOds("ODS 10 - Redução das Desigualdades");
        dados.setResumo("Resumo corrigido");
        dados.setAceiteTermoCompromisso(true);

        // Act
        service.editarProjeto(projeto, dados);

        // Assert
        assertEquals("ODS 10 - Redução das Desigualdades", projeto.getOds());
        assertEquals("Resumo corrigido", projeto.getResumo());
        verify(repository).update(projeto);
    }

    @Test
    @DisplayName("CT-05: Impedir edição de projeto com status \"Submetido\"")
    void deveImpedirEdicaoDeProjetoSubmetido() {
        // Arrange
        Projeto projeto = projetoComStatus(Projeto.STATUS_SUBMETIDO);
        Projeto dados = new Projeto();
        dados.setTitulo("Título Alterado");

        // Act
        ValidacaoException erro = assertThrows(ValidacaoException.class,
                () -> service.editarProjeto(projeto, dados));

        // Assert
        assertTrue(erro.getCampos().containsKey("status"));
        assertEquals("Inclusão Digital", projeto.getTitulo());
        verify(repository, never()).update(any());
    }

    @Test
    @DisplayName("CT-06: Rejeitar edição quando projeto é nulo ou está com status \"Aprovado\"/nulo")
    void deveRejeitarEdicaoDeProjetoNuloAprovadoOuSemStatus() {
        // Arrange
        Projeto aprovado = projetoComStatus("Aprovado");
        Projeto semStatus = projetoComStatus(null);
        Projeto dados = new Projeto();

        // Act + Assert
        ValidacaoException erroNulo = assertThrows(ValidacaoException.class,
                () -> service.editarProjeto(null, dados));
        assertTrue(erroNulo.getCampos().containsKey("projeto"));
        assertThrows(ValidacaoException.class, () -> service.editarProjeto(aprovado, dados));
        assertThrows(ValidacaoException.class, () -> service.editarProjeto(semStatus, dados));
        verify(repository, never()).update(any());
    }
}
