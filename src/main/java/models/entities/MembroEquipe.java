package models.entities;

/**
 * Membro da equipe de um projeto (bolsista, voluntário, colaborador...).
 * Cada membro está vinculado a um plano de trabalho.
 */
public class MembroEquipe {

    private String nome;
    private String cpf;
    private String funcao;
    private int cargaHoraria;
    private String planoTrabalho;

    public MembroEquipe() {
    }

    public MembroEquipe(String nome, String cpf, String funcao, int cargaHoraria, String planoTrabalho) {
        this.nome = nome;
        this.cpf = cpf;
        this.funcao = funcao;
        this.cargaHoraria = cargaHoraria;
        this.planoTrabalho = planoTrabalho;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCpf() {
        return cpf;
    }

    public void setCpf(String cpf) {
        this.cpf = cpf;
    }

    public String getFuncao() {
        return funcao;
    }

    public void setFuncao(String funcao) {
        this.funcao = funcao;
    }

    public int getCargaHoraria() {
        return cargaHoraria;
    }

    public void setCargaHoraria(int cargaHoraria) {
        this.cargaHoraria = cargaHoraria;
    }

    public String getPlanoTrabalho() {
        return planoTrabalho;
    }

    public void setPlanoTrabalho(String planoTrabalho) {
        this.planoTrabalho = planoTrabalho;
    }

    public MembroEquipe selfReplicate() {
        return new MembroEquipe(nome, cpf, funcao, cargaHoraria, planoTrabalho);
    }
}
