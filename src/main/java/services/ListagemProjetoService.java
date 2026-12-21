package services;

import dto.FiltroProjeto;
import exceptions.AcessoNegadoException;
import exceptions.ArquivoNaoEncontradoException;
import models.entities.MembroEquipe;
import models.entities.Projeto;
import models.entities.Servidor;
import models.enums.Perfil;
import org.springframework.stereotype.Service;
import repository.ProjetoRepository;

import java.util.List;
import java.util.Set;

/**
 * Responsabilidade única (SRP): listagem administrativa de projetos e download de arquivos (Issue 4).
 * Admin Geral vê tudo; Gestor/Diretor vê apenas o próprio Campus e os status da sua etapa.
 */
@Service
public class ListagemProjetoService {

    /** Status que o Gestor/Diretor acompanha (rascunhos não chegam à etapa dele). */
    public static final Set<String> STATUS_ETAPA_GESTOR = Set.of(
            Projeto.STATUS_SUBMETIDO,
            Projeto.STATUS_EM_CORRECAO,
            Projeto.STATUS_APROVADO
    );

    private final ProjetoRepository repository;

    public ListagemProjetoService(ProjetoRepository repository) {
        this.repository = repository;
    }

    public List<Projeto> listar(Servidor usuario, FiltroProjeto filtro) {
        validarPerfilAdministrativo(usuario);
        FiltroProjeto f = filtro == null ? FiltroProjeto.semFiltros() : filtro;

        return repository.readAll().stream()
                .filter(p -> podeVisualizar(usuario, p))
                .filter(p -> corresponde(f.edital(), p.getEdital()))
                .filter(p -> corresponde(f.campus(), p.getCampus()))
                .filter(p -> corresponde(f.areaTematica(), p.getAreaTematica()))
                .filter(p -> corresponde(f.status(), p.getStatus()))
                .toList();
    }

    /**
     * Simula o download: retorna o nome do arquivo autorizado (anexo do projeto ou plano de trabalho).
     */
    public String baixarArquivo(Servidor usuario, String tituloProjeto, String nomeArquivo) {
        validarPerfilAdministrativo(usuario);

        Projeto projeto = repository.read(tituloProjeto);
        if (projeto == null) {
            throw new ArquivoNaoEncontradoException("Projeto não encontrado: " + tituloProjeto);
        }
        if (!isAdminGeral(usuario) && !mesmoCampus(usuario, projeto)) {
            throw new AcessoNegadoException("Gestor só pode baixar arquivos de projetos do próprio Campus.");
        }

        boolean existe = projeto.getAnexos().contains(nomeArquivo)
                || projeto.getMembros().stream()
                .map(MembroEquipe::getPlanoTrabalho)
                .anyMatch(plano -> plano != null && plano.equals(nomeArquivo));
        if (!existe) {
            throw new ArquivoNaoEncontradoException("Arquivo não encontrado: " + nomeArquivo);
        }
        return nomeArquivo;
    }

    private void validarPerfilAdministrativo(Servidor usuario) {
        if (usuario == null || !(isAdminGeral(usuario) || isGestor(usuario))) {
            throw new AcessoNegadoException("Acesso restrito a perfis administrativos (Admin Geral ou Gestor/Diretor).");
        }
    }

    private boolean podeVisualizar(Servidor usuario, Projeto projeto) {
        if (isAdminGeral(usuario)) {
            return true;
        }
        return mesmoCampus(usuario, projeto) && STATUS_ETAPA_GESTOR.contains(projeto.getStatus());
    }

    private static boolean isAdminGeral(Servidor usuario) {
        return usuario.getPerfis().contains(Perfil.ROLE_ADMIN_GERAL);
    }

    private static boolean isGestor(Servidor usuario) {
        return usuario.getPerfis().contains(Perfil.ROLE_GESTOR);
    }

    private static boolean mesmoCampus(Servidor usuario, Projeto projeto) {
        return usuario.getCampus() != null && usuario.getCampus().equalsIgnoreCase(projeto.getCampus());
    }

    private static boolean corresponde(String filtro, String valor) {
        return filtro == null || filtro.isBlank() || filtro.trim().equalsIgnoreCase(valor);
    }
}
