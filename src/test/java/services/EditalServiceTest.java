package services;

import dto.EditalRequest;
import dto.EditalResponse;
import exceptions.ValidacaoException;
import models.entities.Edital;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import repository.EditalRepository;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Issue 1 (#2) - Cadastro, edição e listagem de editais.
 * Casos de teste documentados na Wiki: "Casos de Teste - Issue 1".
 * O repositório é simulado com Mockito (a lista real de editais é estática e compartilhada).
 */
@ExtendWith(MockitoExtension.class)
class EditalServiceTest {

    @Mock
    private EditalRepository repository;

    private EditalService service;

    @BeforeEach
    void setUp() {
        service = new EditalService(repository);
    }

    private static LocalDate data(int dia, int mes) {
        return LocalDate.of(2026, mes, dia);
    }

    private static EditalRequest edital(String numero, LocalDate iniSub, LocalDate fimSub,
                                        LocalDate iniAval, LocalDate fimAval) {
        return new EditalRequest("Edital de Pesquisa 2026", numero, 2026, iniSub, fimSub, iniAval, fimAval);
    }

    private static EditalRequest editalValido(String numero) {
        return edital(numero, data(1, 3), data(15, 3), data(16, 3), data(30, 3));
    }

    @Test
    @DisplayName("CT-01: Cadastrar edital com datas cronológicas válidas (folga de +1 dia entre períodos)")
    void deveCadastrarEditalValido() {
        // Arrange
        when(repository.readAll()).thenReturn(List.of());

        // Act
        EditalResponse resposta = service.cadastrar(editalValido("01"));

        // Assert
        assertTrue(resposta.sucesso());
        assertEquals("Edital cadastrado com sucesso.", resposta.mensagem());
        verify(repository).inserir(any(Edital.class));
    }

    @Test
    @DisplayName("CT-02: Permitir cadastro quando datas de início e fim coincidem no mesmo dia")
    void devePermitirTodasAsDatasIguais() {
        // Arrange
        when(repository.readAll()).thenReturn(List.of());
        LocalDate dia = data(15, 3);

        // Act
        EditalResponse resposta = service.cadastrar(edital("02", dia, dia, dia, dia));

        // Assert
        assertTrue(resposta.sucesso());
        verify(repository).inserir(any(Edital.class));
    }

    @Test
    @DisplayName("CT-03: Bloquear período de submissão invertido")
    void deveBloquearSubmissaoInvertida() {
        ValidacaoException erro = assertThrows(ValidacaoException.class,
                () -> service.cadastrar(edital("03", data(15, 3), data(14, 3), data(16, 3), data(30, 3))));

        assertTrue(erro.getCampos().get("dataFimSubmissao").startsWith("Período de submissão inválido"));
        verify(repository, never()).inserir(any());
    }

    @Test
    @DisplayName("CT-04: Bloquear início da avaliação anterior ao fim da submissão")
    void deveBloquearAvaliacaoAntesDoFimDaSubmissao() {
        ValidacaoException erro = assertThrows(ValidacaoException.class,
                () -> service.cadastrar(edital("04", data(1, 3), data(15, 3), data(14, 3), data(30, 3))));

        assertTrue(erro.getCampos().containsKey("dataInicioAvaliacao"));
        verify(repository, never()).inserir(any());
    }

    @Test
    @DisplayName("CT-05: Bloquear período de avaliação invertido")
    void deveBloquearAvaliacaoInvertida() {
        ValidacaoException erro = assertThrows(ValidacaoException.class,
                () -> service.cadastrar(edital("05", data(1, 3), data(15, 3), data(20, 3), data(19, 3))));

        assertTrue(erro.getCampos().containsKey("dataFimAvaliacao"));
        verify(repository, never()).inserir(any());
    }

    @Test
    @DisplayName("CT-06: Impedir cadastro de edital com título/número/datas ausentes ou ano inválido")
    void deveRejeitarCamposAusentes() {
        // Arrange
        EditalRequest req = new EditalRequest("", "", 0, null, null, null, null);

        // Act
        ValidacaoException erro = assertThrows(ValidacaoException.class, () -> service.cadastrar(req));

        // Assert
        assertTrue(erro.getCampos().keySet().containsAll(List.of("titulo", "numero", "ano",
                "dataInicioSubmissao", "dataFimSubmissao", "dataInicioAvaliacao", "dataFimAvaliacao")));
        verify(repository, never()).inserir(any());
    }

    @Test
    @DisplayName("CT-07: Bloquear cadastro de segundo edital com mesmo número e ano")
    void deveBloquearEditalDuplicado() {
        // Arrange
        Edital existente = new Edital("Edital Existente", "01", 2026,
                data(1, 3), data(15, 3), data(16, 3), data(30, 3));
        when(repository.readAll()).thenReturn(List.of(existente));

        // Act
        ValidacaoException erro = assertThrows(ValidacaoException.class,
                () -> service.cadastrar(editalValido("01")));

        // Assert
        assertTrue(erro.getCampos().containsKey("numero"));
        verify(repository, never()).inserir(any());
    }

    @Test
    @DisplayName("CT-08: Atualizar edital existente mantendo datas válidas")
    void deveAtualizarEditalExistente() {
        // Arrange
        Edital existente = new Edital("Edital de Pesquisa 2026", "01", 2026,
                data(1, 3), data(15, 3), data(16, 3), data(30, 3));
        when(repository.read("01", 2026)).thenReturn(existente);
        EditalRequest retificado = new EditalRequest("Edital Retificado 2026", "01", 2026,
                data(1, 3), data(15, 3), data(16, 3), data(5, 4));

        // Act
        EditalResponse resposta = service.editar(retificado);

        // Assert
        assertEquals("Edital atualizado com sucesso.", resposta.mensagem());
        assertEquals("Edital Retificado 2026", resposta.titulo());
        assertEquals(data(5, 4), resposta.dataFimAvaliacao());
        verify(repository).update(any(Edital.class));
    }

    @Test
    @DisplayName("CT-09: Bloquear edição quando o edital informado não existe no repositório")
    void deveBloquearEdicaoDeEditalInexistente() {
        // Arrange
        when(repository.read("99", 2026)).thenReturn(null);

        // Act
        ValidacaoException erro = assertThrows(ValidacaoException.class,
                () -> service.editar(editalValido("99")));

        // Assert
        assertTrue(erro.getCampos().containsKey("edital"));
        verify(repository, never()).update(any());
    }

    @Test
    @DisplayName("CT-10: Retornar todos os editais cadastrados na listagem administrativa")
    void deveListarTodosOsEditais() {
        // Arrange
        Edital e1 = new Edital("Edital A", "01", 2026, data(1, 3), data(15, 3), data(16, 3), data(30, 3));
        Edital e2 = new Edital("Edital B", "02", 2026, data(1, 4), data(15, 4), data(16, 4), data(30, 4));
        when(repository.readAll()).thenReturn(List.of(e1, e2));

        // Act
        List<Edital> editais = service.listarTodos();

        // Assert
        assertEquals(2, editais.size());
    }
}
