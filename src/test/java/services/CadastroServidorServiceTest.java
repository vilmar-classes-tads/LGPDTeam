package services;

import dto.CadastroServidorRequest;
import dto.CadastroServidorResponse;
import exceptions.ValidacaoException;
import models.entities.Servidor;
import models.enums.Perfil;
import models.enums.Sexo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import repository.ServidorRepository;
import validations.SenhaValidator;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Issue 0 (#1) - Cadastro de Novos Usuários no Sistema.
 * Casos de teste documentados na Wiki: "Casos de Teste - Issue 0".
 */
class CadastroServidorServiceTest {

    private ServidorRepository repository;
    private CadastroServidorService service;

    @BeforeEach
    void setUp() {
        repository = new ServidorRepository();
        // A lista de servidores do repositório é estática (compartilhada entre instâncias),
        // então é limpa antes de cada teste para manter os testes independentes.
        repository.readAll().clear();
        service = new CadastroServidorService(repository);
    }

    private static CadastroServidorRequest requisicao(String cpf, String email, String senha) {
        return new CadastroServidorRequest("Maria Silva", cpf, email, senha, "Recife", "TI", "MESTRADO",
                null, null, null, null);
    }

    private static CadastroServidorRequest requisicaoValida() {
        return requisicao("529.982.247-25", "maria@ifpe.edu.br", "senha123");
    }

    @Test
    @DisplayName("CT-01: Cadastrar servidor apenas com campos obrigatórios válidos")
    void deveCadastrarComCamposObrigatorios() {
        // Act
        CadastroServidorResponse resposta = service.cadastrar(requisicaoValida());

        // Assert
        Servidor salvo = repository.read("52998224725");
        assertNotNull(salvo);
        assertTrue(salvo.getPerfis().contains(Perfil.ROLE_COORDENADOR));
        assertTrue(salvo.getPerfis().contains(Perfil.ROLE_AVALIADOR));
        assertNotEquals("senha123", salvo.getSenhaHash());
        assertEquals("/login", resposta.redirectUrl());
        assertEquals(CadastroServidorService.MENSAGEM_SUCESSO_CADASTRO, resposta.mensagem());
    }

    @Test
    @DisplayName("CT-02: Cadastrar servidor com campos opcionais válidos e opção Sexo \"Outro\"")
    void deveCadastrarComCamposOpcionais() {
        // Arrange
        CadastroServidorRequest req = new CadastroServidorRequest("Maria Silva", "529.982.247-25",
                "maria@ifpe.edu.br", "senha123", "Recife", "TI", "MESTRADO", "Alex", "OUTRO",
                "http://lattes.cnpq.br/1234567890123456", "(81) 98765-4321");

        // Act
        service.cadastrar(req);

        // Assert
        Servidor salvo = repository.read("52998224725");
        assertEquals("Alex", salvo.getNomeSocial());
        assertEquals(Sexo.OUTRO, salvo.getSexo());
        assertEquals("http://lattes.cnpq.br/1234567890123456", salvo.getLattes());
        assertEquals("(81) 98765-4321", salvo.getTelefone());
    }

    @Test
    @DisplayName("CT-03: Rejeitar cadastro quando campos obrigatórios não são preenchidos")
    void deveRejeitarCamposObrigatoriosVazios() {
        // Arrange
        CadastroServidorRequest req = new CadastroServidorRequest("", "529.982.247-25", "maria@ifpe.edu.br",
                "senha123", " ", "", null, null, null, null, null);

        // Act
        ValidacaoException erro = assertThrows(ValidacaoException.class, () -> service.cadastrar(req));

        // Assert
        assertTrue(erro.getCampos().keySet().containsAll(
                java.util.List.of("nomeCompleto", "campus", "areaFormacao", "titulacao")));
        assertTrue(repository.readAll().isEmpty());
    }

    @Test
    @DisplayName("CT-04: Validar limite inferior de dígitos do CPF com 10 dígitos")
    void deveRejeitarCpfCom10Digitos() {
        ValidacaoException erro = assertThrows(ValidacaoException.class,
                () -> service.cadastrar(requisicao("1234567890", "maria@ifpe.edu.br", "senha123")));
        assertTrue(erro.getCampos().containsKey("cpf"));
    }

    @Test
    @DisplayName("CT-05: Validar limite superior de dígitos do CPF com 12 dígitos")
    void deveRejeitarCpfCom12Digitos() {
        ValidacaoException erro = assertThrows(ValidacaoException.class,
                () -> service.cadastrar(requisicao("123456789012", "maria@ifpe.edu.br", "senha123")));
        assertTrue(erro.getCampos().containsKey("cpf"));
    }

    @Test
    @DisplayName("CT-06: Bloquear cadastro com CPF já existente, mesmo com formatação diferente")
    void deveBloquearCpfDuplicado() {
        // Arrange
        service.cadastrar(requisicaoValida());

        // Act
        ValidacaoException erro = assertThrows(ValidacaoException.class,
                () -> service.cadastrar(requisicao("52998224725", "outro@ifpe.edu.br", "senha123")));

        // Assert
        assertEquals("CPF já cadastrado no sistema.", erro.getCampos().get("cpf"));
        assertEquals(1, repository.readAll().size());
    }

    @Test
    @DisplayName("CT-07: Rejeitar e-mail institucional malformado")
    void deveRejeitarEmailMalformado() {
        ValidacaoException erro = assertThrows(ValidacaoException.class,
                () -> service.cadastrar(requisicao("529.982.247-25", "maria.ifpe.edu.br", "senha123")));
        assertEquals("E-mail institucional inválido.", erro.getCampos().get("email"));
    }

    @Test
    @DisplayName("CT-08: Bloquear cadastro com e-mail já existente (case-insensitive)")
    void deveBloquearEmailDuplicado() {
        // Arrange
        service.cadastrar(requisicaoValida());

        // Act
        ValidacaoException erro = assertThrows(ValidacaoException.class,
                () -> service.cadastrar(requisicao("111.444.777-35", "MARIA@IFPE.EDU.BR", "senha123")));

        // Assert
        assertEquals("E-mail institucional já cadastrado no sistema.", erro.getCampos().get("email"));
    }

    @Test
    @DisplayName("CT-09: Impedir cadastro com senha de 5 caracteres")
    void deveRejeitarSenhaCom5Caracteres() {
        ValidacaoException erro = assertThrows(ValidacaoException.class,
                () -> service.cadastrar(requisicao("529.982.247-25", "maria@ifpe.edu.br", "12345")));
        assertTrue(erro.getCampos().containsKey("senha"));
    }

    @Test
    @DisplayName("CT-10: Permitir senha no limite mínimo exato de 6 caracteres e gerar hash SHA-256")
    void devePermitirSenhaCom6CaracteresEGerarHash() {
        // Act
        service.cadastrar(requisicao("529.982.247-25", "maria@ifpe.edu.br", "123456"));

        // Assert
        Servidor salvo = repository.read("52998224725");
        assertEquals(SenhaValidator.gerarHash("123456"), salvo.getSenhaHash());
        assertEquals(64, salvo.getSenhaHash().length());
    }

    @Test
    @DisplayName("CT-11: Retornar todos os erros por campo em falha de validação")
    void deveRetornarTodosOsErrosPorCampo() {
        // Arrange
        CadastroServidorRequest req = requisicao("123", "email-invalido", "123");

        // Act
        ValidacaoException erro = assertThrows(ValidacaoException.class, () -> service.cadastrar(req));

        // Assert
        assertEquals(3, erro.getCampos().size());
        assertTrue(erro.getCampos().keySet().containsAll(java.util.List.of("cpf", "email", "senha")));
    }
}
