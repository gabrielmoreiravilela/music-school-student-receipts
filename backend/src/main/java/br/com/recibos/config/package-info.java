/**
 * Configuração da aplicação e infraestrutura de acesso ao banco.
 *
 * <p>Contém a fábrica de conexões JDBC ({@code Conexao}), que ativa
 * {@code PRAGMA foreign_keys=ON} em toda conexão e cria o banco SQLite na
 * primeira execução, além da leitura das variáveis de ambiente
 * ({@code SERVER_PORT}, {@code DB_PATH}, {@code SCHEMA_PATH} e
 * {@code CORS_ALLOWED_ORIGIN}).
 *
 * <p>Não contém regras de negócio nem conhecimento de HTTP.
 */
package br.com.recibos.config;
