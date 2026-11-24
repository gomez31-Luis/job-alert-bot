package com.portfolio.jobalert.client;

/**
 * Excepción personalizada para errores en proveedores de empleo.
 *
 * CONCEPTOS CLAVE:
 * - Excepción unchecked (extiende RuntimeException): no obliga a los callers
 *   a declararla en throws ni a capturarla, lo cual es la convención de Spring.
 * - Wrappear excepciones de bajo nivel (HttpClientErrorException, IOException)
 *   en excepciones de dominio propio hace el código más legible y el logging
 *   más informativo (sabemos exactamente QUÉ proveedor falló y POR QUÉ).
 */
public class JobProviderException extends RuntimeException {

    private final String providerName;

    public JobProviderException(String providerName, String message, Throwable cause) {
        super("[" + providerName + "] " + message, cause);
        this.providerName = providerName;
    }

    public JobProviderException(String providerName, String message) {
        super("[" + providerName + "] " + message);
        this.providerName = providerName;
    }

    public String getProviderName() {
        return providerName;
    }
}
