package services;

import dto.FiltroProjeto;
import exceptions.AcessoNegadoException;
import exceptions.ArquivoNaoEncontradoException;
import models.entities.MembroEquipe;
import models.entities.Projeto;
import models.entities.Servidor;
import models.enums.Perfil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import repository.ProjetoRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/**
 * Issue 4 (#5) - Listagem de projetos para perfis administrativos com filtros e download de arquivos.
 * Casos de teste documentados na Wiki: "Casos de Teste - Issue 4".
 */
@ExtendWith(MockitoExtension.class)
class ListagemProjetoServiceTest {

    @Mock
    private ProjetoRepository repository;

    private ListagemProjetoService service;

    private Projeto recifeSubmetido;
    private Projeto recifeRascunho;
    private Projeto olindaSubmetido;
    private Projeto olindaAprovado;

    @BeforeEach
    void setUp() {
        service = new ListagemProjetoService(repository);

        recifeSubmetido = projeto("Robótica Escolar", "Recife", "Tecnologia", Projeto.STATUS_SUBMETIDO, "01/2026");
        recifeRascunho = projeto("Horta Comunitária", "Recife", "Meio Ambiente", Projeto.STATUS_RASCUNHO, "01/2026");
        olindaSubmetido = projeto("Teatro na Praça", "Olinda", "Cultura", Projeto.STATUS_SUBMETIDO, "02/2026");
        olindaAprovado = projeto("Inclusão Digital", "Olinda", "Tecnologia", Projeto.STATUS_APROVADO, "01/2026");

        lenient().when(repository.readAll())
                .thenReturn(List.of(recifeSubmetido, recifeRascunho, olindaSubmetido, olindaAprovado));
    }

    private static Projeto projeto(String titulo, String campus, String area, String status, String edital) {
        Projeto p = new Projeto(titulo, "Resumo", "extensão", "Comunidade", area, campus, "ODS 4", true, status);
        p.setEdital(edital);
        return p;
    }

    private static Servidor usuario(String campus, Perfil... perfis) {
        Servidor s = new Servidor();
        s.setNomeCompleto("Usuário Teste");
        s.setCampus(campus);
        s.setPerfis(new HashSet<>(Set.of(perfis)));
        return s;
    }

    @Test
    @DisplayName("CT-01: Listar todos os projetos para perfil Admin Geral sem filtros aplicados")
    void adminGeralDeveVerTodosOsProjetos() {
        // Arrange
        Servidor admin = usuario("Recife", Perfil.ROLE_ADMIN_GERAL);

        // Act
        List<Projeto> resultado = service.listar(admin, FiltroProjeto.semFiltros());

        // Assert
        assertEquals(4, resultado.size());
    }

    @Test
    @DisplayName("CT-02: Filtrar projetos por Edital, Campus, Área e Status como Admin Geral")
    void adminGeralDeveFiltrarProjetos() {
        // Arrange
        Servidor admin = usuario("Recife", Perfil.ROLE_ADMIN_GERAL);
        FiltroProjeto consultaA = new FiltroProjeto("01/2026", "Recife", "Tecnologia", Projeto.STATUS_SUBMETIDO);
        FiltroProjeto consultaB = new FiltroProjeto(null, "Garanhuns", null, Projeto.STATUS_APROVADO);

        // Act
        List<Projeto> resultadoA = service.listar(admin, consultaA);
        List<Projeto> resultadoB = service.listar(admin, consultaB);

        // Assert
        assertEquals(1, resultadoA.size());
        assertEquals("Robótica Escolar", resultadoA.get(0).getTitulo());
        assertTrue(resultadoB.isEmpty());
    }

    @Test
    @DisplayName("CT-03: Restringir listagem de Gestor/Diretor ao próprio Campus e status da sua etapa")
    void gestorDeveVerApenasProjetosDoProprioCampus() {
        // Arrange
        Servidor gestorRecife = usuario("Recife", Perfil.ROLE_GESTOR);

        // Act
        List<Projeto> resultado = service.listar(gestorRecife, FiltroProjeto.semFiltros());

        // Assert
        assertEquals(1, resultado.size());
        assertEquals("Robótica Escolar", resultado.get(0).getTitulo());
    }

    @Test
    @DisplayName("CT-04: Garantir que Gestor/Diretor não visualize projetos de outro Campus ao forçar filtro")
    void gestorNaoDeveVerOutroCampusAoForcarFiltro() {
        // Arrange
        Servidor gestorRecife = usuario("Recife", Perfil.ROLE_GESTOR);
        FiltroProjeto filtroForcado = new FiltroProjeto(null, "Olinda", null, null);

        // Act
        List<Projeto> resultado = service.listar(gestorRecife, filtroForcado);

        // Assert
        assertTrue(resultado.stream().noneMatch(p -> "Olinda".equals(p.getCampus())));
    }

    @Test
    @DisplayName("CT-05: Negar acesso à listagem administrativa para usuário sem perfil Admin ou Gestor")
    void deveNegarAcessoParaPerfilNaoAdministrativo() {
        // Arrange
        Servidor coordenador = usuario("Recife", Perfil.ROLE_COORDENADOR, Perfil.ROLE_AVALIADOR);

        // Act + Assert
        assertThrows(AcessoNegadoException.class,
                () -> service.listar(coordenador, FiltroProjeto.semFiltros()));
    }

    @Test
    @DisplayName("CT-06: Baixar anexos e planos de projeto de terceiros com perfil administrativo autorizado")
    void perfilAdministrativoDeveBaixarArquivosDeTerceiros() {
        // Arrange
        recifeSubmetido.adicionarAnexo("projeto.pdf");
        recifeSubmetido.adicionarMembro(
                new MembroEquipe("Bolsista 1", "291.933.817-00", "Bolsista", 20, "plano_bolsista1.pdf"));
        when(repository.read("Robótica Escolar")).thenReturn(recifeSubmetido);
        Servidor admin = usuario("Olinda", Perfil.ROLE_ADMIN_GERAL);
        Servidor gestorRecife = usuario("Recife", Perfil.ROLE_GESTOR);

        // Act + Assert
        assertEquals("projeto.pdf", service.baixarArquivo(admin, "Robótica Escolar", "projeto.pdf"));
        assertEquals("plano_bolsista1.pdf",
                service.baixarArquivo(admin, "Robótica Escolar", "plano_bolsista1.pdf"));
        assertEquals("projeto.pdf", service.baixarArquivo(gestorRecife, "Robótica Escolar", "projeto.pdf"));
        assertEquals("plano_bolsista1.pdf",
                service.baixarArquivo(gestorRecife, "Robótica Escolar", "plano_bolsista1.pdf"));
    }

    @Test
    @DisplayName("CT-07: Impedir download fora do Campus do Gestor e tratar anexo inexistente")
    void deveBloquearDownloadForaDoCampusETratarArquivoInexistente() {
        // Arrange
        recifeSubmetido.adicionarAnexo("projeto.pdf");
        when(repository.read("Robótica Escolar")).thenReturn(recifeSubmetido);
        Servidor gestorOlinda = usuario("Olinda", Perfil.ROLE_GESTOR);
        Servidor admin = usuario("Recife", Perfil.ROLE_ADMIN_GERAL);

        // Act + Assert
        assertThrows(AcessoNegadoException.class,
                () -> service.baixarArquivo(gestorOlinda, "Robótica Escolar", "projeto.pdf"));
        assertThrows(ArquivoNaoEncontradoException.class,
                () -> service.baixarArquivo(admin, "Robótica Escolar", "inexistente.pdf"));
    }
}
