package service;

/**
 *
 * @author CG3038751
 */

import tarefa.Atendimento;
import tarefa.StatusAtendimento;

/**
 * Permite que quem criou o atendimento seja avisado quando o atendimento muda de situação.
 */
public interface AtendimentoListener {
    void aoAtualizar(Atendimento atendimento, StatusAtendimento status, String mensagem);
}
