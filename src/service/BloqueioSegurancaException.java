package service;

/**
 * Lançada quando uma transferência viola uma regra antifraude.
 * A transferência é recusada e a conta de origem fica bloqueada.
 */
public class BloqueioSegurancaException extends IllegalStateException {

	public BloqueioSegurancaException(String motivo) {
		super(motivo);
	}
}
