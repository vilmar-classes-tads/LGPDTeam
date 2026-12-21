package exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Lançada quando o arquivo solicitado para download não existe no projeto (HTTP 404).
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class ArquivoNaoEncontradoException extends RuntimeException {

    public ArquivoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
