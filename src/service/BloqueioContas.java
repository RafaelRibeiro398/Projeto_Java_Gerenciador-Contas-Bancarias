package service;

/**
 *
 * @author CG3038751
 */

import java.util.concurrent.ConcurrentHashMap;

/**
 Fornece UM monitor (objeto de bloqueio) para cada número de conta.
*/
public final class BloqueioContas {

    private static final ConcurrentHashMap<Integer, Object> MONITORES = new ConcurrentHashMap<>();

    private BloqueioContas() {
    }

    /** Devolve sempre o mesmo monitor para o mesmo número de conta.
     * @param numeroConta
     * @return  */
    public static Object de(int numeroConta) {
        return MONITORES.computeIfAbsent(numeroConta, n -> new Object());
    }
}
