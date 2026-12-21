package exceptions;

/**
 * Lançada quando se tenta adicionar mais planos de trabalho do que o limite permitido no projeto.
 */
public class LimitePlanosExcedidoException extends ValidacaoException {

    public LimitePlanosExcedidoException(int limite) {
        super("planos", "O projeto já atingiu o limite máximo de " + limite + " planos de trabalho.");
    }
}
