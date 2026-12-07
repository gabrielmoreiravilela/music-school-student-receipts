package br.com.recibos.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.function.Function;

/**
 * Fábrica de conexões JDBC com o banco SQLite.
 *
 * <p>Cada chamada a {@link #obter()} devolve uma conexão nova, com
 * {@code PRAGMA foreign_keys = ON} e tempo de espera de bloqueio configurados. Quem
 * obtém a conexão deve fechá-la (try-with-resources); não há conexão compartilhada.
 * O {@link #inicializar()} cria o arquivo do banco e aplica o {@code schema.sql}
 * somente na primeira execução, quando o arquivo ainda não existe.
 */
public final class Conexao {

    /** Caminho padrão do arquivo SQLite, relativo ao diretório {@code backend/}. */
    static final String DB_PATH_PADRAO = "data/recibos.db";

    /** Caminho padrão do esquema, relativo ao diretório {@code backend/}. */
    static final String SCHEMA_PATH_PADRAO = "../database/schema.sql";

    private static final String VARIAVEL_DB_PATH = "DB_PATH";
    private static final String VARIAVEL_SCHEMA_PATH = "SCHEMA_PATH";
    private static final int BUSY_TIMEOUT_MS = 5000;

    private final Path dbPath;
    private final Path schemaPath;

    /**
     * Cria a fábrica com os caminhos informados (útil em testes).
     *
     * @param dbPath caminho do arquivo SQLite
     * @param schemaPath caminho do arquivo {@code schema.sql}
     */
    public Conexao(final String dbPath, final String schemaPath) {
        this.dbPath = Path.of(dbPath);
        this.schemaPath = Path.of(schemaPath);
    }

    /**
     * Cria a fábrica a partir das variáveis de ambiente {@code DB_PATH} e
     * {@code SCHEMA_PATH}, usando os valores padrão quando ausentes ou em branco.
     *
     * @return fábrica configurada pelo ambiente
     */
    public static Conexao doAmbiente() {
        return doAmbiente(System::getenv);
    }

    /**
     * Cria a fábrica lendo a configuração de uma função (permite testar sem alterar o ambiente).
     *
     * @param ambiente função que devolve o valor de uma variável ou {@code null}
     * @return fábrica configurada
     */
    static Conexao doAmbiente(final Function<String, String> ambiente) {
        return new Conexao(
                valorOuPadrao(ambiente.apply(VARIAVEL_DB_PATH), DB_PATH_PADRAO),
                valorOuPadrao(ambiente.apply(VARIAVEL_SCHEMA_PATH), SCHEMA_PATH_PADRAO));
    }

    /**
     * Prepara o banco: se o arquivo ainda não existe, cria o diretório, o arquivo e aplica o esquema.
     * Se o arquivo já existe, não faz nada (o esquema nunca é reaplicado).
     *
     * @throws IOException em falha ao ler o esquema ou criar o diretório
     * @throws SQLException em falha ao executar o esquema (o arquivo parcial é removido)
     */
    public void inicializar() throws IOException, SQLException {
        if (Files.exists(this.dbPath)) {
            return;
        }
        // Lê o esquema antes de abrir o banco: um esquema ausente não deixa arquivo vazio para trás.
        final String schemaSql = Files.readString(this.schemaPath);
        final Path pasta = this.dbPath.toAbsolutePath().getParent();
        if (pasta != null) {
            Files.createDirectories(pasta);
        }
        try (Connection conn = obter(); Statement stmt = conn.createStatement()) {
            // executeUpdate do sqlite-jdbc executa o script inteiro, inclusive gatilhos com BEGIN...END.
            stmt.executeUpdate(schemaSql);
        } catch (SQLException | RuntimeException e) {
            // Sem isto o arquivo parcial faria a próxima execução pular o esquema.
            try {
                Files.deleteIfExists(this.dbPath);
            } catch (IOException limpeza) {
                e.addSuppressed(limpeza);
            }
            throw e;
        }
    }

    /**
     * Abre uma nova conexão com chaves estrangeiras ativas e tempo de espera de bloqueio.
     * O chamador é responsável por fechá-la.
     *
     * @return conexão aberta
     * @throws SQLException em falha de conexão ou de configuração
     */
    public Connection obter() throws SQLException {
        final Connection conn = DriverManager.getConnection("jdbc:sqlite:" + this.dbPath);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
            stmt.execute("PRAGMA busy_timeout = " + BUSY_TIMEOUT_MS);
        } catch (SQLException | RuntimeException e) {
            try {
                conn.close();
            } catch (SQLException fechamento) {
                e.addSuppressed(fechamento);
            }
            throw e;
        }
        return conn;
    }

    /**
     * Caminho do arquivo SQLite configurado (visível ao pacote, para testes).
     *
     * @return caminho do banco
     */
    Path getDbPath() {
        return this.dbPath;
    }

    /**
     * Caminho do esquema configurado (visível ao pacote, para testes).
     *
     * @return caminho do {@code schema.sql}
     */
    Path getSchemaPath() {
        return this.schemaPath;
    }

    private static String valorOuPadrao(final String valor, final String padrao) {
        if (valor == null || valor.isBlank()) {
            return padrao;
        }
        return valor.trim();
    }
}
