package com.logistica.returns.model.enums;

public enum ReturnStatus {
    PENDING,            // Solicitud creada, pendiente de aprobación
    APPROVED,           // Solicitud aprobada
    LABEL_GENERATED,    // Etiqueta de envío generada
    SHIPPED,            // Cliente envió el paquete
    RECEIVED,           // Almacén recibió el paquete
    INSPECTED,          // Item inspeccionado en almacén
    REFUND_PROCESSING,  // Reembolso en proceso
    COMPLETED,          // Proceso completado
    REJECTED,           // Solicitud rechazada
    CANCELLED           // Cancelado por el cliente
}
