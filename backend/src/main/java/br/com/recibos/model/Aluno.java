package br.com.recibos.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Aluno da escola de música (tabela {@code aluno}).
 *
 * <p>É um POJO: construtor vazio, getters, setters e {@link #toString()}. Não contém
 * SQL nem regras de negócio; a validação fica no {@code controller} e no banco, e a
 * conversão de e para o JDBC fica no {@code dao}.
 *
 * <p>Um aluno novo nasce ativo. Os campos {@code id}, {@code criadoEm} e
 * {@code atualizadoEm} valem {@code null} até o aluno ser persistido; são
 * preenchidos pelo banco ou pelo DAO e tratados como somente leitura pelo cliente.
 */
public class Aluno {

    /** Identificador gerado pelo banco ({@code id}); {@code null} antes do insert. */
    private Long id;

    /** Nome completo ({@code nome}), de 1 a 120 caracteres após o trim. */
    private String nome;

    /** CPF ({@code cpf}) somente com 11 dígitos, sem pontuação; {@code null} se não informado. */
    private String cpf;

    /** E-mail ({@code email}); {@code null} se não informado. */
    private String email;

    /** Telefone ({@code telefone}) em texto livre; {@code null} se não informado. */
    private String telefone;

    /** Data de nascimento ({@code data_nascimento}); {@code null} se não informada. */
    private LocalDate dataNascimento;

    /** Situação do aluno ({@code ativo}): {@code true} ativo, {@code false} inativo. */
    private boolean ativo = true;

    /** Momento da criação ({@code criado_em}), preenchido pelo banco. */
    private LocalDateTime criadoEm;

    /** Momento da última alteração ({@code atualizado_em}), preenchido pelo DAO. */
    private LocalDateTime atualizadoEm;

    /** Cria um aluno vazio e ativo, como exigem o Gson e o DAO. */
    public Aluno() {
        // Construtor vazio intencional: os campos são preenchidos pelos setters.
    }

    /**
     * Retorna o identificador do aluno.
     *
     * @return identificador, ou {@code null} se o aluno ainda não foi persistido
     */
    public Long getId() {
        return this.id;
    }

    /**
     * Define o identificador do aluno.
     *
     * @param id identificador gerado pelo banco
     */
    public void setId(final Long id) {
        this.id = id;
    }

    /**
     * Retorna o nome do aluno.
     *
     * @return nome completo
     */
    public String getNome() {
        return this.nome;
    }

    /**
     * Define o nome do aluno.
     *
     * @param nome nome completo, já sem espaços nas extremidades
     */
    public void setNome(final String nome) {
        this.nome = nome;
    }

    /**
     * Retorna o CPF do aluno.
     *
     * @return 11 dígitos sem pontuação, ou {@code null} se não informado
     */
    public String getCpf() {
        return this.cpf;
    }

    /**
     * Define o CPF do aluno.
     *
     * @param cpf 11 dígitos sem pontuação, ou {@code null} se não informado
     */
    public void setCpf(final String cpf) {
        this.cpf = cpf;
    }

    /**
     * Retorna o e-mail do aluno.
     *
     * @return e-mail, ou {@code null} se não informado
     */
    public String getEmail() {
        return this.email;
    }

    /**
     * Define o e-mail do aluno.
     *
     * @param email e-mail, ou {@code null} se não informado
     */
    public void setEmail(final String email) {
        this.email = email;
    }

    /**
     * Retorna o telefone do aluno.
     *
     * @return telefone em texto livre, ou {@code null} se não informado
     */
    public String getTelefone() {
        return this.telefone;
    }

    /**
     * Define o telefone do aluno.
     *
     * @param telefone telefone em texto livre, ou {@code null} se não informado
     */
    public void setTelefone(final String telefone) {
        this.telefone = telefone;
    }

    /**
     * Retorna a data de nascimento do aluno.
     *
     * @return data de nascimento, ou {@code null} se não informada
     */
    public LocalDate getDataNascimento() {
        return this.dataNascimento;
    }

    /**
     * Define a data de nascimento do aluno.
     *
     * @param dataNascimento data de nascimento, ou {@code null} se não informada
     */
    public void setDataNascimento(final LocalDate dataNascimento) {
        this.dataNascimento = dataNascimento;
    }

    /**
     * Indica se o aluno está ativo.
     *
     * @return {@code true} se ativo, {@code false} se inativo
     */
    public boolean isAtivo() {
        return this.ativo;
    }

    /**
     * Define se o aluno está ativo.
     *
     * @param ativo {@code true} para ativo, {@code false} para inativo
     */
    public void setAtivo(final boolean ativo) {
        this.ativo = ativo;
    }

    /**
     * Retorna o momento de criação do cadastro.
     *
     * @return data e hora locais, ou {@code null} antes de o aluno ser persistido
     */
    public LocalDateTime getCriadoEm() {
        return this.criadoEm;
    }

    /**
     * Define o momento de criação do cadastro.
     *
     * @param criadoEm data e hora locais, sem fração de segundo
     */
    public void setCriadoEm(final LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }

    /**
     * Retorna o momento da última alteração do cadastro.
     *
     * @return data e hora locais, ou {@code null} antes de o aluno ser persistido
     */
    public LocalDateTime getAtualizadoEm() {
        return this.atualizadoEm;
    }

    /**
     * Define o momento da última alteração do cadastro.
     *
     * @param atualizadoEm data e hora locais, sem fração de segundo
     */
    public void setAtualizadoEm(final LocalDateTime atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }

    /**
     * Representação textual para logs e mensagens de teste.
     *
     * <p>Omite CPF, e-mail, telefone e data de nascimento, para que dados pessoais
     * não vazem em logs.
     *
     * @return texto com id, nome, situação e datas de controle
     */
    @Override
    public String toString() {
        return "Aluno{"
                + "id=" + this.id
                + ", nome='" + this.nome + '\''
                + ", ativo=" + this.ativo
                + ", criadoEm=" + this.criadoEm
                + ", atualizadoEm=" + this.atualizadoEm
                + '}';
    }
}
