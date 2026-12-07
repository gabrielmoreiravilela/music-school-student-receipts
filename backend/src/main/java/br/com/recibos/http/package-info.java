/**
 * Camada HTTP/API: servidor, roteamento e handlers.
 *
 * <p>Usa o {@code HttpServer} do JDK e o Gson para expor a API REST em JSON,
 * aplicar CORS e traduzir exceções em respostas {@code {"erro": "mensagem"}}
 * com o status HTTP adequado. Apenas traduz requisição e resposta, delegando
 * as decisões ao {@code controller}.
 */
package br.com.recibos.http;
