import java.util.*;
import java.io.*;
import java.sql.*;

public class GestorPedidos {

    private Connection conexionBD;

    public GestorPedidos() {

        try {
            conexionBD = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/tienda",
                    "root",
                    "admin123"
            );

        } catch (SQLException e) {
            registrarError("Error de conexión", e);
        }
    }

    // =========================
    // DRY: VALIDACIÓN CENTRALIZADA
    // =========================
    private boolean validarCliente(String nombre, String email) {

        if (nombre == null || nombre.trim().isEmpty()) {
            System.out.println("Error: nombre de cliente inválido");
            return false;
        }

        if (email == null || !email.contains("@")) {
            System.out.println("Error: email inválido");
            return false;
        }

        return true;
    }

    // =========================
    // DRY: DESCUENTOS CENTRALIZADOS
    // =========================
    private double calcularDescuento(double subtotal, String tipoCliente) {

        switch (tipoCliente) {

            case "VIP":
                return subtotal * 0.20;

            case "FRECUENTE":
                return subtotal * 0.10;

            case "REGULAR":
                return subtotal * 0.05;

            default:
                return 0;
        }
    }

    // =========================
    // DRY: CORREOS CENTRALIZADOS
    // =========================
    private void enviarCorreo(
            String email,
            String asunto,
            String mensaje) {

        System.out.println("\nEnviando correo a " + email + "...");
        System.out.println("Asunto: " + asunto);
        System.out.println("Cuerpo: " + mensaje);
    }

    // =========================
    // DRY: ERRORES CENTRALIZADOS
    // =========================
    private void registrarError(String mensaje, Exception e) {
        System.out.println(mensaje + ": " + e.getMessage());
    }

    // =========================
    // PROCESAR PEDIDO
    // =========================
    public void procesarPedido(
            String nombreCliente,
            String emailCliente,
            List<String> nombresProductos,
            List<Double> preciosProductos,
            List<Integer> cantidades,
            String tipoCliente) {

        if (!validarCliente(nombreCliente, emailCliente)) {
            return;
        }

        double subtotal = 0;

        for (int i = 0; i < nombresProductos.size(); i++) {
            subtotal += preciosProductos.get(i) * cantidades.get(i);
        }

        double descuento =
                calcularDescuento(subtotal, tipoCliente);

        double impuesto =
                (subtotal - descuento) * 0.12;

        double total =
                subtotal - descuento + impuesto;

        // Guardar pedido
        try {

            String sql =
                    "INSERT INTO pedidos(cliente,total) VALUES(?,?)";

            PreparedStatement stmt =
                    conexionBD.prepareStatement(sql);

            stmt.setString(1, nombreCliente);
            stmt.setDouble(2, total);

            stmt.executeUpdate();

        } catch (SQLException e) {

            registrarError(
                    "Error al guardar pedido",
                    e);
        }

        // Generar factura
        try {

            FileWriter writer =
                    new FileWriter(
                            "factura_" + nombreCliente + ".txt");

            writer.write("FACTURA\n");
            writer.write("Cliente: "
                    + nombreCliente + "\n\n");

            for (int i = 0; i < nombresProductos.size(); i++) {

                writer.write(
                        nombresProductos.get(i)
                                + " x"
                                + cantidades.get(i)
                                + " = $"
                                + (preciosProductos.get(i)
                                * cantidades.get(i))
                                + "\n");
            }

            writer.write("\nSubtotal: $" + subtotal);
            writer.write("\nDescuento: $" + descuento);
            writer.write("\nImpuesto: $" + impuesto);
            writer.write("\nTOTAL: $" + total);

            writer.close();

        } catch (IOException e) {

            registrarError(
                    "Error al generar factura",
                    e);
        }

        enviarCorreo(
                emailCliente,
                "Confirmación de pedido",
                "Estimado "
                        + nombreCliente
                        + ", su pedido por $"
                        + total
                        + " ha sido procesado.");

        System.out.println(
                "[LOG] Pedido procesado para "
                        + nombreCliente
                        + " - Total: "
                        + total);
    }

    // =========================
    // CANCELAR PEDIDO
    // =========================
    public void cancelarPedido(
            String nombreCliente,
            String emailCliente,
            int idPedido) {

        if (!validarCliente(nombreCliente, emailCliente)) {
            return;
        }

        try {

            String sql =
                    "DELETE FROM pedidos WHERE id = ?";

            PreparedStatement stmt =
                    conexionBD.prepareStatement(sql);

            stmt.setInt(1, idPedido);

            stmt.executeUpdate();

        } catch (SQLException e) {

            registrarError(
                    "Error al cancelar pedido",
                    e);
        }

        enviarCorreo(
                emailCliente,
                "Cancelación de pedido",
                "Estimado "
                        + nombreCliente
                        + ", su pedido #"
                        + idPedido
                        + " ha sido cancelado.");
    }

    // =========================
    // MAIN DE PRUEBA
    // =========================
    public static void main(String[] args) {

        GestorPedidos gestor =
                new GestorPedidos();

        List<String> productos =
                Arrays.asList(
                        "Laptop",
                        "Mouse"
                );

        List<Double> precios =
                Arrays.asList(
                        800.0,
                        25.0
                );

        List<Integer> cantidades =
                Arrays.asList(
                        1,
                        2
                );

        gestor.procesarPedido(
                "Juan Pérez",
                "juan@gmail.com",
                productos,
                precios,
                cantidades,
                "VIP"
        );
    }
}

