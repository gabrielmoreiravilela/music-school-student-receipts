package br.com.recibos.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes de integração de {@link Conexao} com um banco SQLite temporário e o
 * {@code database/schema.sql} real (executados a partir do diretório {@code backend/}).
 */
class ConexaoTest {

    private static final String SCHEMA_REAL = "../database/schema.sql";

    /** Diretório temporário criado pelo JUnit para cada teste (o campo não pode ser privado). */
    @TempDir
    Path tempDir;

    private Conexao novaConexao(final String nomeArquivo) {
        return new Conexao(this.tempDir.resolve(nomeArquivo).toString(), SCHEMA_REAL);
    }

    private static int contar(final Connection conn, final String sql) throws SQLException {
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /** I-01: em banco inexistente, cria o arquivo com tabelas, índices e gatilhos. */
    @Test
    void deveCriarBancoEAplicarSchemaNaPrimeiraExecucao() throws Exception {
        final Path arquivo = this.tempDir.resolve("recibos.db");
        final Conexao conexao = novaConexao("recibos.db");

        conexao.inicializar();

        assertTrue(Files.exists(arquivo));
        try (Connection conn = conexao.obter()) {
            assertEquals(2, contar(conn, "SELECT count(*) FROM sqlite_master WHERE type = 'table' "
                    + "AND name IN ('aluno', 'recibo')"));
            assertEquals(3, contar(conn, "SELECT count(*) FROM sqlite_master WHERE type = 'index' "
                    + "AND name LIKE 'idx_%'"));
            assertEquals(3, contar(conn, "SELECT count(*) FROM sqlite_master WHERE type = 'trigger'"));
        }
    }

    /** O diretório pai do arquivo (por padrão {@code data/}) é criado quando não existe. */
    @Test
    void deveCriarDiretorioPaiInexistente() throws Exception {
        final Path arquivo = this.tempDir.resolve("data").resolve("recibos.db");
        final Conexao conexao = new Conexao(arquivo.toString(), SCHEMA_REAL);

        conexao.inicializar();

        assertTrue(Files.exists(arquivo));
    }

    /** I-02: toda conexão obtida tem as chaves estrangeiras ativas, e a violação é rejeitada. */
    @Test
    void deveAtivarForeignKeysEmTodaConexao() throws Exception {
        final Conexao conexao = novaConexao("recibos.db");
        conexao.inicializar();

        for (int i = 0; i < 2; i++) {
            try (Connection conn = conexao.obter()) {
                assertEquals(1, contar(conn, "PRAGMA foreign_keys"));
            }
        }
        try (Connection conn = conexao.obter(); Statement stmt = conn.createStatement()) {
            assertThrows(SQLException.class, () -> stmt.executeUpdate(
                    "INSERT INTO recibo (numero, aluno_id, aluno_nome, valor_centavos, referencia, data_emissao) "
                    + "VALUES (1, 999, 'Fulano', 15000, 'Mensalidade', '2026-12-01')"));
        }
    }

    /** A conexão define o tempo de espera de bloqueio de 5000 ms (ADR-004). */
    @Test
    void deveDefinirBusyTimeout() throws Exception {
        final Conexao conexao = novaConexao("recibos.db");
        conexao.inicializar();

        try (Connection conn = conexao.obter()) {
            assertEquals(5000, contar(conn, "PRAGMA busy_timeout"));
        }
    }

    /** Em banco já existente o esquema não é reaplicado e os dados são preservados. */
    @Test
    void naoDeveReaplicarSchemaEmBancoExistente() throws Exception {
        final Conexao conexao = novaConexao("recibos.db");
        conexao.inicializar();
        try (Connection conn = conexao.obter(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("INSERT INTO aluno (nome) VALUES ('Ana')");
        }

        final Conexao segunda = novaConexao("recibos.db");
        segunda.inicializar();

        try (Connection conn = segunda.obter()) {
            assertEquals(1, contar(conn, "SELECT count(*) FROM aluno"));
        }
    }

    /** Esquema ausente: lança {@link IOException} e não deixa um arquivo de banco vazio. */
    @Test
    void deveLancarIoExceptionQuandoSchemaNaoExistir() {
        final Path arquivo = this.tempDir.resolve("recibos.db");
        final Conexao conexao = new Conexao(arquivo.toString(), this.tempDir.resolve("nao_existe.sql").toString());

        assertThrows(IOException.class, conexao::inicializar);
        assertFalse(Files.exists(arquivo));
    }

    /** Esquema inválido: lança {@link SQLException} e remove o arquivo parcial. */
    @Test
    void deveRemoverArquivoQuandoSchemaForInvalido() throws Exception {
        final Path schema = this.tempDir.resolve("invalido.sql");
        Files.writeString(schema, "CREATE TABLE ok (id INTEGER);\nCOMANDO INVALIDO;\n");
        final Path arquivo = this.tempDir.resolve("recibos.db");
        final Conexao conexao = new Conexao(arquivo.toString(), schema.toString());

        assertThrows(SQLException.class, conexao::inicializar);
        assertFalse(Files.exists(arquivo));
    }

    /** Sem variáveis (ou em branco) valem os padrões; com variáveis valem os valores informados. */
    @Test
    void deveLerConfiguracaoDoAmbienteComPadroes() {
        final Conexao padrao = Conexao.doAmbiente(Map.of("DB_PATH", "  ")::get);
        final Conexao externa = Conexao.doAmbiente(Map.of(
                "DB_PATH", " " + this.tempDir.resolve("x.db") + " ",
                "SCHEMA_PATH", SCHEMA_REAL)::get);

        assertEquals(Path.of("data/recibos.db"), padrao.getDbPath());
        assertEquals(Path.of("../database/schema.sql"), padrao.getSchemaPath());
        assertEquals(this.tempDir.resolve("x.db"), externa.getDbPath());
        assertEquals(Path.of(SCHEMA_REAL), externa.getSchemaPath());
    }
}
