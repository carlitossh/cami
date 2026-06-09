import java.awt.*;
import javax.swing.*;

public class ControladorNavegacion extends JFrame {

    private CardLayout cardLayout;
    private JPanel contenedorCartas;

    public ControladorNavegacion() {
        setTitle("Sistema de Inventario y Pedidos");
        setSize(1000, 650); 
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        cardLayout = new CardLayout();
        contenedorCartas = new JPanel(cardLayout);

        // Instanciamos todos los paneles pasando este enrutador central
        Inicio vistaInicio     = new Inicio(this);
        Pedidos vistaPedidos   = new Pedidos(this);
        Productos vistaProd    = new Productos(this);
        ventas vistaVentas     = new ventas(this); 
        Tickets vistaTickets = new Tickets(this);
        
        
        contenedorCartas.add(vistaInicio, "INICIO");
        contenedorCartas.add(vistaPedidos, "PEDIDOS");
        contenedorCartas.add(vistaTickets, "TICKETS");
        contenedorCartas.add(vistaProd, "PRODUCTOS");
        contenedorCartas.add(vistaVentas, "VENTAS");

        add(contenedorCartas);
        setVisible(true);
    }

    // Método corregido para forzar el repintado de íconos al cambiar de pestaña
    public void mostrarPestana(String nombrePestana) {
        cardLayout.show(contenedorCartas, nombrePestana);
        
        // CORRECCIÓN DEL BUG: Fuerza a Swing a recalcular dimensiones y pintar imágenes
        contenedorCartas.revalidate();
        contenedorCartas.repaint();
    }

    public void cerrarSesion() {
        new inicio_sesion();
        this.dispose();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ControladorNavegacion::new);
    }
}