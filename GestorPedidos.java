import java.util.*;
import java.io.*;
import java.sql.*;

interface PedidoRepository {
    void guardarPedido(String cliente, double total) throws SQLException;
    void cancelarPedido(int idPedido) throws SQLException;
}

class PedidoRepositoryDB implements PedidoRepository {
    private Connection conexionBD;

    public PedidoRepositoryDB(Connection conexionBD) {
        this.conexionBD = conexionBD;
    }

    @Override
    public void guardarPedido(String cliente, double total) throws SQLException {
        Statement stmt = conexionBD.createStatement();
        String sql = "INSERT INTO pedidos (cliente, total) VALUES ('" + cliente + "', " + total + ")";
        stmt.executeUpdate(sql);
    }

    @Override
    public void cancelarPedido(int idPedido) throws SQLException {
        Statement stmt = conexionBD.createStatement();
        String sql = "DELETE FROM pedidos WHERE id = " + idPedido;
        stmt.executeUpdate(sql);
    }
}

class CalculadoraPrecios {
    public double calcularSubtotal(List<Double> precios, List<Integer> cantidades) {
        double subtotal = 0;
        for (int i = 0; i < precios.size(); i++) {
            subtotal += precios.get(i) * cantidades.get(i);
        }
        return subtotal;
    }

    public double calcularDescuento(double subtotal, String tipoCliente) {
        switch (tipoCliente) {
            case "VIP": return subtotal * 0.20;
            case "FRECUENTE": return subtotal * 0.10;
            case "REGULAR": return subtotal * 0.05;
            default: return 0;
        }
    }

    public double calcularImpuesto(double subtotal, double descuento) {
        return (subtotal - descuento) * 0.12;
    }
}

class GeneradorFactura {
    public void generarFactura(String nombreCliente, List<String> productos, List<Double> precios,
                               List<Integer> cantidades, double subtotal, double descuento,
                               double impuesto, double total) throws IOException {
        FileWriter writer = new FileWriter("factura_" + nombreCliente + ".txt");
        writer.write("FACTURA\n");
        writer.write("Cliente: " + nombreCliente + "\n");
        for (int i = 0; i < productos.size(); i++) {
            writer.write(productos.get(i) + " x" + cantidades.get(i)
                       + " = $" + (precios.get(i) * cantidades.get(i)) + "\n");
        }
        writer.write("Subtotal: $" + subtotal + "\n");
        writer.write("Descuento: $" + descuento + "\n");
        writer.write("Impuesto: $" + impuesto + "\n");
        writer.write("TOTAL: $" + total + "\n");
        writer.close();
    }
}

class Notificador {
    public void enviarConfirmacion(String email, String nombreCliente, double total) {
        System.out.println("Enviando correo a " + email + "...");
        System.out.println("Asunto: Confirmación de pedido");
        System.out.println("Cuerpo: Estimado " + nombreCliente + ", su pedido por $" + total + " ha sido procesado.");
    }

    public void enviarCancelacion(String email, String nombreCliente, int idPedido) {
        System.out.println("Enviando correo a " + email + "...");
        System.out.println("Asunto: Cancelación de pedido");
        System.out.println("Cuerpo: Estimado " + nombreCliente + ", su pedido #" + idPedido + " ha sido cancelado.");
    }
}

public class GestorPedidos {
    private PedidoRepository pedidoRepository;
    private CalculadoraPrecios calculadora;
    private GeneradorFactura generadorFactura;
    private Notificador notificador;

    public GestorPedidos(PedidoRepository pedidoRepository,
                         CalculadoraPrecios calculadora,
                         GeneradorFactura generadorFactura,
                         Notificador notificador) {
        this.pedidoRepository = pedidoRepository;
        this.calculadora = calculadora;
        this.generadorFactura = generadorFactura;
        this.notificador = notificador;
    }

    public void procesarPedido(String nombreCliente, String emailCliente,
                               List<String> productos, List<Double> precios,
                               List<Integer> cantidades, String tipoCliente) {
        if (nombreCliente == null || nombreCliente.trim().isEmpty()) return;
        if (emailCliente == null || !emailCliente.contains("@")) return;

        double subtotal = calculadora.calcularSubtotal(precios, cantidades);
        double descuento = calculadora.calcularDescuento(subtotal, tipoCliente);
        double impuesto = calculadora.calcularImpuesto(subtotal, descuento);
        double total = subtotal - descuento + impuesto;

        try {
            pedidoRepository.guardarPedido(nombreCliente, total);
            generadorFactura.generarFactura(nombreCliente, productos, precios, cantidades,
                                            subtotal, descuento, impuesto, total);
            notificador.enviarConfirmacion(emailCliente, nombreCliente, total);
        } catch (Exception e) {
            System.out.println("Error al procesar pedido: " + e.getMessage());
        }
    }

    public void cancelarPedido(String nombreCliente, String emailCliente, int idPedido) {
        if (nombreCliente == null || nombreCliente.trim().isEmpty()) return;
        if (emailCliente == null || !emailCliente.contains("@")) return;

        try {
            pedidoRepository.cancelarPedido(idPedido);
            notificador.enviarCancelacion(emailCliente, nombreCliente, idPedido);
        } catch (Exception e) {
            System.out.println("Error al cancelar pedido: " + e.getMessage());
        }
    }
}