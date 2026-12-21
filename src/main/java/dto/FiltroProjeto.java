package dto;

/**
 * Filtros da listagem administrativa de projetos (Issue 4).
 * Campos nulos ou em branco são ignorados.
 */
public record FiltroProjeto(
        String edital,
        String campus,
        String areaTematica,
        String status
) {
    public static FiltroProjeto semFiltros() {
        return new FiltroProjeto(null, null, null, null);
    }
}
