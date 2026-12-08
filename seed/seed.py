#!/usr/bin/env python3
"""Datos de demo de Logistica Inversa, cargados A TRAVES DEL API GATEWAY (:8080).

Recorre el ciclo real: el cliente crea la devolucion -> admin la aprueba / genera guia ->
almacen la recibe e inspecciona (warehouse-service actualiza return-service via Feign) ->
admin procesa el reembolso. Asi cada servicio guarda sus propios datos y fechas.

Uso (con `docker compose up -d` corriendo):  python3 seed/seed.py [--base-url http://localhost:8080]
Idempotente: si ya hay devoluciones, no hace nada. Solo libreria estandar.
"""

import argparse
import json
import urllib.error
import urllib.request

PASSWORD = "Demo123456"

USERS = [
    ("admin@logistica.com", "Admin", "Logistica", "ADMIN"),
    ("almacen@logistica.com", "Raul", "Mendez", "WAREHOUSE_STAFF"),
    ("maria@demo.com", "Maria", "Gonzalez", "CUSTOMER"),
    ("jorge@demo.com", "Jorge", "Ramirez", "CUSTOMER"),
    ("sofia@demo.com", "Sofia", "Castro", "CUSTOMER"),
    ("pablo@demo.com", "Pablo", "Ortega", "CUSTOMER"),
]

# (cliente, pedido, motivo, descripcion, tipo, items[(sku, nombre, cant, precio, condicion)], estado final)
RETURNS = [
    ("maria@demo.com", "ORD-10421", "DEFECTIVE_PRODUCT", "La licuadora no enciende desde el primer uso.", "REFUND",
     [("LIC-500", "Licuadora Oster 600W", 1, 1299.00, "DEFECTIVE")], "PENDING"),
    ("jorge@demo.com", "ORD-10433", "SIZE_OR_FIT_ISSUE", "Los tenis me quedaron chicos, quiero un numero mas.", "EXCHANGE",
     [("TEN-270", "Tenis running talla 27", 1, 1899.00, "NEW")], "APPROVED"),
    ("sofia@demo.com", "ORD-10450", "WRONG_ITEM_RECEIVED", "Pedi la funda negra y llego la roja.", "REFUND",
     [("FUN-IP15N", "Funda iPhone 15 negra", 2, 249.00, "NEW")], "LABEL_GENERATED"),
    ("pablo@demo.com", "ORD-10462", "DAMAGED_IN_SHIPPING", "La caja llego aplastada y la lampara rota.", "REFUND",
     [("LAM-DESK", "Lampara de escritorio LED", 1, 689.00, "DAMAGED")], "SHIPPED"),
    ("maria@demo.com", "ORD-10477", "NOT_AS_DESCRIBED", "La chamarra no es impermeable como decia la descripcion.", "STORE_CREDIT",
     [("CHA-IMP-M", "Chamarra impermeable M", 1, 1450.00, "GOOD")], "RECEIVED"),
    ("jorge@demo.com", "ORD-10480", "CHANGED_MIND", "Ya no lo necesito, esta sellado.", "REFUND",
     [("AUD-BT200", "Audifonos Bluetooth BT200", 1, 899.00, "NEW")], "REFUND_PROCESSING"),
    ("sofia@demo.com", "ORD-10495", "MISSING_PARTS", "El librero llego sin los tornillos.", "REFUND",
     [("LIB-5N", "Librero 5 niveles", 1, 2150.00, "GOOD")], "COMPLETED"),
    ("pablo@demo.com", "ORD-10502", "DEFECTIVE_PRODUCT", "El celular se apaga solo.", "REFUND",
     [("CEL-A15", "Smartphone A15 128GB", 1, 4299.00, "DEFECTIVE")], "INSPECT:REJECTED_POLICY_VIOLATION"),
    ("maria@demo.com", "ORD-10510", "DUPLICATE_ORDER", "Se me cobro dos veces el mismo pedido.", "REFUND",
     [("TAZ-SET4", "Set de 4 tazas ceramica", 1, 359.00, "NEW")], "CANCELLED"),
    ("jorge@demo.com", "ORD-10515", "SIZE_OR_FIT_ISSUE", "La playera es muy grande.", "EXCHANGE",
     [("PLA-BAS-L", "Playera basica L", 3, 199.00, "NEW"), ("PLA-BAS-XL", "Playera basica XL", 1, 199.00, "NEW")],
     "INSPECT:APPROVED_EXCHANGE"),
]

INSPECTION_NOTES = {
    "APPROVED_FULL_REFUND": "Producto sellado, sin uso. Apto para reventa.",
    "REJECTED_POLICY_VIOLATION": "El equipo presenta dano por liquido; no cubierto por garantia.",
    "APPROVED_EXCHANGE": "Prendas con etiqueta, sin uso.",
}


