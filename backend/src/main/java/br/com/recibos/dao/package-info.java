/**
 * Camada de acesso a dados: {@code AlunoDAO} e {@code ReciboDAO}.
 *
 * <p>É o único lugar onde existe SQL, sempre com {@code PreparedStatement}.
 * Responsável por mapear {@code ResultSet} para os modelos, controlar
 * transações (inclusive a numeração sequencial dos recibos) e realizar o
 * cancelamento lógico. Não contém regras de negócio nem conhecimento de HTTP.
 */
package br.com.recibos.dao;
