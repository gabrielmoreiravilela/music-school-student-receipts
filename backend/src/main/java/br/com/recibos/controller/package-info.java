/**
 * Camada de negócio: {@code AlunoController} e {@code ReciboController}.
 *
 * <p>Valida dados, aplica as regras do sistema (por exemplo, emitir recibo
 * somente para aluno ativo e cancelar somente recibo emitido) e lança as
 * exceções de domínio ({@code ValidacaoException}, {@code NaoEncontradoException}
 * e {@code ConflitoException}). Não contém SQL nem conhecimento de HTTP.
 */
package br.com.recibos.controller;