class Api:
    def __init__(self, base: str):
        self.base = base.rstrip("/")

    def call(self, method: str, path: str, body=None, token: str | None = None):
        req = urllib.request.Request(
            self.base + path, method=method,
            data=json.dumps(body).encode() if body is not None else None,
            headers={"Content-Type": "application/json"},
        )
        if token:
            req.add_header("Authorization", f"Bearer {token}")
        try:
            with urllib.request.urlopen(req, timeout=60) as r:
                raw = r.read()
                return json.loads(raw) if raw else None
        except urllib.error.HTTPError as e:
            raise RuntimeError(f"{method} {path} -> {e.code}: {e.read().decode()[:300]}") from None

    def token_for(self, email: str, first: str, last: str, role: str) -> tuple[str, str]:
        try:
            res = self.call("POST", "/api/auth/login", {"email": email, "password": PASSWORD})
        except RuntimeError:
            res = self.call("POST", "/api/auth/register", {
                "email": email, "password": PASSWORD, "firstName": first, "lastName": last,
                "phone": "+52 55 0000 0000", "role": role,
            })
        return res["token"], res["userId"]


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-url", default="http://localhost:8080")
    api = Api(parser.parse_args().base_url)

    users = {email: api.token_for(email, f, l, role) for email, f, l, role in USERS}
    names = {email: f"{f} {l}" for email, f, l, _ in USERS}
    admin = users["admin@logistica.com"][0]
    staff = users["almacen@logistica.com"][0]

    existing = api.call("GET", "/api/returns", token=admin)
    existing = existing if isinstance(existing, list) else existing.get("content", [])
    if existing:
        print(f"Ya hay {len(existing)} devoluciones; no se insertan datos otra vez.")
        return

    def status(rid, st, token=admin, **extra):
        api.call("PATCH", f"/api/returns/{rid}/status", {"status": st, **extra}, token=token)

    summary: dict[str, int] = {}
    for n, (email, order, reason, desc, rtype, items, final) in enumerate(RETURNS, start=1):
        token, user_id = users[email]
        ret = api.call("POST", "/api/returns", {
            "orderId": f"order-{order.lower()}", "orderNumber": order,
            "customerId": user_id, "customerEmail": email, "customerName": names[email],
            "reason": reason, "reasonDescription": desc, "returnType": rtype,
            "items": [
                {"productId": f"prod-{sku.lower()}", "productName": name, "sku": sku, "quantity": qty,
                 "unitPrice": price, "reportedCondition": cond}
                for sku, name, qty, price, cond in items
            ],
        }, token=token)
        rid, number = ret["id"], ret["returnNumber"]
        tracking = f"DHL{7700000000 + n}"
        total = round(sum(q * p for _, _, q, p, _ in items), 2)

        if final == "CANCELLED":
            api.call("PATCH", f"/api/returns/{rid}/cancel", token=token)
        elif final != "PENDING":
            status(rid, "APPROVED", adminNotes="Aprobada segun politica de devoluciones.")
            if final != "APPROVED":
                status(rid, "LABEL_GENERATED", trackingNumber=tracking, carrierName="DHL Express")
            if final not in ("APPROVED", "LABEL_GENERATED"):
                status(rid, "SHIPPED")
            if final not in ("APPROVED", "LABEL_GENERATED", "SHIPPED"):
                received = api.call("POST", "/api/warehouse/receive", {
                    "returnId": rid, "returnNumber": number, "trackingNumber": tracking,
                    "warehouseLocation": f"CDMX-A{n:02d}", "receivedBy": "almacen@logistica.com",
                }, token=staff)
                result = final.split(":", 1)[1] if final.startswith("INSPECT:") else (
                    "APPROVED_FULL_REFUND" if final in ("COMPLETED", "REFUND_PROCESSING") else None)
                if result:
                    api.call("PATCH", f"/api/warehouse/{received['id']}/inspect", {
                        "inspectionResult": result,
                        "inspectionNotes": INSPECTION_NOTES.get(result, "Producto revisado, coincide con lo reportado."),
                        "inspectedBy": "almacen@logistica.com",
                        "approvedRefundAmount": total if result == "APPROVED_FULL_REFUND" else 0,
                        "restockable": result != "REJECTED_POLICY_VIOLATION",
                    }, token=staff)
                if final in ("COMPLETED", "REFUND_PROCESSING"):
                    status(rid, "REFUND_PROCESSING", refundAmount=total)
                if final == "COMPLETED":
                    status(rid, "COMPLETED", refundTransactionId=f"RFD-{number}")
        summary[final] = summary.get(final, 0) + 1

    # Notificaciones (el SMTP de .env es de ejemplo: quedan registradas como FAILED, igual sirven de historial).
    sent = 0
    for email, order in [("maria@demo.com", "ORD-10421"), ("sofia@demo.com", "ORD-10495")]:
        try:
            api.call("POST", "/api/notifications/send", {
                "recipientEmail": email, "subject": f"Actualizacion de tu devolucion ({order})",
                "body": "Te avisaremos cuando haya cambios en tu devolucion.", "referenceId": order,
                "returnNumber": order, "returnStatus": "PENDING", "customerName": names[email],
            }, token=admin)
            sent += 1
        except RuntimeError as e:
            print(f"  aviso: notificacion no enviada ({e})")

    print(f"Demo creada (password {PASSWORD}): {len(USERS)} usuarios, {len(RETURNS)} devoluciones {summary}, "
          f"{sent} notificaciones registradas.")


if __name__ == "__main__":
    main()
