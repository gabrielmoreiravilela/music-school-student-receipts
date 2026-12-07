package br.com.recibos;

/**
 * Ponto de entrada da aplicação Music School Student Receipts (MVP v1.0).
 *
 * <p>Nesta etapa (M0 - Project Foundation) a classe apenas confirma que o
 * projeto compila e executa. A inicialização real será acrescentada nas
 * próximas issues:
 *
 * <ul>
 *   <li>{@code config.Conexao}: conexão JDBC com o SQLite e criação do banco;
 *   <li>{@code http.Servidor}: {@code HttpServer} do JDK, roteador, JSON e CORS.
 * </ul>
 *
 * <p>Execução local, a partir da pasta {@code backend/}:
 *
 * <pre>{@code
 * mvn exec:java
 * }</pre>
 */
public final class Main {

    /** Nome da aplicação exibido na inicialização. */
    private static final String NOME_APLICACAO = "Music School Student Receipts";

    /** Versão do MVP exibida na inicialização. */
    private static final String VERSAO = "1.0.0-SNAPSHOT";

    /** Impede a instanciação: a classe só possui o método {@code main}. */
    private Main() {
    }

    /**
     * Inicia a aplicação.
     *
     * @param args argumentos de linha de comando (não utilizados)
     */
    public static void main(final String[] args) {
        System.out.println(NOME_APLICACAO + " " + VERSAO);
        System.out.println("Java " + Runtime.version().feature());
        System.out.println("OK");
    }
}
